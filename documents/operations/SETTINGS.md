[Điều hướng tài liệu](../INDEX.md)

# Cấu hình tập trung trong inuz.settings

`inuz.settings` là nguồn cấu hình chính của một bộ dịch vụ Inuz. Tên biến, giá trị cổng, chế độ chạy, kết nối, logging và tham chiếu bí mật được quản lý tại đây. [inuz.settings.template](../../inuz.settings.template) chứa các giá trị khởi đầu và chú thích tiếng Anh cho từng tùy chọn. Không duy trì thêm các tệp `.env` theo từng gói để người vận hành phải đồng bộ bằng tay.

Phạm vi đã triển khai và cách chạy khung hiện tại được ghi tại [hướng dẫn khởi tạo](../development/PROJECT_SETUP.md). Các phần chưa có mã trong hướng dẫn đó vẫn là yêu cầu của hợp đồng, chưa phải chức năng đã hoàn tất.

## Định dạng và phạm vi

Tệp dùng UTF-8, mỗi dòng khai báo `KEY=VALUE`; dấu `=` đầu tiên phân cách tên và giá trị. Tên khóa là định danh biến môi trường viết hoa. Khoảng trắng đầu/cuối được bỏ; dòng trống và dòng có ký tự đầu tiên sau khoảng trắng là `#` được bỏ qua. Chấp nhận xuống dòng LF hoặc CRLF. Dấu `#` trong giá trị là dữ liệu, không mở chú thích cuối dòng.

Giá trị là văn bản nguyên dạng: không đặt dấu nháy để bao giá trị, không nối dòng, không xử lý dấu thoát, không nội suy `${...}`, không gọi lệnh và không nạp tệp cấu hình khác. Đường dẫn có khoảng trắng được ghi trực tiếp sau dấu `=`; lớp gọi tiến trình phải chuyển nguyên giá trị thành một đối số. Không dùng `source`, `eval` hoặc nội dung tệp làm chương trình shell. Khóa trùng, khóa không đăng ký, biểu thức nội suy và giá trị sai kiểu làm kiểm tra thất bại; không chọn ngầm giá trị cuối cùng.

Mọi đường dẫn tương đối được tính từ thư mục chứa tệp được chọn, không từ thư mục làm việc khi gọi CLI. Dùng đường dẫn đã chuẩn hóa để kiểm tra phạm vi; từ chối liên kết tượng trưng làm tài nguyên ghi/xóa thoát khỏi thư mục được quản lý. Không áp dụng quy tắc tự xóa cho đường dẫn bí mật hoặc dịch vụ bên ngoài.

Thư mục runtime, dữ liệu, log và bản sao lưu phải tách biệt, không chứa lẫn nhau; được phép cùng nằm trong `.inuz/` như các thư mục ngang hàng. Không dùng gốc filesystem hoặc gốc checkout làm log root. Không xóa toàn bộ thư mục cha `.inuz/` để thực hiện `down`, `clean` hay `destroy --all`, vì trong đó còn có bản sao lưu phải giữ.

## Khởi tạo và lựa chọn tệp

`bootstrap --env` hoặc lần khởi tạo phần mềm tạo `inuz.settings` từ template khi tệp chưa tồn tại. Tạo bằng thao tác độc quyền, ghi hoàn chỉnh trước khi công bố và đặt quyền chỉ chủ sở hữu đọc/ghi (`0600` trên POSIX). Hai lần khởi tạo đồng thời không được ghi đè nhau. Nếu tệp đã có, giữ nguyên; báo khóa bắt buộc còn thiếu để người vận hành bổ sung. Việc bổ sung template không tự thay đổi tệp của một môi trường đang sử dụng.

Các lệnh sau đọc cùng tệp này. Mặc định là `inuz.settings` ở gốc dự án; tùy chọn toàn cục `--settings <path>` chọn một tệp khác cho môi trường độc lập. Mỗi lần thực thi chỉ có một tệp hiệu lực. `INUZ_ENVIRONMENT` xác định `dev`, `staging` hoặc `prod`; nếu truyền `--profile`, giá trị phải khớp môi trường trong tệp. Tùy chọn đó là kiểm tra đích thao tác, không chuyển sang một bộ tệp biến môi trường khác.

