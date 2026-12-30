[Điều hướng tài liệu](../INDEX.md)

# Nguyên tắc biên soạn và bảo trì tài liệu

Tài liệu quy định cách lựa chọn nội dung, diễn đạt, phân loại, kiểm tra và cập nhật tài liệu Markdown. Người biên soạn giúp người đọc hiểu chính xác hệ thống, sử dụng chức năng hoặc thực hiện công việc phát triển mà không cần suy luận từ những ghi chú nội bộ.

## Ngôn ngữ và cách diễn đạt

[Phong cách ngôn ngữ và lối hành văn](INDEX.md) trình bày các nguyên tắc chi tiết và ví dụ trước/sau khi biên tập để người đọc đối chiếu khi viết hoặc rà soát tài liệu.

Các tài liệu cộng đồng [Contributing](../../CONTRIBUTING.md), [Code of Conduct](../../CODE_OF_CONDUCT.md), [Security policy](../../SECURITY.md) và mẫu issue/PR có bản tiếng Việt và tiếng Anh theo lựa chọn ngôn ngữ. Đây là phạm vi song ngữ của dự án; mỗi bản giữ đầy đủ ý nghĩa, điều kiện và giới hạn, không yêu cầu người gửi điền cả hai. Các nguyên tắc hành văn vẫn áp dụng cho cả hai ngôn ngữ. Văn bản giấy phép giữ nguyên bản chính thức, không tự dịch hoặc sửa điều khoản.

Các nguyên tắc hành văn áp dụng cho mọi văn bản của dự án, gồm tài liệu, issue, PR, bình luận rà soát, thông báo commit và nội dung phát hành. [Nguyên tắc quản lý công việc trên GitHub](../development/GITHUB_WORKFLOW.md) quy định mục đích, cấu trúc và cách liên kết các nội dung này. Quy tắc ngôn ngữ cho từng loại nội dung ở đoạn dưới vẫn được giữ nguyên.

Nội dung diễn giải trong Markdown dùng tiếng Việt, gồm tiêu đề, đoạn văn, bảng, chú thích, hướng dẫn và phần giải thích. Giữ cách viết chính thức của tên công nghệ, thư viện, giao thức, sản phẩm và định danh kỹ thuật. Tên tệp, thư mục, lớp (class), giao diện (interface), phương thức (method), trường (field), biến, gói (package), module, điểm truy cập API (endpoint), trường JSON, khóa cấu hình và biến môi trường sử dụng tiếng Anh. Mã nguồn, chú thích và tài liệu trong mã, chuỗi nguồn hiển thị, lỗi, cảnh báo, nhật ký, tập lệnh, dữ liệu mẫu do dự án soạn, tên nhánh, commit và quy trình tự động (workflow) cũng sử dụng tiếng Anh. Giữ nguyên nội dung người dùng, văn bản giấy phép, ghi công và nội dung bên thứ ba. Giá trị trong tài nguyên bản dịch sử dụng ngôn ngữ đích theo [quy tắc quốc tế hóa](../design/LOCALIZATION.md); chuỗi nguồn, khóa, mã lỗi, định danh và nhật ký kỹ thuật giữ tiếng Anh. Tên chủ sở hữu viết là `rango-udi`.

