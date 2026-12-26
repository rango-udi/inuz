[Điều hướng tài liệu](../NAVIGATION.md)

# Cô lập tenant và quản lý dữ liệu

Inuz cần tách dữ liệu của từng tổ chức sử dụng hệ thống (tenant). Tài liệu xác định cách phân tách dữ liệu, tổ chức bảng và mở rộng khả năng phục vụ khi lượng dữ liệu hoặc số yêu cầu tăng.

## 4. Multi-tenancy

### 4.1. Ba mô hình cô lập dữ liệu

Multi-tenancy nghĩa là nhiều khách hàng, gọi là tenant, dùng chung một hệ thống nhưng dữ liệu của mỗi tenant phải tách biệt hoàn toàn với tenant khác. Có ba mô hình phổ biến, và mỗi mô hình đánh đổi giữa mức cô lập và chi phí vận hành [12](https://hibernate.org/orm/documentation/).

**So sánh ba mô hình cô lập dữ liệu theo tenant**

| **Mô hình** | **Cách cô lập** | **Ưu điểm** | **Nhược điểm** | **Phù hợp** |
| --- | --- | --- | --- | --- |
| Shared schema với cột tenant_id | Mọi bảng có cột tenant_id, mọi truy vấn lọc theo cột này. | Rẻ nhất, dễ vận hành và thống kê tổng. | Một lỗi lọc có thể làm lộ dữ liệu giữa các tenant. | Đa số sản phẩm; số tenant lớn. |
| Schema per tenant | Mỗi tenant một schema PostgreSQL. | Cô lập mạnh hơn, sao lưu được từng tenant. | Migration phải chạy cho từng schema. | Vài chục đến vài trăm tenant. |
| Database per tenant | Mỗi tenant một cơ sở dữ liệu. | Cô lập cao nhất, đáp ứng yêu cầu tuân thủ riêng. | Tốn tài nguyên, vận hành phức tạp. | Khách hàng doanh nghiệp lớn. |

### 4.2. Lựa chọn của Inuz: shared schema với hai lớp bảo vệ

Inuz ưu tiên sử dụng chung các bảng cho nhiều tenant (shared schema). Mã `tenant_id` trên từng dòng xác định dữ liệu thuộc tổ chức nào. Bên cạnh kiểm tra ở ứng dụng, PostgreSQL Row-Level Security (RLS) bảo vệ dữ liệu ngay tại cơ sở dữ liệu. RLS là cơ chế cho phép bảng khai báo chính sách lọc dòng, để cơ sở dữ liệu tự từ chối trả về hoặc ghi những dòng không thuộc phiên làm việc hiện tại [13](https://www.postgresql.org/docs/current/ddl-rowsecurity.html). Hai lớp bảo vệ bổ sung cho nhau: Hibernate lọc truy vấn ở tầng ứng dụng, và RLS chặn ở tầng cơ sở dữ liệu nếu một câu lệnh SQL viết tay quên điều kiện lọc.
Khi nhận yêu cầu, bộ lọc xác định tenant dựa trên tên miền phụ (subdomain), trường HTTP `X-Tenant-Id` hoặc trường `tenant_id` trong JWT. Bộ lọc đối chiếu danh tính đã xác thực và quyền thành viên trước khi lưu mã tenant vào `TenantContext`. Từ chối yêu cầu thiếu tenant hoặc có nguồn nhận diện mâu thuẫn. Khi mở transaction, platform/tenancy chạy câu lệnh SELECT set_config('app.tenant_id', ?, true) với tham số là mã tenant, và tham số cuối true làm giá trị chỉ có hiệu lực trong transaction đó. Chính sách RLS của từng bảng so sánh cột tenant_id với giá trị này. Ở tầng Hibernate, thuộc tính @TenantId trên entity khiến các truy vấn ORM được Hibernate thêm điều kiện lọc tenant và khi lưu thì ghi giá trị tenant hiện tại, với giá trị lấy từ một bean CurrentTenantIdentifierResolver đọc TenantContext [12](https://hibernate.org/orm/documentation/).

**Chính sách RLS cho một bảng có tenant (SQL)**

```sql
ALTER TABLE orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE orders FORCE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation ON orders
    USING (tenant_id = current_setting('app.tenant_id', true))
    WITH CHECK (tenant_id = current_setting('app.tenant_id', true));
```

Hai điểm cần lưu ý khi cấu hình RLS. Thứ nhất, chủ sở hữu bảng thường bỏ qua RLS nếu không bật `FORCE ROW LEVEL SECURITY`; superuser và role có `BYPASSRLS` vẫn bỏ qua RLS. Bật `FORCE ROW LEVEL SECURITY` cho bảng chứa dữ liệu phân theo tenant và dùng vai trò cơ sở dữ liệu của ứng dụng không có quyền bỏ qua RLS hoặc sửa chính sách [13](https://www.postgresql.org/docs/current/ddl-rowsecurity.html). Thứ hai, migration chạy bằng một vai trò quản trị riêng, còn ứng dụng chạy bằng vai trò hạn chế, để lỗi trong ứng dụng không thể tắt chính sách.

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

Sản phẩm chỉ phục vụ một khách hàng, ví dụ một nhà hàng, cấu hình platform.tenancy.mode=single cùng một mã tenant cố định. Hai chế độ một tenant và nhiều tenant sử dụng cùng mã nguồn. Khi một khách hàng lớn yêu cầu cô lập mạnh hơn, platform/tenancy cung cấp giao diện `TenantDataSourceResolver` để chuyển dữ liệu của tenant đó sang schema hoặc cơ sở dữ liệu riêng mà không sửa mã nghiệp vụ.

### 4.3. Multi-vendor nằm trên multi-tenant

Hai khái niệm này khác nhau và Inuz tách thành hai tầng. Tenant là chủ nền tảng thuê hệ thống, ví dụ một sàn thương mại điện tử. Vendor là nhà bán hoạt động bên trong sàn đó. Dữ liệu của vendor nằm cùng bảng với dữ liệu của tenant và được phân biệt bằng cột vendor_id, còn quyền truy cập theo vendor được kiểm tra ở gói application. Cách làm này tránh nhân đôi cơ chế cô lập, và một sàn có hàng nghìn vendor vẫn nằm trong một schema.

## 9. Dữ liệu và hiệu năng

### 9.1. Quy ước cơ sở dữ liệu

Để mọi module lưu dữ liệu theo cùng một cách, các bảng nghiệp vụ dùng chung một bộ cột nền, theo [quy tắc cô lập tenant](#42-lựa-chọn-của-inuz-shared-schema-với-hai-lớp-bảo-vệ). Khóa chính id dùng UUID phiên bản 7, loại UUID xếp theo thời gian nên các bản ghi mới nằm gần nhau trong chỉ mục B-tree và chèn nhanh hơn UUID ngẫu nhiên [12](https://hibernate.org/orm/documentation/). Cột lock_counter phục vụ khóa lạc quan (optimistic locking): khi hai giao dịch cùng sửa một dòng, giao dịch ghi sau bị từ chối thay vì ghi đè lên thay đổi của giao dịch trước. Cột deleted_at ghi thời điểm xóa mềm, nghĩa là dòng được đánh dấu đã xóa và bị loại khỏi truy vấn thông thường nhưng vẫn còn trong bảng để khôi phục hoặc đối soát.

**Cột nền của bảng nghiệp vụ**

| **Cột** | **Kiểu** | **Mục đích** |
| --- | --- | --- |
| id | UUID (phiên bản 7) | Khóa chính, xếp theo thời gian. |
| tenant_id | Chuỗi | Mã tenant, dùng cho @TenantId và chính sách RLS. |
| created_at, updated_at | Timestamp UTC | Thời điểm tạo và sửa, do Spring Data Auditing ghi. |
| lock_counter | Số nguyên | Khóa lạc quan chống ghi đè đồng thời. |
| deleted_at | Timestamp UTC, cho phép rỗng | Xóa mềm. |

Tên bảng viết bằng snake_case ở số nhiều. Mỗi module có thư mục migration riêng `db/migration/<group>/<module>/` và tiền tố số hiệu riêng để Flyway chạy theo thứ tự ổn định khi nhiều module cùng đóng góp migration [20](https://documentation.red-gate.com/flyway).

### 9.2. Lộ trình mở rộng theo chi phí tăng dần

Mở rộng hệ thống theo thứ tự từ phương án ít tốn chi phí đến phương án tốn nhiều chi phí hơn. Chỉ chuyển sang bước sau khi kết quả đo cho thấy bước trước không còn đáp ứng nhu cầu thực tế.

Chạy một node với PostgreSQL và cache Caffeine cục bộ.

Chạy nhiều máy chủ ứng dụng phía sau bộ cân bằng tải. Ứng dụng không giữ phiên làm việc trong bộ nhớ của từng máy, nên máy nào cũng có thể tiếp nhận và xử lý yêu cầu. Chuyển cache sang Redis, chuyển RealtimeBus sang Redis Pub/Sub, lưu bucket giới hạn tốc độ vào Redis, và dùng JobRunr hoặc ShedLock để chỉ một node chạy tác vụ định kỳ.
Thêm read replica PostgreSQL cho truy vấn đọc nặng. Các phương thức @Transactional(readOnly = true) được định tuyến sang replica bằng AbstractRoutingDataSource.

Chuyển tìm kiếm lên bậc cao hơn trong [mục 3.5](TECHNOLOGY_STACK.md#35-tìm-kiếm) khi chỉ mục toàn văn của PostgreSQL không còn đáp ứng.

Tách module chịu tải lớn (chat, search, notification) thành service độc lập, nối bằng RabbitMQ hoặc Kafka thay cho sự kiện trong bộ nhớ.

Virtual thread của Java được bật bằng thuộc tính spring.threads.virtual.enabled=true. Với thuộc tính này, các thao tác chờ I/O như gọi cơ sở dữ liệu hoặc dịch vụ ngoài không giữ chặt một thread hệ điều hành, nên một node phục vụ được nhiều kết nối đồng thời mà vẫn dùng mô hình lập trình đồng bộ quen thuộc.

[Điều hướng tài liệu](../NAVIGATION.md)
