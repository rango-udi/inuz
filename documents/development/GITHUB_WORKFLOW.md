[Điều hướng tài liệu](../INDEX.md)

# Quản lý công việc và thay đổi trên GitHub

Tài liệu quy định cách sử dụng issue, nhánh, commit và yêu cầu hợp nhất mã (pull request, viết tắt là PR) để theo dõi công việc của Inuz. Mỗi thay đổi cần có mục tiêu rõ ràng, phạm vi xác định và bằng chứng kiểm chứng phù hợp để có thể hiểu lại khi tra cứu lịch sử.

## Nguyên tắc chung

Áp dụng toàn bộ [nguyên tắc ngôn ngữ và cách diễn đạt](../writing/LANGUAGE_AND_WRITING.md), đối chiếu [các ví dụ biên tập](../writing/WRITING_EXAMPLES.md) và tuân thủ [nguyên tắc biên soạn](../writing/DOCUMENTATION_GUIDE.md) đối với mọi văn bản trên GitHub. Issue và PR có thể dùng tiếng Việt hoặc tiếng Anh theo mẫu được chọn; không cần điền hai bản cùng nội dung. Tên nhánh và toàn bộ thông báo commit tiếp tục dùng tiếng Anh. Giữ nguyên định danh kỹ thuật và nội dung trích dẫn cần đối chiếu.

Dự án hiện chưa có kế hoạch nhận đóng góp bên ngoài theo [Contributing](../../CONTRIBUTING.md). Mẫu biểu không phải lời mời nhận contributor; quy trình trong tài liệu áp dụng cho việc duy trì và những thay đổi được phép. Tra cứu [Code of Conduct](../../CODE_OF_CONDUCT.md) về ứng xử và báo cáo vi phạm.

Nội dung phải phục vụ việc hiểu vấn đề, thực hiện thay đổi hoặc đánh giá kết quả. Nêu đối tượng, điều kiện, hành vi và ảnh hưởng cụ thể. Những câu như “đã làm theo yêu cầu”, “đã đọc tài liệu”, “hoàn tất trao đổi” hoặc lời kể về quá trình giao tiếp với công cụ AI không mô tả thay đổi của dự án và không được dùng thay cho nội dung issue, PR hay commit. Bình luận mới cần bổ sung kết quả, bằng chứng, quyết định hoặc câu hỏi cụ thể có ảnh hưởng đến công việc.

