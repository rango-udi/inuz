[Điều hướng tài liệu](../NAVIGATION.md)

# Quốc tế hóa và bản địa hóa

Quốc tế hóa (internationalization, i18n) tổ chức phần mềm để nội dung và định dạng hiển thị có thể thay đổi theo ngôn ngữ và vùng mà không thay đổi quy tắc nghiệp vụ. Bản địa hóa (localization, l10n) cung cấp bản dịch và định dạng phù hợp với người sử dụng. Inuz dùng khả năng quốc tế hóa của Spring Boot và giữ ranh giới giữa nội dung nguồn, bản dịch và logic xử lý. General Translation là công cụ có thể tham gia quy trình tạo và bảo trì bản dịch; hệ thống không phụ thuộc vào dịch vụ dịch bên ngoài để xử lý một yêu cầu.

## Phạm vi và cấu trúc

- Thông báo lỗi hướng đến người sử dụng, thông báo chức năng, nội dung email và mẫu thông báo được tra cứu bằng khóa ổn định. Module sở hữu nội dung cũng sở hữu các khóa của mình; đặt tên khóa tiếng Anh có tiền tố module, ví dụ `ordering.error.insufficient-stock`.
- Kiểu `ErrorCode`, mã lỗi API, enum, tên trường, dữ liệu lưu trữ, nhật ký kỹ thuật, lệnh CLI và mã thoát giữ nguyên định danh tiếng Anh. Không dịch định danh hoặc dùng chuỗi đã dịch làm điều kiện nghiệp vụ.
- Nội dung do người dùng nhập, danh mục sản phẩm, bản ghi giao dịch và dữ liệu tenant không được tự coi là chuỗi cần dịch. Nếu sản phẩm cần nội dung nghiệp vụ đa ngôn ngữ, module sở hữu dữ liệu xác định mô hình và quyền truy cập theo nghiệp vụ đó.
- Giá trị ngày, giờ, số và tiền trong hợp đồng theo [quy ước GraphQL](GRAPHQL_CONTRACT.md#62-quy-ước-api). Định dạng theo locale thuộc lớp trình bày, email hoặc thông báo; locale không quyết định tiền tệ hay múi giờ của giao dịch.

## Tra cứu nội dung và locale

Dùng `MessageSource` của Spring tại lớp điều phối ứng dụng hoặc lớp trình bày kết quả. Mô hình nghiệp vụ (`domain`) sử dụng mã lỗi và tham số có kiểu dữ liệu xác định, không phụ thuộc `MessageSource`, ngôn ngữ đã chọn hoặc dịch vụ dịch. Mỗi module lưu tệp thông báo UTF-8 trong đường dẫn tài nguyên Java có thể nạp khi chạy; nhóm tệp của các module có tên không trùng, ví dụ `i18n.ordering.messages`.

Tệp `messages.properties` chứa nội dung thông báo bằng tiếng Anh. Bản dịch tiếng Việt được lưu trong tệp `messages_vi.properties`. Giữ tệp nguồn ngay cả khi mọi ngôn ngữ đã có tệp riêng để Spring nạp nhóm thông báo; chỉ khai báo các nhóm tệp của module đã được chọn.

Ứng dụng sử dụng thuộc tính `spring.messages.basename` để xác định các nhóm tệp thông báo cần nạp từ những module được sử dụng. Thuộc tính `spring.messages.fallback-to-system-locale` được đặt thành `false` để ngôn ngữ của máy chủ không ảnh hưởng đến việc lựa chọn nội dung thông báo. Tham khảo [quốc tế hóa của Spring Boot](https://docs.spring.io/spring-boot/reference/features/internationalization.html).

Ứng dụng khai báo những ngôn ngữ và vùng mà nó có bản dịch; ngôn ngữ nguồn là `en`. Mã ngôn ngữ và vùng (locale) được biểu thị bằng thẻ BCP 47, ví dụ `en`, `vi`, `vi-VN`. Thành phần nhận yêu cầu HTTP đọc `Accept-Language` theo mức ưu tiên của người dùng và chọn mã được hỗ trợ. Nếu không khớp vùng, thử khớp ngôn ngữ; nếu vẫn không khớp, dùng `en`. Chẳng hạn, với danh sách `en` và `vi`, yêu cầu `vi-VN` chọn `vi`. Không suy ra ngôn ngữ từ mã tổ chức sử dụng hệ thống, địa chỉ IP hay ngôn ngữ máy chủ. Với tác vụ nền và thông báo, truyền mã ngôn ngữ đã chọn cùng dữ liệu công việc để có thể dùng sau khi yêu cầu HTTP kết thúc. Chỉ sử dụng tùy chọn ngôn ngữ lưu theo người dùng khi ứng dụng có hợp đồng và dữ liệu cấu hình cho tùy chọn đó.

Nếu thiếu bản dịch của một khóa, tra cứu theo thứ tự ngôn ngữ và vùng, ngôn ngữ rồi tệp nguồn tiếng Anh. Không chuyển sang ngôn ngữ của máy chủ. Kiểm thử phải phát hiện cả trường hợp thiếu khóa nguồn. Nếu lỗi này xảy ra khi vận hành, trả thông báo an toàn bằng tiếng Anh, giữ mã lỗi để máy khách xử lý và không tiết lộ chuỗi lời gọi hàm khi lỗi xảy ra. Truyền tham số vào mẫu thông báo theo định dạng của cơ chế tra cứu. Với `MessageSource` và Java MessageFormat, dùng vị trí như `{0}`, `{1}`; không giả định hỗ trợ tham số theo tên nếu chưa chọn cơ chế hỗ trợ điều đó. Không ghép các phần câu theo cấu trúc của một ngôn ngữ. Bản dịch phải giữ nguyên vị trí đánh dấu để chèn tham số và định dạng cần thiết; quy tắc số nhiều, giới tính và thứ tự từ có thể khác giữa các ngôn ngữ.

Ví dụ về tài nguyên của module:

```properties
# i18n/ordering/messages.properties
ordering.error.insufficient-stock=Insufficient stock for the requested quantity.
ordering.error.quantity-limit=The requested quantity must not exceed {0}.
```

```properties
# i18n/ordering/messages_vi.properties
ordering.error.insufficient-stock=Không đủ hàng cho số lượng yêu cầu.
ordering.error.quantity-limit=Số lượng yêu cầu không được vượt quá {0}.
```

## Quy trình dịch với General Translation

[General Translation](https://generaltranslation.com/en-GB/docs/overview/get-started) cung cấp quy trình dịch nội dung và công cụ dòng lệnh. Ứng dụng Java đọc bản dịch từ tài nguyên cục bộ bằng `MessageSource`. Trước khi chọn công cụ của General Translation, xác minh khả năng tích hợp với Java, hỗ trợ định dạng tệp properties và phiên bản được sử dụng.

Khi cần dịch nhiều khóa hoặc nhiều ngôn ngữ, General Translation có thể tham gia bước tạo bản dịch trước khi đóng gói, không phải trong lúc ứng dụng xử lý yêu cầu. Không bắt buộc bổ sung Node.js, CLI dịch hay quy trình đồng bộ bản dịch trong giai đoạn khởi tạo nếu chỉ cần vài tệp properties. [Cấu hình GT CLI](https://generaltranslation.com/en-US/docs/cli/v12/guides/configuring) hỗ trợ tệp nội dung như JSON. Nếu không hỗ trợ định dạng properties phù hợp, chỉ bổ sung bước chuyển đổi khi thực sự cần tích hợp. Kiểm thử việc chuyển giữa tệp thông báo nguồn và định dạng được công cụ hỗ trợ để giữ nguyên khóa, mã hóa ký tự, tham số và dấu thoát. Ứng dụng đọc tệp thông báo đã đóng gói; không duy trì hai bộ nội dung nguồn chỉnh sửa độc lập.

Chỉ dịch nội dung giao diện và mẫu thông báo do dự án sở hữu. Không gửi dữ liệu tổ chức, dữ liệu người dùng, thông tin xác thực, nhật ký hoặc tham số phát sinh khi ứng dụng hoạt động đến công cụ dịch. Lưu khóa API của nhà cung cấp trong cấu hình bí mật của công việc tạo bản dịch; không đưa vào cấu hình chạy ứng dụng, mã nguồn hoặc nhật ký. Trước khi phát hành, đối chiếu bản dịch với nguồn theo khóa và tham số; kiểm tra nội dung, thuật ngữ, định dạng, vị trí chèn tham số và những khóa thiếu hoặc dư. Khi sửa nội dung nguồn, rà soát bản dịch của khóa đã sửa, không đổi định danh nếu mục đích thông báo vẫn giữ nguyên. Ứng dụng phải có thể biên dịch, đóng gói, kiểm thử và hoạt động với các tệp thông báo đã kiểm tra mà không cần khóa API, kết nối tới nhà cung cấp hoặc mạng phân phối bản dịch.

## Kiểm thử

Kiểm thử tra cứu khóa trong tệp nguồn và tệp bản dịch, chọn ngôn ngữ không hỗ trợ, trường hợp thiếu bản dịch, chèn tham số vào thông báo và giữ mã lỗi khi đổi ngôn ngữ. Kiểm tra các module không ghi đè khóa nhau. Kiểm thử tác vụ xử lý sau khi yêu cầu kết thúc để xác nhận mã ngôn ngữ được truyền đúng và không bị lẫn giữa các yêu cầu. Khi sử dụng công cụ dịch bên ngoài, kiểm tra khóa, vị trí chèn tham số, dấu thoát và khả năng đóng gói ứng dụng từ tệp cục bộ khi không kết nối nhà cung cấp.

[Điều hướng tài liệu](../NAVIGATION.md)
