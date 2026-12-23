[Điều hướng tài liệu](../NAVIGATION.md)

# Kiến trúc Inuz

Tài liệu dành cho người thiết kế và phát triển backend. Nội dung là thiết kế mục tiêu được rút gọn từ tài liệu kiến trúc Inuz được cung cấp; chưa có mã nguồn hay kết quả chạy xác nhận các thành phần. Những mục cần quyết định trước khi triển khai được ghi trong [kế hoạch](IMPLEMENTATION_PLAN.md).

## Mục tiêu và nguyên tắc riêng của Inuz

Inuz hướng đến việc tái sử dụng các khả năng backend giữa những sản phẩm có người dùng, tổ chức và dữ liệu có cấu trúc. Một sản phẩm cụ thể phải chạy được trước khi đánh giá nền có dùng lại hiệu quả hay không. Các ví dụ thương mại điện tử, nhà hàng, đặt chỗ, nội dung hoặc công việc là ứng dụng kiểm chứng tiềm năng, không phải cam kết xây đồng thời.

Thứ tự ưu tiên khi chọn giải pháp: giảm độ khó học và sửa; giảm công sức bằng thư viện phù hợp; duy trì khả năng mở rộng; giảm vận hành. An toàn dữ liệu và quyền truy cập là điều kiện bắt buộc ở mọi giai đoạn.

## Kiến trúc tổng thể

Modular Monolith là một ứng dụng triển khai duy nhất, nhưng chia mã theo module có trách nhiệm và dữ liệu rõ. Inuz chọn Spring Boot 4, Spring for GraphQL và PostgreSQL, dùng Gradle đa module. Không cần microservices hoặc message broker để kiểm chứng cấu trúc ban đầu.

| Nhóm | Trách nhiệm | Phụ thuộc cho phép |
|---|---|---|
| `platform` | Năng lực nền tảng dùng lại, ví dụ tenant, danh tính, GraphQL. | Module platform thấp hơn và dependency bên ngoài. |
| `feature` | Nghiệp vụ của sản phẩm, ví dụ catalog và ordering. | platform và contract công khai của feature khác khi cần. |
| `app` | Điểm khởi chạy, chọn module, cấu hình sản phẩm. | platform và feature; không đưa nghiệp vụ vào app. |

Không dùng platform như nơi chứa mọi helper. Module sở hữu bảng, migration, schema, quyền và hợp đồng của mình. Module khác tham chiếu bằng định danh và gọi contract công khai hoặc nhận sự kiện; tránh quan hệ JPA xuyên module. Spring Modulith kiểm tra ranh giới module, ArchUnit kiểm tra chiều phụ thuộc trong module; phải xác minh công cụ nhận diện đủ module trước khi tin kết quả.

### Đường dẫn và gói Java

| Thành phần | Ví dụ thiết kế |
|---|---|
| Thư mục | `platform/iam`, `feature/ordering`, `app/ecommerce` |
| Gradle project | `:platform:iam`, `:feature:ordering`, `:app:ecommerce` |
| Gói Java | `els.inuz.platform.iam`, `els.inuz.feature.ordering`, `els.inuz.app.ecommerce` |
| Artifact | `els.inuz:inuz-platform-iam` |

`els.inuz` là namespace đề xuất, cần xác nhận trước khi phát hành artifact. Thư mục build dự kiến gồm `build-logic/` cho convention plugin, `gradle/libs.versions.toml` cho dependency bên ngoài; BOM cho artifact nội bộ khi thực sự quản lý nhiều artifact phát hành. Chỉ khai báo project Gradle có mã hoặc test đang được phát triển.

Thiết kế dự kiến dùng `@Modulithic(additionalPackages = ...)` và tên module đầy đủ để nhận diện các gói platform/feature. Giai đoạn 0 phải kiểm tra cả danh sách module dự kiến, ví dụ vi phạm thực sự bị từ chối, cấu hình scan/nạp bean, schema và migration; annotation nhận diện module không tự chứng minh bean được nạp. Nếu cần thay layout để công cụ hoạt động, ghi quyết định trước khi nhân rộng.

### Bên trong module

Hexagonal Architecture tách nghiệp vụ khỏi công cụ bên ngoài (adapter); Domain-Driven Design (DDD) mô hình hóa quy tắc của nghiệp vụ. Dùng ở mức đủ để giải thích luồng.

| Gói | Trách nhiệm |
|---|---|
| `contract` | Interface, kiểu dữ liệu và sự kiện module khác được phép dùng; không phụ thuộc phần nội bộ. |
| `domain` | Entity, value object và quy tắc nghiệp vụ; có thể dùng Jakarta Persistence, không import Spring; chỉ phụ thuộc contract nếu cần. |
| `application` | Điều phối use case, kiểm tra quyền, transaction; gọi domain và port. |
| `application.port.inbound`, `application.port.outbound` | Interface đầu vào nội bộ và khả năng nghiệp vụ cần từ bên ngoài, khi có ranh giới thật. |
| `adapter.inbound.graphql`, `adapter.inbound.event`, `adapter.inbound.job` | Chuyển yêu cầu thành lời gọi use case. |
| `adapter.outbound.persistence`, `adapter.outbound.gateway` | Truy cập DB hoặc dịch vụ ngoài; hiện thực port ra. |
| `config` | Wiring, cấu hình module và kiểm tra thuộc tính. |

