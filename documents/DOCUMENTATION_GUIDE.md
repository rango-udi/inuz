[Điều hướng tài liệu](../NAVIGATION.md)

# Nguyên tắc biên soạn và bảo trì tài liệu

Tài liệu quy định cách lựa chọn nội dung, diễn đạt, phân loại, kiểm tra và cập nhật tài liệu Markdown. Người biên soạn giúp người đọc hiểu chính xác hệ thống, sử dụng chức năng hoặc thực hiện công việc phát triển mà không cần suy luận từ những ghi chú nội bộ.

## Ngôn ngữ và cách diễn đạt

[Phong cách ngôn ngữ và lối hành văn](writing/INDEX.md) trình bày các nguyên tắc chi tiết và ví dụ trước/sau khi biên tập để người đọc đối chiếu khi viết hoặc rà soát tài liệu.

Nội dung diễn giải bên trong Markdown dùng tiếng Việt, gồm tiêu đề, đoạn văn, bảng, chú thích, hướng dẫn và phần giải thích. Giữ cách viết chính thức của tên công nghệ, thư viện, giao thức, sản phẩm và định danh kỹ thuật. Tên tệp, thư mục, class, interface, method, field, biến, package, module, endpoint, JSON field, khóa cấu hình, biến môi trường, mã nguồn, comment, docstring, chuỗi hiển thị, lỗi, cảnh báo, nhật ký, script, dữ liệu mẫu do dự án soạn, tên nhánh, commit và workflow sử dụng tiếng Anh. Giữ nguyên nội dung người dùng, văn bản giấy phép, ghi công và nội dung bên thứ ba. Giá trị trong tài nguyên bản dịch sử dụng ngôn ngữ đích theo [quy tắc quốc tế hóa](LOCALIZATION.md); chuỗi nguồn, khóa, mã lỗi, định danh và nhật ký kỹ thuật giữ tiếng Anh. Tên chủ sở hữu viết là `rango-udi`.

Giọng văn gần gũi, rõ ràng, chính xác và chuyên nghiệp. Tránh khẩu ngữ, cách nói suồng sã, đối thoại, diễn giải rút gọn quá mức và những lời nhắc dành cho người thực hiện thay vì giải thích cho người đọc. Một đoạn văn phát triển một ý chính; các câu bổ sung nguyên nhân, điều kiện, hành động và kết quả. Không tách các câu có cùng mạch giải thích thành danh sách hoặc nhiều đoạn rời. Dùng danh sách cho các mục độc lập, lựa chọn hoặc bước thao tác có thứ tự; dùng bảng khi so sánh hoặc mô tả tập thuộc tính, trường, quyền và option.

Dùng nhất quán một cách gọi cho mỗi khái niệm. Thuật ngữ chuyên môn cần được giải thích khi người đọc có thể chưa biết hoặc cần hiểu để thực hiện công việc; không buộc người đọc học một lớp thuật ngữ trừu tượng không cần thiết. Giữ định danh kỹ thuật trong dấu mã để đối chiếu trực tiếp với mã nguồn.

Rà soát các từ “riêng”, “tự động”, “mặc định”, “tương ứng”, “liên quan”, “hỗ trợ” và những từ bao quát tương tự. Chỉ giữ khi có ý nghĩa kỹ thuật rõ ràng. Nêu chủ thể, nguồn dữ liệu, điều kiện, thao tác, giá trị và kết quả thay cho lời khái quát; hạn chế câu phủ định nếu có thể diễn đạt trực tiếp điều cần thực hiện. Cảnh báo, điều kiện từ chối và giới hạn bảo mật phải nói rõ khi cần thiết.

| Cách diễn đạt thiếu thông tin | Cách diễn đạt có thể sử dụng |
|---|---|
| Hệ thống tự động xác định tenant. | Bộ lọc đọc mã tenant từ nguồn nhận diện, đối chiếu quyền thành viên trước khi gắn mã vào ngữ cảnh yêu cầu. |
| Sử dụng cấu hình mặc định. | Nếu người dùng không truyền option phạm vi, lệnh chọn phạm vi được quy định trong hợp đồng command. |
| Đọc tài liệu được cung cấp. | Mô tả quy tắc trực tiếp trong tài liệu chính hoặc liên kết đến tài liệu chứa đầy đủ nội dung. |
| Tính năng chưa có mã nguồn, sẽ triển khai. | Ghi trạng thái, lý do, phạm vi dự kiến và bằng chứng tại [bản ghi cập nhật phù hợp](records/INDEX.md); tài liệu nền tảng ghi quy tắc hoặc hợp đồng. |

