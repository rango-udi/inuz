[Điều hướng tài liệu](../INDEX.md)

# Chạy ứng dụng trực tiếp và qua Docker

CLI cung cấp cùng các thao tác vòng đời, kiểm tra trạng thái và quản lý cấu hình cho hai chế độ. `INUZ_DOCKER_ENABLED` trong [inuz.settings](SETTINGS.md) là điểm lựa chọn: `false` chạy trực tiếp trên máy, `true` giao việc cho bộ điều khiển Docker. Gói nghiệp vụ không gọi Docker hoặc tự khởi tạo container.

Phạm vi đã triển khai và cách chạy khung hiện tại được ghi tại [hướng dẫn khởi tạo](../development/PROJECT_SETUP.md). Các phần chưa có mã trong hướng dẫn đó vẫn là yêu cầu của hợp đồng, chưa phải chức năng đã hoàn tất.

## Hợp đồng thực thi dùng chung

Một danh mục dịch vụ mô tả định danh, phụ thuộc, thành phần được bật, artifact, cổng lắng nghe/công bố, thư mục dữ liệu, biến cấu hình cần truyền, quyền quản lý và cách kiểm tra sẵn sàng. Bộ điều khiển được chọn thực hiện các thao tác chuẩn bị, xây dựng, khởi động, dừng, trạng thái, nhật ký và kiểm tra sức khỏe trên mô tả đó. Lớp điều phối dùng chung kiểm tra cấu hình, thứ tự phụ thuộc, thời gian chờ, lỗi và phạm vi dữ liệu trước khi gọi bộ điều khiển.

Bộ thu log cục bộ là thành phần runtime dùng chung của môi trường. CLI chuẩn bị nó sau khi đọc cấu hình hợp lệ và trước producer cần ghi file, rồi giữ tới khi các producer dừng/flush. Adapter Docker truyền đường dẫn socket và mount được phép, không tạo collector riêng trong từng gói. Lỗi của collector áp dụng đúng failure action trong [hợp đồng logging](LOGGING.md), không bị coi là backend đã sẵn sàng.

Gói mới chỉ đăng ký mô tả dịch vụ và các nhu cầu tích hợp của nó. Không sao chép lệnh Compose, kiểm tra cổng hoặc cách đọc settings vào từng gói. Danh mục chỉ nhận dịch vụ thực sự có artifact và cấu hình; không tạo dịch vụ trống cho toàn bộ danh mục module.

| Công việc | Native: `false` | Docker: `true` |
|---|---|---|
| Điều kiện | Bash/POSIX, Java 21 và công cụ xây dựng khi cần build; không cần Docker | Docker Engine, Compose v2 và adapter đã triển khai, ngoài các điều kiện xây dựng của bước được chọn |
| Xây dựng | Gradle Wrapper tạo executable JAR của `INUZ_APP_GRADLE_PROJECT` tại `INUZ_APP_JAR` | Cùng JAR và dependency đã khóa; adapter tạo image bằng Buildpacks theo cấu hình dùng chung |
| Khởi động | Chạy JVM, lưu PID cùng thời điểm bắt đầu, project và dấu vân tay artifact | Khởi động dịch vụ Compose thuộc đúng `INUZ_PROJECT_NAME`, gắn nhãn quyền sở hữu |
| Dừng/gỡ | Chỉ dừng tiến trình đã xác minh quyền sở hữu; `down` bỏ trạng thái chạy có thể tái tạo | Chỉ gỡ container/mạng thuộc phạm vi; giữ volume và thư mục dữ liệu |
| Nhật ký | Đọc file theo [hợp đồng logging](LOGGING.md) | Cùng hợp đồng, mount thư mục log và dữ liệu được khai báo; không dựa vào stdout của container như nguồn lưu duy nhất |
| Sẵn sàng | Kiểm tra API, kết nối DB và các phép kiểm tra dịch vụ thực tế | Cùng điều kiện; container đang chạy chưa đủ để báo sẵn sàng |

Chỉ dùng `INUZ_DB_MANAGED=true` khi bộ điều khiển có cách quản lý DB được kiểm chứng trong môi trường đó. Native giai đoạn đầu dùng PostgreSQL đã được cung cấp bên ngoài, với `false`. Các lệnh không được dừng, gỡ hoặc tiêu hủy DB bên ngoài. Nếu dịch vụ native được yêu cầu quản lý nhưng adapter chưa hỗ trợ, từ chối bằng mã đã đăng ký thay vì giả vờ đã khởi động.

