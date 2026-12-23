[Điều hướng tài liệu](../NAVIGATION.md)

# Quốc tế hóa và bản địa hóa

Quốc tế hóa (internationalization, i18n) tổ chức phần mềm để nội dung và định dạng hiển thị có thể thay đổi theo ngôn ngữ và vùng mà không thay đổi quy tắc nghiệp vụ. Bản địa hóa (localization, l10n) cung cấp bản dịch và định dạng phù hợp với người sử dụng. Inuz dùng khả năng quốc tế hóa của Spring Boot và giữ ranh giới giữa nội dung nguồn, bản dịch và logic xử lý. General Translation là công cụ có thể tham gia quy trình tạo và bảo trì bản dịch; hệ thống không phụ thuộc vào dịch vụ dịch bên ngoài để xử lý một yêu cầu.

## Phạm vi và cấu trúc

- Thông báo lỗi hướng đến người sử dụng, thông báo chức năng, nội dung email và mẫu thông báo được tra cứu bằng khóa ổn định. Module sở hữu nội dung cũng sở hữu các khóa của mình; đặt tên khóa tiếng Anh có tiền tố module, ví dụ `ordering.error.insufficient-stock`.
- Kiểu `ErrorCode`, mã lỗi API, enum, tên trường, dữ liệu lưu trữ, nhật ký kỹ thuật, lệnh CLI và mã thoát giữ nguyên định danh tiếng Anh. Không dịch định danh hoặc dùng chuỗi đã dịch làm điều kiện nghiệp vụ.
- Nội dung do người dùng nhập, danh mục sản phẩm, bản ghi giao dịch và dữ liệu tenant không được tự coi là chuỗi cần dịch. Nếu sản phẩm cần nội dung nghiệp vụ đa ngôn ngữ, module sở hữu dữ liệu xác định mô hình và quyền truy cập theo nghiệp vụ đó.
- Giá trị ngày, giờ, số và tiền trong hợp đồng theo [quy ước GraphQL](GRAPHQL_CONTRACT.md#62-quy-ước-api). Định dạng theo locale thuộc lớp trình bày, email hoặc thông báo; locale không quyết định tiền tệ hay múi giờ của giao dịch.

## Tra cứu nội dung và locale

Dùng `MessageSource` của Spring tại lớp ứng dụng hoặc adapter trình bày. Domain sử dụng mã lỗi và tham số có kiểu, không phụ thuộc Spring MessageSource, locale hay dịch vụ dịch. Module lưu tài nguyên dịch UTF-8 trong classpath, dùng basename không trùng, ví dụ `i18n.ordering.messages`. Bundle nguồn `messages.properties` chứa nội dung tiếng Anh; bundle `messages_vi.properties` chứa bản tiếng Việt. Cấu hình ứng dụng tập hợp basename của các module được chọn bằng `spring.messages.basename` và tắt fallback theo locale của máy chủ bằng `spring.messages.fallback-to-system-locale=false`. Tham khảo [quốc tế hóa của Spring Boot](https://docs.spring.io/spring-boot/reference/features/internationalization.html).

Một ứng dụng khai báo danh sách locale thực sự có tài nguyên và ngôn ngữ nguồn `en`. Locale được biểu thị bằng thẻ BCP 47, ví dụ `en`, `vi`, `vi-VN`. Adapter HTTP phân tích `Accept-Language` theo mức ưu tiên, chọn trong danh sách được phép; nếu không khớp vùng, thử khớp ngôn ngữ. Khi không có locale phù hợp, dùng `en`. Ví dụ, với danh sách `en`, `vi`, yêu cầu `vi-VN` chọn `vi`. Không suy ra locale từ mã tenant, IP hoặc locale máy chủ. Với tác vụ nền và thông báo, truyền locale đã chọn cùng dữ liệu công việc; không dựa vào ngữ cảnh HTTP sau khi request kết thúc. Chỉ sử dụng tùy chọn ngôn ngữ của người dùng khi ứng dụng có hợp đồng và dữ liệu cấu hình tương ứng.

Nếu thiếu bản dịch của một khóa, dùng nội dung nguồn tiếng Anh. Nếu thiếu cả khóa nguồn, đó là lỗi cấu hình cần phát hiện qua kiểm thử; khi vận hành, trả thông báo an toàn bằng tiếng Anh và giữ mã lỗi để máy khách xử lý, không để lộ stack trace. Tham số động truyền vào template theo vị trí hoặc tên, không nối chuỗi theo cấu trúc câu của một ngôn ngữ. Bản dịch bảo toàn placeholder và định dạng; không cho rằng quy tắc số nhiều, giới tính hay thứ tự từ giống nhau giữa các ngôn ngữ.

Ví dụ về tài nguyên của module:

```properties
# i18n/ordering/messages.properties
ordering.error.insufficient-stock=Insufficient stock for the requested quantity.
```

```properties
# i18n/ordering/messages_vi.properties
ordering.error.insufficient-stock=Không đủ hàng cho số lượng yêu cầu.
```

## Quy trình dịch với General Translation

[General Translation](https://generaltranslation.com/en-GB/docs/overview/get-started) cung cấp quy trình dịch nội dung và công cụ dòng lệnh. Ưu tiên Spring MessageSource với tài nguyên cục bộ để tải bản dịch trong backend Java. Không giả định SDK Java hoặc khả năng dịch trực tiếp tệp properties khi chưa xác minh định dạng và khả năng tương thích của phiên bản công cụ được chọn.

Khi cần dịch nhiều khóa hoặc nhiều locale, sử dụng General Translation trong bước tạo bản dịch độc lập với runtime. [Cấu hình GT CLI](https://generaltranslation.com/en-US/docs/cli/v12/guides/configuring) hỗ trợ tệp nội dung như JSON. Nếu định dạng properties không được hỗ trợ phù hợp, chỉ khi cần tích hợp mới xây dựng một bước chuyển đổi có thể kiểm thử giữa bundle nguồn và định dạng được GT hỗ trợ, giữ nguyên khóa, encoding, tham số và dấu thoát. Bundle được đóng gói trong ứng dụng là nguồn runtime; không duy trì hai bộ nội dung nguồn chỉnh sửa độc lập.

Phạm vi dịch chỉ gồm chuỗi giao diện và template do dự án sở hữu. Không gửi dữ liệu tenant, dữ liệu người dùng, thông tin xác thực, nhật ký hoặc tham số runtime đến công cụ dịch. Khóa API của nhà cung cấp nằm trong cấu hình bí mật của công việc dịch; không đưa vào runtime của ứng dụng, mã nguồn hoặc log. Rà soát nội dung, thuật ngữ, placeholder, số lượng khóa và chất lượng bản dịch trước khi đưa vào bản phát hành. Có thể build, kiểm thử và chạy ứng dụng bằng bundle đã được kiểm chứng mà không cần khóa API, kết nối mạng đến nhà cung cấp hay CDN dịch.

## Kiểm thử

Kiểm tra tra cứu khóa nguồn, một locale đích, locale không hỗ trợ, trường hợp thiếu bản dịch, tham số nội dung và sự ổn định của mã lỗi khi đổi locale. Kiểm tra các module không ghi đè khóa nhau. Kiểm thử tác vụ bất đồng bộ giữ đúng locale đã truyền và không lẫn giữa request. Với quy trình dịch bên ngoài, kiểm tra khóa, placeholder, dấu thoát và việc build từ bundle cục bộ khi không có nhà cung cấp.

[Điều hướng tài liệu](../NAVIGATION.md)
