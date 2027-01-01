[Điều hướng tài liệu](../INDEX.md)

# Cấu hình tập trung trong inuz.settings

`inuz.settings` là nguồn cấu hình chính của một bộ dịch vụ Inuz. Tên biến, cổng, chế độ chạy, kết nối, ghi nhật ký và tham chiếu bí mật được quản lý tại đây. [inuz.settings.template](../../inuz.settings.template) chứa giá trị khởi đầu cùng chú thích tiếng Anh cho từng tùy chọn. Không duy trì thêm tệp `.env` theo gói để người vận hành phải đồng bộ bằng tay.

Phạm vi đã triển khai và cách chạy khung hiện tại được ghi tại [hướng dẫn khởi tạo](../development/PROJECT_SETUP.md). Các phần chưa có mã trong hướng dẫn đó vẫn là yêu cầu của hợp đồng, chưa phải chức năng đã hoàn tất.

Cấu hình ứng dụng không bí mật thuộc từng [tenant](../reference/TENANT_CONCEPTS.md) được quản lý qua [hướng dẫn cấu hình tenant](../development/TENANT_SETTINGS_GUIDE.md), chẳng hạn cờ cho phép tạo bản ghi mẫu. Các giá trị này không thay tệp vận hành, không cấp biến môi trường và không được dùng để lưu mật khẩu hoặc khóa kết nối.

## Định dạng và phạm vi

Tệp dùng UTF-8, mỗi dòng khai báo `KEY=VALUE`; dấu `=` đầu tiên phân cách tên và giá trị. Tên khóa là định danh biến môi trường viết hoa. Bỏ khoảng trắng đầu và cuối dòng; bỏ dòng trống hoặc dòng có ký tự đầu tiên sau khoảng trắng là `#`. Chấp nhận xuống dòng LF hoặc CRLF. Dấu `#` trong giá trị là dữ liệu, không bắt đầu chú thích cuối dòng.

Giá trị là văn bản nguyên dạng: không đặt dấu nháy để bao giá trị, không nối dòng, không xử lý dấu thoát, không nội suy `${...}`, không gọi lệnh và không nạp tệp cấu hình khác. Đường dẫn có khoảng trắng được ghi trực tiếp sau dấu `=`; lớp gọi tiến trình phải chuyển nguyên giá trị thành một đối số. Không dùng `source`, `eval` hoặc nội dung tệp làm chương trình shell. Khóa trùng, khóa không đăng ký, biểu thức nội suy và giá trị sai kiểu làm kiểm tra thất bại; không chọn ngầm giá trị cuối cùng.

Mọi đường dẫn tương đối được tính từ thư mục chứa tệp đã chọn, không từ thư mục làm việc khi gọi CLI. Dùng đường dẫn đã chuẩn hóa để kiểm tra phạm vi; từ chối liên kết tượng trưng khiến thao tác ghi hoặc xóa tài nguyên thoát khỏi thư mục được quản lý. Quy tắc tự xóa không áp dụng cho nơi lưu bí mật hoặc dịch vụ bên ngoài.

Thư mục trạng thái vận hành, dữ liệu, nhật ký và bản sao lưu phải tách biệt, không chứa lẫn nhau. Chúng có thể cùng nằm trong `.inuz/` dưới dạng các thư mục ngang hàng. Không dùng gốc hệ thống tệp hoặc gốc bản mã nguồn làm thư mục nhật ký. Các lệnh `down`, `clean` và `destroy --all` không được xóa toàn bộ thư mục cha `.inuz/` vì còn chứa bản sao lưu phải giữ.

## Khởi tạo và lựa chọn tệp

`bootstrap --env` hoặc lần khởi tạo phần mềm tạo `inuz.settings` từ tệp mẫu nếu chưa có. Bộ khởi tạo ghi nội dung hoàn chỉnh trước khi tạo tệp đích, chỉ cho phép một tiến trình tạo được tệp và đặt quyền chỉ chủ sở hữu được đọc, ghi (`0600` trên POSIX). Những lần khởi tạo đồng thời không được ghi đè nhau. Nếu tệp đã có, giữ nguyên nội dung và báo khóa bắt buộc còn thiếu để người vận hành bổ sung. Việc cập nhật tệp mẫu không tự thay cấu hình đang được môi trường sử dụng.