## Mục đích và phạm vi

Trước khi viết, xác định người đọc, mục đích sử dụng, chủ đề, loại tài liệu và nguồn căn cứ. Tên tệp tiếng Anh, tiêu đề H1 tiếng Việt và nội dung phải cùng mô tả một chủ đề. Phần mở đầu giới thiệu vấn đề và phạm vi; các phần sau sắp xếp theo trình tự nhận thức hoặc thao tác: khái niệm, thành phần, quan hệ, hành vi và điều kiện. Hướng dẫn thao tác bắt đầu từ điều kiện chuẩn bị, tiếp theo là các bước, kết quả và lỗi thường gặp.

Chỉ giữ nội dung phục vụ chủ đề. Lời kể về quá trình biên soạn, nguồn nhận được, lời tự nhận xét, trạng thái thao tác của người viết và nhắc nhở nội bộ không thay thế đặc tả. Nếu nguồn thuộc phạm vi tài liệu dự án, tích hợp đầy đủ nội dung có giá trị vào đúng trang chuyên biệt; không chỉ tóm tắt rồi yêu cầu người đọc tìm lại tài liệu nguồn. Nếu nội dung có quy định độc lập hoặc nhu cầu tra cứu khác, tách thành tài liệu đúng chủ đề và liên kết. Không lập nhiều bản sao của cùng hợp đồng hoặc nguyên tắc.

Tài liệu tổng quan giới thiệu mục đích, đặc trưng và nhóm chức năng, rồi dẫn đến trang chuyên biệt. Trang điều hướng chỉ tập hợp các đường dẫn theo nhu cầu. README đặt tại gốc; chỉ tạo README trong thành phần độc lập khi người đọc có nhu cầu sử dụng thành phần đó. Các danh mục tài liệu dùng INDEX, không tạo trang trống để lấp cấu trúc.

## Phân loại tài liệu

### Tài liệu kỹ thuật và tài liệu chức năng, nghiệp vụ

Tài liệu kỹ thuật giải thích phần mềm tổ chức và vận hành như thế nào: thành phần, trách nhiệm, mô hình dữ liệu, cấu hình, API, giao thức, xác thực, phân quyền, công cụ xây dựng, kiểm thử và vận hành. Khi mô tả một luồng, giải thích thành phần tham gia, dữ liệu vào và ra, điều kiện và cách xử lý.

Tài liệu chức năng và nghiệp vụ giải thích sản phẩm phục vụ ai, mục tiêu, vai trò tham gia, tiền điều kiện, luồng thao tác, quy tắc, kết quả người dùng quan sát và trường hợp ngoại lệ. Tên class, bảng dữ liệu và giao thức thuộc tài liệu kỹ thuật; liên kết đến phần đó khi cần giải thích cách thực hiện. Mỗi trang giữ một góc nhìn chính.

### Tài liệu nền tảng và bản ghi cập nhật phiên bản

| Nhóm | Nội dung | Quy tắc tên |
|---|---|---|
| Tài liệu nền tảng | Kiến thức và quy tắc có giá trị ổn định: kiến trúc, hợp đồng kỹ thuật, quy tắc nghiệp vụ, nguyên tắc và hướng dẫn sử dụng ổn định. | `SNAKE_UPPER_CASE.md` |
| Bản ghi cập nhật phiên bản | Kế hoạch, checklist, ghi chú, cập nhật, lỗi, báo cáo, phát hành và kết quả theo một thời điểm hoặc phạm vi công việc. | Tên có phiên bản bốn số theo [Quy tắc phiên bản](VERSIONING.md), ngày và chủ đề theo [quy tắc quản lý bản ghi](RECORDS_GUIDE.md). |

Tài liệu nền tảng chỉ chứa kiến thức và quy tắc ổn định. Không đưa vào nội dung triển khai dự kiến, tiến độ, trạng thái nhất thời, kết quả kiểm thử của một đợt, thông tin như “chưa có mã nguồn” hoặc lời hẹn sẽ cập nhật. Quy định kiến trúc mô tả trách nhiệm, quan hệ, nguyên tắc, lựa chọn và điều kiện áp dụng; ví dụ thiết kế không phải bằng chứng đã triển khai. Tài liệu mô tả cây repository hoặc hướng dẫn sử dụng chỉ mô tả thành phần và lệnh thực sự tồn tại.

