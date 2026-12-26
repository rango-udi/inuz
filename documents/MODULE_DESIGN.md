[Điều hướng tài liệu](../NAVIGATION.md)

# Module nền tảng, chức năng và ứng dụng

Mỗi module đảm nhận một nhóm công việc. Tài liệu giải thích công việc của từng module, cách bổ sung hành vi mà không cần sửa module nền tảng và cách kết hợp các module trong một ứng dụng. Ứng dụng chỉ khai báo những module cần cho nghiệp vụ của mình.

## 7. Module nền tảng

### 7.1. Danh mục module nền tảng

Mỗi module nền tảng giải quyết một nhóm công việc dùng chung. Khi cần bổ sung cách xử lý khác, module chức năng hoặc ứng dụng có thể viết lớp thực hiện giao diện mà module nền tảng cung cấp. Giao diện này là điểm mở rộng, giúp giữ nguyên mã nguồn của module nền tảng.

**Trách nhiệm của các module nền tảng**

| **Module** | **Trách nhiệm** | **Điểm mở rộng** |
| --- | --- | --- |
| platform/core | Cung cấp lớp entity cơ sở, ghi nhật ký, xóa mềm, phân trang, mã lỗi dùng chung, kiểu `Money`, cách tạo slug và quy ước đặt khóa thông báo. | Thêm mã lỗi bằng enum hiện thực ErrorCode. |
| platform/tenancy | Nhận diện tenant, TenantContext, RLS, quản lý tenant. | TenantResolver, TenantDataSourceResolver. |
| platform/iam | Đăng ký, đăng nhập, refresh token, vai trò, quyền, mời thành viên vào tenant. | PermissionProvider để module khác đăng ký quyền. |
| platform/graphql | Scalar, kiểu dùng chung, xử lý lỗi, giới hạn độ sâu và độ phức tạp. | GraphQlConfigurer. |
| platform/storage | Tải tệp qua presigned URL, sinh ảnh thu nhỏ, kiểm tra loại tệp và dung lượng. | StoragePolicy quy định nơi lưu và hạn mức. |
| platform/notification | Email, push (FCM), thông báo trong ứng dụng, mẫu nội dung Thymeleaf. | NotificationChannel để thêm kênh mới như SMS hoặc Zalo. |
| platform/search | Chỉ mục toàn văn PostgreSQL, tìm theo từ khóa và bộ lọc, giao diện SearchEngine. | Searchable đánh dấu entity cần lập chỉ mục; viết lớp thực hiện `SearchEngine` bằng công cụ tìm kiếm khác khi phương án đang dùng không đáp ứng yêu cầu. |
| platform/jobs | Tác vụ nền, lịch chạy, thử lại, bảng điều khiển. | @Job trên phương thức. |
| platform/settings | Cấu hình theo tenant, feature flag, công tắc bật tắt module. | SettingDefinition khai báo khóa cấu hình. |
| platform/realtime | Subscription, trạng thái hiện diện (presence). | RealtimeBus. |

Mỗi module quản lý các tệp chứa nội dung thông báo và lỗi của mình theo [quy tắc quốc tế hóa](LOCALIZATION.md). Dùng dịch vụ tra cứu thông báo của Spring tại thành phần xử lý dữ liệu trả về hoặc gửi thông báo. Chỉ để hỗ trợ nhiều ngôn ngữ, không tạo thêm module dịch, cơ sở dữ liệu chứa khóa dịch hoặc kết nối nhà cung cấp dịch thuật trong phần nghiệp vụ. `platform/notification` lựa chọn nội dung thông báo theo ngôn ngữ và vùng đã được truyền vào (locale).

### 7.2. Dữ liệu thuộc tính linh hoạt

Một nền tảng dùng chung cho nhiều loại sản phẩm thường gặp bài toán mỗi sản phẩm cần thêm trường riêng cho cùng một thực thể: sản phẩm giày cần kích cỡ, món ăn cần mức cay, phòng khách sạn cần số giường. Thay vì thêm cột cho từng trường hợp, các entity chính trong feature/catalog có cột attributes kiểu JSONB, kèm bảng attribute_definition mô tả tên, kiểu dữ liệu và ràng buộc của từng thuộc tính theo loại thực thể và tenant. Gói application kiểm tra dữ liệu nhập theo định nghĩa này trước khi lưu, và PostgreSQL lập chỉ mục GIN trên cột attributes để lọc nhanh. GraphQL trả thuộc tính qua trường attributes: JSON, đủ cho phần lớn giao diện động mà không cần đổi schema.

### 7.3. Quản lý trạng thái của thực thể có vòng đời

Nhiều thực thể trong các module chức năng có vòng đời gồm nhiều bước. Một đơn hàng đi từ tạo mới, chờ thanh toán, đã thanh toán, đang giao đến hoàn tất hoặc bị hủy; một lượt đặt chỗ đi từ chờ xác nhận đến xác nhận hoặc hủy. Nếu nhiều lớp xử lý tự quyết định cách chuyển trạng thái, chúng có thể cho phép thao tác không hợp lệ, chẳng hạn hủy đơn hàng đã giao. Inuz đặt các quy tắc này vào một nơi bằng giao diện Workflow<S, E>, trong đó S là kiểu trạng thái và E là kiểu sự kiện kích hoạt chuyển bước.

**Các trường khai báo của một bước chuyển trạng thái**

