[Điều hướng tài liệu](../INDEX.md)

# Quản lý bản ghi cập nhật phiên bản

Các bản ghi được tổ chức theo loại cập nhật, có phiên bản và thời điểm ghi nhận. Khi thay đổi làm phát sinh quy tắc hoặc hợp đồng có hiệu lực, cập nhật tài liệu nền tảng theo [nguyên tắc biên soạn và bảo trì](DOCUMENTATION_GUIDE.md); bản ghi giữ lý do, kết quả và bằng chứng của lần cập nhật.

## Phân loại

| Loại bản ghi cập nhật | Mục đích |
|---|---|
| `plans/` | Mục tiêu và phạm vi dự kiến, lý do, phương án, từng giai đoạn, rủi ro, điều kiện chuyển sang giai đoạn tiếp theo và quyết định còn mở. |
| `checklists/` | Danh sách việc gắn với yêu cầu, tiêu chí kiểm, trạng thái, bằng chứng và lịch sử hoàn thành. |
| `notes/` | Ghi chú hoặc quyết định có thời điểm; quy tắc có hiệu lực được chuyển vào tài liệu nền tảng. |
| `updates/` | Thay đổi đã thực hiện, hành vi trước và sau, tác động, lý do lựa chọn, tương thích và kiểm chứng. |
| `errors/` | Điều kiện tái hiện, dấu hiệu, ảnh hưởng, chẩn đoán, giả thuyết, trạng thái xử lý. |
| `reports/` | Tổng hợp và đánh giá giai đoạn có tác động đáng kể, liên kết các bản ghi nguồn, rủi ro, kết luận và khuyến nghị. |
| `releases/` | Bản phát hành phần mềm thực sự có căn cứ, phạm vi thay đổi, tương thích, cách nâng cấp/phục hồi và giới hạn. |

