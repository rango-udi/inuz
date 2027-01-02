[Điều hướng tài liệu](../INDEX.md)

# Module nền tảng, chức năng và ứng dụng

Mỗi module đảm nhận một nhóm công việc. Tài liệu giải thích công việc của từng module, cách bổ sung hành vi mà không cần sửa module nền tảng và cách kết hợp các module trong một ứng dụng. Ứng dụng chỉ khai báo những module cần cho nghiệp vụ của mình.

## Module nền tảng

### Danh mục module nền tảng

Mỗi module nền tảng giải quyết một nhóm công việc dùng chung. Khi cần bổ sung cách xử lý khác, module chức năng hoặc ứng dụng có thể viết lớp thực hiện giao diện mà module nền tảng cung cấp. Giao diện này là điểm mở rộng, giúp giữ nguyên mã nguồn của module nền tảng.

**Trách nhiệm của các module nền tảng**

| **Module** | **Trách nhiệm** | **Điểm mở rộng** |
| --- | --- | --- |
| platform/core | Cung cấp lớp entity cơ sở, ghi nhật ký, xóa mềm, phân trang, mã lỗi dùng chung, kiểu `Money`, cách tạo slug và quy ước đặt khóa thông báo. | Thêm mã lỗi bằng enum hiện thực ErrorCode. |
| platform/tenancy | Xác định tenant của yêu cầu, giữ phạm vi truy cập và thiết lập chính sách bảo vệ dữ liệu theo [quy tắc cô lập tenant](TENANCY_AND_DATA.md). | `TenantResolver` xác định tenant; `TenantDataSourceResolver` chỉ cần khi sử dụng nguồn dữ liệu riêng. |
| platform/iam | Quản lý danh tính, vai trò, quyền và thành viên tenant; cung cấp đăng ký, đăng nhập và làm mới token khi ứng dụng tự quản lý xác thực. | PermissionProvider để module khác đăng ký quyền. |
| platform/graphql | Kiểu dữ liệu GraphQL dùng chung, chuyển lỗi thành kết quả API và giới hạn chi phí truy vấn. | `GraphQlConfigurer` khi cần bổ sung cấu hình GraphQL. |
| platform/storage | Cấp URL có chữ ký và thời hạn để tải tệp, kiểm tra loại tệp và dung lượng, tạo ảnh thu nhỏ khi cần. | StoragePolicy quy định nơi lưu và hạn mức. |
| platform/notification | Hộp thư thông báo theo tenant và người nhận; lưu nội dung đã chọn ngôn ngữ, đếm chưa đọc và giữ lần xác nhận đọc đầu tiên. Xem [hướng dẫn sử dụng](../development/NOTIFICATION_GUIDE.md). | `InAppNotifications` để giao thông báo từ thành phần tin cậy. Email, push và mẫu Thymeleaf chỉ bổ sung khi có nhu cầu; chưa có `NotificationChannel`. |
| platform/search | Chỉ mục toàn văn PostgreSQL, tìm theo từ khóa và bộ lọc, giao diện SearchEngine. | Searchable đánh dấu entity cần lập chỉ mục; viết lớp thực hiện `SearchEngine` bằng công cụ tìm kiếm khác khi phương án đang dùng không đáp ứng yêu cầu. |
| platform/jobs | Tác vụ nền, lịch chạy, thử lại, bảng điều khiển. | @Job trên phương thức. |
| platform/settings | Lưu cấu hình không bí mật theo tenant và giá trị bật/tắt chức năng đã được ứng dụng cung cấp; tham khảo [hợp đồng cấu hình tenant](../development/TENANT_SETTINGS_GUIDE.md). | SettingDefinitionProvider đăng ký khóa, kiểu và mặc định; TenantSettings đọc giá trị trong ngữ cảnh tenant đã xác minh. |
| platform/realtime | Chuyển thông báo đến ứng dụng đang kết nối và theo dõi trạng thái hiện diện khi sản phẩm yêu cầu. | `RealtimeBus` để chọn cách truyền sự kiện. |

Mỗi module quản lý các tệp thông báo và lỗi của mình theo [quy tắc quốc tế hóa](LOCALIZATION.md); `platform/notification` sử dụng ngôn ngữ đã được truyền cùng công việc gửi thông báo. Chỉ tạo các điểm mở rộng trong bảng khi chức năng tương ứng được triển khai và có nhu cầu thay đổi cách xử lý.

### Dữ liệu thuộc tính linh hoạt