`INUZ_CONFIG_SCHEMA_VERSION=1` là phiên bản định dạng cấu hình, không phải phiên bản phần mềm. Khi thay schema, phải có bước chuyển đổi có kiểm chứng, bản sao cần giữ và so sánh thay đổi để người vận hành xem lại; không chạy chuyển đổi âm thầm khi `start` đọc tệp.

## Biến môi trường và bí mật

`INUZ_SETTINGS_ENV_POLICY=deny` giữ giá trị trong tệp là nguồn hiệu lực; các biến `INUZ_*` từ môi trường tiến trình không ghi đè nó. Với `allow`, chỉ chấp nhận khóa đã đăng ký, hợp lệ theo cùng kiểu và giới hạn như tệp. Thứ tự là giá trị trong tệp rồi giá trị biến môi trường được phép; không có lớp giá trị mặc định ẩn sau template. Kết quả `config show` ghi tên khóa và nguồn `settings` hoặc `environment`, che giá trị bí mật. Biến của nền tảng như `PATH`, proxy và chứng thư của máy không thuộc cơ chế ghi đè cấu hình Inuz này.

Mật khẩu có thể đặt trong tệp cục bộ được bảo vệ hoặc cấp qua biến môi trường khi cho phép. Nếu dùng kho bí mật, chỉ lưu đường dẫn trong `INUZ_DB_PASSWORD_FILE`, `INUZ_DB_MIGRATION_PASSWORD_FILE` hoặc các đường dẫn khóa JWT. Mật khẩu trực tiếp và mật khẩu từ tệp loại trừ nhau; giá trị rỗng nghĩa là chưa cấp, không phải mật khẩu rỗng. Template không chứa bí mật dùng được. Khóa JWT nằm trong tệp khóa được bảo vệ, không trong giá trị chuỗi nhiều dòng hoặc đối số CLI.

`inuz.settings` và thư mục `.inuz/` được loại khỏi Git và ngữ cảnh đóng gói Docker bằng [.gitignore](../../.gitignore) và [.dockerignore](../../.dockerignore). Không đưa tệp cấu hình thực vào image. Khi cần đưa biến vào Compose hoặc JVM, bộ điều khiển truyền các giá trị đã kiểm tra qua môi trường tiến trình hoặc tệp trung gian được bảo vệ trong thư mục runtime; đó là đầu ra có thể tái tạo, không phải nguồn cấu hình thứ hai.

Nếu chọn đường dẫn settings/log/bí mật khác mặc định trong checkout, phải loại các vị trí đó khỏi Git và phạm vi đóng gói tương ứng. Adapter build chuẩn bị context bằng danh sách artifact/tệp hỗ trợ được phép, không sao chép toàn bộ checkout rồi chỉ trông cậy `.dockerignore` mặc định. Tệp khóa, token và mật khẩu được cấp qua mount/kho bí mật khi chạy, không qua layer image hoặc build argument.

## Nhóm tùy chọn

