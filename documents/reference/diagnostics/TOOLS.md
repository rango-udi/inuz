[Điều hướng tài liệu](../../INDEX.md)

# Mã CLI và công cụ phát triển, vận hành

Các mã thuộc [quy ước chẩn đoán](INDEX.md). Thông báo nguồn viết bằng tiếng Anh; cột xử lý hướng dẫn người phát triển hoặc vận hành. Dấu — ở cột mã thoát nghĩa là lỗi đi qua hợp đồng API, không phải mã thoát CLI.

## tools.cli

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-CLI-E0001` | ERROR | Tên lệnh không tồn tại | `Unknown command.` | Dùng `help` để xem lệnh đã được hỗ trợ. | 2 |
| `INUZ-CLI-E0002` | ERROR | Sai đối số, tùy chọn hoặc kết hợp phạm vi | `Invalid command arguments.` | Đọc hướng dẫn `manual` của lệnh và chọn phạm vi hợp lệ. | 2 |
| `INUZ-CLI-E0003` | ERROR | Yêu cầu thao tác mà bộ điều khiển đã chọn chưa hỗ trợ | `Operation is not supported by the selected driver.` | Chọn thao tác được hỗ trợ hoặc triển khai bộ điều khiển trước khi bật chế độ đó. | 3 |
| `INUZ-CLI-E0004` | ERROR | Không xác định được quyền sở hữu tiến trình hoặc tài nguyên | `Resource ownership could not be verified.` | Kiểm tra tên dự án, PID và thời điểm bắt đầu; không dừng tiến trình chưa xác minh. | 5 |
| `INUZ-CLI-E0005` | ERROR | Cổng công bố hoặc cổng tiếp nhận kết nối đang bị tài nguyên khác chiếm | `Configured port is already in use.` | Xác định chủ sở hữu hoặc sửa tệp cấu hình; không tự dừng tiến trình khác. | 3 |
| `INUZ-CLI-E0006` | ERROR | Dịch vụ chưa sẵn sàng phục vụ trước thời hạn | `Service readiness check failed.` | Xem kết quả kiểm tra và nhật ký của dịch vụ; không chỉ dựa vào PID hoặc trạng thái container. | 4 |
| `INUZ-CLI-E0007` | ERROR | Không dừng được an toàn trong thời gian chờ | `Graceful shutdown did not complete.` | Kiểm tra công việc còn chạy và dữ liệu trước khi chọn cách xử lý tiếp. | 4 |
| `INUZ-CLI-E0008` | ERROR | Thao tác sao lưu không tạo được bản hợp lệ | `Backup operation failed.` | Kiểm tra quyền, công cụ và tính toàn vẹn; giữ các bản sao cũ. | 6 |
| `INUZ-CLI-E0009` | ERROR | Nguồn phục hồi sai toàn vẹn, định dạng hoặc đích | `Restore validation failed.` | Chọn bản sao tương thích, xác minh đích và dừng các bên đang ghi. | 6 |
| `INUZ-CLI-E0010` | ERROR | Thay đổi cấu trúc hoặc dữ liệu cơ sở dữ liệu thất bại hoặc không đủ điều kiện an toàn | `Database migration failed.` | Dừng bước phụ thuộc, kiểm tra lịch sử và quy trình áp dụng bản sửa tiếp theo hoặc phục hồi. | 6 |
| `INUZ-CLI-E0011` | ERROR | Thao tác dữ liệu bị từ chối theo phạm vi hoặc xác nhận | `Destructive operation was refused.` | Xem kế hoạch và xác nhận đúng phạm vi; không dùng `--force` để vượt kiểm tra. | 5 |
| `INUZ-CLI-E0012` | ERROR | Không gọi được tiến trình con hoặc nhận tín hiệu lỗi chưa phân loại | `Process execution failed.` | Kiểm tra chương trình cần thực thi, quyền và trạng thái thoát được ghi an toàn. | 1 |
| `INUZ-CLI-E0013` | ERROR | Một thao tác dữ liệu thuộc quyền quản lý còn hoạt động trong khi có yêu cầu thay đổi vòng đời hoặc chạy thao tác khác | `Another managed operation is still active.` | Tra `ps --all`, xác định kết quả và việc dừng của thao tác trước; không gửi lại thao tác ghi khi chưa biết kết quả. | 5 |
| `INUZ-CLI-W0001` | WARN | Chỉ hoàn thành một phần phạm vi được yêu cầu | `Operation completed only partially.` | Giữ phần còn thiếu mở và xử lý nguyên nhân; không trả thành công toàn bộ. | 4 |
| `INUZ-CLI-W0002` | WARN | Người dùng hủy thao tác trước khi hoàn tất | `Operation cancellation was requested.` | Kiểm tra trạng thái cuối nếu một bước đã thực hiện trước khi hủy. | 5 |
| `INUZ-CLI-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected CLI failure.` | Tra `traceId` hoặc `runId` và nguyên nhân sau khi đã loại dữ liệu nhạy cảm; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | 1 |

## tools.gradle

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-GRADLE-E0001` | ERROR | Không có Gradle Wrapper của dự án | `Gradle Wrapper is missing.` | Bổ sung Wrapper hợp lệ; không tự thay bằng Gradle toàn máy. | 3 |
| `INUZ-GRADLE-E0002` | ERROR | Thiếu JDK hoặc bộ công cụ Java không đáp ứng cấu hình | `Required Java toolchain is unavailable.` | Cấp JDK đầy đủ đúng phiên bản và kiểm tra nguồn tải. | 3 |
| `INUZ-GRADLE-E0003` | ERROR | Tác vụ biên dịch thất bại | `Compilation failed.` | Sửa lỗi tại tác vụ và vị trí nguồn được báo; giữ trạng thái xây dựng không đạt. | 1 |
| `INUZ-GRADLE-E0004` | ERROR | Kiểm thử thất bại hoặc không chạy được bộ bắt buộc | `Required tests did not pass.` | Đọc kết quả hiện tại, phân biệt thất bại, bỏ qua và không có kiểm thử. | 1 |
| `INUZ-GRADLE-E0005` | ERROR | Quá trình xây dựng kết thúc nhưng thiếu tệp đầu ra đã khai báo | `Expected build artifact is missing.` | Đối chiếu dự án Gradle, đường dẫn JAR và tác vụ đóng gói. | 3 |
| `INUZ-GRADLE-E0006` | ERROR | Mã kiểm tra bản phân phối Wrapper không khớp | `Gradle distribution verification failed.` | Dừng dùng tệp, đối chiếu mã kiểm tra chính thức và tải lại từ nguồn tin cậy. | 3 |
| `INUZ-GRADLE-W0001` | WARN | Gradle hoặc plugin báo API hay cấu hình sắp bị loại bỏ | `Deprecated build API was used.` | Lập công việc chuyển đổi trước lần nâng cấp; việc ghi nhận cảnh báo không có nghĩa lỗi xây dựng đã được sửa. | 0 |
| `INUZ-GRADLE-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected Gradle failure.` | Tra `traceId` hoặc `runId` và nguyên nhân sau khi đã loại dữ liệu nhạy cảm; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | 1 |