Một nền tảng dùng chung cho nhiều loại sản phẩm thường gặp bài toán mỗi sản phẩm cần thêm trường riêng cho cùng một thực thể: sản phẩm giày cần kích cỡ, món ăn cần mức cay, phòng khách sạn cần số giường. Nếu một sản phẩm thực sự cần thuộc tính thay đổi theo từng nhóm mặt hàng, có thể sử dụng cột `attributes` kiểu JSONB của module `feature/catalog`, kèm bảng `attribute_definition` mô tả tên, kiểu dữ liệu và ràng buộc của từng thuộc tính theo loại thực thể và tenant. Gói application kiểm tra dữ liệu nhập theo định nghĩa này trước khi lưu, và PostgreSQL lập chỉ mục GIN trên cột attributes để lọc nhanh. GraphQL trả thuộc tính qua trường `attributes: JSON` khi cần giao diện có trường động. Dữ liệu bắt buộc cho quy tắc nghiệp vụ, quyền truy cập, giá và trạng thái vẫn có kiểu và ràng buộc rõ ràng; không dùng JSONB để thay thế mọi cột. Nếu sản phẩm đầu tiên dùng nhóm trường cố định, ưu tiên cột thông thường.

### Quản lý trạng thái của thực thể có vòng đời

Nhiều thực thể trong các module chức năng có vòng đời gồm nhiều bước. Một đơn hàng đi từ tạo mới, chờ thanh toán, đã thanh toán, đang giao đến hoàn tất hoặc bị hủy; một lượt đặt chỗ đi từ chờ xác nhận đến xác nhận hoặc hủy. Nếu nhiều lớp xử lý tự quyết định cách chuyển trạng thái, chúng có thể cho phép thao tác không hợp lệ, chẳng hạn hủy đơn hàng đã giao. Đặt các quy tắc chuyển trạng thái của từng thực thể tại một nơi trong phần nghiệp vụ. Ưu tiên phương thức nghiệp vụ hoặc bảng chuyển trạng thái đơn giản. Chỉ tạo giao diện dùng chung `Workflow<S, E>` khi nhiều chức năng thực sự cần cùng cách quản lý; `S` biểu thị trạng thái, `E` biểu thị sự kiện kích hoạt.

**Các trường khai báo của một bước chuyển trạng thái**

| **Trường** | **Ý nghĩa** | **Ví dụ cho đơn hàng** |
| --- | --- | --- |
| Trạng thái nguồn | Trạng thái hiện tại của thực thể. | PENDING_PAYMENT |
| Sự kiện | Điều xảy ra và làm thực thể chuyển bước. | PaymentCaptured |
| Trạng thái đích | Trạng thái của thực thể sau khi chuyển. | PAID |
| Điều kiện | Điều kiện bổ sung phải đúng thì mới được chuyển. | Đơn có ít nhất một dòng hàng |

Kiểm tra trạng thái nguồn, điều kiện và quyền trước khi lưu trạng thái đích. Giao dịch và khóa lạc quan ngăn hai yêu cầu đồng thời ghi đè nhau. Chỉ cân nhắc Spring Statemachine khi quy trình có độ phức tạp mà phương thức hoặc bảng chuyển trạng thái không đáp ứng, chẳng hạn trạng thái chạy song song, và thư viện tương thích với hợp đồng được chọn.

## Module chức năng và cách ghép thành sản phẩm