Đặt bản ghi trong `documents/records/<type>/`. Danh mục [Bản ghi cập nhật phiên bản](../records/INDEX.md) liên kết các nhóm có nội dung. Mỗi loại có tệp `INDEX.md` dẫn tới các bản ghi của loại đó; tạo thư mục khi có nhu cầu. Bản ghi lịch sử giữ nguyên tên, ngày, nội dung và đường dẫn, trừ các ngoại lệ được chủ dự án chấp thuận theo [quy tắc bảo toàn lịch sử](#tính-bất-biến-và-đính-chính).

## Tên tệp, thời điểm và phiên bản

Tên tệp mới dùng dạng:

```text
<no>_<A>.<B>.<C>.<D>_ddmmyyyy_<english-slug>.md
```

`<no>` là số thứ tự của đợt cập nhật, ghép với phần phiên bản thành `no._A.B.C.D`, ví dụ `23_0.3.3.0`. Số 1–9 phải ghi `01`–`09` trong tên tệp, thông tin phiên bản và danh mục; các tài liệu cùng đợt dùng cùng cách viết này. Áp dụng đầy đủ [quy tắc số thứ tự](../development/VERSIONING.md#số-thứ-tự-của-tài-liệu-phiên-bản), ý nghĩa bốn thành phần `A.B.C.D`, điều kiện lựa chọn cấp và cách tăng số trong [Quy tắc phiên bản](../development/VERSIONING.md). Định danh tài liệu được quản lý độc lập với phiên bản phần mềm, thư viện phụ thuộc, dữ liệu và migration. Các loại bản ghi khác dùng cùng số thứ tự và phiên bản của bản cập nhật liên quan. Phần tên tiếng Anh chữ thường, phân cách dấu gạch ngang; ngày trong tên tệp phải khớp ngày ghi trong bản ghi.

Mỗi bản ghi có thời điểm cập nhật dạng `hh:mm:ss dd/mm/yyyy UTC+07:00` (24 giờ), cặp số thứ tự và phiên bản đầy đủ, loại bản ghi thể hiện qua thư mục, trạng thái phù hợp với nội dung và mục đích. Ví dụ, phần thông tin ghi `Phiên bản bản cập nhật: 23_0.3.3.0` hoặc `Phiên bản: 23_0.3.3.0`. Ghi rõ các phần cần thiết:

- Mục tiêu, nguyên nhân hoặc lý do; căn cứ đã xác minh.
- Nội dung và phạm vi, bao gồm thành phần, tệp, môi trường, commit và phần nằm ngoài phạm vi khi có.
- Chẩn đoán hoặc đánh giá, tác động, rủi ro, phương án và giới hạn. Phân biệt dữ kiện với nhận định, giả thuyết hoặc công việc dự kiến.
- Kết quả, phạm vi đạt và chưa đạt, điều kiện cần đáp ứng.
- Bằng chứng kiểm chứng, như commit, lần chạy tự động, kết quả lệnh, kiểm thử hoặc tài liệu nguồn; không suy diễn từ kết quả chưa có.
- Phần còn lại, phụ thuộc, bước tiếp theo và tài liệu nền tảng liên quan. Ghi “Không áp dụng” hoặc “Không có” khi thực sự không cần, không bỏ thông tin khiến người đọc khó xác định phạm vi.

Không cần một tệp mẫu riêng nếu cấu trúc theo loại dưới đây đã đủ để sử dụng. Bản cũ thiếu giờ hoặc thông tin được giữ nguyên; không tự tạo thời điểm hoặc kết quả lịch sử.

### Phiên bản theo bản cập nhật

Bản cập nhật trong `updates/` là căn cứ xác định số thứ tự và phiên bản cho các loại bản ghi còn lại. Khi chọn định danh cho một đợt cập nhật, dùng cùng cặp `no._A.B.C.D` cho bản cập nhật và các kế hoạch, danh sách công việc, ghi chú, bản ghi lỗi, báo cáo hoặc bản ghi phát hành thuộc đợt đó. Không quản lý chuỗi số thứ tự hoặc phiên bản riêng cho từng loại, kể cả khi loại bản ghi đó chưa từng được tạo.

Ví dụ: bản cập nhật `09_0.1.5.0` và [kế hoạch xây dựng tương ứng](../records/plans/09_0.1.5.0_26122026_inuz-implementation-plan.md) cùng dùng định danh `09_0.1.5.0`. Nếu đợt cập nhật cần thêm một ghi chú hoặc danh sách công việc, các bản ghi đó tiếp tục dùng `09_0.1.5.0`; không tăng số chỉ vì có thêm bản ghi. Ngày và chủ đề trong tên tệp phản ánh thời điểm và nội dung của chính bản ghi. Có thể có nhiều bản ghi cùng loại và cùng định danh nếu chúng phục vụ các mục đích khác nhau; phân biệt bằng chủ đề trong tên tệp.

Mỗi bản ghi ngoài `updates/` ghi cặp số thứ tự và phiên bản trong phần thông tin và dẫn trực tiếp đến bản cập nhật cùng cặp khi bản cập nhật đã tồn tại. [Danh mục bản cập nhật](../records/updates/INDEX.md) tập hợp các liên kết tới bản ghi liên quan theo từng đợt; danh mục từng loại vẫn giúp tra cứu theo mục đích. Khi một bản ghi tổng hợp nhiều đợt, dùng cặp của bản cập nhật ghi nhận việc lập bản ghi đó và dẫn tới tất cả bản cập nhật nguồn; không ghép nhiều số vào tên tệp. Với bản ghi phát hành, ghi riêng phiên bản phần mềm thực sự được phát hành; định danh trong tên tệp vẫn theo bản cập nhật.

Nếu lập kế hoạch hoặc danh sách công việc trước khi thực hiện bản cập nhật, dùng cặp số thứ tự và phiên bản dự kiến đã xác định theo [Quy tắc phiên bản](../development/VERSIONING.md), ghi rõ đây là đợt dự kiến. Trước khi hợp nhất bản ghi đầu tiên của đợt, đối chiếu số lớn nhất đã cấp trong danh mục updates. Nếu bản cập nhật chưa tồn tại, thêm dòng mang cặp dự kiến vào danh mục, để dấu gạch ngang ở cột bản cập nhật và dẫn đến kế hoạch hoặc danh sách công việc ở cột liên quan. Cách này giữ một nơi cấp số mà không tạo bản cập nhật giả. Số đã cấp cho tài liệu công bố được giữ lại cả khi đợt dự kiến dừng; không đánh lại các đợt phía sau để lấp khoảng trống.

Khi bản cập nhật được lập, bổ sung liên kết hai chiều nếu các bản ghi còn là bản nháp; nếu kế hoạch đã hợp nhất, bổ sung liên kết tới kế hoạch trong danh mục và bản cập nhật mới mà không sửa kế hoạch cũ. Nếu bản ghi dự kiến đã được hợp nhất và phiên bản thực hiện thay đổi, giữ nguyên bản ghi trước; khi cần, lập bản ghi mới thuộc đợt thực hiện và liên kết để đối chiếu. Không ghi công việc dự kiến là kết quả đã thực hiện. Việc xác định phiên bản dự kiến không cho phép tự tăng thành phần A.

## Nội dung theo loại

Bản cập nhật có các phần: **Nội dung cập nhật**, **Lý do và nguyên nhân**, **Hướng cập nhật và lý do lựa chọn**, **Kiểm chứng và giới hạn**. Mô tả trước/sau, file, API, schema, script hoặc cấu hình bị ảnh hưởng; ghi tương thích, cách áp dụng và phục hồi nếu có. Chẩn đoán đã xác định cần căn cứ; giả thuyết ghi rõ. Khi kiểm chứng, ghi lệnh đã chạy, commit được kiểm tra, môi trường, kết quả đạt hoặc không đạt, những kiểm tra chưa chạy hoặc bị bỏ qua cùng lý do. Không gọi build, mock hoặc kiểm tra cú pháp là nghiệm thu tích hợp.

Danh sách công việc (checklist) dẫn tới yêu cầu hoặc kế hoạch gốc, gồm cách sử dụng, danh sách công việc và điều kiện hoàn thành từng mục, cùng lịch sử hoàn thành. Ghi rõ bản cập nhật hoặc kế hoạch mà danh sách đối chiếu. Mỗi mục đã hoàn thành phải có bằng chứng đủ phạm vi; mục dừng do phụ thuộc vẫn còn mở. Việc ghi danh sách công việc của cùng đợt không làm tăng phiên bản bản cập nhật thêm lần nữa. Không đưa danh sách theo đợt vào hướng dẫn ổn định.

Báo cáo tổng hợp các bản cập nhật liên quan theo phạm vi; có các phần **Phạm vi và tác động**, **Tổng hợp và đánh giá**, **Kiểm chứng và giới hạn**, **Kết luận và khuyến nghị**. Phân tích đánh đổi, rủi ro còn lại và dẫn liên kết tới các bản cập nhật nguồn, gồm phiên bản cuối trong phạm vi báo cáo. Chỉ lập khi có nhu cầu tổng hợp đáng kể, nhịp rà soát 30 bản cập nhật có thể áp dụng cho chuỗi dài; không tự lập báo cáo chỉ vì đủ số lượng. Báo cáo ngoài nhịp ghi rõ lý do cần tổng hợp và phạm vi ảnh hưởng; phiên bản báo cáo không tự chứng minh ổn định.

Bản ghi phát hành chỉ dành cho phần mềm được xác nhận phát hành. Ghi phiên bản phần mềm, commit, ngày, trạng thái phát hành và căn cứ xác nhận. Các phần gồm **Phạm vi phát hành**, **Thay đổi và tương thích**, **Nâng cấp và khôi phục**, **Kiểm chứng và giới hạn**, **Xác nhận ổn định** nếu công bố ổn định. Liên kết bản cập nhật hoặc báo cáo nguồn, nêu thay đổi cấu trúc dữ liệu, thư viện phụ thuộc và vấn đề còn biết. Không tạo bản ghi phát hành cho kế hoạch, bản nháp, kết quả xây dựng hoặc kết quả kiểm thử bằng thành phần mô phỏng.

Kế hoạch mô tả lựa chọn, điều kiện chuyển tiếp và quyết định chưa chốt; ghi chú có thời điểm lưu nhận định và quyết định, nhưng quy tắc có hiệu lực phải được đưa vào tài liệu nền tảng. Nếu kế hoạch mới thay thế kế hoạch cũ, ghi phạm vi thay thế trong bản mới, cập nhật danh mục để người đọc nhận biết kế hoạch hiện hành, không sửa bản kế hoạch trước đó. Với lỗi, ghi điều kiện tái hiện, triệu chứng, ảnh hưởng, nguyên nhân đã kiểm chứng hoặc giả thuyết và tình trạng xử lý.

## Tính bất biến và đính chính

Sau khi hợp nhất vào main, giữ nguyên tên, nội dung, ngày, phiên bản, trạng thái, liên kết và bằng chứng của từng bản ghi, trừ các ngoại lệ được quy định dưới đây. Thông tin mới hoặc đính chính được ghi trong bản ghi mới, dẫn đến bản trước và giải thích thay đổi. Trong cập nhật thông thường, chỉ cập nhật danh mục, không chỉnh sửa bằng chứng lịch sử.

Khi chủ dự án chấp thuận tổ chức lại bộ tài liệu hoặc loại bỏ bản toàn văn dư thừa, có thể sửa đích liên kết nội bộ trong bản ghi để trỏ tới trang và neo mới. Chỉ sửa đích liên kết bị ảnh hưởng; giữ nguyên nhãn trích dẫn, lời mô tả, ngày, phiên bản, quyết định, kết quả và các URL dẫn tới commit cố định. Bản cập nhật của đợt tổ chức lại ghi bảng đường dẫn trước/sau, Git blob SHA trước/sau của bản ghi có thay đổi và commit chứa bản gốc. Đối chiếu nội dung sau khi loại phần đích liên kết để xác nhận không có thay đổi khác. Không giữ số mục cũ hoặc yêu cầu tạo lại bản toàn văn chỉ để duy trì liên kết.

Khi chủ dự án chấp thuận việc hợp nhất hoặc loại bỏ một vị trí lưu trữ dư thừa, có thể di chuyển bản ghi và sửa những liên kết tương đối bị ảnh hưởng nếu cần để người đọc tiếp tục tra cứu. Giữ nguyên tên tệp, phiên bản, thời điểm, nội dung và bằng chứng; không viết lại lịch sử commit. Bản ghi mới phải nêu đường dẫn trước và sau, những liên kết đã sửa, Git blob SHA trước và sau, cùng liên kết đến commit chứa bản gốc. Không áp dụng ngoại lệ này cho việc chỉnh sửa nội dung lịch sử thông thường. Tag và GitHub Release đã công bố giữ nguyên; phát hành sửa sai dùng phiên bản kế tiếp.

Khi chủ dự án chấp thuận chuẩn hóa các bản ghi được lập theo chuỗi phiên bản riêng trước đây, có thể đổi thành phiên bản của bản cập nhật tương ứng. Chỉ sửa phiên bản trong tên tệp và phần thông tin, bổ sung liên kết tới bản cập nhật tương ứng và sửa các liên kết bị ảnh hưởng; giữ nguyên ngày, nội dung nghiệp vụ, quyết định, kết quả và bằng chứng. Ghi nhận đường dẫn, phiên bản, Git blob SHA trước và sau cùng commit chứa bản gốc trong bản cập nhật thực hiện việc chuẩn hóa. Đây là ngoại lệ chuyển đổi cách quản lý phiên bản, không phải cách sửa bản ghi định kỳ; không viết lại lịch sử commit.

Khi áp dụng hoặc chuẩn hóa cách viết số thứ tự cho tài liệu đã có theo quyết định của chủ dự án, xác định thứ tự từ các đợt trong danh mục updates rồi dùng cùng số cho mọi bản ghi của mỗi đợt. Chỉ thêm hoặc chuẩn hóa tiền tố trong tên tệp và phần thông tin phiên bản, sửa đích liên kết bị ảnh hưởng cùng nhãn trong các trang danh mục; giữ nguyên phần phiên bản gốc, ngày, diễn giải, quyết định, kết quả, trích dẫn và URL tới commit cố định. Việc đổi `1`–`9` thành `01`–`09` là chuẩn hóa cách viết, không cấp số mới. Tên phiên bản lịch sử có dạng khác, như `v0.1.0`, vẫn được giữ trong định danh có tiền tố; không suy diễn lại thành bốn thành phần. Bản ghi chuyển đổi nêu ánh xạ số, đường dẫn và Git blob SHA trước/sau, cùng commit chứa bản gốc. Đây là ngoại lệ cho lần chuyển đổi được chấp thuận; các đợt sau không được đánh lại số lịch sử.

Khi chủ dự án chấp thuận biên tập ngôn ngữ của các bản ghi đã hợp nhất, có thể sửa phần diễn giải trong đúng phạm vi được chỉ định. Giữ nguyên phiên bản, thời điểm, quyết định, thông số, kết quả, giới hạn, định danh kỹ thuật và nguồn bằng chứng. Mục tiêu là làm rõ nội dung đã ghi, không sửa lại sự kiện lịch sử hoặc bổ sung kết quả mới. Việc chấp thuận một đợt không tự áp dụng cho bản ghi khác hoặc đợt sau.

Bản cập nhật thực hiện đợt biên tập phải xác định các bản ghi được phép sửa, commit chứa bản gốc và Git blob SHA trước/sau. Nguyên văn dùng làm ví dụ phải có liên kết tới commit cố định và được giữ nguyên trong phần trích dẫn. Chỉ cập nhật dấu vân tay của những bản ghi thuộc ngoại lệ đã được chấp thuận; những bản ghi còn lại tiếp tục bất biến. Thông tin mới hoặc sửa sai dữ kiện vẫn phải được ghi trong bản ghi mới theo quy tắc đính chính.

Khi rà soát thay đổi, đối chiếu bản ghi cũ với commit trước để xác nhận không bị sửa hoặc xóa. Đăng ký Git blob SHA của mọi bản ghi trong `.github/documentation/record-integrity.json` và bảng đối chiếu đường dẫn đã chuyển hoặc bỏ trong `.github/documentation/legacy-paths.json`. Trong các cập nhật thông thường, chỉ thêm mục mới, không đổi hoặc xóa dấu vân tay cũ. Với lần di chuyển, sửa liên kết khi tổ chức lại, chuẩn hóa phiên bản, bổ sung số thứ tự hoặc biên tập ngôn ngữ được chấp thuận như trên, thay đường dẫn và dấu vân tay của bản ghi bị ảnh hưởng trong danh sách kiểm tra; giữ dấu vân tay gốc trong bản ghi cập nhật mới. Đối chiếu danh sách với cây Git trước khi hợp nhất. Khi xây dựng công cụ kiểm tra tự động, công cụ phải từ chối việc sửa hoặc xóa bản ghi đã đăng ký nếu không có ngoại lệ được chấp thuận và ghi nhận. Không yêu cầu người đọc cài công cụ quản trị chỉ để tra cứu tài liệu.

[Điều hướng tài liệu](../INDEX.md)