| Nhóm | Khóa và cách áp dụng |
|---|---|
| Nhận diện và phạm vi | `INUZ_CONFIG_SCHEMA_VERSION`, `INUZ_ENVIRONMENT`, `INUZ_PROJECT_NAME`, `INUZ_SETTINGS_ENV_POLICY` xác định định dạng, môi trường, quyền sở hữu tài nguyên và nguồn ghi đè. Tên dự án gồm 1–48 ký tự chữ thường, số hoặc dấu gạch ngang. |
| Thư mục | `INUZ_RUNTIME_DIR`, `INUZ_DATA_DIR`, `INUZ_BACKUP_DIR` phân biệt trạng thái tiến trình, dữ liệu bền vững và bản sao lưu. Không đặt bản sao lưu bên trong vùng mà thao tác xóa dữ liệu sẽ loại bỏ. |
| Chạy ứng dụng | `INUZ_APP_GRADLE_PROJECT`, `INUZ_APP_JAR`, `INUZ_APP_BIND_ADDRESS`, `INUZ_START_TIMEOUT_SECONDS`, `INUZ_STOP_TIMEOUT_SECONDS` xác định project, artifact và điều kiện sẵn sàng/dừng. Thời gian chờ là số nguyên dương. |
| Cập nhật native | `INUZ_APP_UPDATE_SOURCE` là URL HTTPS đã được chọn; `INUZ_APP_UPDATE_SHA256` là 64 ký tự hex xác minh JAR. Cả hai bắt buộc khi `update --app` ở native; để trống không chặn chạy artifact hiện tại. Không đặt xác thực trong URL. |
| Cổng | `INUZ_API_PORT`, `INUZ_API_HOST_PORT`, `INUZ_MANAGEMENT_SEPARATE_PORT`, `INUZ_MANAGEMENT_PORT`, `INUZ_DB_PORT` tuân thủ [phân bổ cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ). Chỉ kiểm tra xung đột cho listener/cổng công bố thực sự được bật. |
| Cổng dự phòng của danh mục | `INUZ_REDIS_PORT`, `INUZ_STORAGE_API_PORT`, `INUZ_STORAGE_CONSOLE_PORT` giữ phân bổ đã quy định, không bật dịch vụ hoặc lựa chọn nhà cung cấp. Khi module được chọn, phải có descriptor và cấu hình đầy đủ; không kiểm tra các cổng này như listener đang hoạt động khi dịch vụ chưa được dùng. |
| Docker và quyền quản lý | `INUZ_DOCKER_ENABLED`, `INUZ_DOCKER_COMPOSE_FILE`, `INUZ_DOCKER_PUBLISH_ADDRESS`, `INUZ_APP_IMAGE`, `INUZ_DB_MANAGED` tuân thủ [hai chế độ thực thi](RUNTIME_MODES.md). |
| Dữ liệu | Các khóa `INUZ_DB_*` xác định kết nối ứng dụng, kết nối migration, TLS, pool và thời điểm migration. `INUZ_DB_SSL_MODE` chỉ nhận `verify-full` hoặc `disable`; `disable` chỉ dùng cho cơ sở dữ liệu dev/kiểm thử biệt lập đã được chọn rõ ràng. Không hạ TLS khi gặp lỗi chứng thư. |
| Tenant và danh tính | `INUZ_TENANCY_MODE`, `INUZ_FIXED_TENANT_ID`, `INUZ_AUTH_MODE`, các khóa `INUZ_JWT_*`, `INUZ_ACCESS_TOKEN_TTL_SECONDS`, `INUZ_REFRESH_TOKEN_TTL_SECONDS` giữ yêu cầu cô lập, nguồn token và thời hạn dương. Chế độ `single` vẫn kiểm tra quyền và RLS. |
| Chính sách đăng nhập | `INUZ_PASSWORD_MIN_LENGTH`, `INUZ_PASSWORD_MAX_LENGTH`, `INUZ_BCRYPT_STRENGTH`, `INUZ_LOGIN_RATE_LIMIT_*`, `INUZ_API_RATE_LIMIT_*` xác định chính sách mật khẩu và cửa sổ giới hạn tốc độ. Độ dài tối thiểu từ 12 đến 72, tối đa không nhỏ hơn tối thiểu và không vượt 72; đồng thời từ chối mật khẩu vượt 72 byte UTF-8 trước bcrypt, không cắt ngầm. Work factor nhận 10–16, hạn mức và cửa sổ là số nguyên dương. |
| GraphQL và thông báo | `INUZ_GRAPHQL_MAX_DEPTH`, `INUZ_GRAPHQL_MAX_COMPLEXITY`, `INUZ_GRAPHQL_MAX_PAGE_SIZE`, `INUZ_GRAPHQL_TIMEOUT_SECONDS` là số nguyên dương. `INUZ_DEFAULT_LOCALE=en` giữ nguồn/fallback tiếng Anh; lựa chọn tiếng Việt theo tài nguyên đã nạp. |
| Giới hạn tài nguyên | `INUZ_GRAPHQL_MAX_QUERY_BYTES` giới hạn kích thước trước khi phân tích truy vấn; `INUZ_DB_CONNECT_TIMEOUT_SECONDS` giới hạn thời gian thiết lập kết nối. Không để việc thử lại vượt deadline tổng của lệnh. |
| Logging | Toàn bộ khóa `INUZ_LOG_*` và biến thể theo gói được định nghĩa trong [hợp đồng logging](LOGGING.md). Chú thích template ghi đơn vị byte, giá trị mặc định và tập giá trị hợp lệ. |

