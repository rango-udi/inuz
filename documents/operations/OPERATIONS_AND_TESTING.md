[Điều hướng tài liệu](../INDEX.md)

# Vận hành và kiểm thử


## Quan sát hệ thống

Nhật ký vận hành được ghi vào tệp theo [hợp đồng ghi nhật ký](LOGGING.md): JSONL hoặc text có cấu trúc, nhãn phân loại độc lập, mã chẩn đoán, phân luồng theo gói, giới hạn byte và lịch tách tệp. Cấu hình nằm trong `inuz.settings`. Không ghi bí mật, toàn bộ truy vấn hoặc dữ liệu đầu vào nhạy cảm; chỉ thêm `traceId`, tenant đã xác thực và tên thao tác khi có phạm vi được phép. Nhật ký kiểm toán nghiệp vụ trong cơ sở dữ liệu có quy tắc bảo toàn riêng.

Actuator và Micrometer cung cấp trạng thái và chỉ số khi được cấu hình. Khi có bộ thu, xuất chỉ số theo Prometheus và thông tin theo dõi yêu cầu qua OpenTelemetry theo [bộ công nghệ quan sát](../design/TECHNOLOGY_STACK.md#quan-sát-hệ-thống-và-vận-hành). Không dùng tenant, người dùng hoặc `traceId` làm nhãn chỉ số có số lượng giá trị không giới hạn. Sentry và các nơi lưu nhật ký, thông tin theo dõi yêu cầu bên ngoài chỉ được thêm khi sản phẩm có nhu cầu.

## Đóng gói và triển khai

[Hai chế độ thực thi](RUNTIME_MODES.md) dùng cùng danh mục dịch vụ và CLI. Chế độ trực tiếp tạo và chạy JAR bằng Java; Docker sử dụng thành phần tích hợp Compose và Buildpacks dùng chung khi `INUZ_DOCKER_ENABLED=true`. Giai đoạn đầu không yêu cầu Docker để phát triển hoặc chạy trực tiếp. Khi có bộ điều khiển Docker, mọi dịch vụ đăng ký vào cùng điểm tích hợp thay vì tự quản lý container.

Tác vụ `bootBuildImage` chỉ dùng cho dự án ứng dụng đã có cấu hình xây dựng khi chọn Docker. Dịch vụ bên ngoài chỉ được kiểm tra kết nối, không bị CLI khởi động hoặc dừng. Mỗi môi trường có đúng một bộ điều khiển đang giữ quyền quản lý. Không để tích hợp Compose của Spring Boot đồng thời điều khiển dịch vụ của CLI; PID tồn tại hoặc container đang chạy chưa chứng minh ứng dụng sẵn sàng.

## Cấu hình môi trường

[inuz.settings](SETTINGS.md) là nguồn chính cho biến, cổng, đường dẫn, ghi nhật ký, chế độ thực thi và tham chiếu bí mật. [Tệp mẫu](../../inuz.settings.template) chứa giá trị mặc định cùng chú thích tiếng Anh cho từng tùy chọn. Khởi tạo chỉ tạo tệp còn thiếu và giữ nguyên tệp hiện có; mỗi lần chạy sau sử dụng cùng một bản cấu hình đã đọc và kiểm tra. Không duy trì nhiều tệp `.env` theo gói.

Các môi trường độc lập chọn tệp cấu hình khác nhau khi cần, nhưng mỗi bộ dịch vụ chỉ có một tệp hiệu lực. `INUZ_ENVIRONMENT` nhận diện môi trường; `--profile` kiểm tra tên đó, không tự chuyển tệp. Giữ dữ liệu, tên dự án và thông tin xác thực tách biệt giữa các môi trường; không tự chọn `prod` hoặc ghi đè bí mật. Bí mật có thể được cấp từ nguồn được bảo vệ, còn đường dẫn và thông tin cấu hình vẫn được quản lý tập trung.

Đặt quyền truy cập hạn chế cho tệp cấu hình, tệp khóa, nhật ký và đầu ra cấu hình trung gian. Không đưa chúng vào Git, Docker image, nhật ký hoặc đối số dòng lệnh. `config show` chỉ rõ nguồn của khóa và che bí mật; cùng giá trị hiệu lực được truyền cho backend, công cụ xây dựng và thành phần tích hợp dịch vụ. Lỗi và cảnh báo dùng [danh mục chẩn đoán](../reference/diagnostics/INDEX.md), gồm cả CLI, Gradle, thư viện phụ thuộc và Docker.

## Phân bổ cổng dịch vụ

Mọi dịch vụ do Inuz quản lý phải được khai báo cổng tiếp nhận kết nối trong cấu hình của dự án và môi trường. Không sử dụng cổng mà công nghệ hoặc Docker image chọn khi thiếu cấu hình. Quy tắc áp dụng cho ứng dụng, cơ sở dữ liệu, bộ nhớ đệm, lưu trữ tệp, công cụ quản trị, cổng chuyển tiếp yêu cầu, giao diện người dùng và hệ thống giám sát, cả cổng tiếp nhận kết nối bên trong container và cổng công bố trên máy chủ. Ví dụ, không sử dụng các cổng mặc định `80`, `443`, `8080`, `8000`, `3000`, `5173`, `5432`, `3306`, `6379`, `9000`, `9001`, `9090` hoặc những cổng mặc định khác của công nghệ được sử dụng.

Bảng sau quy định cổng cho một bộ dịch vụ trong môi trường phát triển. Chỉ khai báo dịch vụ tùy chọn nếu môi trường sử dụng dịch vụ đó. Mỗi dịch vụ đọc cổng từ biến môi trường được chỉ định.

| Dịch vụ | Biến môi trường | Cổng phân bổ |
|---|---|---:|
| Backend API | `INUZ_API_PORT` | 18720 |
| Actuator khi sử dụng cổng quản trị độc lập | `INUZ_MANAGEMENT_PORT` | 18721 |
| PostgreSQL | `INUZ_DB_PORT` | 18722 |
| Redis | `INUZ_REDIS_PORT` | 18723 |
| MinIO API | `INUZ_STORAGE_API_PORT` | 18724 |
| MinIO Console | `INUZ_STORAGE_CONSOLE_PORT` | 18725 |

Khi thêm dịch vụ, chọn cổng khác cổng mặc định của công nghệ và các cổng đã được phân bổ. Kiểm tra giá trị là số nguyên trong khoảng 1–65535, không bị hệ điều hành dành trước. Kiểm tra xung đột cổng theo địa chỉ và giao thức trên đúng không gian mạng: hai container trên mạng khác nhau có thể lắng nghe cùng số nếu không xung đột cổng công bố, nhưng vẫn phải tuân theo bảng phân bổ của dự án. Chỉ kiểm tra tiến trình chiếm cổng trên máy chủ đối với cổng công bố hoặc dịch vụ chạy trực tiếp trên máy chủ. Bảng phân bổ không xác nhận cổng đang rảnh trên từng máy. Với nhiều bộ dịch vụ độc lập, giữ cổng lắng nghe đã phân bổ trong cấu hình thích hợp và khai báo cổng công bố khác nhau khi cần. Mỗi môi trường phải có cấu hình cổng trước khi khởi động. Nếu thiếu hoặc sai giá trị, từ chối khởi động; không dùng cổng mặc định, chọn cổng cố định khác hoặc ghi đè cấu hình. Khi một máy chạy nhiều bộ dịch vụ, mỗi bộ phải có cổng công bố không xung đột; nếu cổng trên máy chủ khác cổng tiếp nhận kết nối trong container, khai báo biến như `INUZ_API_HOST_PORT` thay vì viết số cổng trực tiếp trong nhiều tập lệnh.

Cấu hình Docker Compose phải xác định cổng mà mỗi dịch vụ sử dụng để tiếp nhận kết nối. Nếu dịch vụ cần được truy cập từ bên ngoài container, cấu hình phải xác định thêm cổng công bố trên máy chủ. Chỉ đổi cổng công bố trong Docker Compose nhưng giữ cổng mặc định của dịch vụ trong container không đáp ứng quy tắc.

Khi thay đổi cổng của dịch vụ, cần cập nhật địa chỉ kết nối được sử dụng bởi ứng dụng, các lệnh kiểm tra trạng thái hoạt động, công cụ thay đổi cấu trúc cơ sở dữ liệu, công cụ sao lưu và phục hồi dữ liệu, hệ thống thu thập chỉ số và máy chủ chuyển tiếp yêu cầu. Ví dụ Spring Boot đọc `server.port` từ `${INUZ_API_PORT}`; PostgreSQL đọc cổng được cấp từ cấu hình máy chủ cơ sở dữ liệu. Các ứng dụng kết nối tới dịch vụ bằng tên dịch vụ trong mạng Docker và cổng tiếp nhận kết nối của nó.

Không công bố cổng cơ sở dữ liệu, bộ nhớ đệm, giao diện quản trị lưu trữ hoặc quản trị ứng dụng ra máy chủ nếu không cần truy cập từ bên ngoài mạng Docker. Khi cần truy cập từ cùng máy chủ, giới hạn cổng vào địa chỉ loopback (ví dụ `127.0.0.1`) và kiểm soát quyền truy cập. Đổi số cổng không thay thế tường lửa, xác thực, TLS hoặc phân tách mạng.

Đối với dịch vụ bên ngoài mà Inuz không quản lý, lưu cổng kết nối do giao thức hoặc nhà cung cấp quy định trong cấu hình. Nếu thành phần bắt buộc sử dụng cổng theo giao thức hoặc không cho phép đổi cổng tiếp nhận kết nối, chủ dự án phải chấp thuận ngoại lệ cụ thể trước khi đưa thành phần vào môi trường. Khi kiểm thử biệt lập, hệ điều hành có thể cấp cổng tạm thời trên máy chủ; kiểm thử đọc giá trị được cấp thay vì ghi cứng cổng mặc định. Kiểm thử triển khai phải xác nhận các dịch vụ thực sự tiếp nhận kết nối trên cổng đã phân bổ.

Trước khi khởi động, các kiểm tra theo [hợp đồng CLI](CLI_CONTRACT.md#validate--kiểm-tra-điều-kiện-vận-hành) phải phát hiện cấu hình cổng thiếu, sai, sử dụng cổng mặc định, xung đột giữa dịch vụ hoặc bị tiến trình khác chiếm trên máy chủ. Khi kiểm tra thất bại, báo tên dịch vụ, biến môi trường, cổng, cấu hình môi trường và nguyên nhân. Nếu cổng đang được chính container dịch vụ đã chọn sử dụng, xác nhận quyền sở hữu tài nguyên thay vì coi đó là tiến trình bên ngoài; kiểm tra lại sau khi khởi động. Không dừng tiến trình khác hoặc thay đổi giá trị đã khai báo thay cho người vận hành. Sau khi khởi chạy, xác nhận cổng thực tế, địa chỉ kết nối và trạng thái sẵn sàng của từng dịch vụ.

## Sao lưu và phục hồi

Bản sao lưu có thể chứa dữ liệu nhạy cảm của nhiều tenant; lưu bên ngoài vùng dữ liệu sẽ bị thay đổi hoặc xóa, giới hạn quyền đọc và bảo vệ thông tin xác thực. Ghi loại dữ liệu, môi trường nguồn, thời điểm tạo, phiên bản cấu trúc dữ liệu, tên công cụ, phạm vi dữ liệu và giá trị kiểm tra tính toàn vẹn. Không lưu thông tin kết nối chứa mật khẩu trong phần mô tả bản sao lưu. Chỉ coi bản sao lưu có thể sử dụng khi đã kiểm tra định dạng, toàn vẹn và khả năng phục hồi phù hợp với dữ liệu cần giữ.

Trước khi thay đổi cấu trúc cơ sở dữ liệu có nguy cơ mất dữ liệu, kiểm tra các bước migration trên bản dữ liệu thử nghiệm. Xác định khả năng tương thích giữa mã ứng dụng trước/sau và cấu trúc dữ liệu; chuẩn bị cách phục hồi nếu bước thay đổi thất bại. Không chạy tự động công việc đảo ngược chỉ vì tên lệnh là `rollback`; chỉ phục hồi theo quy trình đã được xác nhận. Khi cần sao lưu đồng thời cơ sở dữ liệu và kho tệp, xác định cách bảo đảm hai phần dữ liệu nhất quán, tránh tuyên bố có thể phục hồi hoàn chỉnh từ hai bản sao ở các thời điểm không phù hợp.

Với việc phục hồi, xác minh môi trường đích, phạm vi, phiên bản dữ liệu và tình trạng bản sao lưu; dừng các dịch vụ có thể ghi dữ liệu vào đích. Giữ bản sao lưu của dữ liệu hiện tại nếu cần bảo toàn. Thử phục hồi trong môi trường biệt lập trước khi phục hồi dữ liệu quan trọng. Sau khi thực hiện, xác nhận kết nối, cấu trúc, dữ liệu cần giữ và quyền truy cập theo tenant, rồi mới cho phép dịch vụ nhận yêu cầu. Hành vi lệnh được quy định trong [hợp đồng CLI](CLI_CONTRACT.md).

## Xử lý sự cố

| Dấu hiệu | Kiểm tra | Cách xử lý |
|---|---|---|
| Thiếu biến hoặc cổng không hợp lệ | Đối chiếu tên môi trường, tệp cấu hình và bảng cổng; xác định biến còn thiếu. | Bổ sung giá trị hợp lệ trong cấu hình đã chọn; không dùng cổng mặc định. |
| Cổng bị chiếm | Xác định tiến trình hoặc container đang sử dụng, địa chỉ và cổng công bố. | Chỉ giải phóng cổng nếu tài nguyên thuộc phạm vi quản lý và thao tác được phép, hoặc sửa cấu hình sau khi xác nhận một cổng phù hợp. Không tự dừng tiến trình khác. |
| Container đang chạy nhưng ứng dụng chưa sẵn sàng | Đọc kết quả kiểm tra trạng thái hoạt động, nhật ký đã che dữ liệu bí mật, kết nối cơ sở dữ liệu và tình trạng migration. | Khắc phục nguyên nhân; không bỏ kiểm tra trạng thái để báo khởi động thành công. |
| Cơ sở dữ liệu từ chối truy cập | Kiểm tra kết nối, tài khoản ứng dụng, tenant đã xác thực, giao dịch và chính sách RLS. | Sửa cách thiết lập quyền hoặc ngữ cảnh; không cấp quyền vượt RLS để xử lý lỗi thông thường. |
| Migration thất bại | Xác định phiên bản, trạng thái giao dịch, lịch sử Flyway và phần dữ liệu đã thay đổi. | Dừng bước phụ thuộc; chọn sửa tiếp hoặc phục hồi theo tình trạng thực tế và bản sao lưu đã kiểm tra. Không xóa hoặc chỉnh lịch sử migration để bỏ qua lỗi. |
| Thông báo hoặc sự kiện chưa được xử lý | Kiểm tra trạng thái công bố, tenant, lỗi của thành phần nhận và tác động đã phát sinh. | Gửi lại theo cơ chế có kiểm soát đã kiểm chứng; không gửi lặp nếu chưa xác định kết quả tác động ngoài hệ thống. |

Các bước trên mô tả cách xác minh vấn đề. Dùng những lệnh CLI tương ứng khi các lệnh đã được triển khai; không xem ví dụ hợp đồng là bằng chứng đã có công cụ chạy được.

## Chiến lược kiểm thử

Kiểm thử được tổ chức theo bốn phần của kiến trúc Hexagonal. Phần quy tắc nghiệp vụ (`domain`) chạy bằng Java thuần, không cần Spring. Phần điều phối chức năng (`application`) dùng các lớp mô phỏng giao diện kết nối ra bên ngoài trong bộ nhớ, vì vậy không cần cơ sở dữ liệu. Phần kết nối công nghệ (`adapter`) được kiểm thử với công nghệ thực tế: xác nhận lưu trữ và RLS trên PostgreSQL chạy trực tiếp được cấp riêng hoặc Testcontainers [21](https://testcontainers.com/) khi có Docker; cả hai phải kiểm tra cùng các điều kiện bắt buộc. Lớp GraphQL dùng `GraphQlTester` để gửi truy vấn và đối chiếu kết quả. Dùng `@ApplicationModuleTest` để kiểm tra phối hợp thành phần và sự kiện trong một module. Với tương tác nhiều module, chọn phạm vi nạp phù hợp hoặc kiểm thử ứng dụng; nạp được một module chưa chứng minh toàn hệ thống hoạt động đúng.

Các trường hợp phải kiểm tra khi chức năng tương ứng được triển khai:

- Tệp cấu hình được tạo lặp lại mà không ghi đè, không thực thi biểu thức và không lộ bí mật; chế độ chạy trực tiếp không yêu cầu Docker.
- Bộ ghi nhật ký đáp ứng các điều kiện về hạn mức dung lượng, ngưỡng, lịch, múi giờ, DST và ghi đồng thời trong [hợp đồng ghi nhật ký](LOGGING.md#điều-kiện-kiểm-chứng).
- Mỗi nhánh lỗi đã biết có mã, thông báo, mức và trạng thái đúng trong [danh mục chẩn đoán](../reference/diagnostics/INDEX.md); mã dự phòng không che việc thiếu ánh xạ.

- Tenant A không đọc, ghi hoặc liên kết dữ liệu của tenant B, kể cả truy vấn SQL trực tiếp; thiếu tenant hoặc ngữ cảnh sai phải bị từ chối. Kiểm tra kết nối được tái sử dụng, giao dịch mới, tác vụ nền và sự kiện.
- Các thao tác có quyền và không có quyền, truy vấn lồng nhau, phân trang, giới hạn truy vấn và lỗi GraphQL theo hợp đồng; đổi ngôn ngữ không đổi mã lỗi.
- Khi ứng dụng chỉ dùng một phần module, schema, tài nguyên dịch, migration và các thành phần được chọn được nạp đầy đủ; không cần dịch vụ từ module không được chọn.
- Sự kiện bị lỗi, gửi lại và xử lý trùng không tạo thêm tác động; giao dịch bị hủy không công bố thành công nghiệp vụ.
- CLI từ chối cấu hình sai, phạm vi xung đột, cổng mặc định hoặc bị chiếm, bảo toàn dữ liệu và bí mật; kiểm tra sao lưu/phục hồi bằng dữ liệu thử nghiệm. Không nghiệm thu công cụ ghi/xóa bằng môi trường chứa dữ liệu thật cần giữ.

Chạy `ApplicationModules.of(...).verify()` và kiểm tra ArchUnit trong quy trình tích hợp liên tục để chặn phụ thuộc sai giữa module và các gói. Dùng JaCoCo để theo dõi phần mã nguồn `domain` và `application` được thực thi trong kiểm thử; tỷ lệ bao phủ không thay thế các trường hợp kiểm tra đúng hành vi và quyền. PIT áp dụng cho module có nghiệp vụ phức tạp theo [điều kiện lựa chọn thư viện](../design/TECHNOLOGY_STACK.md#kiểm-thử-và-chất-lượng-mã).

[Điều hướng tài liệu](../INDEX.md)