Khi một bản cập nhật tạo ra quyết định hoặc hợp đồng mới được thống nhất, cập nhật tài liệu nền tảng tương ứng; bản ghi của phiên bản lưu lý do, phạm vi, kết quả và liên kết. Không đưa toàn bộ đặc tả vào một bản ghi lịch sử hoặc dùng một bản ghi cũ thay hợp đồng hiện hành.

## Căn cứ và nội dung kỹ thuật

Đối chiếu mã nguồn, cấu hình build, template môi trường, schema, migration, kiểm thử và workflow ở revision hiện hành trước khi mô tả hành vi đang hoạt động. Quyết định thiết kế thể hiện yêu cầu và ràng buộc; khai báo dependency không chứng minh chức năng đã hoạt động. Các lựa chọn chưa quyết định, điều kiện còn thiếu, trạng thái “Đề xuất”, “Đã thống nhất thiết kế”, “Đã triển khai”, “Đang triển khai một phần”, “Đã kiểm chứng”, “Chưa kiểm chứng”, “Đã thay thế” và “Lịch sử” được ghi chính xác tại bản ghi theo thời điểm.

Đặc tả API và cấu hình cần nêu tên, kiểu dữ liệu, bắt buộc hoặc tùy chọn, giá trị khi thiếu, giới hạn, nullability, quyền, tác động, lỗi và ví dụ. Phân biệt bỏ qua trường, null và chuỗi rỗng khi hành vi khác nhau. Đặc tả giao diện dòng lệnh nêu cú pháp, đối số, từng option, kiểu giá trị, điều kiện, tác động, mã thoát, kết quả và cách xử lý lỗi. Khi mô tả xóa dữ liệu, nêu tài nguyên bị xóa, dữ liệu giữ lại, điều kiện xác nhận và khả năng phục hồi. Hướng dẫn cài đặt cần đối chiếu lệnh, phiên bản, hệ điều hành, cổng, địa chỉ, cấu hình, công cụ và kết quả thực tế. Khối mã ghi đúng ngôn ngữ và phân biệt ví dụ thiết kế với lệnh vận hành.

## Liên kết và nguồn chính thức

Mọi cụm từ nhắc đến một tài liệu cụ thể phải có hyperlink trực tiếp đến đúng tài liệu; nhắc một nhóm thì liên kết trang danh mục. Liên kết đến một phần cụ thể dùng neo tiêu đề nếu có. Dùng đường dẫn tương đối cho file trong repository, địa chỉ đầy đủ cho nguồn bên ngoài; đặt hyperlink trên tên hoặc cụm từ mô tả đích, tránh URL thô. Đặt liên kết về [trang điều hướng](../NAVIGATION.md) ở đầu và cuối các trang tài liệu để người đọc có thể trở về danh mục. Trang điều hướng không cần liên kết đến chính nó.