Chú thích trong mã tuân theo [quy ước comment và Javadoc](../development/SOURCE_DOCUMENTATION.md), gồm trách nhiệm, dữ liệu, điều kiện gọi, kết quả, lỗi và quyền sở hữu tài nguyên. Các [ví dụ sử dụng cụ thể](../development/SOURCE_DOCUMENTATION.md#ví-dụ-sử-dụng-cụ-thể) chỉ ra đầu vào, kết quả và môi trường cần có; ví dụ phụ thuộc Spring hoặc giao dịch phải nói rõ cách lấy đối tượng và chuẩn bị điều kiện đó. Nội dung phải phản ánh đúng điều mã kiểm tra, tránh hứa một bảo đảm chỉ dựa trên tên lớp hoặc ý định thiết kế.

Giọng văn gần gũi, rõ ràng, chính xác và chuyên nghiệp. Tránh khẩu ngữ, cách nói suồng sã, đối thoại, diễn giải rút gọn quá mức và những lời nhắc dành cho người thực hiện thay vì giải thích cho người đọc. Một đoạn văn phát triển một ý chính; các câu bổ sung nguyên nhân, điều kiện, hành động và kết quả. Không tách các câu có cùng mạch giải thích thành danh sách hoặc nhiều đoạn rời. Dùng danh sách cho các mục độc lập, lựa chọn hoặc bước thao tác có thứ tự; dùng bảng khi so sánh hoặc mô tả tập thuộc tính, trường, quyền và tùy chọn.

Dùng nhất quán một cách gọi cho mỗi khái niệm. Thuật ngữ chuyên môn cần được giải thích khi người đọc có thể chưa biết hoặc cần hiểu để thực hiện công việc; không buộc người đọc học một lớp thuật ngữ trừu tượng không cần thiết. Giữ định danh kỹ thuật trong dấu mã để đối chiếu trực tiếp với mã nguồn.

Rà soát các từ “riêng”, “tự động”, “mặc định”, “tương ứng”, “liên quan”, “hỗ trợ” và những từ bao quát tương tự. Chỉ giữ khi có ý nghĩa kỹ thuật rõ ràng. Nêu chủ thể, nguồn dữ liệu, điều kiện, thao tác, giá trị và kết quả thay cho lời khái quát; hạn chế câu phủ định nếu có thể diễn đạt trực tiếp điều cần thực hiện. Cảnh báo, điều kiện từ chối và giới hạn bảo mật phải nói rõ khi cần thiết.

| Cách diễn đạt thiếu thông tin | Cách diễn đạt có thể sử dụng |
|---|---|
| Hệ thống tự động xác định tenant. | Bộ lọc đọc mã tenant từ nguồn nhận diện, đối chiếu quyền thành viên trước khi gắn mã vào ngữ cảnh yêu cầu. |
| Sử dụng cấu hình mặc định. | Nếu người dùng không chỉ định dịch vụ, lệnh `start` khởi động các dịch vụ được bật trong môi trường đã chọn. |
| Đọc tài liệu được cung cấp. | Mô tả quy tắc trực tiếp trong tài liệu chính hoặc liên kết đến tài liệu chứa đầy đủ nội dung. |
| Tính năng chưa có mã nguồn, sẽ triển khai. | Ghi trạng thái, lý do, phạm vi dự kiến và bằng chứng tại [bản ghi cập nhật phù hợp](../records/INDEX.md); tài liệu nền tảng ghi quy tắc hoặc hợp đồng. |

## Mục đích và phạm vi

Trước khi viết, xác định người đọc, mục đích sử dụng, chủ đề, loại tài liệu và nguồn căn cứ. Tên tệp tiếng Anh, tiêu đề H1 tiếng Việt và nội dung phải cùng mô tả một chủ đề. Phần mở đầu giới thiệu vấn đề và phạm vi; các phần sau sắp xếp theo trình tự nhận thức hoặc thao tác: khái niệm, thành phần, quan hệ, hành vi và điều kiện. Hướng dẫn thao tác bắt đầu từ điều kiện chuẩn bị, tiếp theo là các bước, kết quả và lỗi thường gặp.

Chỉ giữ nội dung phục vụ chủ đề. Lời kể về quá trình biên soạn, nguồn nhận được, lời tự nhận xét, trạng thái thao tác của người viết và nhắc nhở nội bộ không thay thế đặc tả. Nếu nguồn thuộc phạm vi tài liệu dự án, tích hợp đầy đủ nội dung có giá trị vào đúng trang chuyên biệt; không chỉ tóm tắt rồi yêu cầu người đọc tìm lại tài liệu nguồn. Nếu nội dung có quy định độc lập hoặc nhu cầu tra cứu khác, tách thành tài liệu đúng chủ đề và liên kết. Không lập nhiều bản sao của cùng hợp đồng hoặc nguyên tắc.

Tài liệu tổng quan giới thiệu mục đích, đặc trưng và nhóm chức năng, rồi dẫn đến trang chuyên biệt. Trang điều hướng chỉ tập hợp các đường dẫn theo nhu cầu. README đặt tại gốc; chỉ tạo README trong thành phần độc lập khi người đọc có nhu cầu sử dụng thành phần đó. Các danh mục tài liệu dùng `INDEX.md`; không tạo trang trống để lấp cấu trúc. Dùng cây thư mục văn bản khi cần giải thích quan hệ đường dẫn; không trình bày cây dự kiến như cấu trúc đã tồn tại.

Tổ chức thư mục theo nhu cầu đọc: thiết kế, vận hành, phát triển, biên soạn, tra cứu và bản ghi theo thời điểm. [Danh mục tài liệu](../INDEX.md) là nơi chọn nội dung theo công việc; danh mục từng nhóm dẫn trực tiếp tới các trang hoặc phần cần đọc. Không yêu cầu người đọc lần theo thứ tự của một bản toàn văn để tìm chủ đề.

Mỗi trang chuyên đề có một tiêu đề H1 và các tiêu đề H2, H3 theo quan hệ nội dung của chính trang đó. Dùng tên mô tả cho tiêu đề, không đánh số chương hoặc mục theo bản toàn văn đã tách. Bỏ lớp tiêu đề chỉ lặp lại tên trang; nâng cấp các mục con khi bỏ lớp bao ngoài để giữ đúng thứ bậc. Khi chia tài liệu, chuyển nội dung vào các trang có thể đọc độc lập và cập nhật các liên kết, không giữ thêm bản toàn văn cùng nội dung. Số thứ tự chỉ dùng khi giúp thực hiện trình tự hoặc nhận diện một tập ví dụ, không dùng để duy trì cấu trúc cũ.

## Phân loại tài liệu

### Tài liệu kỹ thuật và tài liệu chức năng, nghiệp vụ

Tài liệu kỹ thuật giải thích phần mềm tổ chức và vận hành như thế nào: thành phần, trách nhiệm, mô hình dữ liệu, cấu hình, API, giao thức, xác thực, phân quyền, công cụ xây dựng, kiểm thử và vận hành. Khi mô tả một luồng, giải thích thành phần tham gia, dữ liệu vào và ra, điều kiện và cách xử lý.

Tài liệu chức năng và nghiệp vụ giải thích sản phẩm phục vụ ai, mục tiêu, vai trò tham gia, tiền điều kiện, luồng thao tác, quy tắc, kết quả người dùng quan sát và trường hợp ngoại lệ. Tên lớp, phương thức, bảng dữ liệu và giao thức thuộc tài liệu kỹ thuật; liên kết đến phần đó khi cần giải thích cách thực hiện. Mỗi trang giữ một góc nhìn chính.

### Tài liệu nền tảng và bản ghi cập nhật phiên bản

| Nhóm | Nội dung | Quy tắc tên |
|---|---|---|
| Tài liệu nền tảng | Kiến thức và quy tắc có giá trị ổn định: kiến trúc, hợp đồng kỹ thuật, quy tắc nghiệp vụ, nguyên tắc và hướng dẫn sử dụng ổn định. | `SNAKE_UPPER_CASE.md`; tên không chứa phiên bản, ngày hoặc trạng thái |
| Bản ghi cập nhật phiên bản | Kế hoạch, checklist, ghi chú, cập nhật, lỗi, báo cáo, phát hành và kết quả theo một thời điểm hoặc phạm vi công việc. | Tên bắt đầu bằng cặp số thứ tự và phiên bản `no._A.B.C.D` theo [Quy tắc phiên bản](../development/VERSIONING.md), tiếp theo là ngày và chủ đề theo [quy tắc quản lý bản ghi](RECORDS_GUIDE.md); kế hoạch và các loại bản ghi khác dùng [cùng cặp với bản cập nhật liên quan](RECORDS_GUIDE.md#phiên-bản-theo-bản-cập-nhật). |

Tài liệu nền tảng chỉ chứa kiến thức và quy tắc ổn định. Không đưa vào nội dung triển khai dự kiến, tiến độ, trạng thái nhất thời, kết quả kiểm thử của một đợt, thông tin như “chưa có mã nguồn” hoặc lời hẹn sẽ cập nhật. Quy định kiến trúc mô tả trách nhiệm, quan hệ, nguyên tắc, lựa chọn và điều kiện áp dụng; ví dụ thiết kế không phải bằng chứng đã triển khai. Tài liệu mô tả cây repository hoặc hướng dẫn sử dụng chỉ mô tả thành phần và lệnh thực sự tồn tại.

Khi một bản cập nhật tạo ra quyết định hoặc hợp đồng mới được thống nhất, cập nhật tài liệu nền tảng tương ứng; bản ghi của phiên bản lưu lý do, phạm vi, kết quả và liên kết. Không đưa toàn bộ đặc tả vào một bản ghi lịch sử hoặc dùng một bản ghi cũ thay hợp đồng hiện hành.

## Căn cứ và nội dung kỹ thuật

Đối chiếu mã nguồn, cấu hình xây dựng, tệp cấu hình mẫu, định nghĩa cấu trúc dữ liệu, tệp thay đổi cơ sở dữ liệu, kiểm thử và quy trình tự động tại commit hiện hành trước khi mô tả hành vi đang hoạt động. Quyết định thiết kế thể hiện yêu cầu và ràng buộc; khai báo thư viện phụ thuộc không chứng minh chức năng đã hoạt động. Các lựa chọn chưa quyết định, điều kiện còn thiếu và trạng thái tại một thời điểm được ghi tại bản ghi phù hợp. Dùng cách gọi thống nhất:

| Trạng thái | Điều kiện sử dụng |
|---|---|
| Đề xuất | Phương án đang được xem xét, chưa được quyết định. |
| Đã thống nhất thiết kế | Hướng thực hiện được chấp thuận nhưng không đồng nghĩa chức năng đã được xây dựng hoặc kiểm thử. |
| Đã triển khai | Chức năng có trong mã nguồn và có kiểm thử phù hợp với phạm vi được nêu. |
| Đang triển khai một phần | Một số thành phần đã có nhưng hành trình hoặc điều kiện nghiệm thu còn thiếu. |
| Đã kiểm chứng | Lệnh hoặc bước kiểm tra đã chạy thành công, có kết quả và phạm vi được ghi nhận. |
| Chưa kiểm chứng | Chưa có bằng chứng thực thi; ghi lý do và điều kiện còn thiếu. |
| Đã thay thế | Nội dung mới đã thay hướng dẫn hay bản ghi trước, có liên kết đến nội dung hiện hành. |
| Lịch sử | Giữ để đối chiếu quá trình phát triển, không dùng thay cho quy tắc hiện hành. |

Gắn trạng thái với thời điểm, commit và lần chạy kiểm tra khi có. Không suy ra trạng thái đã triển khai từ thiết kế hoặc kết quả kiểm tra đơn lẻ.

Đặc tả API và cấu hình cần nêu tên, kiểu dữ liệu, bắt buộc hoặc tùy chọn, giá trị khi thiếu, giới hạn, khả năng nhận giá trị null, quyền, tác động, lỗi và ví dụ. Phân biệt bỏ qua trường, null và chuỗi rỗng khi hành vi khác nhau. Đặc tả giao diện dòng lệnh nêu cú pháp, đối số, từng tùy chọn, kiểu giá trị, điều kiện, tác động, mã thoát, kết quả và cách xử lý lỗi. Khi mô tả xóa dữ liệu, nêu tài nguyên bị xóa, dữ liệu giữ lại, điều kiện xác nhận và khả năng phục hồi. Hướng dẫn cài đặt cần đối chiếu lệnh, phiên bản, hệ điều hành, cổng, địa chỉ, cấu hình, công cụ và kết quả thực tế. Khối mã ghi đúng ngôn ngữ và phân biệt ví dụ thiết kế, đoạn mã minh họa chưa đầy đủ với lệnh vận hành thực tế. Nếu hình thức ví dụ không thể thực thi, mô tả rõ mục đích và các phần được lược bỏ thay vì gọi đó là hướng dẫn chạy. Không bịa lệnh hoặc tham số chưa có trong hợp đồng. Kiểm tra cả quan hệ giữa ví dụ của nhiều trang, như tên lớp, nguồn dữ liệu, giao dịch và quyền.

## Liên kết và nguồn chính thức

Mọi cụm từ nhắc đến một tài liệu cụ thể phải có hyperlink trực tiếp đến đúng tài liệu; nhắc một nhóm thì liên kết trang danh mục. Liên kết đến một phần cụ thể dùng neo tiêu đề nếu có. Dùng đường dẫn tương đối cho file trong repository, địa chỉ đầy đủ cho nguồn bên ngoài; đặt hyperlink trên tên hoặc cụm từ mô tả đích, tránh URL thô. Đặt liên kết về [trang điều hướng](../INDEX.md) ở đầu và cuối các trang tài liệu để người đọc có thể trở về danh mục. Trang điều hướng không cần liên kết đến chính nó.

Đổi tên, chuyển hoặc xóa tệp cần rà trang điều hướng, trang tổng quan, tài liệu kỹ thuật, nghiệp vụ, cấu hình sinh tài liệu và các tham chiếu khác, gồm cả đường dẫn và neo tiêu đề. Không giữ số mục cũ chỉ để tránh sửa liên kết. Với việc tổ chức lại được chủ dự án chấp thuận, sửa các liên kết bị ảnh hưởng trong bản ghi theo [ngoại lệ bảo toàn lịch sử](RECORDS_GUIDE.md#tính-bất-biến-và-đính-chính), thay vì tạo hàng loạt trang chuyển hướng hoặc giữ bản toàn văn dư thừa. Liên kết đến commit cố định vẫn dẫn tới bản gốc. Với tài liệu được sinh từ mã, schema hay hợp đồng, sửa nơi sinh và tái tạo; kiểm tra tài liệu được sinh và các liên kết trong gói được phân phối.

Hướng dẫn người sử dụng, vận hành và triển khai phải tự đầy đủ và không phụ thuộc vào ghi chú nội bộ, checklist theo đợt hoặc tài liệu dành riêng cho công cụ phát triển. Nguyên tắc phát triển áp dụng chung cho người đóng góp, không cần tài liệu song song cho từng công cụ. Không phân phối bí mật, dữ liệu phát sinh khi chạy hoặc bản sao nguồn riêng tư. Giữ các thông báo bản quyền, giấy phép và điều kiện sử dụng bắt buộc. Khi tổ chức gói tài liệu hoặc mã nguồn dành cho người dùng, kiểm tra tập tệp thực sự được phân phối, đường dẫn liên kết và nội dung bị loại; không để hướng dẫn người dùng phụ thuộc vào ghi chú nội bộ đã bị loại khỏi gói.

## Quy trình bảo trì

1. Xác định người đọc, mục đích, loại tài liệu, căn cứ và phạm vi cần thay đổi.
2. Tìm trang chính hiện hành; đối chiếu các hợp đồng, nguồn, phiên bản và quyết định. Tách theo chủ đề khi nhu cầu tra cứu khác nhau.
3. Biên soạn hoặc chỉnh sửa nội dung trực tiếp tại nguồn chính. Đồng bộ tài liệu kỹ thuật và nghiệp vụ, mã nguồn, schema, cấu hình, migration và kiểm thử bị ảnh hưởng; không sửa tài liệu để che lỗi.
4. Biên tập ngôn ngữ, tiêu đề, phạm vi, thông số, quyền, thuật ngữ, bảng, khối mã, ví dụ và liên kết. Rà tất cả nội dung liên quan, không giới hạn các lỗi được nêu làm ví dụ.
5. Kiểm chứng theo loại thay đổi. Với tài liệu thuần túy, so sánh căn cứ, đọc lại văn xuôi, kiểm tra cấu trúc, tên tệp, đường dẫn và neo. Với tài liệu thao tác, chạy lệnh trên môi trường tương ứng nếu có; nếu không, ghi rõ giới hạn trong bản ghi. Với thay đổi mã, chạy kiểm thử phù hợp và ghi revision, môi trường, kết quả, phần chưa kiểm.
6. Cập nhật danh mục, lập [bản ghi cập nhật phù hợp](../records/INDEX.md) khi có thay đổi theo thời điểm; giữ bằng chứng thực tế và phần còn mở. Chỉ tuyên bố hoàn tất phạm vi đã đạt điều kiện.
7. Công bố bản sửa tài liệu cùng thay đổi mã nguồn hoặc cấu hình liên quan nếu chúng cần đồng bộ; cập nhật danh mục và nguồn quy tắc chính. Ghi từng nội dung chưa kiểm chứng hoặc không áp dụng cùng lý do.
8. Định kỳ rà quy tắc và tài liệu theo thay đổi của hệ thống; tìm các tài liệu bị ảnh hưởng theo tên thành phần, khóa cấu hình, API, lệnh và luồng nghiệp vụ. Sửa tại nguồn chính hoặc dẫn đến phần thay thế. Lỗi lặp lại dẫn tới chỉnh nguyên tắc hoặc cách kiểm tra, thay vì chỉ sửa triệu chứng.

Người biên soạn chịu trách nhiệm về tính chính xác và căn cứ; người rà soát kiểm tra khả năng đọc hiểu, phạm vi, tính nhất quán và bằng chứng. Người quản lý thay đổi xác nhận tài liệu được đồng bộ với quyết định, mã nguồn hoặc cấu hình liên quan. Không bắt buộc tạo vai trò hoặc quy trình phân công mới cho dự án nhỏ; những trách nhiệm trên vẫn phải được thực hiện.

## Nguồn quy tắc

Các nguyên tắc dùng chung được đối chiếu với [ngôn ngữ và cách diễn đạt](https://github.com/rango-udi/symmetrical-giggle/blob/3f50bba06da510b862e4e5e08efe2fb55e973747/maintenance/documentation/LANGUAGE_AND_WRITING.md), [cấu trúc và phạm vi](https://github.com/rango-udi/symmetrical-giggle/blob/3f50bba06da510b862e4e5e08efe2fb55e973747/maintenance/documentation/DOCUMENT_STRUCTURE_AND_SCOPE.md), [quy chuẩn quản lý tài liệu](https://github.com/rango-udi/symmetrical-giggle/blob/3f50bba06da510b862e4e5e08efe2fb55e973747/docs/standards/DOCUMENTATION_GOVERNANCE.md) và [hướng dẫn biên soạn của fuzzy-pancake](https://github.com/rango-udi/fuzzy-pancake/blob/bfbb14ebdbdf5efd6a18d836435727e3d5869f5e/.local/DOCUMENTATION_GUIDE.md). Quy tắc áp dụng tại Inuz được trình bày trực tiếp trong tài liệu này và [quản lý bản ghi cập nhật phiên bản](RECORDS_GUIDE.md); người đọc không cần quyền truy cập các nguồn ngoài repository để áp dụng.

Có thể đối chiếu thêm các nguồn gốc về [phân tách tài liệu kỹ thuật và nghiệp vụ](https://github.com/rango-udi/symmetrical-giggle/blob/3f50bba06da510b862e4e5e08efe2fb55e973747/maintenance/documentation/TECHNICAL_AND_FUNCTIONAL_DOCUMENTS.md), [liên kết tài liệu](https://github.com/rango-udi/symmetrical-giggle/blob/3f50bba06da510b862e4e5e08efe2fb55e973747/maintenance/documentation/DOCUMENT_LINKS.md), [phân loại tài liệu theo tính ổn định và thời điểm](https://github.com/rango-udi/symmetrical-giggle/blob/3f50bba06da510b862e4e5e08efe2fb55e973747/maintenance/documentation/STABLE_DOCUMENTS_AND_EVOLUTION_RECORDS.md), [vòng đời tài liệu](https://github.com/rango-udi/symmetrical-giggle/blob/3f50bba06da510b862e4e5e08efe2fb55e973747/maintenance/documentation/DOCUMENTATION_LIFECYCLE.md) và [danh sách kiểm tra chất lượng](https://github.com/rango-udi/symmetrical-giggle/blob/3f50bba06da510b862e4e5e08efe2fb55e973747/maintenance/documentation/DOCUMENTATION_REVIEW_CHECKLIST.md). Inuz sử dụng nguyên tắc chung, không sao chép cấu trúc, trạng thái, quy ước phiên bản, tên lệnh, công nghệ, gói phát hành hoặc thuật ngữ đặc thù của các dự án đó. Quy tắc về bố trí module, tài liệu, lệnh, cổng, bản dịch và phiên bản của Inuz nằm trong các tài liệu chuyên biệt ở [trang điều hướng](../INDEX.md).

## Danh sách rà soát chất lượng

Dùng danh sách dưới đây khi biên soạn hoặc rà soát. Khi cần ghi nhận kết quả theo đợt, ghi từng mục là đạt, chưa đạt, không áp dụng hoặc chưa kiểm chứng trong [bản ghi phù hợp](../records/INDEX.md), kèm commit, môi trường, căn cứ và hướng xử lý.

- [ ] Người đọc, mục đích, tên tệp, tiêu đề và loại tài liệu đúng; không trùng nguồn chính hoặc trộn nghiệp vụ với kỹ thuật.
- [ ] Văn xuôi có chủ thể, hành động, điều kiện và kết quả; thuật ngữ, tiếng Việt diễn giải và tiếng Anh kỹ thuật nhất quán.
- [ ] Không có lời kể quá trình biên soạn, nội dung vô ích với người đọc, từ khái quát gây mơ hồ hoặc nội dung theo thời điểm trong tài liệu nền tảng.
- [ ] Đặc tả đầy đủ các yêu cầu, điều kiện, giá trị, quyền, lỗi, ngoại lệ, kết quả và ví dụ; không rút bỏ nội dung chỉ vì muốn ngắn.
- [ ] Nguồn căn cứ, phiên bản, lệnh, schema, trường cấu hình, quyền và ví dụ chính xác; không ghi thiết kế thành chức năng hoạt động.
- [ ] Mọi tham chiếu cụ thể có hyperlink, đường dẫn và neo hợp lệ; danh mục và đường dẫn tương thích cập nhật. Liên kết bên ngoài dẫn đến nguồn phù hợp và kiểm tra được.
- [ ] Tiêu đề theo đúng cấp bậc, ví dụ có mục đích, bảng có đủ ô, khối mã ghi ngôn ngữ. Thuật ngữ, tên lớp và trường được đối chiếu giữa các tài liệu.
- [ ] Hướng dẫn thao tác có nền tảng, phiên bản công cụ, bước chuẩn bị, cấu hình, lệnh, điều kiện thành công, cảnh báo và cách xử lý lỗi. Nếu chưa thể thực thi, phân biệt với đặc tả.
- [ ] Các tài liệu kỹ thuật và nghiệp vụ, nguồn và nội dung được sinh, danh mục của gói phân phối đều được đồng bộ trong phạm vi thay đổi.
- [ ] Số thứ tự và phiên bản bản cập nhật đúng [Quy tắc phiên bản](../development/VERSIONING.md); các bản ghi liên quan có cùng cặp trong tên tệp và phần thông tin, có liên kết tới bản cập nhật và được đưa vào danh mục theo đợt. Giữ nguyên bản ghi cũ, ngày, tên, bằng chứng, tag và bản phát hành; đính chính bằng bản ghi mới, trừ [ngoại lệ được chấp thuận](RECORDS_GUIDE.md#tính-bất-biến-và-đính-chính).
- [ ] Kết quả kiểm chứng đúng phạm vi, revision và môi trường; phần không áp dụng, chưa đạt hoặc chưa kiểm chứng có lý do; bảo toàn giấy phép, thông báo và dữ liệu nhạy cảm.

[Điều hướng tài liệu](../INDEX.md)
