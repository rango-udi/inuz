[Điều hướng tài liệu](../NAVIGATION.md)

# Quản lý bản ghi cập nhật phiên bản

Các bản ghi được tổ chức theo loại cập nhật, có phiên bản và thời điểm ghi nhận. Khi thay đổi làm phát sinh quy tắc hoặc hợp đồng có hiệu lực, cập nhật tài liệu nền tảng theo [nguyên tắc biên soạn và bảo trì](DOCUMENTATION_GUIDE.md); bản ghi giữ lý do, kết quả và bằng chứng của lần cập nhật.

## Phân loại

| Loại bản ghi cập nhật | Mục đích |
|---|---|
| `plans/` | Phạm vi dự kiến, lý do, phương án, giai đoạn, rủi ro, tiêu chí chuyển tiếp, quyết định còn mở. |
| `checklists/` | Danh sách việc gắn với yêu cầu, tiêu chí kiểm, trạng thái, bằng chứng và lịch sử hoàn thành. |
| `notes/` | Ghi chú hoặc quyết định có thời điểm; quy tắc có hiệu lực được chuyển vào tài liệu nền tảng. |
| `updates/` | Thay đổi đã thực hiện, hành vi trước và sau, tác động, lý do lựa chọn, tương thích và kiểm chứng. |
| `errors/` | Điều kiện tái hiện, dấu hiệu, ảnh hưởng, chẩn đoán, giả thuyết, trạng thái xử lý. |
| `reports/` | Tổng hợp và đánh giá giai đoạn có tác động đáng kể, liên kết các bản ghi nguồn, rủi ro, kết luận và khuyến nghị. |
| `releases/` | Bản phát hành phần mềm thực sự có căn cứ, phạm vi thay đổi, tương thích, cách nâng cấp/phục hồi và giới hạn. |