Các lệnh sau đọc cùng tệp này. Mặc định là `inuz.settings` ở gốc dự án; tùy chọn toàn cục `--settings <path>` chọn một tệp khác cho môi trường độc lập. Mỗi lần thực thi chỉ có một tệp hiệu lực. `INUZ_ENVIRONMENT` xác định `dev`, `staging` hoặc `prod`; nếu truyền `--profile`, giá trị phải khớp môi trường trong tệp. Tùy chọn đó là kiểm tra đích thao tác, không chuyển sang một bộ tệp biến môi trường khác.

`INUZ_CONFIG_SCHEMA_VERSION=1` là phiên bản định dạng cấu hình, không phải phiên bản phần mềm. Khi thay định dạng, phải có bước chuyển đổi được kiểm chứng, bản sao cần giữ và phần so sánh thay đổi để người vận hành xem lại. Không âm thầm chuyển đổi khi `start` đọc tệp.

## Biến môi trường và thông tin bí mật

`INUZ_SETTINGS_ENV_POLICY=deny` giữ giá trị trong tệp làm nguồn hiệu lực; các biến `INUZ_*` của tiến trình không ghi đè nó. Với `allow`, chỉ chấp nhận khóa đã đăng ký và có kiểu, giới hạn hợp lệ như khi đọc từ tệp. Giá trị biến môi trường được phép ghi đè giá trị trong tệp; không có lớp giá trị mặc định ẩn ngoài tệp mẫu. Kết quả `config show` ghi tên khóa, nguồn `settings` hoặc `environment` và che giá trị bí mật. Những biến của nền tảng như `PATH`, cấu hình máy chủ trung gian hoặc chứng thư của máy không thuộc cơ chế ghi đè cấu hình Inuz.

Mật khẩu có thể được đặt trong tệp cục bộ có quyền truy cập được bảo vệ hoặc cấp qua biến môi trường khi chính sách cho phép. Nếu dùng kho bí mật, chỉ lưu đường dẫn trong `INUZ_DB_PASSWORD_FILE`, `INUZ_DB_MIGRATION_PASSWORD_FILE` hoặc các tùy chọn đường dẫn khóa JWT. Mỗi mật khẩu chỉ được cấp trực tiếp hoặc từ tệp, không đồng thời dùng cả hai nguồn. Giá trị rỗng nghĩa là chưa cấp, không phải mật khẩu rỗng. Tệp mẫu không chứa bí mật dùng được. Khóa JWT nằm trong tệp khóa có quyền truy cập được bảo vệ, không nằm trong chuỗi nhiều dòng hoặc đối số CLI.

`inuz.settings` và thư mục `.inuz/` được loại khỏi Git và tập tệp dùng để đóng gói Docker bằng [.gitignore](../../.gitignore) và [.dockerignore](../../.dockerignore). Không đưa cấu hình thực tế vào image. Khi cần chuyển biến sang Compose hoặc JVM, bộ điều khiển truyền các giá trị đã kiểm tra qua môi trường tiến trình hoặc tệp trung gian trong thư mục trạng thái vận hành được bảo vệ. Tệp trung gian là đầu ra có thể tạo lại, không phải nguồn cấu hình thứ hai.

Nếu chọn đường dẫn cấu hình, nhật ký hoặc bí mật khác mặc định trong bản mã nguồn, phải loại các vị trí đó khỏi Git và tập tệp đóng gói tương ứng. Thành phần tạo image phải chuẩn bị đầu vào bằng danh sách tệp phân phối và tệp hỗ trợ được phép; không sao chép toàn bộ mã nguồn rồi chỉ dựa vào `.dockerignore` mặc định. Tệp khóa, token và mật khẩu được cấp khi chạy bằng đường dẫn gắn vào container hoặc kho bí mật, không được lưu trong lớp image hay truyền qua đối số tạo image.

## Nhóm tùy chọn

