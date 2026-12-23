[Điều hướng tài liệu](../NAVIGATION.md)

# Nguyên tắc phát triển và bảo trì mã nguồn

Tài liệu dành cho người thiết kế, viết mã, rà soát và bảo trì. Phần nguyên tắc dùng chung không phụ thuộc Spring Boot, Java hay một loại sản phẩm. Các quyết định công nghệ và cấu trúc áp dụng cho Inuz nằm trong [kiến trúc](ARCHITECTURE.md) và [kế hoạch triển khai](records/plans/INDEX.md).

## Nguyên tắc dùng chung

| Chủ đề | Quy tắc | Cách kiểm tra |
|---|---|---|
| Phạm vi | Xác định hành vi, người sử dụng, điều kiện, dữ liệu và tác động trước khi sửa; không gom công việc không liên quan. | Thay đổi giải quyết nhu cầu đã nêu; có tiêu chí nghiệm thu. |
| Độ phức tạp | Ưu tiên cách đọc và sửa trực tiếp; dùng khả năng của framework/thư viện hiện có trước khi tự xây. | Có thể lần theo một luồng từ đầu vào đến kết quả. |
| Ranh giới | Mỗi thành phần sở hữu quy tắc và dữ liệu của mình; dùng hợp đồng công khai, không gọi lớp nội bộ xuyên ranh giới. | Không có phụ thuộc vòng hay thay đổi ngoài phạm vi bất ngờ. |
| Trừu tượng | Chỉ tách abstraction dùng chung khi có nhu cầu thật và ngữ nghĩa chung; giữ khác biệt về quyền, vòng đời, lỗi. | So sánh ít nhất hai use case hoặc chỉ ra ranh giới công nghệ cần thiết. |
| Cấu hình | Một nơi khai báo giá trị, kiểm tra kiểu/phạm vi, dùng template công bố; không giữ secret trong mã. | Có test cấu hình thiếu/sai và ví dụ không chứa bí mật. |
| Quyền và dữ liệu | Kiểm tra quyền phía server, sở hữu tài nguyên, tính toàn vẹn và race condition; không tin role/owner do client nhận tùy ý. | Có test truy cập trái quyền, dữ liệu sai, trạng thái xung đột. |
| Hợp đồng | API, command, lỗi và dữ liệu có định danh ổn định; không đổi tên hoặc loại trường đã dùng mà thiếu kế hoạch tương thích. | So sánh hợp đồng trước/sau, migration và client bị ảnh hưởng. |
| Tác động | Ghi dữ liệu theo transaction phù hợp; retry không lặp tác động; khi kết quả bên ngoài chưa rõ, kiểm lại trước khi gọi lại. | Có ca lỗi giữa chừng, chạy lặp hoặc khôi phục phù hợp. |
| Dependency | Có mục đích, kiểm tra tương thích, nguồn, giấy phép, chi phí học/vận hành và phiên bản được khóa. | Không thêm thư viện trùng chức năng hoặc phiên bản không kiểm soát. |
| Bằng chứng | Test tái hiện hành vi, có trường hợp sai và ranh giới; ghi đúng scope của kết quả. | Không dùng mock, syntax hay build làm căn cứ nghiệm thu tích hợp thật. |

## Cách viết mã