## tools.dependencies

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-DEPENDENCIES-E0001` | ERROR | Kho thư viện, máy chủ trung gian hoặc DNS không phản hồi trong thời gian cho phép | `Dependency registry is unreachable.` | Kiểm tra đúng đích kết nối, máy chủ trung gian và chứng thư; không tắt TLS. | 3 |
| `INUZ-DEPENDENCIES-E0002` | ERROR | Kho thư viện từ chối xác thực hoặc quyền tải | `Dependency access was denied.` | Kiểm tra thông tin xác thực đã cấp và quyền tải tại kho thư viện; không đưa token vào nhật ký. | 3 |
| `INUZ-DEPENDENCIES-E0003` | ERROR | Không có tọa độ hoặc phiên bản thư viện yêu cầu | `Dependency artifact was not found.` | Đối chiếu nhóm, tên và phiên bản thư viện tại nguồn chính thức. | 3 |
| `INUZ-DEPENDENCIES-E0004` | ERROR | Mã kiểm tra hoặc chữ ký tệp không hợp lệ | `Dependency integrity verification failed.` | Dừng dùng tệp; xác minh nguồn và thông tin kiểm tra, không sửa mã kiểm tra để bỏ lỗi. | 3 |
| `INUZ-DEPENDENCIES-E0005` | ERROR | Ràng buộc phiên bản hoặc API không thể kết hợp theo bộ đã chọn | `Dependency constraints are incompatible.` | Đối chiếu BOM và quan hệ phụ thuộc thực tế; sửa bộ phiên bản thay vì ép bỏ kiểm tra. | 3 |
| `INUZ-DEPENDENCIES-E0006` | ERROR | Tập thư viện và quan hệ phụ thuộc thay đổi ngoài tệp khóa phiên bản hoặc thông tin kiểm tra đã duyệt | `Dependency lock state changed.` | Rà quan hệ phụ thuộc và chủ động cập nhật tệp khóa phiên bản cùng bằng chứng kiểm tra. | 3 |
| `INUZ-DEPENDENCIES-E0007` | ERROR | Không đạt chính sách lỗ hổng hoặc giấy phép đã quy định | `Dependency policy check failed.` | Xử lý phát hiện hoặc ghi ngoại lệ được chấp thuận; không vô hiệu hóa kiểm tra. | 3 |
| `INUZ-DEPENDENCIES-W0001` | WARN | Thư viện phụ thuộc có thông báo ngừng duy trì hoặc cần kế hoạch thay thế | `Dependency maintenance warning.` | Xác minh thông báo của nhà cung cấp và đánh giá ảnh hưởng theo phạm vi sử dụng. | 0 |
| `INUZ-DEPENDENCIES-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected dependency failure.` | Tra `traceId` hoặc `runId` và nguyên nhân sau khi đã loại dữ liệu nhạy cảm; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | 1 |

## tools.docker

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-DOCKER-E0001` | ERROR | Chế độ Docker thiếu Docker Engine, Compose hoặc bộ điều khiển | `Docker runtime is unavailable.` | Cấp bộ điều khiển và công cụ cần thiết hoặc chọn chạy trực tiếp trước khi khởi động. | 3 |
| `INUZ-DOCKER-E0002` | ERROR | Không kết nối được dịch vụ nền Docker hoặc thiếu quyền | `Docker daemon access failed.` | Kiểm tra địa chỉ kết nối và quyền của môi trường; không tự chạy dịch vụ nền Docker thứ hai. | 3 |
| `INUZ-DOCKER-E0003` | ERROR | Không tải được image theo mã định danh nội dung (digest) đã chọn | `Container image retrieval failed.` | Kiểm tra kho image, thông tin xác thực và digest; không tự đổi sang nhãn `latest`. | 3 |
| `INUZ-DOCKER-E0004` | ERROR | Bước tạo image thất bại | `Container image build failed.` | Đọc lỗi của bước tạo image sau khi đã loại dữ liệu nhạy cảm; không đưa cấu hình thực tế hoặc bí mật vào tập tệp đóng gói. | 1 |
| `INUZ-DOCKER-E0005` | ERROR | Container, mạng hoặc vùng lưu dữ liệu (volume) trùng tên nhưng không thuộc môi trường | `Container resource ownership conflict.` | Dùng tên dự án duy nhất và kiểm tra nhãn trước khi thay đổi tài nguyên. | 5 |
| `INUZ-DOCKER-E0006` | ERROR | Đường dẫn gắn vào container không hợp lệ, thiếu quyền hoặc vượt phạm vi được phép | `Container mount validation failed.` | Sửa đường dẫn nguồn, đường dẫn đích và quyền ghi theo bản mô tả dịch vụ. | 3 |
| `INUZ-DOCKER-E0007` | ERROR | Cấu hình Compose hoặc dịch vụ đăng ký không hợp lệ | `Compose service configuration is invalid.` | Đối chiếu tệp cấu hình, bản mô tả dịch vụ, cổng và các dịch vụ phụ thuộc. | 3 |
| `INUZ-DOCKER-E0008` | ERROR | Container thoát hoặc không đạt phép kiểm tra sẵn sàng | `Container readiness check failed.` | Kiểm tra trạng thái và nhật ký dịch vụ; không chỉ dựa vào trạng thái đang chạy. | 4 |
| `INUZ-DOCKER-W0001` | WARN | Nhận thấy tài nguyên cũ thuộc môi trường nhưng không còn được chọn | `Unselected managed container resources remain.` | Rà phạm vi và dùng lệnh gỡ có xem trước; không dọn toàn máy chạy Docker. | 0 |
| `INUZ-DOCKER-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected Docker failure.` | Tra `traceId` hoặc `runId` và nguyên nhân sau khi đã loại dữ liệu nhạy cảm; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | 1 |

[Danh mục chẩn đoán](INDEX.md) · [Điều hướng tài liệu](../../INDEX.md)