Người đóng góp duy nhất của dự án là `rango-udi`. Không đặt điều kiện phải có người thứ hai phê duyệt để hoàn tất quy trình trong tài liệu này; `rango-udi` rà soát thay đổi và quyết định hợp nhất. Không thêm công cụ AI hoặc danh tính không thực sự đóng góp vào danh sách người đóng góp hay trường đồng tác giả của commit. Các thông báo giấy phép và ghi công của thành phần bên thứ ba vẫn được giữ theo [nguyên tắc bảo vệ nguồn](DEVELOPMENT_GUIDE.md#đóng-góp-review-và-bảo-vệ-nguồn).

## Chọn mẫu và ngôn ngữ

Hai mẫu PR được đặt trong `.github/PULL_REQUEST_TEMPLATE/`: [tiếng Việt](../../.github/PULL_REQUEST_TEMPLATE/pull_request_vi.md) và [tiếng Anh](../../.github/PULL_REQUEST_TEMPLATE/pull_request_en.md). Mở trang so sánh bằng liên kết [tạo PR tiếng Việt](https://github.com/rango-udi/inuz/compare?expand=1&template=pull_request_vi.md) hoặc [tạo PR tiếng Anh](https://github.com/rango-udi/inuz/compare?expand=1&template=pull_request_en.md), rồi chọn đúng nhánh trước khi gửi. Nếu đi từ một trang so sánh khác, giữ nguyên base/head và thêm tham số `template=pull_request_vi.md` hoặc `template=pull_request_en.md`; dùng `&` khi URL đã có tham số. Mô tả PR giữ một ngôn ngữ, ba phần tương đương về mục tiêu, phạm vi và kiểm chứng.

GitHub chọn nhiều mẫu PR qua tham số `template` theo [hướng dẫn chính thức](https://docs.github.com/en/communities/using-templates-to-encourage-useful-issues-and-pull-requests/creating-a-pull-request-template-for-your-repository). PR không có bảng chọn hoặc `config.yml` như issue; không dùng front matter `name`/`about` của issue cho mẫu PR. Repository không còn tệp mẫu PR mặc định bên ngoài thư mục, nên đường dẫn tạo PR không có tham số chọn mẫu sẽ không tự nạp bản tiếng Việt. Các liên kết trên chỉ hoạt động khi mẫu đã có trên nhánh mặc định.

Trang [tạo issue](https://github.com/rango-udi/inuz/issues/new/choose) có báo lỗi và đề xuất tài liệu/thiết kế, mỗi loại gồm tiếng Việt và tiếng Anh. Không gắn nhãn hoặc người nhận chưa được cấu hình. Issue trống vẫn được phép cho vấn đề không thuộc mẫu; nội dung phải có mục tiêu, căn cứ và phạm vi. Không đăng bí mật hoặc chứng cứ riêng tư; dự án hiện chưa hỗ trợ bảo mật và chưa tiếp nhận báo cáo lỗ hổng theo [Security policy](../../SECURITY.md). Báo cáo vi phạm ứng xử theo Code of Conduct.

## Chọn cách theo dõi công việc

| Tình huống | Cách thực hiện |
|---|---|
| Sửa đổi nhỏ, mục tiêu đã rõ và có thể hoàn thành trong một PR | Mô tả trực tiếp trong PR; không bắt buộc tạo issue trước. |
| Lỗi cần điều tra, đề xuất cần quyết định hoặc công việc qua nhiều đợt | Tạo issue để giữ mô tả vấn đề, điều kiện hoàn thành và phần còn mở; liên kết các PR thực hiện. |
| Phạm vi lớn gồm nhiều kết quả có thể kiểm chứng độc lập | Chia thành các công việc có mục tiêu và điều kiện hoàn thành cụ thể; giữ liên kết tới công việc tổng hợp. |
| Thay đổi cần giữ lý do, kết quả và bằng chứng theo phiên bản | Lập bản ghi theo [quy tắc quản lý bản ghi](../writing/RECORDS_GUIDE.md), dẫn tới bản ghi từ issue hoặc PR. |

Không bắt buộc dùng GitHub Projects, milestone, nhãn hoặc nhiều mẫu biểu cho mọi công việc. Chỉ bổ sung khi chúng giúp lọc, sắp xếp hoặc theo dõi phụ thuộc thực tế. Không sao chép toàn bộ cùng một nội dung vào issue, PR và bản ghi: issue giữ vấn đề và tiến độ, PR giải thích thay đổi được đề nghị hợp nhất, bản ghi giữ kết quả theo phiên bản. Mỗi nơi phải có đủ thông tin để hiểu mục đích và liên kết trực tiếp tới phần chi tiết.

## Nội dung issue

Tiêu đề nêu vấn đề hoặc kết quả cần đạt, chẳng hạn “Từ chối khởi động khi thiếu cấu hình cổng API”. Tránh tiêu đề chỉ có “Sửa lỗi”, “Cập nhật” hoặc “Công việc mới”.

Phần mô tả cần làm rõ các nội dung sau. Có thể dùng vài đoạn văn cho việc nhỏ và dùng các mục khi nội dung dài hơn.

| Nội dung | Thông tin cần có |
|---|---|
| Vấn đề và căn cứ | Hành vi hiện tại, điều kiện xuất hiện, ảnh hưởng và nguồn đối chiếu. Với lỗi, ghi bước tái hiện, kết quả thực tế, kết quả mong đợi, revision và môi trường nếu đã xác định. |
| Mục tiêu | Kết quả cụ thể cần đạt và cách nhận biết kết quả. Ví dụ: khi thiếu `INUZ_API_PORT`, chương trình từ chối khởi động và báo đúng biến còn thiếu. |
| Phạm vi | Thành phần, tài liệu, dữ liệu, API hoặc cấu hình cần xem xét; ghi giới hạn khi có nguy cơ hiểu phạm vi rộng hơn. |
| Điều kiện hoàn thành | Các kết quả cần kiểm tra; phân biệt việc thực hiện xong với việc còn chờ quyết định, môi trường hoặc kiểm chứng. |
| Liên kết và thời gian | PR, bản ghi, issue phụ thuộc và mốc dự kiến nếu công việc có hạn. Không tự đặt thời hạn khi chưa có căn cứ. |

Khi có thêm thông tin, cập nhật mô tả hiện hành và ghi bình luận nếu mục tiêu, phạm vi hoặc quyết định thay đổi đáng kể. Giữ được lý do thay đổi; không xóa bằng chứng lỗi chỉ vì đã sửa. Với việc đang bị chặn, nêu điều kiện còn thiếu và phần công việc phụ thuộc vào điều kiện đó. Chỉ đóng issue khi điều kiện hoàn thành đã đạt, hoặc ghi rõ lý do dừng, trùng lặp hay thay thế và dẫn tới công việc tiếp tục nếu có.

## Nhánh và commit

Mỗi nhánh phục vụ một mục tiêu hoặc một nhóm thay đổi cần đi cùng nhau. Tên nhánh bằng tiếng Anh, ngắn gọn và mô tả công việc, ví dụ `docs/github-workflow`. Không gộp sửa lỗi, định dạng toàn dự án và bổ sung chức năng độc lập vào cùng một PR chỉ vì chúng được thực hiện gần nhau.

Thông báo commit theo Conventional Commits:

```text
<type>[(scope)][!]: <description>
```

`type` xác định loại thay đổi, chẳng hạn `docs` cho tài liệu, `fix` cho sửa lỗi, `feat` cho chức năng mới, `test` cho kiểm thử, `build` cho cấu hình xây dựng và `ci` cho quy trình tích hợp liên tục. `scope` là phạm vi giúp tìm kiếm khi cần, như `graphql` hoặc `github`; có thể bỏ khi không bổ sung thông tin. `description` dùng động từ tiếng Anh để mô tả kết quả thay đổi, chẳng hạn:

```text
docs(github): define issue and pull request guidelines
```

Một commit cần thể hiện thay đổi có thể hiểu và rà soát được. Tiêu đề phải khớp nội dung cuối cùng; tránh `update files`, `fix stuff` hoặc ghi lời trao đổi với người quản lý. Không cần liệt kê mọi tệp trong tiêu đề hay viết phần thân cho sửa đổi đã rõ từ tiêu đề. Khi cần phần thân, giải thích nguyên nhân, hành vi trước và sau, ảnh hưởng hoặc giới hạn có ích cho người đọc lịch sử. Liên kết issue bằng số hoặc URL thực sự tồn tại; không tạo số tham chiếu giả.

Dùng dấu `!` hoặc phần `BREAKING CHANGE:` khi thay đổi phá vỡ hợp đồng đã có, kèm mô tả ảnh hưởng và cách chuyển đổi trong phần thân. Loại commit không tự xác định phiên bản Inuz: chọn phiên bản theo [quy tắc phiên bản](VERSIONING.md), không suy ra từ số commit hoặc tự tăng thành phần A.

Kiểm tra phần thay đổi được đưa vào commit, gồm tệp mới, để loại bí mật, kết quả sinh không cần lưu và sửa đổi ngoài mục tiêu. Giữ nguyên lịch sử bản ghi đã hợp nhất theo [quy tắc tính bất biến](../writing/RECORDS_GUIDE.md#tính-bất-biến-và-đính-chính). Không ghi đè lịch sử đã chia sẻ hoặc thay danh tính tác giả để chuẩn hóa hình thức commit.

## Nội dung và cấu trúc PR

Tiêu đề PR nêu thay đổi cụ thể và có thể hiểu mà không đọc cuộc trao đổi trước đó, ví dụ “Quy định cách quản lý issue, PR và commit”. Tiêu đề và mô tả phải được sửa theo phạm vi cuối cùng nếu nội dung thay đổi trong quá trình thực hiện.

PR thường chỉ cần ba phần dưới đây. Với thay đổi nhỏ, mỗi phần có thể là một đoạn ngắn; chỉ thêm mục khi có thông tin cần rà soát độc lập.

| Phần | Nội dung |
|---|---|
| Mục tiêu | Vấn đề được giải quyết, kết quả cần đạt và issue nguồn nếu có. Nêu mục tiêu trực tiếp, không chỉ dẫn lại yêu cầu. |
| Nội dung và phạm vi ảnh hưởng | Hành vi trước và sau; thành phần, dữ liệu, API, cấu hình hoặc tài liệu bị ảnh hưởng. Ghi phiên bản và liên kết bản cập nhật khi đã xác định. Với thay đổi có rủi ro, nêu điều kiện áp dụng, tương thích và cách phục hồi. |
| Kiểm chứng và giới hạn | Lệnh hoặc bước kiểm tra đã thực hiện, kết quả, revision hoặc lần chạy khi cần đối chiếu, môi trường và phần chưa kiểm chứng cùng lý do. Chỉ nêu kiểm tra phù hợp với thay đổi. |

Không thay phần kiểm chứng bằng câu “đã kiểm tra” hoặc danh sách lệnh chưa chạy. Phân biệt kết quả đạt, không đạt, bỏ qua và chưa thực hiện. Với thay đổi chỉ có tài liệu, đọc lại nội dung và kiểm tra liên kết, cấu trúc, ví dụ cùng bản ghi lịch sử; không cần chạy toàn bộ kiểm thử ứng dụng. Các loại thay đổi khác áp dụng [kiểm chứng theo loại thay đổi](DEVELOPMENT_GUIDE.md#kiểm-chứng-tương-ứng-với-loại-thay-đổi).

Ví dụ sau minh họa cấu trúc mô tả cho thay đổi tài liệu về cổng. Đây không phải kết quả kiểm chứng của một PR đã thực hiện:

```markdown
## Mục tiêu

Làm rõ cách kiểm tra cổng API để người phát triển phân biệt cổng
tiếp nhận kết nối trong container với cổng công bố trên máy chủ.

## Nội dung và phạm vi ảnh hưởng

Bổ sung điều kiện kiểm tra hai loại cổng trong tài liệu vận hành.
Hợp đồng CLI dẫn tới quy tắc này và mô tả lỗi cần trả về khi cổng sai.
Thay đổi chỉ thuộc tài liệu; mã xử lý cổng chưa được sửa trong PR này.

## Kiểm chứng và giới hạn

Chưa kiểm chứng. Cần đối chiếu hai tài liệu, kiểm tra liên kết và
chạy git diff --check trước khi đề nghị hợp nhất.
```

Khi dùng cấu trúc trên cho PR thực tế, thay phần kiểm chứng bằng kết quả đã chạy và dẫn tới bản cập nhật thực sự có. Không sao chép ví dụ thành tuyên bố hoàn thành. Không bắt buộc có ảnh chụp cho sửa đổi không ảnh hưởng giao diện hoặc có checklist dài cho thay đổi nhỏ.

## Bản cập nhật và thời gian

Phiên bản trong PR phải ghi rõ là phiên bản bản cập nhật hay phiên bản phần mềm. Liên kết tới [bản cập nhật](../records/updates/INDEX.md) để tra cứu lý do, kết quả và bằng chứng; không chép lại toàn bộ bản ghi. PR không phải bản phát hành phần mềm. Nếu nhiều PR cùng thực hiện một đợt cập nhật, nêu phần công việc của từng PR và dùng các liên kết để xác định kết quả còn thiếu; không sửa bản ghi đã hợp nhất để bổ sung kết quả mới.

Định danh tài liệu ghi đủ tiền tố số thứ tự theo [quy tắc phiên bản](VERSIONING.md#số-thứ-tự-của-tài-liệu-phiên-bản), ví dụ `23_0.3.3.0`; kế hoạch, ghi chú và bản ghi khác của cùng đợt dùng cùng cặp. Số PR và số commit không phải số thứ tự tài liệu. Phiên bản phần mềm vẫn ghi riêng dạng `A.B.C.D`.

GitHub lưu thời điểm tạo, cập nhật, đóng issue và hợp nhất PR; Git lưu thời điểm commit. Dùng các mốc đó để tra cứu thao tác đã xảy ra, không yêu cầu gõ lại chúng trong mỗi mô tả hoặc tiêu đề. Khi nêu thời gian kiểm chứng, thời hạn hay quyết định trong văn bản, ghi rõ đó là loại mốc nào; dùng `hh:mm:ss dd/mm/yyyy UTC+07:00` cho thời điểm, hoặc ngày kèm múi giờ khi chỉ xác định đến ngày. Mốc dự kiến phải được phân biệt với mốc hoàn thành. Bản ghi trong repository vẫn tuân thủ đầy đủ [quy tắc thời điểm của bản ghi](../writing/RECORDS_GUIDE.md#tên-tệp-thời-điểm-và-phiên-bản).

## Rà soát và hoàn tất

Trước khi hợp nhất, đọc toàn bộ phần thay đổi, đối chiếu mục tiêu với kết quả, kiểm tra bằng chứng và phần còn mở. Dùng PR nháp khi còn đang thực hiện; không ghi đã hoàn thành nếu còn thiếu kết quả bắt buộc. Với thay đổi có quyết định còn mở, ghi cụ thể quyết định và tác động của nó, thay vì để một lời nhắc chung không xác định được việc cần làm.

`rango-udi` chọn cách hợp nhất phù hợp với lịch sử cần giữ. Nếu gộp commit khi hợp nhất, thông báo commit cuối cùng vẫn phải bằng tiếng Anh và tuân theo quy tắc commit ở trên; tiêu đề PR tiếng Việt không được dùng nguyên trạng làm thông báo commit. Sau khi hợp nhất, liên kết kết quả với issue và chỉ đóng những công việc đã đáp ứng điều kiện hoàn thành. Chỉ dùng từ khóa tự đóng như `Closes` với issue thực sự được giải quyết trọn vẹn; công việc mới hoàn thành một phần dùng liên kết theo dõi.

Không cần mở PR hoặc lập bản cập nhật chỉ để thông báo đã đọc tài liệu hay đã tiếp nhận dự án. Khi có thay đổi thực tế, issue, PR, commit và bản ghi phải giúp người đọc xác định đã thay đổi điều gì, vì sao thay đổi và căn cứ nào xác nhận kết quả.

[Điều hướng tài liệu](../INDEX.md)