Mã do dự án soạn tuân theo [quy tắc ngôn ngữ](DOCUMENTATION_GUIDE.md#ngôn-ngữ-và-cách-diễn-đạt); tên định danh và nội dung kỹ thuật sử dụng tiếng Anh. [Quy ước Java](CODE_CONVENTIONS.md) quy định cách đặt tên lớp, phương thức và thành phần. Đặt tên mô tả hành động hoặc đối tượng thực tế. Tuân theo quy ước ngôn ngữ và bố cục hiện có, không định dạng lại cả tệp trong một bản sửa nhỏ.

Hàm hoặc lớp có hợp đồng phức tạp cần mô tả mục đích, đầu vào, kết quả, lỗi, quyền và tác dụng phụ cần biết. Comment giải thích điều kiện bất biến hoặc lý do, không kể lại từng dòng mã. Giữ logic nghiệp vụ ở nơi có thể kiểm thử độc lập; tránh chuỗi helper chỉ chuyển tiếp tham số mà không có trách nhiệm rõ.

Các chuỗi thông báo hướng đến người dùng được viết bằng tiếng Anh ở bundle nguồn và tra cứu bằng khóa, theo [quy tắc quốc tế hóa](LOCALIZATION.md); không đưa chuỗi đã dịch vào logic nghiệp vụ. Cấu hình service tuân theo [quy tắc phân bổ cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ), không để framework hay image chọn cổng mặc định do thiếu cấu hình.

Thông báo lỗi cho biết điều gì không hợp lệ và cách xử lý khi có thể. Dùng mã lỗi ổn định đối với client; không trả stack trace, password, token hoặc dữ liệu người khác. Không trả thành công giả cho chức năng chưa hỗ trợ.

## Quy trình thực hiện và đồng bộ tài liệu

1. Đọc yêu cầu, tài liệu chính, mã nguồn, cấu hình, schema/migration và kiểm thử liên quan. Đối chiếu [kiến trúc](ARCHITECTURE.md), [kế hoạch](IMPLEMENTATION_PLAN.md) hoặc [phạm vi CLI](CLI_CONTRACT.md) theo công việc. Khi thiết kế, hợp đồng và mã nguồn mâu thuẫn, xác định phạm vi, ghi rõ điểm cần quyết định; không sửa quy tắc để che lỗi hoặc dùng quy tắc của repo khác thay quyết định Inuz.
2. Chọn thay đổi nhỏ nhất đáp ứng yêu cầu và tiêu chí nghiệm thu. Xác định dữ liệu, quyền, tương thích, tác dụng phụ, rủi ro vận hành.
3. Sửa từ nguồn chính: quy tắc/hợp đồng được xác nhận, lớp nghiệp vụ, adapter, cấu hình hoặc generator phù hợp, rồi cập nhật người dùng hợp đồng. Không chỉ sửa file được sinh ra.
4. Viết test hồi quy tái hiện lỗi hoặc yêu cầu, có ca thất bại. Chạy kiểm tra theo rủi ro và xem diff, gồm cả tệp mới.
5. Cập nhật [tài liệu nền tảng](DOCUMENTATION_GUIDE.md) và [bản ghi cập nhật phiên bản](RECORDS_GUIDE.md) đúng loại; không sử dụng bản ghi lịch sử thay hợp đồng hiện hành; ghi lệnh, revision/môi trường, kết quả và giới hạn. Nếu thay đổi chưa đủ điều kiện, ghi phần còn mở.

## Kiểm soát độ phức tạp

Trước khi thêm một lớp, module, thư viện hoặc hạ tầng, trả lời: nhu cầu nào đang tồn tại, giải pháp hiện có thiếu gì, cần học và vận hành thêm gì, cách xác minh và loại bỏ nó là gì. Nếu chưa có câu trả lời, giữ phương án trong kế hoạch thay vì đưa vào mã.

| Mức | Dấu hiệu | Cách xử lý |
|---|---|---|
| Thấp | Một use case, một module, dùng công nghệ có sẵn, không đổi hợp đồng công khai. | Thực hiện một thay đổi nhỏ và chạy test tương ứng. |
| Vừa | Thêm module/dependency, đổi schema, migration, hợp đồng hoặc có nhiều thành phần. | Tách theo kết quả kiểm chứng được; rà soát tương thích, dữ liệu và chi phí học. |
| Cao | Đổi bảo mật/tenancy, nguồn xác thực, hạ tầng phân tán, ghi dữ liệu nhạy cảm hoặc tác động khó đảo ngược. | Xác nhận quyết định, thử trong môi trường cô lập, có tiêu chí dừng và phục hồi trước triển khai. |

Mức cao không có nghĩa là cấm: cô lập tenant là yêu cầu cốt lõi và không được giảm an toàn để đơn giản hóa. Ngược lại, nhiều module CRUD không cần mô hình aggregate hoặc workflow tổng quát nếu chưa có quy tắc nghiệp vụ tương ứng.

## Đóng góp, review và bảo vệ nguồn

Tạo nhánh tiếng Anh, commit theo Conventional Commits, ví dụ `docs(architecture): clarify module boundaries`. Pull request nêu mục đích, thay đổi trước/sau, phần dữ liệu/API/cấu hình bị ảnh hưởng, test đã chạy, giới hạn và cách khôi phục khi có. Người quản lý dự án quyết định thay đổi hợp đồng, phạm vi và phát hành. Xác định phiên bản phần mềm theo [Quy tắc phiên bản](VERSIONING.md), căn cứ vào bản chất và tác động của thay đổi; không suy ra phiên bản phần mềm từ phiên bản của bản ghi cập nhật tài liệu. Không sửa branch người khác hoặc ghi đè thay đổi không liên quan.

Quyền sửa mã không đồng nghĩa với quyền triển khai, thay secret, ghi dữ liệu thực hoặc xóa tài nguyên. Chỉ thực hiện tác động vận hành được giao và đáp ứng điều kiện an toàn tương ứng.

Giữ thông báo bản quyền, giấy phép, nguồn và ghi công của thành phần được phép dùng lại. Xác nhận quyền phân phối trước khi lấy dữ liệu hoặc code từ nguồn khác, nhất là khi chuyển từ kho riêng tư sang kho công khai. Tuyệt đối không commit env thật, khóa truy cập, backup, database, cache hoặc log nhạy cảm. Git ignore, Docker context và gói phân phối là các tập khác nhau; kiểm tra từng tập khi được tạo.

## Kiểm chứng tương ứng với loại thay đổi

| Thay đổi | Kiểm tra |
|---|---|
| Chỉ tài liệu | Nội dung, link, cấu trúc Markdown, ví dụ so với mã nguồn nếu đã có. |
| Nghiệp vụ hoặc service | Unit test, ca sai quyền/đầu vào/trạng thái và hồi quy. |
| Schema hoặc migration | Hợp đồng API, migration trên DB thử nghiệm, dữ liệu cũ, constraint và quyền. |
| Tích hợp adapter | Kiểm thử công nghệ/phiên bản thật khi có môi trường; fake chỉ chứng minh phần điều phối. |
| Script | Cú pháp, option, argv, exit code, dry-run, lỗi, thao tác lặp lại, môi trường cô lập. |
| Build hoặc hạ tầng | Build, cấu hình thật, health, kiểm thử phạm vi được giao; ghi rõ nền tảng chưa chạy. |

Không yêu cầu chạy toàn bộ test hệ thống cho sửa tài liệu hoặc một lỗi nhỏ nếu không có rủi ro liên quan. Không dùng dữ liệu cần giữ để thử lệnh phá hủy. Không sửa guard bảo mật để test vượt qua.

[Điều hướng tài liệu](../NAVIGATION.md)
