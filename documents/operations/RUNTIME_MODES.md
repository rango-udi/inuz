[Điều hướng tài liệu](../INDEX.md)

# Chạy ứng dụng trực tiếp và qua Docker

CLI cung cấp cùng các thao tác khởi động, dừng, kiểm tra trạng thái và quản lý cấu hình cho hai chế độ. `INUZ_DOCKER_ENABLED` trong [inuz.settings](SETTINGS.md) chọn cách thực thi: `false` chạy tệp JAR trực tiếp bằng Java trên máy, `true` giao việc cho bộ điều khiển Docker. Gói nghiệp vụ không gọi Docker hoặc tự khởi tạo container.

Phạm vi đã triển khai và cách chạy khung hiện tại được ghi tại [hướng dẫn khởi tạo](../development/PROJECT_SETUP.md). Các phần chưa có mã trong hướng dẫn đó vẫn là yêu cầu của hợp đồng, chưa phải chức năng đã hoàn tất.

## Hợp đồng thực thi dùng chung

Danh mục dịch vụ mô tả định danh, quan hệ phụ thuộc, thành phần được bật, tệp phân phối, cổng tiếp nhận và cổng công bố, thư mục dữ liệu, biến cấu hình cần truyền, quyền quản lý và cách kiểm tra sẵn sàng. Bộ điều khiển thực hiện chuẩn bị, xây dựng, khởi động, dừng, tra trạng thái, đọc nhật ký và kiểm tra khả năng phục vụ theo mô tả đó. Trước khi gọi bộ điều khiển, phần điều phối chung kiểm tra cấu hình, thứ tự phụ thuộc, thời gian chờ, lỗi và phạm vi dữ liệu.

Bộ thu nhật ký cục bộ được các thành phần vận hành của môi trường dùng chung. CLI chuẩn bị bộ thu sau khi đọc cấu hình hợp lệ và trước khi các thành phần khác cần ghi tệp. Bộ thu được giữ hoạt động đến khi các bên gửi dừng và dữ liệu còn trong bộ đệm đã được ghi. Thành phần tích hợp Docker truyền đường dẫn socket cùng các đường dẫn được phép gắn vào container, không tạo bộ thu riêng trong từng gói. Lỗi bộ thu được xử lý theo chính sách trong [hợp đồng ghi nhật ký](LOGGING.md); không báo backend sẵn sàng khi điều kiện ghi bắt buộc chưa đạt.

Gói mới đăng ký bản mô tả dịch vụ và nhu cầu tích hợp. Việc gọi Compose, kiểm tra cổng và đọc cấu hình sử dụng thành phần chung, không sao chép sang từng gói. Danh mục chỉ nhận dịch vụ đã có tệp phân phối và cấu hình; không tạo dịch vụ trống cho toàn bộ danh mục module.

| Công việc | Chạy trực tiếp: `false` | Docker: `true` |
|---|---|---|
| Điều kiện | Bash/POSIX, Java 21 và công cụ xây dựng khi cần biên dịch; không cần Docker | Docker Engine, Compose v2 và bộ điều khiển đã triển khai, ngoài các điều kiện xây dựng của bước được chọn |
| Xây dựng | Gradle Wrapper tạo JAR có thể khởi chạy của `INUZ_APP_GRADLE_PROJECT` tại `INUZ_APP_JAR` | Dùng cùng JAR và các thư viện đã khóa; bộ điều khiển tạo image bằng Buildpacks theo cấu hình chung |
| Khởi động | Chạy JVM, lưu PID, thời điểm bắt đầu, dự án và mã kiểm tra của tệp phân phối | Khởi động dịch vụ Compose thuộc đúng `INUZ_PROJECT_NAME`, gắn nhãn quyền sở hữu |
| Dừng hoặc gỡ | Chỉ dừng tiến trình đã xác minh quyền sở hữu; `down` bỏ thông tin trạng thái có thể tạo lại | Chỉ gỡ container và mạng thuộc phạm vi; giữ volume và thư mục dữ liệu |
| Nhật ký | Đọc tệp theo [hợp đồng ghi nhật ký](LOGGING.md) | Tuân thủ cùng hợp đồng, gắn thư mục nhật ký và dữ liệu đã khai báo vào container; không dùng stdout của container làm nguồn lưu duy nhất |
| Sẵn sàng | Kiểm tra API, kết nối cơ sở dữ liệu và các phép kiểm tra dịch vụ thực tế | Cùng điều kiện; container đang chạy chưa đủ để báo sẵn sàng |

Chỉ dùng `INUZ_DB_MANAGED=true` khi bộ điều khiển có cách quản lý cơ sở dữ liệu đã được kiểm chứng trong môi trường đó. Giai đoạn đầu chạy trực tiếp với PostgreSQL được cấp bên ngoài và giá trị `false`. Các lệnh không được dừng, gỡ hoặc tiêu hủy cơ sở dữ liệu bên ngoài. Nếu được yêu cầu quản lý một dịch vụ chạy trực tiếp mà thành phần tích hợp chưa hỗ trợ, phải từ chối bằng mã đã đăng ký, không báo đã khởi động.