Ví dụ use case đọc thông tin đi từ controller GraphQL đến application service, rồi port repository và adapter JPA. Không tạo lớp chỉ để chuyển một tham số nếu chưa có trách nhiệm hoặc quy tắc cần tách. Giữ chiều phụ thuộc; chỉ tạo package có mã. Domain có JPA annotation được chấp nhận để tránh hai bộ entity và mapper; chỉ tách persistence model nếu có lý do rõ. Khi nghiệp vụ có vòng đời và invariant (điều kiện luôn đúng), aggregate quản lý thay đổi qua phương thức nghiệp vụ. Module đọc/ghi đơn giản dùng entity và repository; không tạo aggregate hierarchy, CQRS framework hoặc workflow engine chung chỉ để phù hợp thuật ngữ.

### Phối hợp giữa module

Ưu tiên contract đồng bộ khi cần kết quả ngay; sự kiện khi một module phản ứng với việc đã xảy ra ở module khác. Dùng Spring Modulith trong một ứng dụng, kiểm chứng publication registry và chính sách retry khi có listener cần độ bền. Sự kiện bất biến, tên ở thì quá khứ, dữ liệu cần thiết và tenant phù hợp; handler phải chịu được việc gửi lại. Không giả định exactly-once; kiểm tra thay đổi trạng thái, event/audit và phục hồi theo transaction. Không tạo broker hay event bus riêng ở giai đoạn khung.

## Danh mục năng lực dự kiến

| Nhóm | Module | Thời điểm xem xét |
|---|---|---|
| Lõi | core, tenancy, iam, graphql | Giai đoạn 1; core chỉ giữ kiểu/quy tắc dùng chung thật. |
| Dịch vụ nền | storage, notification, jobs, settings, search | Khi luồng nghiệp vụ đầu tiên cần; PostgreSQL full-text search trước công cụ ngoài. |
| Thời gian thực | realtime | Khi subscription hoặc chat có nhu cầu thật. |
| Nghiệp vụ | catalog, ordering, payment | Ứng dụng đầu tiên nếu thương mại điện tử hoặc nhà hàng được chọn. |
| Nghiệp vụ | booking, vendor, content, social, tasks, gallery | Sau khi có yêu cầu sản phẩm cụ thể. |
| Khởi chạy | ecommerce, restaurant, community | Chỉ chọn một ứng dụng kiểm chứng; chưa tạo tất cả. |

Thuộc tính linh hoạt JSONB kèm định nghĩa trường, feature flag, workflow dùng chung và các điểm cắm như SearchEngine, RealtimeBus, StoragePolicy là lựa chọn thiết kế có điều kiện. Chỉ hiện thực khi nhu cầu được chứng minh. Không dùng metadata động thay cho schema có kiểu đối với trường cốt lõi như quyền, định danh hoặc số tiền.

## Dữ liệu, tenant và bảo mật

Tenant là tổ chức thuê nền tảng; vendor là nhà bán trong một tenant. Mô hình đề xuất là shared schema, mỗi bảng thuộc tenant có `tenant_id` và hai lớp cô lập: Hibernate cùng PostgreSQL Row-Level Security (RLS). Nguồn tenant phải được xác thực và đối chiếu quyền thành viên; header hoặc subdomain không tự cấp quyền. Trường hợp thiếu hoặc mâu thuẫn tenant phải từ chối truy cập. Chế độ single-tenant dùng tenant cố định nhưng giữ cùng kiểm tra cô lập.

RLS cần chính sách đọc và ghi; đặt tenant ở phạm vi transaction trên đúng connection, không dùng giá trị tồn dư ở pool. Role chạy ứng dụng không là superuser, không có BYPASSRLS, không có quyền sửa chính sách; role migration có quyền cần thiết. FORCE RLS cho bảng thuộc tenant; không dựa vào FORCE để hạn chế role vốn bỏ qua RLS. Phải kiểm thử với DB thật: hai tenant đọc/ghi qua ORM và SQL native, thiếu context, đổi context khi tái dùng connection và tác vụ nền. Vendor có kiểm tra sở hữu ở application; RLS tenant không thay kiểm tra vendor.

| Dữ liệu | Quy ước dự kiến |
|---|---|
| Định danh | UUID; UUID v7 khi hỗ trợ thư viện được kiểm chứng. |
| Tenant | `tenant_id` có kiểu nhất quán với resolver và RLS, không null ở bảng tenant-scoped. |
| Thời gian | `created_at`, `updated_at` theo UTC; `deleted_at` nếu có xóa mềm kèm quy tắc đọc/unique/phục hồi. |
| Đồng thời | `lock_counter` khi cần optimistic lock; constraint DB bảo vệ toàn vẹn. |
| Migration | Flyway, tên bảng snake_case số nhiều, `db/migration/<group>/<module>/`, phiên bản không trùng toàn ứng dụng. Không sửa migration đã áp dụng. |