Với DB do Docker quản lý, danh mục dịch vụ cấp bí danh mạng `db`, cổng từ `INUZ_DB_PORT` và thư mục dữ liệu. Adapter truyền địa chỉ đã giải quyết cho ứng dụng, không sửa giá trị trong settings. Với DB bên ngoài, dùng host được khai báo và kiểm tra nó có thể truy cập từ không gian mạng của container; `127.0.0.1` trong container không chỉ tới DB trên máy chủ. Không tự thay host hoặc tắt TLS để làm kiểm tra kết nối thành công.

## Điểm tích hợp Docker

Adapter Docker là một phần tích hợp dùng chung, được xây một lần cho CLI. Nó tiêu thụ danh mục dịch vụ và một cấu hình Compose gốc ở `INUZ_DOCKER_COMPOSE_FILE`. Khi phải tạo các mảnh cấu hình hoặc tệp truyền biến, đặt chúng trong thư mục runtime được bảo vệ; chúng có thể được sinh lại từ settings và danh mục. Không yêu cầu người vận hành bảo trì một tệp `.env` hoặc Compose riêng cho từng gói.

Đăng ký dịch vụ mới phải nêu mount dữ liệu, mount log, người dùng container, cổng nội bộ, cổng công bố và phép kiểm tra sẵn sàng. Chỉ công bố API khi cần; DB, kho tệp và quản trị giữ trong mạng nội bộ hoặc giới hạn loopback theo [quy tắc cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ). Đường dẫn log trong container ánh xạ tới cùng log root thuộc môi trường; không tạo hai bộ lưu log cùng sự kiện.

Không để tính năng Docker Compose của Spring Boot đồng thời điều khiển các dịch vụ mà CLI quản lý. Không chạy daemon Docker bên trong từng gói hoặc yêu cầu một framework điều phối mới cho MVP. Kiểm tra image/digest, ngữ cảnh đóng gói và việc loại bí mật trước khi build hoặc chạy.

## Thay đổi chế độ

Chỉnh `INUZ_DOCKER_ENABLED` không di chuyển cơ sở dữ liệu, không đổi quyền sở hữu tiến trình đang chạy và không khởi động ngay dịch vụ. Trước lần chạy mới, kiểm tra dịch vụ cũ đã dừng an toàn, cổng, đường dẫn dữ liệu, cấu hình kết nối và mount. Từ chối chạy đồng thời hai bộ điều khiển trên cùng một danh tính môi trường hoặc cùng dữ liệu có thể ghi; không giành quyền quản lý tài nguyên của chế độ trước.

`--build`, `rebuild` và `update --app` áp dụng cho artifact của bộ điều khiển đã chọn. `update --images` là thao tác riêng của Docker; native từ chối yêu cầu này trước khi thay đổi trạng thái. `validate --docker` và `bootstrap --docker` là yêu cầu kiểm tra/chuẩn bị Docker rõ ràng, không bật Docker hoặc đổi chế độ được lưu trong settings.

## Thứ tự triển khai và kiểm chứng

Giai đoạn đầu xây bộ đọc settings, danh mục dịch vụ, hợp đồng chung và đường chạy native; chưa yêu cầu image, Compose hoặc adapter Docker để làm việc với native. Khi bổ sung Docker, triển khai adapter dùng chung một lần và kiểm thử cùng các thao tác đã có. Sau khi adapter sẵn sàng và cấu hình đầy đủ, lựa chọn Docker chỉ cần đổi cờ trong settings và khởi động qua cùng CLI. Nếu cờ bật trước khi adapter có, báo lỗi không hỗ trợ; không báo thành công hoặc chọn native thay người dùng.

Kiểm thử cả hai chế độ với cùng điều kiện chức năng và các trường hợp: Docker không được cài khi native, bật cờ khi thiếu adapter, dịch vụ không thuộc quyền quản lý, PID được tái sử dụng, cổng bị chiếm, DB bên ngoài, mount sai quyền, cấu hình đổi giữa thao tác và dịch vụ chưa sẵn sàng. Đối chiếu [mã lỗi công cụ](../reference/diagnostics/TOOLS.md) với mã thoát CLI; không dùng việc tồn tại một tiến trình hoặc container làm kết quả nghiệm thu.

[Điều hướng tài liệu](../INDEX.md)
