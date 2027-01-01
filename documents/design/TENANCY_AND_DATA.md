[Điều hướng tài liệu](../INDEX.md)

# Cô lập tenant và quản lý dữ liệu

Inuz cần tách dữ liệu của từng tổ chức sử dụng hệ thống (tenant). Tài liệu xác định cách phân tách dữ liệu, tổ chức bảng và mở rộng khả năng phục vụ khi lượng dữ liệu hoặc số yêu cầu tăng.

Nếu chưa quen với khái niệm tenant, đọc [ví dụ và các khái niệm cơ bản](../reference/TENANT_CONCEPTS.md) trước phần thiết kế bên dưới. Cách sử dụng cấu hình chung của một tổ chức được giải thích tại [hướng dẫn cấu hình tenant](../development/TENANT_SETTINGS_GUIDE.md).

## Multi-tenancy

### Ba mô hình cô lập dữ liệu

Multi-tenancy nghĩa là nhiều khách hàng, gọi là tenant, dùng chung một hệ thống nhưng dữ liệu của mỗi tenant phải tách biệt hoàn toàn với tenant khác. Có ba mô hình phổ biến, và mỗi mô hình đánh đổi giữa mức cô lập và chi phí vận hành [12](https://hibernate.org/orm/documentation/).

**So sánh ba mô hình cô lập dữ liệu theo tenant**

| **Mô hình** | **Cách cô lập** | **Ưu điểm** | **Nhược điểm** | **Phù hợp** |
| --- | --- | --- | --- | --- |
| Shared schema với cột tenant_id | Các bảng chứa dữ liệu thuộc tenant có cột `tenant_id`; mọi truy vấn dữ liệu đó đều chịu điều kiện giới hạn tenant. | Rẻ nhất, dễ vận hành và thống kê tổng. | Một lỗi lọc có thể làm lộ dữ liệu giữa các tenant. | Đa số sản phẩm; số tenant lớn. |
| Schema per tenant | Mỗi tenant một schema PostgreSQL. | Cô lập mạnh hơn, sao lưu được từng tenant. | Migration phải chạy cho từng schema. | Vài chục đến vài trăm tenant. |
| Database per tenant | Mỗi tenant một cơ sở dữ liệu. | Mức phân tách dữ liệu cao hơn; có thể phù hợp yêu cầu tuân thủ cần cơ sở dữ liệu độc lập. | Tốn tài nguyên, vận hành phức tạp. | Khách hàng doanh nghiệp lớn. |

### Lựa chọn của Inuz: shared schema với hai lớp bảo vệ

Inuz ưu tiên sử dụng chung các bảng cho nhiều tenant (shared schema). Mã `tenant_id` trên từng dòng xác định dữ liệu thuộc tổ chức nào. Bên cạnh kiểm tra ở ứng dụng, PostgreSQL Row-Level Security (RLS) bảo vệ dữ liệu ngay tại cơ sở dữ liệu. RLS là cơ chế cho phép bảng khai báo chính sách lọc dòng, để cơ sở dữ liệu tự từ chối trả về hoặc ghi những dòng không thuộc phiên làm việc hiện tại [13](https://www.postgresql.org/docs/current/ddl-rowsecurity.html). Hai lớp bảo vệ bổ sung cho nhau: Hibernate lọc truy vấn ở tầng ứng dụng, và RLS chặn ở tầng cơ sở dữ liệu nếu một câu lệnh SQL viết tay quên điều kiện lọc. RLS không thay thế phân quyền nghiệp vụ và không bảo vệ trước tài khoản có quyền sửa chính sách hoặc mã ứng dụng tùy ý thay đổi tenant.

Khi nhận yêu cầu, bộ lọc xác định tenant dựa trên tên miền phụ (subdomain), trường HTTP `X-Tenant-Id` hoặc trường `tenant_id` trong JWT. Bộ lọc đối chiếu danh tính đã xác thực và quyền thành viên trước khi lưu mã tenant vào `TenantContext`. Từ chối yêu cầu truy cập dữ liệu theo tenant nếu thiếu tenant, nguồn nhận diện mâu thuẫn hoặc người dùng không thuộc tenant. Các thao tác xác thực ban đầu và dữ liệu quản trị tenant sử dụng phạm vi đã định rõ, không được bỏ qua quyền của bảng nghiệp vụ.

Khi mở giao dịch đọc hoặc ghi dữ liệu theo tenant, `platform/tenancy` chạy câu lệnh tham số hóa `SELECT set_config('app.tenant_id', ?, true)` trên chính kết nối JDBC dùng cho giao dịch, trước câu lệnh đọc hoặc ghi đầu tiên. Tham số cuối `true` giới hạn giá trị trong giao dịch hiện tại ([tài liệu PostgreSQL](https://www.postgresql.org/docs/current/functions-admin.html)). Không thiết lập giá trị ở một kết nối khác hoặc ngoài giao dịch, không giữ tenant trong trạng thái kết nối dùng lại. Chính sách RLS của từng bảng so sánh cột tenant_id với giá trị này. Ở tầng Hibernate, annotation `@TenantId` xác định trường tenant của entity; `CurrentTenantIdentifierResolver` cung cấp mã tenant từ `TenantContext` cho phiên Hibernate [12](https://hibernate.org/orm/documentation/). Mã tenant là chuỗi không rỗng; không lấy mã trực tiếp từ dữ liệu do người dùng gửi để đặt phạm vi giao dịch. Kết thúc yêu cầu phải xóa ngữ cảnh, kể cả khi có lỗi. Không phụ thuộc vào ngữ cảnh của luồng HTTP trong tác vụ nền, GraphQL subscription hoặc xử lý sự kiện: xác định tenant từ dữ liệu công việc đã xác thực, thiết lập trước khi truy cập dữ liệu, rồi xóa khi hoàn tất. Với giao dịch mới hoặc kết nối mới, phải thiết lập lại phạm vi.

**Chính sách RLS cho một bảng có tenant (SQL)**

```sql
ALTER TABLE orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE orders FORCE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation ON orders
    USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), ''))
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), ''));
```

Chính sách dùng `NULLIF` để khi tenant chưa được thiết lập hoặc rỗng, điều kiện so sánh không cho phép đọc hay ghi dòng. Ràng buộc cơ sở dữ liệu phải từ chối mã tenant rỗng. Kiểu `tenant_id` phải nhất quán với mã chuỗi trong lớp Java và câu lệnh SQL.

Hai điểm cần lưu ý khi cấu hình RLS. Thứ nhất, chủ sở hữu bảng thường bỏ qua RLS nếu không bật `FORCE ROW LEVEL SECURITY`; superuser và role có `BYPASSRLS` vẫn bỏ qua RLS. Bật `FORCE ROW LEVEL SECURITY` cho bảng chứa dữ liệu phân theo tenant và dùng vai trò cơ sở dữ liệu của ứng dụng không có quyền bỏ qua RLS hoặc sửa chính sách [13](https://www.postgresql.org/docs/current/ddl-rowsecurity.html). Thứ hai, migration chạy bằng một vai trò quản trị riêng, còn ứng dụng chạy bằng vai trò hạn chế, để tài khoản dùng khi xử lý yêu cầu không thể tắt chính sách. Tài khoản ứng dụng không có quyền TRUNCATE, sửa bảng hoặc gán vai trò quản trị. Nếu migration cần thay đổi dữ liệu của nhiều tenant, thực hiện bằng quy trình quản trị được cấp quyền và ghi nhận riêng, không mở quyền đó cho ứng dụng.

**Lớp cơ sở cho entity thuộc một tenant (Java)**

```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Getter
public abstract class TenantScopedEntity {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private String tenantId;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "lock_counter", nullable = false)
    private long lockCounter;

    @Column(name = "deleted_at")
    private Instant deletedAt;
}
```

Sản phẩm chỉ phục vụ một khách hàng, ví dụ một nhà hàng, cấu hình `platform.tenancy.mode=single` và `platform.tenancy.fixed-tenant-id` với mã tenant cố định. Chế độ này vẫn kiểm tra danh tính, quyền và RLS; từ chối yêu cầu có mã tenant khác, không coi một tenant là lý do để vô hiệu hóa cô lập dữ liệu. Hai chế độ một tenant và nhiều tenant sử dụng cùng mã nguồn. Khi một khách hàng lớn yêu cầu cô lập mạnh hơn, platform/tenancy có thể cung cấp giao diện `TenantDataSourceResolver` để chọn schema hoặc cơ sở dữ liệu riêng. Chỉ triển khai khi có nhu cầu đã xác nhận và quy trình chuyển dữ liệu, cấu hình kết nối, migration, kiểm soát quyền và phục hồi được kiểm chứng.

### Multi-vendor nằm trên multi-tenant

Hai khái niệm này khác nhau và Inuz tách thành hai tầng. Tenant là chủ nền tảng thuê hệ thống, ví dụ một sàn thương mại điện tử. Vendor là nhà bán hoạt động bên trong sàn đó. Dữ liệu của nhà bán nằm trong phạm vi tenant và được phân biệt bằng cột `vendor_id` tại bảng cần phân quyền theo nhà bán. Kiểm tra quyền nhà bán tại lớp điều phối ứng dụng ngoài chính sách RLS theo tenant. Người bán thuộc một tenant không được dùng định danh của nhà bán khác để đọc hay ghi dữ liệu. Cách làm này tránh nhân đôi cơ chế cô lập, và một sàn có hàng nghìn vendor vẫn nằm trong một schema.

## Dữ liệu và hiệu năng

### Quy ước cơ sở dữ liệu

Để mọi module lưu dữ liệu theo cùng một cách, các bảng nghiệp vụ chứa dữ liệu thuộc tenant sử dụng các cột nền phù hợp, theo [quy tắc cô lập tenant](#lựa-chọn-của-inuz-shared-schema-với-hai-lớp-bảo-vệ). Khóa chính id dùng UUID phiên bản 7, loại UUID xếp theo thời gian nên các bản ghi mới nằm gần nhau trong chỉ mục B-tree và chèn nhanh hơn UUID ngẫu nhiên [12](https://hibernate.org/orm/documentation/). Cột lock_counter phục vụ khóa lạc quan (optimistic locking): khi hai giao dịch cùng sửa một dòng, giao dịch ghi sau bị từ chối thay vì ghi đè lên thay đổi của giao dịch trước. Cột `deleted_at` ghi thời điểm xóa mềm, nghĩa là dòng được đánh dấu đã xóa và bị loại khỏi truy vấn thông thường nhưng vẫn còn trong bảng để khôi phục hoặc đối soát. Lớp cơ sở chỉ khai báo cột; repository phải thực thi điều kiện loại dòng đã xóa cả khi dùng SQL viết tay. Chỉ khôi phục hoặc xóa vĩnh viễn khi quy tắc nghiệp vụ và quyền cho phép.

**Cột nền của bảng nghiệp vụ**

| **Cột** | **Kiểu** | **Mục đích** |
| --- | --- | --- |
| id | UUID (phiên bản 7) | Khóa chính, xếp theo thời gian. |
| tenant_id | Chuỗi | Mã tenant, dùng cho @TenantId và chính sách RLS. |
| created_at, updated_at | Timestamp UTC | Thời điểm tạo và sửa, do Spring Data Auditing ghi. |
| lock_counter | Số nguyên | Khóa lạc quan chống ghi đè đồng thời. |
| deleted_at | Timestamp UTC, cho phép rỗng | Xóa mềm. |

Tên bảng viết bằng `snake_case` ở số nhiều. Với khóa ngoại và ràng buộc duy nhất thuộc phạm vi tenant, thiết kế để không nối dữ liệu sang tenant khác hoặc tạo xung đột không đúng phạm vi; khi có quan hệ trên hai bảng dữ liệu tenant, kiểm tra cả mã tenant và định danh được tham chiếu. Không tạo quan hệ JPA xuyên module. Mỗi module có thư mục migration riêng `db/migration/<group>/<module>/` và tiền tố số hiệu riêng. Ứng dụng phải khai báo tất cả thư mục migration của module đã chọn, bảo đảm phiên bản migration không trùng trong cùng lịch sử Flyway và xác định thứ tự theo phụ thuộc. Không sửa tệp migration đã áp dụng; bổ sung phiên bản tiếp theo [20](https://documentation.red-gate.com/flyway).

### Lộ trình mở rộng theo chi phí tăng dần

Mở rộng hệ thống theo thứ tự từ phương án ít tốn chi phí đến phương án tốn nhiều chi phí hơn. Chỉ chuyển sang bước sau khi kết quả đo cho thấy bước trước không còn đáp ứng nhu cầu thực tế.

Chạy một máy chủ ứng dụng với PostgreSQL; chỉ thêm bộ nhớ đệm Caffeine khi truy vấn lặp lại cần cải thiện.

Chạy nhiều máy chủ ứng dụng phía sau bộ cân bằng tải. Ứng dụng không giữ phiên làm việc trong bộ nhớ của từng máy, nên máy nào cũng có thể tiếp nhận và xử lý yêu cầu. Khi cần chia sẻ bộ nhớ đệm, giới hạn tốc độ hoặc thông báo giữa các máy, có thể dùng Redis và Redis Pub/Sub theo hợp đồng đang có. Chỉ chọn JobRunr hoặc ShedLock khi cần điều phối tác vụ định kỳ.

Có thể bổ sung bản sao PostgreSQL phục vụ truy vấn đọc nặng. `AbstractRoutingDataSource` là phương án chọn nguồn dữ liệu. Chỉ đưa truy vấn chấp nhận dữ liệu trễ sang bản sao; `@Transactional(readOnly = true)` không tự bảo đảm điều này. Truy vấn cần đọc dữ liệu vừa ghi hoặc kiểm tra quyền và trạng thái hiện tại phải đọc nguồn dữ liệu chính. Bản sao vẫn phải thực thi cùng quy tắc tenant, quyền và xóa mềm.

Chuyển tìm kiếm lên bậc cao hơn trong [Tìm kiếm](TECHNOLOGY_STACK.md#tìm-kiếm) khi chỉ mục toàn văn của PostgreSQL không còn đáp ứng.

Nếu một module chịu tải lớn, cân nhắc tách nó thành dịch vụ độc lập và chọn RabbitMQ hoặc Kafka khi cần truyền sự kiện qua mạng, theo [quy tắc kiến trúc](ARCHITECTURE.md#modular-monolith-làm-điểm-xuất-phát).

Có thể bật virtual thread của Java bằng `spring.threads.virtual.enabled=true` sau khi xác nhận phiên bản JDK và Spring Boot tương thích. Virtual thread giúp giảm chi phí chờ kết nối trong nhiều trường hợp, nhưng không tăng số kết nối cơ sở dữ liệu hoặc hạn mức dịch vụ bên ngoài. Chỉ áp dụng sau khi kiểm tra số kết nối, độ trễ và tải thực tế.

[Điều hướng tài liệu](../INDEX.md)