| **Trường** | **Ý nghĩa** | **Ví dụ cho đơn hàng** |
| --- | --- | --- |
| Trạng thái nguồn | Trạng thái hiện tại của thực thể. | PENDING_PAYMENT |
| Sự kiện | Điều xảy ra và làm thực thể chuyển bước. | PaymentCaptured |
| Trạng thái đích | Trạng thái của thực thể sau khi chuyển. | PAID |
| Điều kiện | Điều kiện bổ sung phải đúng thì mới được chuyển. | Đơn có ít nhất một dòng hàng |

Khi quy tắc chuyển trạng thái đơn giản, dùng bảng chuyển trạng thái, vì cách này có ít phụ thuộc và dễ đọc. Khi quy trình trở nên phức tạp, ví dụ có các trạng thái chạy song song, cân nhắc Spring Statemachine sau khi kiểm tra tương thích hợp đồng Workflow.

## 8. Module chức năng và cách ghép thành sản phẩm

Mỗi module chức năng quản lý bảng dữ liệu, schema GraphQL, quyền và sự kiện nghiệp vụ của chính mình. Các module chỉ giao tiếp qua gói contract hoặc domain event, để thành phần khác không phụ thuộc lớp nội bộ; lựa chọn module phải thỏa mãn phụ thuộc hợp đồng. Danh mục trách nhiệm gồm các module sau, và danh mục có thể mở rộng: một lĩnh vực mới, ví dụ quản lý lớp học hay chăm sóc thú cưng, được thêm bằng một module feature mới theo cùng [cấu trúc gói và quy tắc phụ thuộc](ARCHITECTURE.md#27-cấu-trúc-gói-và-quy-tắc-phụ-thuộc).

**Danh mục module chức năng khởi đầu**

| **Module** | **Thực thể chính** | **Sự kiện phát ra** | **Sản phẩm ví dụ** |
| --- | --- | --- | --- |
| feature/catalog | Product, Category, Variant, Menu, MenuItem | ProductPublished, StockChanged | Thương mại điện tử, nhà hàng, gallery |
| feature/ordering | Cart, Order, OrderItem | OrderPlaced, OrderStatusChanged | Thương mại điện tử, nhà hàng |
| feature/payment | Payment, Refund, Payout | PaymentCaptured, PaymentFailed | Thương mại điện tử, đặt chỗ |
| feature/booking | Resource, Slot, Reservation | ReservationConfirmed, ReservationCancelled | Nhà hàng, dịch vụ, khách sạn |
| feature/vendor | Vendor, Commission, Settlement | VendorApproved, SettlementClosed | Marketplace |
| feature/content | Post, Comment, Reaction, Tag | PostPublished, CommentAdded | Tin tức, mạng xã hội |
| feature/social | Follow, Feed, Conversation, Message | MessageSent, UserFollowed | Chat, mạng xã hội |
| feature/tasks | Project, Task, Note, Checklist | TaskAssigned, TaskCompleted | Todo, quản lý công việc, ghi chú |
| feature/gallery | Album, Photo | PhotoUploaded | Gallery, mạng xã hội |

### 8.1. Ghép module thành một ứng dụng

Một ứng dụng thuộc nhóm app khai báo các module cần dùng trong tệp build, và các giá trị cấu hình trong application.yml. Ví dụ ứng dụng nhà hàng dùng các module nền tảng cần thiết cùng feature/catalog, feature/ordering và feature/booking. Module tự cấu hình (auto-configuration) khai báo một lớp cấu hình đăng ký trong tệp META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports, để ứng dụng đăng ký bean của module; cấu hình đường dẫn schema, migration và kiểm thử classpath phải xác nhận đầy đủ các tài nguyên [1](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Release-Notes).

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

**application.yml: cổng lắng nghe, chế độ một tenant và công tắc module (YAML). Cổng được cung cấp theo [bảng phân bổ cổng dịch vụ](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ).**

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

### 8.2. Phối hợp giữa module bằng sự kiện

Các module nghiệp vụ phối hợp với nhau bằng domain event. Khi feature/payment ghi nhận một khoản thanh toán thành công, nó phát sự kiện PaymentCaptured. Module feature/ordering lắng nghe và chuyển đơn sang trạng thái PAID, còn platform/notification lắng nghe cùng sự kiện để gửi email xác nhận. Hai bên nghe không biết nhau. Spring Modulith lưu sự kiện vào bảng event_publication, nên sự kiện chưa xử lý xong được gửi lại sau khi ứng dụng khởi động lại [4](https://docs.spring.io/spring-modulith/reference/). Vì có thể gửi lại, handler phải xử lý lặp lại cho cùng kết quả ([quy tắc xử lý sự kiện](ARCHITECTURE.md#26-event-driven-architecture-giữa-các-module)). Handler nằm trong gói adapter.inbound.event của module ordering và chỉ gọi port vào. Sự kiện là lớp bất biến khai báo bằng Lombok @Value và nằm trong gói contract của module phát ra.

**Domain event trong gói contract của feature/payment (Java)**

```java
@Value
public class PaymentCaptured {
    UUID orderId;
    UUID paymentId;
    Instant capturedAt;
}
```

**Adapter vào của module ordering lắng nghe sự kiện thanh toán (Java)**

```java
@Component
@RequiredArgsConstructor
class PaymentEventHandler {

    private final MarkOrderPaidUseCase markOrderPaid;

    @ApplicationModuleListener
    void on(PaymentCaptured event) {
        markOrderPaid.markPaid(event.getOrderId());
    }
}
```

[Điều hướng tài liệu](../NAVIGATION.md)
