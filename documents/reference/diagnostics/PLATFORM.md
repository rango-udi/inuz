[Điều hướng tài liệu](../../INDEX.md)

# Mã các gói nền tảng và chức năng mẫu

Các mã thuộc [quy ước chẩn đoán](INDEX.md). Thông báo nguồn viết bằng tiếng Anh; cột xử lý hướng dẫn người phát triển hoặc vận hành. Dấu — ở cột mã thoát nghĩa là lỗi đi qua hợp đồng API, không phải mã thoát CLI.

## platform.core

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-CORE-E0001` | ERROR | Dữ liệu nghiệp vụ không thỏa ràng buộc có kiểu | `Business data validation failed.` | Sửa trường được phép công bố theo hợp đồng; không trả chi tiết dữ liệu khác. | — |
| `INUZ-CORE-E0002` | ERROR | Không kết nối được cơ sở dữ liệu nghiệp vụ | `Database connection failed.` | Kiểm tra địa chỉ, TLS, tài khoản ứng dụng và giới hạn nhóm kết nối. | — |
| `INUZ-CORE-E0003` | ERROR | Vi phạm ràng buộc dữ liệu không phải lỗi phạm vi tenant | `Data integrity constraint was violated.` | Đối chiếu ràng buộc duy nhất, khóa ngoại và dữ liệu đầu vào; không bỏ ràng buộc. | — |
| `INUZ-CORE-W0001` | WARN | Khóa lạc quan phát hiện dữ liệu đã bị đổi | `Concurrent update was detected.` | Đọc lại trạng thái và yêu cầu thao tác lại khi nghiệp vụ cho phép. | — |
| `INUZ-CORE-W0002` | WARN | Tài nguyên đã xóa mềm hoặc không được phép xuất hiện trong truy vấn | `Resource is not available.` | Trả phản hồi an toàn theo hợp đồng; không tiết lộ sự tồn tại cho người không có quyền. | — |
| `INUZ-CORE-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected core failure.` | Tra `traceId` hoặc `runId` và nguyên nhân sau khi đã loại dữ liệu nhạy cảm; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | — |

## platform.tenancy

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-TENANCY-E0001` | ERROR | Thiếu tenant đã xác thực cho thao tác yêu cầu tenant | `Tenant context is required.` | Xác định tenant từ nguồn được xác thực trước khi mở truy cập dữ liệu. | — |
| `INUZ-TENANCY-E0002` | ERROR | Các nguồn tenant mâu thuẫn | `Tenant identifiers do not match.` | Đối chiếu token và các nguồn nhận diện và từ chối yêu cầu mâu thuẫn. | — |
| `INUZ-TENANCY-E0003` | ERROR | Người gọi không phải thành viên hoặc không có quyền trong tenant | `Tenant access was denied.` | Xác minh tư cách thành viên; không trả dữ liệu tenant khác. | — |
| `INUZ-TENANCY-E0004` | ERROR | Không thiết lập được tenant trên đúng kết nối giao dịch | `Transaction tenant setup failed.` | Đặt `set_config` trước truy vấn đầu tiên trên cùng kết nối; không đổi sang vai trò có quyền bỏ qua RLS. | — |
| `INUZ-TENANCY-E0005` | ERROR | Chính sách RLS chặn đọc hoặc ghi ngoài phạm vi hợp lệ | `Tenant data access was rejected.` | Kiểm tra nguồn tenant và giao dịch; không tắt RLS để sửa lỗi. | — |
| `INUZ-TENANCY-E0006` | ERROR | Tài khoản ứng dụng có đặc quyền không được phép hoặc bảng dữ liệu tenant chưa bật và bắt buộc RLS | `Tenant database protection is not ready.` | Khôi phục quyền hạn chế của tài khoản, quyền trên schema và cấu hình RLS; không tiếp nhận công việc khi điều kiện chưa đạt. | — |
| `INUZ-TENANCY-W0001` | WARN | Phát hiện ngữ cảnh tenant tồn dư trước khi nhận công việc mới | `Stale tenant context was detected.` | Xóa ngữ cảnh, từ chối thao tác chưa xác minh và kiểm tra việc quản lý luồng và kết nối. | — |
| `INUZ-TENANCY-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected tenant isolation failure.` | Tra `traceId` hoặc `runId` và nguyên nhân sau khi đã loại dữ liệu nhạy cảm; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | — |

## platform.iam

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-IAM-E0001` | ERROR | Thông tin đăng nhập không được chấp nhận | `Authentication failed.` | Kiểm tra thông tin xác thực mà không xác nhận tài khoản có tồn tại hay không. | — |
| `INUZ-IAM-E0002` | ERROR | Token không đạt kiểm tra chữ ký, thời hạn, nguồn cấp (issuer), đối tượng sử dụng (audience) hoặc thuật toán | `Access token is invalid.` | Đăng nhập hoặc làm mới token theo hợp đồng và kiểm tra cấu hình xác minh ở máy chủ. | — |
| `INUZ-IAM-E0003` | ERROR | Token làm mới đã dùng, hết hạn hoặc bị thu hồi | `Refresh token was rejected.` | Yêu cầu đăng nhập lại; xử lý nghi ngờ dùng lại và thu hồi theo chính sách. | — |
| `INUZ-IAM-E0004` | ERROR | Thiếu quyền theo thao tác hoặc tài nguyên | `Permission was denied.` | Kiểm tra quyền trong tenant và quyền đối với tài nguyên. | — |
| `INUZ-IAM-E0005` | ERROR | Khóa ký hoặc xác minh không hợp lệ hoặc không khớp cấu hình | `Token key configuration is invalid.` | Kiểm tra tệp khóa, mã định danh khóa và thuật toán được phép; không in khóa. | — |
| `INUZ-IAM-W0001` | WARN | Vượt hạn mức đăng nhập hoặc yêu cầu | `Request rate limit was exceeded.` | Chờ theo thông tin thử lại an toàn; rà hạn mức theo người dùng, tenant và địa chỉ IP. | — |
| `INUZ-IAM-W0002` | WARN | Mật khẩu không đạt chính sách đã công bố | `Password policy was not satisfied.` | Hiển thị yêu cầu chính sách được phép công bố, không ghi mật khẩu vào nhật ký. | — |
| `INUZ-IAM-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected identity service failure.` | Tra `traceId` hoặc `runId` và nguyên nhân sau khi đã loại dữ liệu nhạy cảm; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | — |

## platform.graphql

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-GRAPHQL-E0001` | ERROR | Truy vấn sai cú pháp hoặc không hợp schema | `GraphQL request validation failed.` | Sửa truy vấn theo schema; đặt lỗi trong errors trước khi chạy mutation. | — |
| `INUZ-GRAPHQL-E0002` | ERROR | Biến đầu vào sai kiểu hoặc thiếu trường bắt buộc | `GraphQL input coercion failed.` | Sửa biến và trường bắt buộc được chỉ rõ trong phản hồi an toàn. | — |
| `INUZ-GRAPHQL-E0003` | ERROR | Vượt giới hạn độ sâu, độ phức tạp, số kết quả trong trang hoặc tài nguyên truy vấn | `GraphQL request limit was exceeded.` | Giảm phạm vi hoặc phân trang; không tự nâng ngưỡng theo một yêu cầu. | — |
| `INUZ-GRAPHQL-E0004` | ERROR | Thực thi vượt thời gian cho phép | `GraphQL execution timed out.` | Kiểm tra thông tin theo dõi yêu cầu và truy vấn; xác định trạng thái ghi trước khi cho thử lại. | — |
| `INUZ-GRAPHQL-E0005` | ERROR | Tài nguyên không tồn tại hoặc không thể công bố cho người gọi | `Resource was not found.` | Kiểm tra định danh và phạm vi được phép; giữ phản hồi không làm lộ tài nguyên khác. | — |
| `INUZ-GRAPHQL-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected GraphQL failure.` | Tra `traceId` hoặc `runId` và nguyên nhân sau khi đã loại dữ liệu nhạy cảm; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | — |

## feature.sample

Gói mẫu chưa có nghiệp vụ cụ thể để xác định mã nghiệp vụ. Mã dự phòng dưới đây giữ khả năng báo lỗi; phải bổ sung mã của use case khi chức năng được xác định, không tạo danh sách nghiệp vụ giả.

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-SAMPLE-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected sample module failure.` | Tra `traceId` hoặc `runId` và nguyên nhân sau khi đã loại dữ liệu nhạy cảm; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | — |

[Danh mục chẩn đoán](INDEX.md) · [Điều hướng tài liệu](../../INDEX.md)
