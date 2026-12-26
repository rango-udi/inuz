[Điều hướng tài liệu](../NAVIGATION.md)

# Quy ước mã nguồn Java

Quy định cách đặt tên và tổ chức mã Java. Các nguyên tắc không phụ thuộc ngôn ngữ nằm trong [nguyên tắc phát triển và bảo trì mã nguồn](DEVELOPMENT_GUIDE.md).

## 12. Quy ước mã nguồn

Áp dụng cùng quy ước đặt tên và tổ chức lớp cho mọi module để lập trình viên có thể tìm được mã xử lý khi chuyển sang module khác.

**Quy ước mã nguồn của Inuz**

| **Hạng mục** | **Quy ước** |
| --- | --- |
| Tên gói | els.inuz.<nhóm>.<module>.<gói con>, ví dụ els.inuz.feature.ordering.application. |
| Port vào | Đặt tên giao diện theo thao tác mà nó cung cấp, với hậu tố `UseCase`, chẳng hạn `PlaceOrderUseCase`. Giao diện chỉ đọc dữ liệu có hậu tố `QueryUseCase`. |
| Port ra | Đặt tên giao diện theo công việc mà phần nghiệp vụ cần thành phần khác thực hiện, chẳng hạn `OrderRepository` và `PaymentGateway`. Đặt các giao diện trong gói `application.port.outbound`. |
| Adapter | Adapter ra có hậu tố Adapter, như JpaOrderRepositoryAdapter. Adapter vào đặt tên theo công nghệ: GraphQlController, EventHandler, Job. |
| Service ứng dụng | Viết lớp thực hiện giao diện vào, mỗi thao tác nghiệp vụ có một phương thức. Đặt `@Transactional` tại lớp này. |
| Kiểu dữ liệu truyền | Lớp bất biến khai báo bằng Lombok @Value cho input, command và domain event; @Builder khi có nhiều trường. |
| Entity | @Getter và @NoArgsConstructor(access = PROTECTED); thay đổi trạng thái qua phương thức nghiệp vụ, không dùng setter công khai; không dùng @Data vì equals và hashCode của Lombok không phù hợp với entity JPA. |
| Ánh xạ | Dùng MapStruct để sinh mã chuyển đổi dữ liệu giữa các kiểu khi biên dịch. Đặt lớp chuyển đổi trong adapter. |
| Lỗi | Ném BusinessException(ErrorCode); bộ xử lý lỗi chung chuyển thành userErrors hoặc errors. |
| Commit | Viết thông điệp commit theo Conventional Commits để có thể tạo danh sách thay đổi từ lịch sử commit. |

[Điều hướng tài liệu](../NAVIGATION.md)