Spring Security thực thi quyền phía server: role theo tenant, permission dạng `resource:action`, kiểm tra theo chủ sở hữu. Nguồn JWT tự cấp hoặc OIDC cần xác nhận; không tự viết thuật toán mật mã. Xác thực refresh token, thu hồi, mã hóa/băm, rate limit theo thiết kế bảo mật đã được duyệt. Không lưu credential, token hoặc dữ liệu nhạy cảm trong log; audit thao tác quan trọng với dữ liệu tối thiểu, bảo toàn trạng thái nếu có yêu cầu audit nguyên tử.

## Hợp đồng GraphQL và Java

Schema-first nghĩa là đặc tả `.graphqls` trước resolver. Mỗi module sở hữu schema ở `src/main/resources/graphql/<module>/`. Kiểm tra việc nạp schema nhiều module, một root Query/Mutation và mở rộng không trùng tên. Quy ước khi phát triển API: query theo danh từ, mutation theo động từ nhận input thống nhất và trả payload với userErrors cho lỗi nghiệp vụ có thể khắc phục; lỗi transport/hệ thống dùng errors phù hợp. ID chứa UUID, thời gian ISO-8601 UTC, tiền dùng Decimal và currency, phân trang cursor theo Relay khi có danh sách. Không lộ entity nội bộ hay trường chưa được phép. @BatchMapping/DataLoader khi quan hệ có N+1; đặt giới hạn độ sâu, độ phức tạp, kích thước và quyền khi mở API. Giá trị đề xuất 10/200 cần kiểm chứng, không phải cấu hình đã tồn tại.

Java là ngôn ngữ đề xuất; convention đặt class PascalCase, method/field camelCase, constant UPPER_SNAKE_CASE. Port vào có hậu tố UseCase, truy vấn QueryUseCase, port ra đặt theo năng lực như OrderRepository, adapter theo công nghệ; transaction trong application service. Theo thiết kế gốc, Lombok @Value cho kiểu bất biến, @Getter và constructor bảo vệ cho entity, không dùng @Data hay public setter cho entity. MapStruct khi ánh xạ có giá trị thực, mã lỗi BusinessException/ErrorCode khi hợp đồng lỗi được thống nhất. Không tạo base class tổng quát chỉ để có sẵn cả danh mục.

## Công nghệ và điều kiện kích hoạt

| Mức | Năng lực |
|---|---|
| Khung đầu tiên | Spring Boot, Gradle Wrapper/Kotlin DSL, version catalog, Modulith, ArchUnit, CI; Testcontainers cho kiểm tra PostgreSQL. Java và các phiên bản tương thích cần được xác nhận. |
| Khi xây lõi | Spring for GraphQL, Spring Security, Spring Data JPA/Hibernate, Flyway, PostgreSQL driver, scalar và validation cần dùng. Tận dụng Jackson/HikariCP do nền quản lý. |
| Theo module đang làm | Lombok, MapStruct, Passay, Bucket4j, Caffeine, S3 SDK, Tika, Thumbnailator, JobRunr, jsoup, thư viện tiền tệ/thanh toán hoặc nội dung. Chọn theo use case và tương thích, không thêm tất cả. |
| Khi đo thấy cần | jOOQ, Redis, Lucene/Meilisearch hoặc OpenSearch/Elasticsearch (chọn một ở bậc tương ứng), read replica, RabbitMQ hoặc Kafka, hệ thống tracing/metrics hoặc realtime multi-node. |

Bộ phiên bản khóa tại build/version catalog thay vì sao chép ở nhiều tài liệu. Kiểm tra tương thích Spring Boot 4, Spring Framework 7 và Jackson 3, giấy phép và API đúng phiên bản trước khi thêm thư viện. Không tuyên bố tương thích khi chưa build/test. Actuator và log cơ bản đủ ở bước đầu; đo nhu cầu trước khi thêm observability stack. Tài liệu gốc nêu Redis/MinIO trong môi trường phát triển, nhưng phạm vi khởi đầu chỉ PostgreSQL; bật chúng khi module sử dụng cần đến.

Tài liệu tham khảo kỹ thuật để đối chiếu khi triển khai: [Spring Boot](https://docs.spring.io/spring-boot/), [Spring Modulith](https://docs.spring.io/spring-modulith/reference/), [Gradle](https://docs.gradle.org/), [Spring for GraphQL](https://docs.spring.io/spring-graphql/reference/), [PostgreSQL RLS](https://www.postgresql.org/docs/current/ddl-rowsecurity.html). Các ví dụ và version sẽ được xác minh trong giai đoạn tương ứng.

[Điều hướng tài liệu](../NAVIGATION.md)
