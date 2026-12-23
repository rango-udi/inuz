[Điều hướng tài liệu](../NAVIGATION.md)

# Quy ước mã nguồn Java

Quy định cách đặt tên và tổ chức mã Java. Các nguyên tắc không phụ thuộc ngôn ngữ nằm trong [nguyên tắc phát triển và bảo trì mã nguồn](DEVELOPMENT_GUIDE.md).

## 12. Quy ước mã nguồn

Các quy ước sau giữ mã nguồn của mọi module đồng nhất, để lập trình viên chuyển giữa các module mà không phải làm quen lại.

**Bảng 28.** Quy ước mã nguồn của Inuz

| **Hạng mục** | **Quy ước** |
| --- | --- |
| Tên gói | els.inuz.<nhóm>.<module>.<gói con>, ví dụ els.inuz.feature.ordering.application. |
| Port vào | Interface đặt tên theo hành động và có hậu tố UseCase, như PlaceOrderUseCase; port chỉ đọc có hậu tố QueryUseCase. |
| Port ra | Interface đặt tên theo khả năng phần lõi cần, như OrderRepository và PaymentGateway, nằm trong application.port.outbound. |
| Adapter | Adapter ra có hậu tố Adapter, như JpaOrderRepositoryAdapter. Adapter vào đặt tên theo công nghệ: GraphQlController, EventHandler, Job. |
| Service ứng dụng | Hiện thực port vào, mỗi use case một phương thức; @Transactional đặt ở đây. |
| Kiểu dữ liệu truyền | Lớp bất biến khai báo bằng Lombok @Value cho input, command và domain event; @Builder khi có nhiều trường. |
| Entity | @Getter và @NoArgsConstructor(access = PROTECTED); thay đổi trạng thái qua phương thức nghiệp vụ, không dùng setter công khai; không dùng @Data vì equals và hashCode của Lombok không phù hợp với entity JPA. |
| Ánh xạ | MapStruct sinh mã ánh xạ khi biên dịch, đặt trong adapter. |
| Lỗi | Ném BusinessException(ErrorCode); bộ xử lý lỗi chung chuyển thành userErrors hoặc errors. |
| Commit | Theo Conventional Commits để sinh changelog. |

[Điều hướng tài liệu](../NAVIGATION.md)
