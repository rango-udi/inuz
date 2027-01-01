[Điều hướng tài liệu](../INDEX.md)

# Nguyên tắc phát triển và bảo trì mã nguồn

Những nguyên tắc dưới đây áp dụng khi thiết kế, viết, rà soát và bảo trì mã nguồn, không phụ thuộc ngôn ngữ lập trình hay loại sản phẩm. [Kiến trúc Inuz](../design/ARCHITECTURE.md) quy định công nghệ và cách tổ chức các thành phần; [kế hoạch xây dựng](../records/plans/INDEX.md) xác định công việc theo từng giai đoạn.

## Nguyên tắc dùng chung

| Chủ đề | Quy tắc | Cách kiểm tra |
|---|---|---|
| Phạm vi | Trước khi sửa, xác định người sử dụng chức năng, hành vi cần thay đổi, dữ liệu, điều kiện và hậu quả của thay đổi. Không kết hợp những công việc không phục vụ cùng mục đích. | Mỗi thay đổi giải quyết nhu cầu đã nêu và có điều kiện để xác nhận hoàn thành. |
| Độ phức tạp | Ưu tiên cách viết dễ đọc và sửa trực tiếp. Sử dụng khả năng của thư viện và công nghệ hiện có trước khi tự xây dựng thành phần mới. | Người đọc có thể lần theo quá trình từ lúc nhận dữ liệu đến khi trả kết quả. |
| Quan hệ giữa các thành phần | Mỗi thành phần quản lý quy tắc và dữ liệu của mình. Thành phần khác chỉ truy cập thông qua giao diện được công bố, không gọi lớp nội bộ. | Không có quan hệ phụ thuộc vòng hoặc thay đổi ngoài phạm vi không dự kiến. |
| Thành phần dùng chung | Chỉ xây dựng thành phần dùng chung khi nhiều chức năng cần thực hiện cùng một công việc. Trước khi đưa các chức năng vào một thành phần dùng chung, cần đối chiếu cách phân quyền, quá trình xử lý và cách xử lý lỗi của từng chức năng. Nếu các yêu cầu này khác nhau, giữ phần xử lý tương ứng trong từng chức năng. | So sánh ít nhất hai trường hợp sử dụng hoặc chỉ ra lý do cần tách thành phần theo công nghệ. |
| Cấu hình | Khai báo mỗi giá trị tại một nơi, kiểm tra kiểu và giới hạn cho phép, cung cấp tệp cấu hình mẫu. Không lưu thông tin xác thực hoặc khóa bí mật trong mã. | Kiểm thử khi thiếu cấu hình, khi giá trị không hợp lệ và kiểm tra tệp mẫu không chứa thông tin bí mật. |
| Quyền và dữ liệu | Máy chủ kiểm tra quyền truy cập, chủ sở hữu tài nguyên, tính toàn vẹn của dữ liệu và trường hợp nhiều yêu cầu đồng thời gây xung đột. Không tin vai trò hoặc mã chủ sở hữu do máy khách tùy ý cung cấp. | Kiểm thử truy cập trái quyền, dữ liệu sai và các yêu cầu làm thay đổi trạng thái đồng thời. |
| Hợp đồng | Giữ ổn định tên và kiểu dữ liệu của API, lệnh, mã lỗi và thông tin được trao đổi. Khi cần thay đổi một trường đã được sử dụng, xác định cách bảo toàn khả năng tương thích. | Đối chiếu hợp đồng trước và sau thay đổi, cách chuyển đổi dữ liệu và máy khách bị ảnh hưởng. |
| Tác động | Ghi dữ liệu trong giao dịch phù hợp. Khi phải thực hiện lại một thao tác, tránh tạo thêm tác động ngoài ý muốn. Nếu chưa biết kết quả của yêu cầu gửi đến dịch vụ bên ngoài, kiểm tra kết quả trước khi gửi lại. | Kiểm thử lỗi giữa chừng, thực hiện lặp và phục hồi khi cần thiết. |
| Thư viện phụ thuộc | Mỗi thư viện được thêm vào phải phục vụ mục đích cụ thể. Kiểm tra nguồn, giấy phép, khả năng tương thích, công sức học và vận hành; khóa phiên bản trong cấu hình. | Không thêm thư viện trùng chức năng hoặc sử dụng phiên bản không được kiểm soát. |
| Bằng chứng kiểm thử | Kiểm thử cần xác nhận chức năng hoạt động đúng khi nhận dữ liệu hợp lệ, đồng thời kiểm tra cách chức năng xử lý dữ liệu không hợp lệ và những trường hợp nằm tại giới hạn cho phép. | Kết quả kiểm thử phải nêu rõ chức năng và môi trường đã được kiểm tra. Việc biên dịch thành công, kiểm tra cú pháp hoặc sử dụng thành phần mô phỏng không đủ để kết luận ứng dụng có thể hoạt động với cơ sở dữ liệu và các dịch vụ thực tế. |

