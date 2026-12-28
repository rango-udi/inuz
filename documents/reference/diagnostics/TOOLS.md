[Điều hướng tài liệu](../../INDEX.md)

# Mã CLI và công cụ phát triển, vận hành

Các mã thuộc [quy ước chẩn đoán](INDEX.md). Thông báo nguồn viết bằng tiếng Anh; cột xử lý hướng dẫn người phát triển hoặc vận hành. Dấu — ở cột mã thoát nghĩa là lỗi đi qua hợp đồng API, không phải mã thoát CLI.

## tools.cli

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-CLI-E0001` | ERROR | Tên lệnh không tồn tại | `Unknown command.` | Dùng help để xem lệnh đã được hỗ trợ. | 2 |
| `INUZ-CLI-E0002` | ERROR | Sai đối số, tùy chọn hoặc kết hợp phạm vi | `Invalid command arguments.` | Đọc manual của lệnh và chọn phạm vi hợp lệ. | 2 |
| `INUZ-CLI-E0003` | ERROR | Yêu cầu thao tác mà bộ điều khiển đã chọn chưa hỗ trợ | `Operation is not supported by the selected driver.` | Chọn thao tác được hỗ trợ hoặc triển khai adapter trước khi bật chế độ đó. | 3 |
| `INUZ-CLI-E0004` | ERROR | Không xác định được quyền sở hữu PID/tài nguyên | `Resource ownership could not be verified.` | Kiểm tra project, PID và thời điểm bắt đầu; không dừng tiến trình chưa xác minh. | 5 |
| `INUZ-CLI-E0005` | ERROR | Cổng công bố hoặc listener đang bị tài nguyên khác chiếm | `Configured port is already in use.` | Xác định chủ sở hữu hoặc sửa settings; không tự dừng tiến trình khác. | 3 |
| `INUZ-CLI-E0006` | ERROR | Dịch vụ không đạt sẵn sàng trước deadline | `Service readiness check failed.` | Xem phép kiểm tra và log của dịch vụ; không chỉ kiểm tra PID/container. | 4 |
| `INUZ-CLI-E0007` | ERROR | Không dừng được an toàn trong thời gian chờ | `Graceful shutdown did not complete.` | Kiểm tra công việc còn chạy và dữ liệu trước khi chọn cách xử lý tiếp. | 4 |
| `INUZ-CLI-E0008` | ERROR | Thao tác sao lưu không tạo được bản hợp lệ | `Backup operation failed.` | Kiểm tra quyền, công cụ và tính toàn vẹn; giữ các bản sao cũ. | 6 |
| `INUZ-CLI-E0009` | ERROR | Nguồn phục hồi sai toàn vẹn, định dạng hoặc đích | `Restore validation failed.` | Chọn bản sao tương thích, xác minh đích và dừng các bên đang ghi. | 6 |
| `INUZ-CLI-E0010` | ERROR | Migration thất bại hoặc không đủ điều kiện an toàn | `Database migration failed.` | Dừng bước phụ thuộc, kiểm tra lịch sử và quy trình sửa tiếp/phục hồi. | 6 |
| `INUZ-CLI-E0011` | ERROR | Thao tác dữ liệu bị từ chối theo phạm vi hoặc xác nhận | `Destructive operation was refused.` | Xem kế hoạch và xác nhận đúng phạm vi; không dùng force để vượt kiểm tra. | 5 |
| `INUZ-CLI-E0012` | ERROR | Không gọi được tiến trình con hoặc nhận tín hiệu lỗi chưa phân loại | `Process execution failed.` | Kiểm tra executable, quyền và trạng thái thoát được ghi an toàn. | 1 |
| `INUZ-CLI-W0001` | WARN | Chỉ hoàn thành một phần phạm vi được yêu cầu | `Operation completed only partially.` | Giữ phần còn thiếu mở và xử lý nguyên nhân; không trả thành công toàn bộ. | 4 |
| `INUZ-CLI-W0002` | WARN | Người dùng hủy thao tác trước khi hoàn tất | `Operation was cancelled.` | Kiểm tra trạng thái cuối nếu một bước đã thực hiện trước khi hủy. | 5 |
| `INUZ-CLI-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected CLI failure.` | Tra traceId/runId và nguyên nhân đã làm sạch; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | 1 |

## tools.gradle

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-GRADLE-E0001` | ERROR | Không có Gradle Wrapper của dự án | `Gradle Wrapper is missing.` | Bổ sung Wrapper hợp lệ; không tự thay bằng Gradle toàn máy. | 3 |
| `INUZ-GRADLE-E0002` | ERROR | Thiếu JDK hoặc toolchain không đáp ứng cấu hình | `Required Java toolchain is unavailable.` | Cấp JDK đầy đủ đúng phiên bản và kiểm tra nguồn tải. | 3 |
| `INUZ-GRADLE-E0003` | ERROR | Tác vụ biên dịch thất bại | `Compilation failed.` | Sửa lỗi tại tác vụ và vị trí nguồn được báo; giữ trạng thái build không đạt. | 1 |
| `INUZ-GRADLE-E0004` | ERROR | Kiểm thử thất bại hoặc không chạy được bộ bắt buộc | `Required tests did not pass.` | Đọc kết quả hiện tại, phân biệt thất bại, bỏ qua và không có test. | 1 |
| `INUZ-GRADLE-E0005` | ERROR | Build kết thúc nhưng thiếu artifact đã khai báo | `Expected build artifact is missing.` | Đối chiếu project, đường dẫn JAR và tác vụ đóng gói. | 3 |
| `INUZ-GRADLE-E0006` | ERROR | Checksum bản phân phối Wrapper không khớp | `Gradle distribution verification failed.` | Dừng dùng artifact, đối chiếu checksum chính thức và tải lại từ nguồn tin cậy. | 3 |
| `INUZ-GRADLE-W0001` | WARN | Gradle/plugin báo API hoặc cấu hình sắp bị loại | `Deprecated build API was used.` | Lập công việc chuyển đổi trước lần nâng cấp; không coi cảnh báo là lỗi build đã sửa. | 0 |
| `INUZ-GRADLE-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected Gradle failure.` | Tra traceId/runId và nguyên nhân đã làm sạch; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | 1 |

