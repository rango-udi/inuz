[Điều hướng tài liệu](../NAVIGATION.md)

# Quy ước mã nguồn Java

Quy định cách đặt tên và tổ chức mã Java. Các nguyên tắc không phụ thuộc ngôn ngữ nằm trong [nguyên tắc phát triển và bảo trì mã nguồn](DEVELOPMENT_GUIDE.md).

## 12. Quy ước mã nguồn

Áp dụng cùng quy ước đặt tên và tổ chức lớp cho mọi module để lập trình viên có thể tìm được mã xử lý khi chuyển sang module khác.

| **Hạng mục** | **Quy ước** |
| --- | --- |
| Tên gói | Dùng dạng `els.inuz.<group>.<module>.<subpackage>`, ví dụ `els.inuz.feature.ordering.application`. Tên thành phần dùng tiếng Anh. |
| Port vào | Đặt tên giao diện theo thao tác mà nó cung cấp, với hậu tố `UseCase`, chẳng hạn `PlaceOrderUseCase`. Giao diện chỉ đọc dữ liệu có hậu tố `QueryUseCase`. |
| Port ra | Đặt tên giao diện theo công việc mà phần nghiệp vụ cần thành phần khác thực hiện, chẳng hạn `OrderRepository` và `PaymentGateway`. Đặt các giao diện trong gói `application.port.outbound`. Giao diện dùng bởi module khác và kiểu dữ liệu đi kèm thuộc gói `contract` theo [quy tắc phụ thuộc](ARCHITECTURE.md#27-cấu-trúc-gói-và-quy-tắc-phụ-thuộc). |
| Adapter | Adapter ra có hậu tố `Adapter`, như `JpaOrderRepositoryAdapter`. Adapter vào đặt hậu tố theo công nghệ: `GraphQlController`, `EventHandler`, `Job`. |
| Service ứng dụng | Viết lớp thực hiện giao diện vào, mỗi thao tác nghiệp vụ có một phương thức. Đặt `@Transactional` tại phương thức điều phối nghiệp vụ cần giao dịch; đánh dấu chỉ đọc khi phương thức không ghi dữ liệu. Kiểm tra quyền và thiết lập tenant trước khi truy cập cơ sở dữ liệu. |
| Kiểu dữ liệu truyền | Dữ liệu đầu vào, yêu cầu thao tác và sự kiện không thay đổi sau khi tạo; có thể dùng Lombok `@Value` và `@Builder` khi có nhiều trường. Các kiểu công khai không chứa entity nội bộ. |
| Entity | Dùng `@Getter` và `@NoArgsConstructor(access = PROTECTED)`; thay đổi trạng thái bằng phương thức nghiệp vụ. Không dùng setter công khai hoặc `@Data` trên entity JPA vì việc tự sinh `equals` và `hashCode` từ các trường có thể gây sai định danh hoặc nạp quan hệ ngoài ý muốn. |
| Ánh xạ | Dùng MapStruct để sinh mã chuyển đổi dữ liệu giữa các kiểu khi biên dịch. Đặt lớp chuyển đổi trong adapter. |
| Lỗi | Dùng `BusinessException(ErrorCode)` cho lỗi nghiệp vụ; lớp tiếp nhận API chuyển lỗi theo [hợp đồng GraphQL](GRAPHQL_CONTRACT.md#62-quy-ước-api). Không dùng chuỗi đã dịch làm mã lỗi. |


[Điều hướng tài liệu](../NAVIGATION.md)