| Nhóm | Khóa và cách áp dụng |
|---|---|
| Nhận diện và phạm vi | `INUZ_CONFIG_SCHEMA_VERSION`, `INUZ_ENVIRONMENT`, `INUZ_PROJECT_NAME`, `INUZ_SETTINGS_ENV_POLICY` xác định định dạng, môi trường, quyền sở hữu tài nguyên và nguồn ghi đè. Tên dự án gồm 1–48 ký tự chữ thường, số hoặc dấu gạch ngang. |
| Thư mục | `INUZ_RUNTIME_DIR`, `INUZ_DATA_DIR`, `INUZ_BACKUP_DIR` phân biệt trạng thái tiến trình, dữ liệu bền vững và bản sao lưu. Không đặt bản sao lưu bên trong vùng mà thao tác xóa dữ liệu sẽ loại bỏ. |
| Chạy ứng dụng | `INUZ_APP_GRADLE_PROJECT`, `INUZ_APP_JAR`, `INUZ_APP_BIND_ADDRESS`, `INUZ_START_TIMEOUT_SECONDS`, `INUZ_STOP_TIMEOUT_SECONDS` xác định dự án Gradle, tệp JAR và điều kiện sẵn sàng, dừng. Các giá trị theo giây hoặc mili giây là số nguyên từ 1 đến 2147483647. |
| Cập nhật khi chạy trực tiếp | `INUZ_APP_UPDATE_SOURCE` là URL HTTPS đã được chọn; `INUZ_APP_UPDATE_SHA256` là 64 ký tự hệ thập lục phân để xác minh JAR. Cả hai bắt buộc khi dùng `update --app` ở chế độ chạy trực tiếp; để trống không chặn việc chạy JAR hiện tại. Không đặt thông tin xác thực trong URL. |
| Cổng | `INUZ_API_PORT`, `INUZ_API_HOST_PORT`, `INUZ_MANAGEMENT_SEPARATE_PORT`, `INUZ_MANAGEMENT_PORT`, `INUZ_DB_PORT` tuân thủ [phân bổ cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ). Chỉ kiểm tra xung đột cho cổng tiếp nhận kết nối hoặc công bố thực sự được bật. |
| Cổng dự phòng của danh mục | `INUZ_REDIS_PORT`, `INUZ_STORAGE_API_PORT`, `INUZ_STORAGE_CONSOLE_PORT` giữ phân bổ đã quy định, không bật dịch vụ hoặc chọn nhà cung cấp. Khi chọn module, phải có bản mô tả dịch vụ và cấu hình đầy đủ. Không kiểm tra các cổng này như cổng đang tiếp nhận kết nối khi dịch vụ chưa được dùng. |
| Docker và quyền quản lý | `INUZ_DOCKER_ENABLED`, `INUZ_DOCKER_COMPOSE_FILE`, `INUZ_DOCKER_PUBLISH_ADDRESS`, `INUZ_APP_IMAGE`, `INUZ_DB_MANAGED` tuân thủ [hai chế độ thực thi](RUNTIME_MODES.md). |
| Dữ liệu | Các khóa `INUZ_DB_*` xác định kết nối ứng dụng, kết nối thực hiện thay đổi cấu trúc cơ sở dữ liệu, TLS, nhóm kết nối và thời điểm áp dụng thay đổi. `INUZ_DB_POOL_MAX_SIZE` nhận số nguyên từ 1 đến 2147483647. `INUZ_DB_SSL_MODE` chỉ nhận `verify-full` hoặc `disable`; `disable` chỉ dùng cho cơ sở dữ liệu phát triển hoặc kiểm thử biệt lập đã được chọn rõ ràng. Không hạ TLS khi gặp lỗi chứng thư. |
| Tenant và danh tính | `INUZ_TENANCY_MODE`, `INUZ_FIXED_TENANT_ID`, `INUZ_AUTH_MODE`, các khóa `INUZ_JWT_*`, `INUZ_ACCESS_TOKEN_TTL_SECONDS`, `INUZ_REFRESH_TOKEN_TTL_SECONDS` giữ yêu cầu cô lập, nguồn token và thời hạn dương. Chế độ `single` vẫn kiểm tra quyền và RLS. `INUZ_IAM_REGISTRATION_ENABLED` chỉ nhận `true` hoặc `false`, mặc định tắt; bật đăng ký không cấp tenant hoặc quyền. |
| Chính sách đăng nhập | `INUZ_PASSWORD_MIN_LENGTH`, `INUZ_PASSWORD_MAX_LENGTH`, `INUZ_BCRYPT_STRENGTH`, `INUZ_LOGIN_RATE_LIMIT_*`, `INUZ_API_RATE_LIMIT_*` xác định chính sách mật khẩu và khoảng thời gian đếm yêu cầu để giới hạn tốc độ. Độ dài tối thiểu từ 12 đến 72, tối đa không nhỏ hơn tối thiểu và không vượt 72; đồng thời từ chối mật khẩu vượt 72 byte UTF-8 trước bcrypt, không tự cắt ngắn. Hệ số chi phí tính toán của bcrypt nhận 10–16; hạn mức và khoảng thời gian là số nguyên dương. |
| GraphQL và thông báo | `INUZ_GRAPHQL_MAX_DEPTH` và `INUZ_GRAPHQL_MAX_COMPLEXITY` nhận số nguyên từ 1 đến 2147483647; `INUZ_GRAPHQL_MAX_PAGE_SIZE` nhận từ 1 đến 2147483646. `INUZ_GRAPHQL_TIMEOUT_SECONDS` nhận từ 1 đến 2147483 giây để nằm trong giới hạn mili giây của PostgreSQL. `INUZ_DEFAULT_LOCALE=en` giữ tiếng Anh làm ngôn ngữ nguồn và ngôn ngữ dùng khi không có bản dịch phù hợp; có thể chọn tiếng Việt theo tài nguyên đã nạp. |
| Giới hạn tài nguyên | `INUZ_GRAPHQL_MAX_QUERY_BYTES` giới hạn kích thước trước khi phân tích truy vấn, từ 1 đến 2147483646 byte; `INUZ_DB_CONNECT_TIMEOUT_SECONDS` giới hạn thời gian thiết lập kết nối. Các lần thử lại không được vượt thời hạn tổng của lệnh. |
| Ghi nhật ký | Toàn bộ khóa `INUZ_LOG_*` và biến thể theo gói được định nghĩa trong [hợp đồng ghi nhật ký](LOGGING.md). Chú thích tệp mẫu ghi đơn vị byte, giá trị mặc định và tập giá trị hợp lệ. |

