[Điều hướng tài liệu](../INDEX.md)

# Quy ước mã nguồn Java

Quy định cách đặt tên và tổ chức mã Java. Các nguyên tắc không phụ thuộc ngôn ngữ nằm trong [nguyên tắc phát triển và bảo trì mã nguồn](DEVELOPMENT_GUIDE.md).


Áp dụng cùng quy ước đặt tên và tổ chức lớp cho mọi module để lập trình viên có thể tìm được mã xử lý khi chuyển sang module khác.

| **Hạng mục** | **Quy ước** |
| --- | --- |
| Tên gói | Dùng dạng `els.inuz.<group>.<module>.<subpackage>`, ví dụ `els.inuz.feature.ordering.application`. Tên thành phần dùng tiếng Anh. |
| Port vào | Đặt tên giao diện theo thao tác mà nó cung cấp, với hậu tố `UseCase`, chẳng hạn `PlaceOrderUseCase`. Giao diện chỉ đọc dữ liệu có hậu tố `QueryUseCase`. |
| Port ra | Đặt tên giao diện theo công việc mà phần nghiệp vụ cần thành phần khác thực hiện, chẳng hạn `OrderRepository` và `PaymentGateway`. Đặt các giao diện trong gói `application.port.outbound`. Giao diện dùng bởi module khác và kiểu dữ liệu đi kèm thuộc gói `contract` theo [quy tắc phụ thuộc](../design/ARCHITECTURE.md#cấu-trúc-gói-và-quy-tắc-phụ-thuộc). |
| Adapter | Adapter ra có hậu tố `Adapter`, như `JpaOrderRepositoryAdapter`. Adapter vào đặt hậu tố theo công nghệ: `GraphQlController`, `EventHandler`, `Job`. |
| Service ứng dụng | Viết lớp thực hiện giao diện vào, mỗi thao tác nghiệp vụ có một phương thức. Đặt `@Transactional` tại phương thức điều phối nghiệp vụ cần giao dịch; đánh dấu chỉ đọc khi phương thức không ghi dữ liệu. Kiểm tra quyền và thiết lập tenant trước khi truy cập cơ sở dữ liệu. |
| Kiểu dữ liệu truyền | Dữ liệu đầu vào, yêu cầu thao tác và sự kiện không thay đổi sau khi tạo; có thể dùng Lombok `@Value` và `@Builder` khi có nhiều trường. Các kiểu công khai không chứa entity nội bộ. |
| Entity | Dùng `@Getter` và `@NoArgsConstructor(access = PROTECTED)`; thay đổi trạng thái bằng phương thức nghiệp vụ. Không dùng setter công khai hoặc `@Data` trên entity JPA vì việc tự sinh `equals` và `hashCode` từ các trường có thể gây sai định danh hoặc nạp quan hệ ngoài ý muốn. |
| Ánh xạ | Dùng MapStruct để sinh mã chuyển đổi dữ liệu giữa các kiểu khi biên dịch. Đặt lớp chuyển đổi trong adapter. |
| Lỗi | Đặt mã lỗi, ngoại lệ nghiệp vụ và giao diện thông báo trong `contract.error` của module sở hữu. Dùng `BusinessException(ErrorCode)` cho lỗi nghiệp vụ; lớp tiếp nhận API chuyển lỗi theo [hợp đồng GraphQL](../design/GRAPHQL_CONTRACT.md#quy-ước-api). Không dùng chuỗi đã dịch làm mã lỗi. |

## Chú thích và hướng dẫn sử dụng trong mã

Kiểu, trường dữ liệu, hằng số, constructor và phương thức do dự án khai báo cần có phần giải thích theo [quy ước comment và Javadoc](SOURCE_DOCUMENTATION.md). Mô tả trách nhiệm, giá trị và điều kiện sử dụng; với API công khai, ghi rõ tham số, kết quả, lỗi và tác động. Ví dụ dùng đầu vào cụ thể, chỉ ra nguồn đối tượng cùng kết quả, và phân biệt mã chạy độc lập với mã cần Spring hoặc giao dịch. Thành phần record dùng `@param` tại kiểu; phương thức giữ nguyên hợp đồng cha có thể dùng `{@inheritDoc}` để tránh sao chép.

## Phân gói theo trách nhiệm

Trong mỗi lớp kiến trúc như `contract`, `domain`, `application` hoặc `adapter`, nhóm những lớp cùng giải quyết một vấn đề vào gói có tên mô tả trách nhiệm. Tách nhóm khi đã có nhiều lớp cùng chức năng hoặc khi một trách nhiệm đã xác định có thể cần thêm nhiều kiểu dữ liệu, chính sách hay cách xử lý. Có thể bắt đầu nhóm từ một lớp đã tồn tại; không tạo thư mục trống hoặc thêm lớp chỉ để hoàn thiện một cây dự kiến.

Ví dụ, `contract.error` tập hợp danh mục mã lỗi và các giao diện xử lý lỗi công khai. Khi tìm `IamError`, người đọc đi từ module IAM đến `contract.error`; mã lỗi vẫn do IAM sở hữu, không chuyển toàn bộ mã của các module vào core. Các lớp biểu diễn sự kiện nhật ký, tính lịch tách tệp, giao tiếp với bộ thu và ghi tệp cùng phục vụ việc ghi nhật ký, nên được nhóm trong `runtime.logging`.

| Nhóm trách nhiệm | Cách tổ chức |
|---|---|
| Mã lỗi và thông báo công khai | `contract.error`; giữ mã chẩn đoán ổn định khi đổi gói Java. |
| Ghi kiểm toán | `contract.audit`; các giao diện và kiểu dữ liệu phục vụ cùng nghiệp vụ kiểm toán. |
| Danh tính và quyền | `contract.identity` và `contract.permission`; phân biệt danh tính người thực hiện với việc khai báo quyền. |
| Phạm vi và giao dịch tenant | `contract.context` và `contract.transaction`; không gộp quản lý ngữ cảnh với điều phối giao dịch. |
| Ánh xạ dữ liệu dùng chung | `contract.persistence`; chỉ công bố các lớp cơ sở mà module khác cần kế thừa. |
| Kiểu tiền dùng chung | `contract.money`; giữ quy tắc tiền và các kiểu liên quan cùng một nơi. |
| Sự kiện mới | `contract.event` khi sự kiện là giao diện giữa các module; sự kiện nội bộ nằm trong nhóm trách nhiệm của module. |
| Công cụ vận hành | `runtime.configuration`, `runtime.error`, `runtime.filesystem`, `runtime.logging`, `runtime.process`; điểm gọi CLI có thể ở gói gốc. |

Các đường dẫn trong bảng là quy ước theo trách nhiệm, không yêu cầu mọi module có đủ các gói. Chỉ thêm cấp sâu hơn khi trong nhóm đã có những trách nhiệm cần phân biệt. Không tạo một gói cho mỗi lớp, phân loại chỉ theo hậu tố tên tệp, hoặc dùng các tên như `common`, `misc` để gom những lớp không cùng mục đích. Ranh giới và chiều phụ thuộc vẫn tuân theo [kiến trúc module](../design/ARCHITECTURE.md#cấu-trúc-gói-và-quy-tắc-phụ-thuộc).

Mỗi gói con công khai của `contract` khai báo `@NamedInterface("contract")` trong `package-info.java`. Annotation ở gói cha không công bố các gói con. Những gói con dùng cùng tên được Modulith tập hợp thành một giao diện logic, nên khai báo phụ thuộc `module::contract` tiếp tục áp dụng. Gói triển khai nội bộ không nhận annotation này chỉ để bỏ qua kiểm tra ranh giới.

Khi chuyển gói, cập nhật khai báo `package`, import, tham chiếu tên đầy đủ, kiểm thử, cấu hình quét lớp, điểm gọi bằng tên lớp và tài liệu. Mã sử dụng tên Java cũ cần sửa import và biên dịch lại. Nếu tên lớp đã được lưu trong sự kiện, JSON có thông tin kiểu, cấu hình bên ngoài hoặc dữ liệu khác, phải có phương án tương thích trước khi đổi. Không coi việc di chuyển tệp là đủ để đổi một định danh đang được lưu trữ.

[Điều hướng tài liệu](../INDEX.md)
