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

Đặt bản ghi trong `documents/records/<type>/`. Danh mục [Bản ghi cập nhật phiên bản](records/INDEX.md) liên kết các nhóm có nội dung. Mỗi loại có tệp `INDEX.md` dẫn tới các bản ghi của loại đó; tạo thư mục khi có nhu cầu. Bản ghi lịch sử đã có trước quy ước được giữ đúng vị trí, tên, ngày và nội dung.

## Tên tệp, thời điểm và phiên bản

Tên tệp mới dùng dạng:

```text
<A>.<B>.<C>.<D>_ddmmyyyy_<english-slug>.md
```

Bốn thành phần `A.B.C.D` sử dụng đầy đủ ý nghĩa và cách tăng số tại [Quy tắc phiên bản](VERSIONING.md): A — major rework / announcement release; B — major release / major update / new feature; C — QoL / regular update; D — minor fix / hot fix. Mỗi chuỗi bản ghi cùng chủ đề tăng độc lập, không đồng nhất với phiên bản phần mềm, dependency, dữ liệu hoặc migration. Phần tên tiếng Anh chữ thường, phân cách dấu gạch ngang; ngày phải khớp metadata.

Mỗi bản ghi có thời điểm cập nhật dạng `hh:mm:ss dd/mm/yyyy UTC+07:00` (24 giờ), số phiên bản, mục tiêu, lý do, phạm vi, nội dung, đánh giá, kết quả, bằng chứng, phần chưa hoàn thành hoặc không áp dụng. Bản cũ thiếu giờ được giữ nguyên, không tự tạo thời điểm lịch sử.

## Nội dung theo loại

Bản cập nhật có các phần: **Nội dung cập nhật**, **Lý do và nguyên nhân**, **Hướng cập nhật và lý do lựa chọn**, **Kiểm chứng và giới hạn**. Mô tả trước/sau, file, API, schema, script hoặc cấu hình bị ảnh hưởng; ghi tương thích, cách áp dụng và phục hồi nếu có. Chẩn đoán đã xác định cần căn cứ; giả thuyết ghi rõ. Kiểm chứng ghi lệnh, revision, môi trường, pass/fail/skip, phần chưa chạy và lý do. Không gọi build, mock hoặc kiểm tra cú pháp là nghiệm thu tích hợp.

Checklist dẫn tới yêu cầu hoặc kế hoạch gốc, gồm cách sử dụng, công việc, tiêu chí hoàn thành, và lịch sử hoàn thành. Mỗi mục đã hoàn thành phải có bằng chứng đủ phạm vi; mục dừng do phụ thuộc vẫn còn mở. Checklist không tăng phiên bản bản cập nhật nếu chỉ ghi công việc của cùng đợt. Không đưa checklist theo phiên vào hướng dẫn ổn định. 

Report tổng hợp các update liên quan theo phạm vi, phân tích tác động, đánh đổi và rủi ro, kiểm chứng và giới hạn, kết luận và khuyến nghị. Chỉ lập khi có nhu cầu tổng hợp đáng kể, nhịp rà soát 30 bản cập nhật có thể áp dụng cho chuỗi dài; không tự lập báo cáo chỉ vì đủ số lượng. Report ngoài nhịp ghi rõ lý do; phiên bản báo cáo không tự chứng minh ổn định.

Release chỉ dành cho phần mềm được xác nhận phát hành. Ghi phiên bản phần mềm, revision, trạng thái phát hành, phạm vi, tương thích, nâng cấp/phục hồi, kiểm chứng, giới hạn và căn cứ ổn định. Liên kết update/report nguồn. Không tạo release để mô tả kế hoạch, draft, build hoặc mock test.

## Tính bất biến và đính chính

Sau khi hợp nhất vào main, giữ nguyên tên, nội dung, ngày, phiên bản, trạng thái, liên kết và bằng chứng của từng bản ghi. Thông tin mới hoặc đính chính được ghi trong bản ghi mới, dẫn đến bản trước và giải thích thay đổi. Khi đường dẫn tài liệu nền tảng thay đổi, giữ trang tương thích ở vị trí cũ nếu một bản ghi lịch sử tham chiếu đến. Chỉ cập nhật danh mục, không chỉnh sửa bằng chứng lịch sử. Tag và GitHub Release đã công bố giữ nguyên; phát hành sửa sai dùng phiên bản kế tiếp.

Khi rà soát thay đổi, đối chiếu bản ghi cũ với revision trước để xác nhận không bị sửa hoặc xóa. Đăng ký Git blob SHA của mọi bản ghi trong `.github/documentation/record-integrity.json` và đường dẫn tương thích trong `.github/documentation/legacy-paths.json`. Chỉ bổ sung mục mới, không đổi hoặc xóa dấu vân tay cũ. Kiểm tra manifest với cây Git trước khi hợp nhất; khi tích hợp validator, validator phải từ chối thay đổi hoặc xóa bản ghi đã đăng ký. Không yêu cầu người đọc cài công cụ quản trị chỉ để tra cứu tài liệu.

[Điều hướng tài liệu](../NAVIGATION.md)