## tools.dependencies

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-DEPENDENCIES-E0001` | ERROR | Registry/proxy/DNS không phản hồi trong giới hạn | `Dependency registry is unreachable.` | Kiểm tra đúng đích, proxy và chứng thư; không tắt TLS. | 3 |
| `INUZ-DEPENDENCIES-E0002` | ERROR | Registry từ chối xác thực hoặc quyền tải | `Dependency access was denied.` | Kiểm tra binding và quyền của registry; không đưa token vào log. | 3 |
| `INUZ-DEPENDENCIES-E0003` | ERROR | Không có tọa độ hoặc phiên bản artifact yêu cầu | `Dependency artifact was not found.` | Đối chiếu group/artifact/version tại nguồn chính thức. | 3 |
| `INUZ-DEPENDENCIES-E0004` | ERROR | Checksum hoặc chữ ký artifact không hợp lệ | `Dependency integrity verification failed.` | Dừng dùng artifact; xác minh nguồn và metadata, không sửa checksum để bỏ lỗi. | 3 |
| `INUZ-DEPENDENCIES-E0005` | ERROR | Ràng buộc phiên bản hoặc API không thể kết hợp theo bộ đã chọn | `Dependency constraints are incompatible.` | Đối chiếu BOM và graph thực tế; sửa bộ phiên bản thay vì ép bỏ kiểm tra. | 3 |
| `INUZ-DEPENDENCIES-E0006` | ERROR | Dependency graph thay đổi ngoài lock/metadata được duyệt | `Dependency lock state changed.` | Rà graph và cập nhật lock có chủ đích cùng bằng chứng kiểm tra. | 3 |
| `INUZ-DEPENDENCIES-E0007` | ERROR | Không đạt chính sách lỗ hổng hoặc giấy phép đã quy định | `Dependency policy check failed.` | Xử lý phát hiện hoặc ghi ngoại lệ được chấp thuận; không vô hiệu hóa kiểm tra. | 3 |
| `INUZ-DEPENDENCIES-W0001` | WARN | Dependency có thông báo ngừng duy trì hoặc cần kế hoạch thay thế | `Dependency maintenance warning.` | Xác minh thông báo của nhà cung cấp và đánh giá ảnh hưởng theo phạm vi sử dụng. | 0 |
| `INUZ-DEPENDENCIES-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected dependency failure.` | Tra traceId/runId và nguyên nhân đã làm sạch; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | 1 |

## tools.docker

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-DOCKER-E0001` | ERROR | Chế độ Docker thiếu engine, Compose hoặc adapter | `Docker runtime is unavailable.` | Cài/cấp adapter và công cụ cần thiết hoặc chọn native trước khi chạy. | 3 |
| `INUZ-DOCKER-E0002` | ERROR | Không kết nối được daemon hoặc thiếu quyền | `Docker daemon access failed.` | Kiểm tra endpoint và quyền của môi trường; không tự chạy daemon thứ hai. | 3 |
| `INUZ-DOCKER-E0003` | ERROR | Không tải được image/digest đã chọn | `Container image retrieval failed.` | Kiểm tra registry, xác thực và digest; không tự đổi sang latest. | 3 |
| `INUZ-DOCKER-E0004` | ERROR | Bước tạo image thất bại | `Container image build failed.` | Đọc lỗi bước build đã làm sạch; không đưa settings/bí mật vào context. | 1 |
| `INUZ-DOCKER-E0005` | ERROR | Container/mạng/volume trùng tên nhưng không thuộc môi trường | `Container resource ownership conflict.` | Dùng project name duy nhất và kiểm tra nhãn trước khi thay đổi tài nguyên. | 5 |
| `INUZ-DOCKER-E0006` | ERROR | Mount không hợp lệ, thiếu quyền hoặc thoát phạm vi | `Container mount validation failed.` | Sửa nguồn/đích và quyền ghi theo service descriptor. | 3 |
| `INUZ-DOCKER-E0007` | ERROR | Cấu hình Compose hoặc dịch vụ đăng ký không hợp lệ | `Compose service configuration is invalid.` | Đối chiếu settings, descriptor, cổng và phụ thuộc. | 3 |
| `INUZ-DOCKER-E0008` | ERROR | Container thoát hoặc không đạt phép kiểm tra sẵn sàng | `Container readiness check failed.` | Kiểm tra trạng thái và log dịch vụ; không chỉ dựa vào running. | 4 |
| `INUZ-DOCKER-W0001` | WARN | Nhận thấy tài nguyên cũ thuộc môi trường nhưng không còn được chọn | `Unselected managed container resources remain.` | Rà phạm vi và dùng lệnh gỡ có xem trước; không dọn toàn Docker host. | 0 |
| `INUZ-DOCKER-E9999` | ERROR | Lỗi chưa được phân loại trong phạm vi chủ sở hữu | `Unexpected Docker failure.` | Tra traceId/runId và nguyên nhân đã làm sạch; bổ sung ánh xạ cụ thể cùng kiểm thử hồi quy. | 1 |

[Danh mục chẩn đoán](INDEX.md) · [Điều hướng tài liệu](../../INDEX.md)