Template là nguồn tra cứu đầy đủ từng khóa của schema này. Mỗi tùy chọn mới phải được thêm cùng chú thích về ý nghĩa, kiểu, đơn vị, mặc định, điều kiện bắt buộc, phạm vi và ảnh hưởng; đồng bộ bộ đọc cấu hình, kiểm tra và tài liệu của chức năng. Không thêm tùy chọn chỉ được đọc ngầm trong một script hoặc gói.

Giá trị `INUZ_API_PORT` được bộ điều khiển đưa tới `server.port`, các khóa DB tới cấu hình JDBC/pool, khóa GraphQL tới cấu hình giới hạn của `platform/graphql`, khóa tenant/JWT tới module sở hữu. Đó là ánh xạ được khai báo và kiểm tra, không phải giả định Spring Boot tự đọc mọi tên `INUZ_*`. Đối với logging, bộ ghi chung nhận chính sách hiệu lực; các khóa không tương đương hoàn toàn với cấu hình Logback có sẵn.

## Kiểm tra và áp dụng

Kiểm tra theo hai mức. Khi tạo tệp, xác nhận cú pháp, schema, khóa, kiểu, tập giá trị và quan hệ giữa các tùy chọn. Trước khi chạy dịch vụ, kiểm tra thêm artifact, công cụ, quyền thư mục, thông tin xác thực, chứng thư, cổng và kết nối thực tế trong phạm vi đã chọn. Các giá trị mật khẩu và đường dẫn khóa còn trống trong template được phép ở bước tạo tệp, nhưng chặn thao tác cần chúng.

`false` ở `INUZ_DOCKER_ENABLED` không đòi Docker, Compose hoặc tệp Compose phải tồn tại. `true` yêu cầu bộ điều khiển Docker đã có và cấu hình tương ứng hợp lệ; không tự đổi về native khi thiếu. Cơ sở dữ liệu bên ngoài không cần công cụ quản lý cục bộ nhưng vẫn phải vượt kiểm tra kết nối/quyền. `start --build` không đồng nghĩa được chạy migration nếu chính sách chưa cho phép.

Một lần thực thi dùng ảnh chụp cấu hình đã kiểm tra và dấu vân tay của tệp để phát hiện thay đổi giữa kiểm tra và thao tác. Không đọc lại từng khóa ở các thời điểm khác nhau. Thay đổi chế độ chạy, cổng, kết nối và logging có hiệu lực sau lần khởi động được kiểm tra tiếp theo; chưa có hợp đồng nạp lại nóng. Nếu cấu hình đổi trong khi đang xác nhận thao tác dữ liệu, hủy xác nhận và yêu cầu kiểm tra lại.

Lỗi cấu hình dùng các mã trong [danh mục cấu hình và logging](../reference/diagnostics/CONFIGURATION_AND_LOGGING.md). Kết quả phải nêu tên khóa, nguồn cấu hình, lý do và cách sửa; không in mật khẩu, nội dung khóa hoặc toàn bộ cấu hình thực.

[Điều hướng tài liệu](../INDEX.md)