## Cách viết mã

Mã nguồn sử dụng tiếng Anh theo [quy tắc ngôn ngữ](../writing/DOCUMENTATION_GUIDE.md#ngôn-ngữ-và-cách-diễn-đạt). [Quy ước Java](CODE_CONVENTIONS.md) quy định tên lớp, phương thức và thành phần. Tên phải mô tả hành động hoặc đối tượng thực tế. Khi sửa một phần nhỏ, tuân thủ quy ước định dạng của tệp hiện có thay vì định dạng lại cả tệp.

Tổ chức những lớp cùng giải quyết một vấn đề theo [nhóm trách nhiệm](CODE_CONVENTIONS.md#phân-gói-theo-trách-nhiệm). Có thể bắt đầu một nhóm từ lớp đã có khi xác định được trách nhiệm đó sẽ cần thêm các lớp phối hợp. Mã lỗi công khai thuộc `contract.error` của module sở hữu. Khi chuyển gói, kiểm tra tham chiếu, giao diện Modulith và những tên lớp đã được lưu trong dữ liệu trước khi đổi định danh.

Kiểu, trường, constructor, phương thức và hàm cần có phần giải thích theo [quy ước chú thích mã nguồn](SOURCE_DOCUMENTATION.md). Nêu mục đích, dữ liệu, kết quả, điều kiện, lỗi, quyền và tác động ở mức cần thiết để người đọc sử dụng đúng. Ví dụ phải chỉ ra đầu vào và kết quả cụ thể, cùng nơi lấy các đối tượng phụ thuộc. Chú thích giải thích quy tắc và lý do, không kể lại từng dòng mã hoặc chỉ viết lại tên thành phần.

Trước khi tạo một giao diện, kiểm tra xem có thành phần nào thực sự cần gọi hoặc thay cách thực hiện hay không; không tạo giao diện cho mọi lớp chỉ để khớp cấu trúc gói. Đặt quy tắc nghiệp vụ ở nơi có thể kiểm thử mà không cần khởi động toàn bộ ứng dụng. Tránh tạo chuỗi phương thức chỉ chuyển tiếp tham số mà không bổ sung công việc có ý nghĩa.

Viết thông báo hướng đến người dùng bằng tiếng Anh trong tệp nguồn và tra cứu bằng khóa theo [quy tắc quốc tế hóa](../design/LOCALIZATION.md). Cấu hình dịch vụ theo [quy tắc phân bổ cổng](../operations/OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ).

Thông báo lỗi cho biết điều gì không hợp lệ và cách xử lý nếu người dùng có thể khắc phục. Giữ mã lỗi ổn định để máy khách nhận diện lỗi. Không trả thông tin về chuỗi lời gọi hàm, mật khẩu, thông tin xác thực hoặc dữ liệu của người khác. Không báo thành công khi chức năng chưa thực hiện được yêu cầu.

## Quy trình thực hiện và đồng bộ tài liệu

1. Đọc yêu cầu, tài liệu chính, mã nguồn, cấu hình, quy định cấu trúc và thay đổi cơ sở dữ liệu cùng các kiểm thử liên quan. Đối chiếu [kiến trúc](../design/ARCHITECTURE.md), [kế hoạch](../records/plans/INDEX.md) hoặc [hợp đồng CLI](../operations/CLI_CONTRACT.md) theo công việc. Nếu thiết kế và mã nguồn không khớp, xác định vấn đề cần quyết định. Không sửa quy tắc để che lỗi hoặc lấy quy tắc của dự án khác thay cho quyết định của Inuz.
2. Chọn mức thay đổi nhỏ nhất đáp ứng yêu cầu và điều kiện nghiệm thu. Với nền tảng dùng chung, bắt đầu từ một thao tác thực tế có thể kiểm tra từ lúc nhận yêu cầu đến khi lưu và trả kết quả; chỉ mở rộng khi công việc này đạt điều kiện. Xác định dữ liệu, quyền truy cập, khả năng tương thích, tác động ngoài mong muốn và rủi ro khi vận hành.
3. Sửa nơi quy định hoặc tạo ra nội dung: đặc tả đã được chấp thuận, lớp nghiệp vụ, lớp kết nối công nghệ, cấu hình hoặc công cụ sinh mã. Sau đó cập nhật thành phần sử dụng kết quả; không chỉ sửa tệp đã được sinh ra.
4. Viết kiểm thử hồi quy tái hiện lỗi hoặc yêu cầu, bao gồm tình huống thao tác bị từ chối. Chạy kiểm tra theo mức rủi ro và đọc các thay đổi trong Git, kể cả tệp mới.
5. Cập nhật [tài liệu nền tảng](../writing/DOCUMENTATION_GUIDE.md) và [bản ghi cập nhật phiên bản](../writing/RECORDS_GUIDE.md) đúng loại. Ghi lệnh, mã commit, môi trường, kết quả và giới hạn kiểm tra. Những việc chưa đáp ứng điều kiện hoàn thành được ghi tại bản ghi, không dùng bản ghi cũ thay cho quy định hiện hành.

## Kiểm soát độ phức tạp

Trước khi thêm một lớp, module, thư viện hoặc thành phần hạ tầng, xác định nhu cầu, lý do giải pháp hiện có chưa đáp ứng, công sức học và vận hành, cách kiểm tra và khả năng loại bỏ thành phần. Nếu chưa xác định được những nội dung này, ghi phương án vào kế hoạch thay vì đưa vào mã.

| Mức | Dấu hiệu | Cách xử lý |
|---|---|---|
| Thấp | Thay đổi một chức năng trong một module bằng công nghệ có sẵn, không đổi giao diện công khai. | Thực hiện thay đổi nhỏ và kiểm thử chức năng bị ảnh hưởng. |
| Vừa | Thêm module hoặc thư viện, thay đổi cấu trúc cơ sở dữ liệu, cách chuyển đổi dữ liệu, giao diện công khai hoặc nhiều thành phần. | Chia công việc thành phần có thể kiểm chứng; kiểm tra khả năng tương thích, dữ liệu và công sức học thêm. |
| Cao | Thay đổi bảo mật, cách tách dữ liệu giữa các tổ chức, nguồn xác thực, hạ tầng phân tán, dữ liệu nhạy cảm hoặc thực hiện thao tác khó đảo ngược. | Xác nhận quyết định, thử trong môi trường biệt lập, xác định điều kiện dừng và cách phục hồi trước khi triển khai. |

Khi chưa xác định được yêu cầu cụ thể, không biến danh mục module và thư viện thành danh sách bắt buộc triển khai. Mức độ phức tạp cao không đồng nghĩa với cấm triển khai. Tách dữ liệu giữa các tổ chức sử dụng hệ thống là yêu cầu bảo mật bắt buộc. Ngược lại, module chủ yếu tạo, đọc, cập nhật và xóa dữ liệu không cần mô hình tập hợp đối tượng nghiệp vụ hoặc cơ chế quy trình tổng quát nếu nghiệp vụ chưa đòi hỏi chúng.

## Đóng góp, review và bảo vệ nguồn

Áp dụng [nguyên tắc quản lý công việc trên GitHub](GITHUB_WORKFLOW.md) khi theo dõi issue, đặt tên nhánh, viết commit, chuẩn bị PR và rà soát trước khi hợp nhất. Người đóng góp duy nhất của dự án là `rango-udi`; quy trình không yêu cầu thêm người phê duyệt độc lập. Chủ dự án quyết định thay đổi hợp đồng, phạm vi và phát hành. Xác định phiên bản phần mềm theo [Quy tắc phiên bản](VERSIONING.md); không suy ra phiên bản phần mềm từ bản ghi cập nhật tài liệu. Không ghi đè thay đổi không liên quan.

Khi thay đổi tài liệu có ảnh hưởng đến cách hành xử của chương trình, ghi rõ yêu cầu nào được sửa, quyết định nào vẫn cần chủ dự án chấp thuận và các thành phần cần kiểm tra khi triển khai. Quyền sửa mã không đồng nghĩa với quyền triển khai, thay khóa bí mật, ghi dữ liệu thực hoặc xóa tài nguyên. Chỉ thực hiện thao tác vận hành trong phạm vi được giao và đáp ứng các điều kiện an toàn.

Giữ thông báo bản quyền, giấy phép, nguồn và ghi công đối với thành phần được phép sử dụng lại. Xác nhận quyền phân phối trước khi lấy dữ liệu hoặc mã từ nguồn khác, nhất là khi chuyển từ kho riêng tư sang kho công khai. Không đưa tệp môi trường chứa cấu hình thực, khóa truy cập, bản sao lưu, dữ liệu cơ sở dữ liệu, dữ liệu lưu tạm hoặc nhật ký nhạy cảm vào Git. Việc bỏ qua tệp trong Git không bảo đảm tệp đó bị loại khỏi phạm vi đóng gói Docker hoặc gói phân phối; kiểm tra cả ba phạm vi.

## Kiểm chứng tương ứng với loại thay đổi

Khi thêm tùy chọn, lỗi hoặc dịch vụ, đồng bộ [tệp cấu hình mẫu](../../inuz.settings.template), [danh mục chẩn đoán](../reference/diagnostics/INDEX.md) và [hợp đồng thực thi](../operations/RUNTIME_MODES.md) tương ứng. Các gói dùng chung quy tắc đọc cấu hình, ghi nhật ký và điều phối; không tạo bộ `.env`, cách tách nhật ký hoặc tập lệnh Docker độc lập cho từng gói.

| Thay đổi | Kiểm tra |
|---|---|
| Chỉ tài liệu | Đọc nội dung, kiểm tra liên kết, cấu trúc Markdown và đối chiếu ví dụ với mã nguồn nếu có. |
| Nghiệp vụ hoặc dịch vụ | Kiểm thử đơn vị, quyền truy cập không hợp lệ, dữ liệu sai, trạng thái bất hợp lệ và lỗi từng được sửa. |
| Cấu trúc hoặc chuyển đổi dữ liệu | Kiểm tra hợp đồng API, chạy chuyển đổi trên cơ sở dữ liệu thử nghiệm, dữ liệu cũ, ràng buộc và quyền. |
| Lớp kết nối công nghệ | Kiểm thử với công nghệ và phiên bản thực tế khi có môi trường; thành phần mô phỏng chỉ xác nhận quá trình điều phối. |
| Tập lệnh | Kiểm tra cú pháp, tùy chọn, đối số, mã thoát, chế độ xem trước không thực thi, lỗi, thao tác lặp và môi trường biệt lập. |
| Biên dịch, đóng gói hoặc hạ tầng | Biên dịch và đóng gói, kiểm tra cấu hình thực tế, trạng thái hoạt động và phạm vi được giao; ghi rõ môi trường chưa kiểm tra. |

Không yêu cầu toàn bộ kiểm thử hệ thống cho thay đổi tài liệu hoặc lỗi nhỏ khi không có rủi ro liên quan. Không dùng dữ liệu cần giữ để kiểm thử lệnh xóa. Không thay đổi điều kiện bảo mật chỉ để kiểm thử thành công.

[Điều hướng tài liệu](../INDEX.md)