Mỗi module chức năng quản lý bảng dữ liệu, schema GraphQL, quyền và sự kiện nghiệp vụ của chính mình. Các module chỉ giao tiếp qua gói contract hoặc domain event, để thành phần khác không phụ thuộc lớp nội bộ; lựa chọn module phải thỏa mãn phụ thuộc hợp đồng. Danh mục trách nhiệm gồm các module sau, và danh mục có thể mở rộng: một lĩnh vực mới, ví dụ quản lý lớp học hay chăm sóc thú cưng, được thêm bằng một module feature mới theo cùng [cấu trúc gói và quy tắc phụ thuộc](ARCHITECTURE.md#cấu-trúc-gói-và-quy-tắc-phụ-thuộc).

**Danh mục module chức năng khởi đầu**

| **Module** | **Thực thể chính** | **Sự kiện phát ra** | **Sản phẩm ví dụ** |
| --- | --- | --- | --- |
| feature/catalog | Product, Category, Variant, Menu, MenuItem | ProductPublished, StockChanged | Thương mại điện tử, nhà hàng, gallery |
| feature/ordering | Cart, Order, OrderLine | OrderPlaced, OrderStatusChanged | Thương mại điện tử, nhà hàng |
| feature/payment | Payment, Refund, Payout | PaymentCaptured, PaymentFailed | Thương mại điện tử, đặt chỗ |
| feature/booking | Resource, Slot, Reservation | ReservationConfirmed, ReservationCancelled | Nhà hàng, dịch vụ, khách sạn |
| feature/vendor | Vendor, Commission, Settlement | VendorApproved, SettlementClosed | Marketplace |
| feature/content | Post, Comment, Reaction, Tag | PostPublished, CommentAdded | Tin tức, mạng xã hội |
| feature/social | Follow, Feed, Conversation, Message | MessageSent, UserFollowed | Chat, mạng xã hội |
| feature/tasks | Project, Task, Note, Checklist | TaskAssigned, TaskCompleted | Todo, quản lý công việc, ghi chú |
| feature/gallery | Album, Photo | PhotoUploaded | Gallery, mạng xã hội |

### Ghép module thành một ứng dụng

Một ứng dụng thuộc nhóm `app` khai báo các module được sử dụng trong tệp xây dựng Gradle và cấu hình trong `application.yml`. Khai báo thư viện quyết định module nằm trong ứng dụng. Giá trị bật/tắt chức năng chỉ điều khiển hành vi của module đã được đưa vào ứng dụng; không tự nạp hay bỏ module, schema hoặc migration. Ví dụ ứng dụng nhà hàng dùng các module nền tảng cần thiết cùng feature/catalog, feature/ordering và feature/booking. Module tự cấu hình (auto-configuration) khai báo một lớp cấu hình đăng ký trong tệp META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports, để ứng dụng đăng ký bean của module; lớp cấu hình đăng ký bean, phạm vi dò entity và repository của module khi cần. Xác định đường dẫn schema, migration và tài nguyên bản dịch theo hợp đồng tương ứng; kiểm thử khi khởi chạy ứng dụng để xác nhận đầy đủ tài nguyên [1](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Release-Notes).

**build.gradle.kts của ứng dụng nhà hàng (Kotlin)**

```kotlin
plugins {
    id("inuz.spring-application")
}

dependencies {
    implementation(project(":platform:core"))
    implementation(project(":platform:tenancy"))
    implementation(project(":platform:iam"))
    implementation(project(":platform:graphql"))
    implementation(project(":platform:storage"))
    implementation(project(":platform:notification"))

    implementation(project(":feature:catalog"))
    implementation(project(":feature:ordering"))
    implementation(project(":feature:booking"))
}
```

**application.yml: cổng lắng nghe, chế độ một tenant và công tắc module (YAML). Cổng được cung cấp theo [bảng phân bổ cổng dịch vụ](../operations/OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ).**

```yaml
server:
  port: ${INUZ_API_PORT}
platform:
  tenancy:
    mode: single              # single or multi
    fixed-tenant-id: nha-hang-abc
  graphql:
    max-depth: 10
    max-complexity: 200
  features:
    catalog: true
    ordering: true
    booking: true
    vendor: false
```

### Phối hợp giữa module bằng sự kiện

Khi module payment lưu một khoản thanh toán thành công, nó công bố sự kiện `PaymentCaptured`. Tại ứng dụng sử dụng cả payment và ordering, lớp phối hợp nhận sự kiện, xác minh tenant, định danh đơn và kết quả thanh toán qua giao diện công khai cần thiết, rồi gọi `MarkOrderPaidUseCase` để chuyển đơn sang trạng thái `PAID`. Vì ứng dụng nhà hàng có thể dùng ordering mà không cần payment, không đặt thành phần nhận cố định trong ordering nếu điều đó tạo phụ thuộc bắt buộc vào payment. Module notification chỉ cung cấp cơ chế gửi thông báo dùng chung; module chức năng quyết định nội dung cần gửi hoặc ứng dụng kết nối sự kiện với thông báo khi cần. Không để module nền tảng phụ thuộc vào module chức năng.

Sự kiện được ghi nhận và có thể được gửi lại theo [quy tắc xử lý sự kiện](ARCHITECTURE.md#event-driven-architecture-giữa-các-module). Thành phần nhận của một module nằm trong `adapter.inbound.event` và gọi giao diện thao tác của module mình. Lớp phối hợp dành riêng cho sản phẩm thuộc nhóm app, chỉ sử dụng giao diện công khai của module tham gia. Sự kiện không thay đổi sau khi tạo; có thể sử dụng Lombok `@Value` và đặt lớp trong gói `contract` của module phát. Ví dụ chỉ áp dụng khi có cả hai module; khai báo cả hai module trong ứng dụng cần phối hợp, không tạo phụ thuộc vòng.

**Domain event trong gói contract của feature/payment (Java)**

```java
@Value
public class PaymentCaptured {
    String tenantId;
    UUID orderId;
    UUID paymentId;
    Instant capturedAt;
}
```

**Thành phần tiếp nhận sự kiện thanh toán (mã giả)**

Đây là trình tự xử lý cần thực hiện, không phải mẫu Java có thể biên dịch. Cần xác định cách thiết lập ngữ cảnh tenant trước khi phát sinh truy vấn trên giao dịch của thành phần nhận; không dựa vào ngữ cảnh của yêu cầu HTTP đã kết thúc.

```text
on PaymentCaptured(event):
    verify trusted event source and tenant identifier
    establish tenant context for this event
    begin or join the listener transaction
    set tenant on the transaction connection before data access
    verify the captured payment belongs to the order and tenant
    markOrderPaid(event.orderId)
    commit transaction
    clear tenant context even on failure
```

Với `@ApplicationModuleListener`, Spring Modulith có thể mở giao dịch trước khi gọi phương thức nhận. Trong trường hợp này, bước thiết lập tenant trên kết nối vẫn phải hoàn thành trước truy vấn đầu tiên. Kiểm thử việc xử lý lại cùng sự kiện, lỗi giữa chừng, sự kiện có tenant sai và thứ tự công bố; không xác nhận hoàn thành sự kiện khi giao dịch ghi dữ liệu thất bại.

[Điều hướng tài liệu](../INDEX.md)