Với cơ sở dữ liệu do Docker quản lý, danh mục dịch vụ cấp bí danh mạng `db`, cổng từ `INUZ_DB_PORT` và thư mục dữ liệu. Bộ điều khiển truyền địa chỉ đã xác định cho ứng dụng, không sửa giá trị trong tệp cấu hình. Với cơ sở dữ liệu bên ngoài, dùng địa chỉ máy đã khai báo và kiểm tra khả năng kết nối từ bên trong container; `127.0.0.1` trong container không trỏ tới cơ sở dữ liệu trên máy chủ. Không tự thay địa chỉ hoặc tắt TLS để làm kiểm tra kết nối thành công.

## Điểm tích hợp Docker

Bộ điều khiển Docker được xây một lần và dùng chung cho CLI. Nó nhận danh mục dịch vụ cùng cấu hình Compose gốc tại `INUZ_DOCKER_COMPOSE_FILE`. Những phần cấu hình và tệp truyền biến cần tạo thêm được đặt trong thư mục trạng thái vận hành có quyền truy cập được bảo vệ. Chúng có thể được sinh lại từ tệp cấu hình chính và danh mục dịch vụ; người vận hành không phải bảo trì tệp `.env` hoặc Compose riêng cho từng gói.

Bản đăng ký dịch vụ mới phải nêu các đường dẫn gắn dữ liệu và nhật ký vào container, người dùng container, cổng nội bộ, cổng công bố và phép kiểm tra sẵn sàng. Chỉ công bố API khi cần; cơ sở dữ liệu, kho tệp và quản trị giữ trong mạng nội bộ hoặc giới hạn truy cập từ chính máy chủ theo [quy tắc cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ). Đường dẫn nhật ký trong container được ánh xạ tới cùng thư mục nhật ký gốc của môi trường, không lưu cùng sự kiện thành hai bộ nhật ký.

Tính năng Docker Compose của Spring Boot không được đồng thời điều khiển các dịch vụ do CLI quản lý. Không chạy tiến trình nền Docker trong từng gói hoặc thêm một hệ thống điều phối mới cho MVP. Trước khi tạo image hoặc chạy, phải kiểm tra image cùng mã digest, tập tệp dùng để đóng gói và việc loại thông tin bí mật.

## Thay đổi chế độ

Chỉnh `INUZ_DOCKER_ENABLED` không di chuyển cơ sở dữ liệu, không đổi quyền sở hữu tiến trình đang chạy và không khởi động ngay dịch vụ. Trước lần chạy mới, kiểm tra dịch vụ cũ đã dừng an toàn, cổng, đường dẫn dữ liệu, cấu hình kết nối và đường dẫn gắn vào container. Từ chối chạy đồng thời hai bộ điều khiển trên cùng danh tính môi trường hoặc cùng dữ liệu có thể ghi; không giành quyền quản lý tài nguyên của chế độ trước.

`--build`, `rebuild` và `update --app` áp dụng cho tệp phân phối của bộ điều khiển đã chọn. `update --images` chỉ dùng cho Docker; chế độ chạy trực tiếp từ chối yêu cầu này trước khi thay đổi trạng thái. `validate --docker` và `bootstrap --docker` yêu cầu kiểm tra hoặc chuẩn bị Docker một cách rõ ràng, không bật Docker hoặc đổi chế độ đã lưu trong tệp cấu hình.

## Thứ tự triển khai và kiểm chứng

Giai đoạn đầu xây bộ đọc cấu hình, danh mục dịch vụ, hợp đồng chung và cách chạy trực tiếp; không yêu cầu image, Compose hoặc bộ điều khiển Docker cho chế độ này. Khi bổ sung Docker, triển khai một bộ điều khiển dùng chung và kiểm thử cùng các thao tác đã có. Sau khi bộ điều khiển sẵn sàng và cấu hình đầy đủ, đổi cờ trong tệp cấu hình rồi khởi động qua cùng CLI. Nếu bật cờ khi chưa có bộ điều khiển, trả lỗi không hỗ trợ; không báo thành công hoặc tự chọn chạy trực tiếp.

Kiểm thử hai chế độ với cùng điều kiện chức năng. Bao gồm các trường hợp: chạy trực tiếp khi máy không cài Docker; bật cờ khi thiếu bộ điều khiển; dịch vụ không thuộc quyền quản lý; PID được cấp lại; cổng bị chiếm; cơ sở dữ liệu bên ngoài; đường dẫn gắn vào container có quyền sai; cấu hình đổi giữa thao tác; và dịch vụ chưa sẵn sàng. Đối chiếu [mã lỗi công cụ](../reference/diagnostics/TOOLS.md) với mã thoát CLI. Một tiến trình hoặc container tồn tại chưa đủ để nghiệm thu khả năng phục vụ.

[Điều hướng tài liệu](../INDEX.md)