Đặt bản ghi trong `documents/records/<type>/`. Danh mục [Bản ghi cập nhật phiên bản](records/INDEX.md) liên kết các nhóm có nội dung. Mỗi loại có tệp `INDEX.md` dẫn tới các bản ghi của loại đó; tạo thư mục khi có nhu cầu. Bản ghi lịch sử giữ nguyên tên, ngày, nội dung và đường dẫn, trừ trường hợp di chuyển được chủ dự án chấp thuận theo [quy tắc bảo toàn lịch sử](#tính-bất-biến-và-đính-chính).

## Tên tệp, thời điểm và phiên bản

Tên tệp mới dùng dạng:

```text
<A>.<B>.<C>.<D>_ddmmyyyy_<english-slug>.md
```

Áp dụng đầy đủ ý nghĩa của bốn thành phần `A.B.C.D`, điều kiện lựa chọn cấp và cách tăng số trong [Quy tắc phiên bản](VERSIONING.md). Mỗi chuỗi bản ghi cùng chủ đề có phiên bản độc lập với phiên bản phần mềm, thư viện phụ thuộc, dữ liệu và migration. Phần tên tiếng Anh chữ thường, phân cách dấu gạch ngang; ngày trong tên tệp phải khớp ngày ghi trong bản ghi.

Mỗi bản ghi có thời điểm cập nhật dạng `hh:mm:ss dd/mm/yyyy UTC+07:00` (24 giờ), số phiên bản, mục tiêu, lý do, phạm vi, nội dung, đánh giá, kết quả, bằng chứng, phần chưa hoàn thành hoặc không áp dụng. Bản cũ thiếu giờ được giữ nguyên, không tự tạo thời điểm lịch sử.

## Nội dung theo loại

Bản cập nhật có các phần: **Nội dung cập nhật**, **Lý do và nguyên nhân**, **Hướng cập nhật và lý do lựa chọn**, **Kiểm chứng và giới hạn**. Mô tả trước/sau, file, API, schema, script hoặc cấu hình bị ảnh hưởng; ghi tương thích, cách áp dụng và phục hồi nếu có. Chẩn đoán đã xác định cần căn cứ; giả thuyết ghi rõ. Khi kiểm chứng, ghi lệnh đã chạy, commit được kiểm tra, môi trường, kết quả đạt hoặc không đạt, những kiểm tra chưa chạy hoặc bị bỏ qua cùng lý do. Không gọi build, mock hoặc kiểm tra cú pháp là nghiệm thu tích hợp.

Checklist dẫn tới yêu cầu hoặc kế hoạch gốc, gồm cách sử dụng, công việc, tiêu chí hoàn thành, và lịch sử hoàn thành. Mỗi mục đã hoàn thành phải có bằng chứng đủ phạm vi; mục dừng do phụ thuộc vẫn còn mở. Checklist không tăng phiên bản bản cập nhật nếu chỉ ghi công việc của cùng đợt. Không đưa checklist theo phiên vào hướng dẫn ổn định. 

Report tổng hợp các update liên quan theo phạm vi, phân tích tác động, đánh đổi và rủi ro, kiểm chứng và giới hạn, kết luận và khuyến nghị. Chỉ lập khi có nhu cầu tổng hợp đáng kể, nhịp rà soát 30 bản cập nhật có thể áp dụng cho chuỗi dài; không tự lập báo cáo chỉ vì đủ số lượng. Report ngoài nhịp ghi rõ lý do; phiên bản báo cáo không tự chứng minh ổn định.

Release chỉ dành cho phần mềm được xác nhận phát hành. Ghi phiên bản phần mềm, revision, trạng thái phát hành, phạm vi, tương thích, nâng cấp/phục hồi, kiểm chứng, giới hạn và căn cứ ổn định. Liên kết update/report nguồn. Không tạo bản ghi phát hành cho kế hoạch, bản nháp, kết quả xây dựng hoặc kết quả kiểm thử bằng thành phần mô phỏng.

## Tính bất biến và đính chính

Sau khi hợp nhất vào main, giữ nguyên tên, nội dung, ngày, phiên bản, trạng thái, liên kết và bằng chứng của từng bản ghi. Thông tin mới hoặc đính chính được ghi trong bản ghi mới, dẫn đến bản trước và giải thích thay đổi. Khi đường dẫn tài liệu nền tảng thay đổi, giữ trang tương thích ở vị trí cũ nếu một bản ghi lịch sử tham chiếu đến. Chỉ cập nhật danh mục, không chỉnh sửa bằng chứng lịch sử.

Khi chủ dự án chấp thuận việc hợp nhất hoặc loại bỏ một vị trí lưu trữ dư thừa, có thể di chuyển bản ghi và sửa những liên kết tương đối bị ảnh hưởng nếu cần để người đọc tiếp tục tra cứu. Giữ nguyên tên tệp, phiên bản, thời điểm, nội dung và bằng chứng; không viết lại lịch sử commit. Bản ghi mới phải nêu đường dẫn trước và sau, những liên kết đã sửa, Git blob SHA trước và sau, cùng liên kết đến commit chứa bản gốc. Không áp dụng ngoại lệ này cho việc chỉnh sửa nội dung lịch sử thông thường. Tag và GitHub Release đã công bố giữ nguyên; phát hành sửa sai dùng phiên bản kế tiếp.

Khi rà soát thay đổi, đối chiếu bản ghi cũ với revision trước để xác nhận không bị sửa hoặc xóa. Đăng ký Git blob SHA của mọi bản ghi trong `.github/documentation/record-integrity.json` và đường dẫn tương thích trong `.github/documentation/legacy-paths.json`. Trong các cập nhật thông thường, chỉ thêm mục mới, không đổi hoặc xóa dấu vân tay cũ. Với lần di chuyển được chấp thuận như trên, thay đường dẫn và dấu vân tay của bản ghi bị ảnh hưởng trong danh sách kiểm tra; giữ dấu vân tay gốc trong bản ghi cập nhật mới. Đối chiếu danh sách với cây Git trước khi hợp nhất. Khi xây dựng công cụ kiểm tra tự động, công cụ phải từ chối việc sửa hoặc xóa bản ghi đã đăng ký nếu không có ngoại lệ được chấp thuận và ghi nhận. Không yêu cầu người đọc cài công cụ quản trị chỉ để tra cứu tài liệu.

[Điều hướng tài liệu](../NAVIGATION.md)
