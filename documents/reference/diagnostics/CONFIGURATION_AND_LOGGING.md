[Điều hướng tài liệu](../../INDEX.md)

# Mã cấu hình và bộ ghi nhật ký

Các mã thuộc [quy ước chẩn đoán](INDEX.md). Thông báo nguồn viết bằng tiếng Anh; cột xử lý hướng dẫn người phát triển hoặc vận hành. Dấu — ở cột mã thoát nghĩa là lỗi đi qua hợp đồng API, không phải mã thoát CLI.

## tools.settings

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-SETTINGS-E0001` | ERROR | Dòng sai cú pháp, khóa trùng hoặc có biểu thức thực thi hay nội suy | `Invalid settings syntax.` | Sửa dòng được chỉ rõ theo định dạng KEY=VALUE; giữ một khai báo cho mỗi khóa. | 3 |
| `INUZ-SETTINGS-E0002` | ERROR | Khóa không thuộc danh sách được hỗ trợ hoặc khóa ghi đè theo gói chưa được đăng ký | `Unknown settings key.` | Đối chiếu tệp mẫu và mã gói dùng trong tên biến; không bỏ qua khóa sai chính tả. | 3 |
| `INUZ-SETTINGS-E0003` | ERROR | Giá trị sai kiểu, tập giá trị hoặc phạm vi riêng của khóa | `Invalid settings value.` | Sửa khóa và đơn vị được báo theo chú thích tệp mẫu. | 3 |
| `INUZ-SETTINGS-E0004` | ERROR | Thao tác cần khóa, bí mật hoặc tài nguyên chưa được cấp | `Required setting is missing.` | Cấp giá trị cho đúng môi trường; không dùng mật khẩu rỗng hoặc giá trị ngầm. | 3 |
| `INUZ-SETTINGS-E0005` | ERROR | Đồng thời cấp bí mật trực tiếp và từ tệp | `Conflicting secret sources.` | Chọn đúng một nguồn và kiểm tra quyền đọc tệp bí mật. | 3 |
| `INUZ-SETTINGS-E0006` | ERROR | Phiên bản định dạng cấu hình chưa được hỗ trợ | `Unsupported settings schema.` | Chọn phiên bản phần mềm phù hợp hoặc quy trình chuyển đổi đã kiểm chứng. | 3 |
| `INUZ-SETTINGS-E0007` | ERROR | Tệp đổi sau kiểm tra hoặc trong lúc xác nhận thao tác | `Settings changed during the operation.` | Dừng thao tác, đọc lại cấu hình và xác nhận lại đúng phạm vi. | 5 |
| `INUZ-SETTINGS-E0008` | ERROR | Không thể tạo hoặc đọc tệp cấu hình an toàn | `Settings file is not accessible.` | Kiểm tra đường dẫn và quyền; giữ nguyên tệp đã có. | 3 |
| `INUZ-SETTINGS-W0001` | WARN | Có biến Inuz bị bỏ qua theo chính sách `deny` | `Environment override was ignored.` | Đặt giá trị trong tệp cấu hình hoặc chủ động chọn chính sách `allow`; chỉ báo tên biến. | 0 |
| `INUZ-SETTINGS-W0002` | WARN | Giá trị hiệu lực được thay bằng biến môi trường cho phép | `Environment override is active.` | Đối chiếu nguồn của khóa khi chạy `config show`; không in giá trị bí mật. | 0 |
| `INUZ-SETTINGS-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected settings failure.` | Tra `traceId` hoặc `runId` và nguyên nhân sau khi đã loại dữ liệu nhạy cảm; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | 1 |

## tools.logging

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-LOGGING-E0001` | ERROR | Không thể mở hoặc ghi tệp nhật ký | `Log file write failed.` | Kiểm tra quyền, đường dẫn và dung lượng đĩa; áp dụng chính sách xử lý lỗi đã chọn. | 3 |
| `INUZ-LOGGING-E0002` | ERROR | Không đủ dung lượng được cấp dù đã xóa các tệp cũ được phép | `Log storage budget is exhausted.` | Kiểm tra tệp còn hoạt động và hạn mức; không xóa tệp của tiến trình khác. | 3 |
| `INUZ-LOGGING-E0003` | ERROR | Bản ghi không thể giữ phần đầu và mã chẩn đoán trong giới hạn kích thước sự kiện | `Log event cannot fit the configured limits.` | Sửa giới hạn sự kiện và dự phòng; không chia hoặc cắt mất mã chẩn đoán. | 3 |
| `INUZ-LOGGING-E0004` | ERROR | Quan hệ giữa hạn mức dung lượng, ngưỡng, lịch hoặc múi giờ không hợp lệ | `Log policy is inconsistent.` | Kiểm tra cấu hình hiệu lực sau kế thừa, ngưỡng tối đa 95 và kích thước dự phòng. | 3 |
| `INUZ-LOGGING-E0005` | ERROR | Không lấy được khóa dùng để ghi hoặc thu hồi tệp, hoặc thông tin quyền sở hữu bị hỏng | `Log writer ownership check failed.` | Xác minh tiến trình sở hữu và thông tin quyền sở hữu trước khi phục hồi; không giành khóa. | 5 |
| `INUZ-LOGGING-E0006` | ERROR | Không có bộ thu cục bộ hoặc không kết nối được socket hợp lệ | `Local log collector is unavailable.` | Kiểm tra trạng thái bộ thu, quyền socket và danh tính môi trường; không mở bộ ghi thứ hai. | 3 |
| `INUZ-LOGGING-E0007` | ERROR | Quá hạn chờ xác nhận ghi từ bộ thu | `Log delivery acknowledgement timed out.` | Kiểm tra bộ thu và đĩa; giữ `eventId` khi gửi lại và áp dụng chính sách xử lý lỗi đã chọn. | 3 |
| `INUZ-LOGGING-W0001` | WARN | Nội dung thông báo hoặc chuỗi lời gọi hàm bị cắt ở giới hạn byte; phần đầu còn nguyên | `Log message was truncated.` | Tra `code` và `traceId`; tăng giới hạn hợp lệ nếu cần thêm bối cảnh đã làm sạch. | 0 |
| `INUZ-LOGGING-W0002` | WARN | Đồng hồ hệ thống lùi trong chế độ lịch | `Wall clock moved backwards.` | Kiểm tra đồng bộ giờ; không mở lại kỳ nhật ký đã đóng. | 0 |
| `INUZ-LOGGING-W0003` | WARN | Thành phần ghi nhật ký chưa được ánh xạ tới gói đã đăng ký | `Logger package is not registered.` | Bổ sung ánh xạ gói; sự kiện đang vào luồng `unclassified` cố định. | 0 |
| `INUZ-LOGGING-W0004` | WARN | Chính sách cho phép dùng `stderr` khi không ghi được tệp | `File logging fell back to stderr.` | Khôi phục việc ghi nhật ký ra tệp và theo dõi `stderr`; đầu ra này chưa chứng minh đã ghi được nhật ký trong tệp. | 0 |
| `INUZ-LOGGING-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected logging failure.` | Tra `traceId` hoặc `runId` và nguyên nhân sau khi đã loại dữ liệu nhạy cảm; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | 1 |

[Danh mục chẩn đoán](INDEX.md) · [Điều hướng tài liệu](../../INDEX.md)