Tệp mẫu là nguồn tra cứu đầy đủ từng khóa của định dạng cấu hình này. Mỗi tùy chọn mới phải được thêm cùng chú thích về ý nghĩa, kiểu, đơn vị, mặc định, điều kiện bắt buộc, phạm vi và ảnh hưởng. Đồng bộ bộ đọc, bước kiểm tra và tài liệu của chức năng; không thêm tùy chọn chỉ được đọc ngầm trong một tập lệnh hoặc gói.

Bộ điều khiển đưa `INUZ_API_PORT` vào `server.port`; các khóa cơ sở dữ liệu vào cấu hình JDBC và nhóm kết nối; các khóa GraphQL vào giới hạn của `platform/graphql`; và các khóa tenant, JWT tới module sở hữu. Mỗi phép ánh xạ phải được khai báo và kiểm tra, không giả định Spring Boot tự đọc mọi tên `INUZ_*`. Với nhật ký, bộ ghi chung nhận chính sách hiệu lực; các khóa không tương đương hoàn toàn với cấu hình có sẵn của Logback.

## Kiểm tra và áp dụng

Kiểm tra theo hai mức. Khi tạo tệp, xác nhận cú pháp, phiên bản định dạng, khóa, kiểu, tập giá trị và quan hệ giữa các tùy chọn. Trước khi chạy dịch vụ, kiểm tra thêm tệp phân phối, công cụ, quyền thư mục, thông tin xác thực, chứng thư, cổng và kết nối thực tế trong phạm vi đã chọn. Mật khẩu và đường dẫn khóa rỗng trong tệp mẫu được phép ở bước tạo tệp, nhưng phải chặn thao tác cần những giá trị đó.

`INUZ_DOCKER_ENABLED=false` không yêu cầu Docker, Compose hoặc tệp Compose tồn tại. Giá trị `true` yêu cầu bộ điều khiển Docker đã có và cấu hình hợp lệ; không tự đổi sang chạy trực tiếp khi thiếu điều kiện. Cơ sở dữ liệu bên ngoài không cần công cụ quản lý cục bộ nhưng vẫn phải đạt kiểm tra kết nối và quyền. `start --build` không cho phép áp dụng thay đổi cấu trúc cơ sở dữ liệu nếu chính sách chưa cho phép.

Mỗi lần thực thi sử dụng một bản cấu hình đã đọc và kiểm tra, cùng mã kiểm tra của tệp để phát hiện thay đổi giữa bước kiểm tra và thao tác. Không đọc lại từng khóa ở những thời điểm khác nhau. Thay đổi chế độ chạy, cổng, kết nối và ghi nhật ký có hiệu lực sau lần khởi động đã được kiểm tra tiếp theo; chưa có quy định nạp lại khi dịch vụ vẫn chạy. Nếu cấu hình đổi trong lúc xác nhận thao tác dữ liệu, hủy xác nhận và yêu cầu kiểm tra lại.

Lỗi cấu hình dùng các mã trong [danh mục cấu hình và ghi nhật ký](../reference/diagnostics/CONFIGURATION_AND_LOGGING.md). Kết quả phải nêu tên khóa, nguồn cấu hình, lý do và cách sửa; không in mật khẩu, nội dung khóa hoặc toàn bộ cấu hình thực.

[Điều hướng tài liệu](../INDEX.md)