Đổi tên, chuyển hoặc xóa tệp cần rà trang điều hướng, trang tổng quan, tài liệu kỹ thuật, nghiệp vụ, cấu hình sinh tài liệu và các tham chiếu khác. Giữ đường dẫn tương thích khi bản ghi lịch sử có liên kết đến tài liệu cũ. Nếu chủ dự án chấp thuận loại bỏ vị trí lưu trữ dư thừa, áp dụng ngoại lệ di chuyển và ghi nhận bằng chứng theo [quy tắc bảo toàn lịch sử](RECORDS_GUIDE.md#tính-bất-biến-và-đính-chính). Tài liệu tương thích chỉ dẫn tới trang chính thức, không duy trì hai bản nội dung. Với tài liệu được sinh từ mã, schema hay hợp đồng, sửa nơi sinh và tái tạo; kiểm tra bản sinh và các link trong gói được phân phối.

Hướng dẫn người sử dụng, vận hành và triển khai phải tự đầy đủ và không phụ thuộc vào ghi chú nội bộ, checklist theo đợt hoặc tài liệu dành riêng cho công cụ phát triển. Nguyên tắc phát triển áp dụng chung cho người đóng góp, không cần tài liệu song song cho từng công cụ. Không phân phối bí mật, dữ liệu runtime, bản sao nguồn riêng tư hoặc thông báo bên thứ ba đã bị lược bỏ.

## Quy trình bảo trì

1. Xác định người đọc, mục đích, loại tài liệu, căn cứ và phạm vi cần thay đổi.
2. Tìm trang chính hiện hành; đối chiếu các hợp đồng, nguồn, phiên bản và quyết định. Tách theo chủ đề khi nhu cầu tra cứu khác nhau.
3. Biên soạn hoặc chỉnh sửa nội dung trực tiếp tại nguồn chính. Đồng bộ tài liệu kỹ thuật và nghiệp vụ, mã nguồn, schema, cấu hình, migration và kiểm thử bị ảnh hưởng; không sửa tài liệu để che lỗi.
4. Biên tập ngôn ngữ, tiêu đề, phạm vi, thông số, quyền, thuật ngữ, bảng, khối mã, ví dụ và liên kết. Rà tất cả nội dung liên quan, không giới hạn các lỗi được nêu làm ví dụ.
5. Kiểm chứng theo loại thay đổi. Với tài liệu thuần túy, so sánh căn cứ, đọc lại văn xuôi, kiểm tra cấu trúc, tên tệp, đường dẫn và neo. Với tài liệu thao tác, chạy lệnh trên môi trường tương ứng nếu có; nếu không, ghi rõ giới hạn trong bản ghi. Với thay đổi mã, chạy kiểm thử phù hợp và ghi revision, môi trường, kết quả, phần chưa kiểm.
6. Cập nhật danh mục, lập [bản ghi cập nhật phù hợp](records/INDEX.md) khi có thay đổi theo thời điểm; giữ bằng chứng thực tế và phần còn mở. Chỉ tuyên bố hoàn tất phạm vi đã đạt điều kiện.
7. Định kỳ rà quy tắc và tài liệu theo thay đổi của hệ thống. Lỗi lặp lại dẫn tới chỉnh nguyên tắc hoặc cách kiểm tra, thay vì chỉ sửa triệu chứng.

## Nguồn quy tắc

Đối chiếu quy tắc dùng chung với [ngôn ngữ và cách diễn đạt](https://github.com/rango-udi/symmetrical-giggle/blob/3f50bba06da510b862e4e5e08efe2fb55e973747/maintenance/documentation/LANGUAGE_AND_WRITING.md), [cấu trúc và phạm vi](https://github.com/rango-udi/symmetrical-giggle/blob/3f50bba06da510b862e4e5e08efe2fb55e973747/maintenance/documentation/DOCUMENT_STRUCTURE_AND_SCOPE.md), [quy chuẩn quản lý tài liệu](https://github.com/rango-udi/symmetrical-giggle/blob/3f50bba06da510b862e4e5e08efe2fb55e973747/docs/standards/DOCUMENTATION_GOVERNANCE.md) và [hướng dẫn biên soạn của fuzzy-pancake](https://github.com/rango-udi/fuzzy-pancake/blob/bfbb14ebdbdf5efd6a18d836435727e3d5869f5e/.local/DOCUMENTATION_GUIDE.md). Quy tắc áp dụng tại Inuz được trình bày trực tiếp trong tài liệu này và [quản lý bản ghi cập nhật phiên bản](RECORDS_GUIDE.md); người đọc không cần quyền truy cập các nguồn ngoài repository để áp dụng.

## Danh sách rà soát chất lượng

- [ ] Người đọc, mục đích, tên tệp, tiêu đề và loại tài liệu đúng; không trùng nguồn chính hoặc trộn nghiệp vụ với kỹ thuật.
- [ ] Văn xuôi có chủ thể, hành động, điều kiện và kết quả; thuật ngữ, tiếng Việt diễn giải và tiếng Anh kỹ thuật nhất quán.
- [ ] Không có lời kể quá trình biên soạn, nội dung vô ích với người đọc, từ khái quát gây mơ hồ hoặc nội dung theo thời điểm trong tài liệu nền tảng.
- [ ] Đặc tả đầy đủ các yêu cầu, điều kiện, giá trị, quyền, lỗi, ngoại lệ, kết quả và ví dụ; không rút bỏ nội dung chỉ vì muốn ngắn.
- [ ] Nguồn căn cứ, phiên bản, lệnh, schema, trường cấu hình, quyền và ví dụ chính xác; không ghi thiết kế thành chức năng hoạt động.
- [ ] Mọi tham chiếu cụ thể có hyperlink, đường dẫn và neo hợp lệ; danh mục và đường dẫn tương thích cập nhật.
- [ ] Phiên bản mới đúng [Quy tắc phiên bản](VERSIONING.md); bản ghi cũ, ngày, tên, bằng chứng, tag và bản phát hành giữ nguyên; đính chính bằng bản ghi mới.
- [ ] Kết quả kiểm chứng đúng phạm vi, revision và môi trường; phần không áp dụng, chưa đạt hoặc chưa kiểm chứng có lý do; bảo toàn giấy phép, thông báo và dữ liệu nhạy cảm.

[Điều hướng tài liệu](../NAVIGATION.md)
