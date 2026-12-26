[Điều hướng tài liệu](../NAVIGATION.md)

# Vận hành và kiểm thử

## 11. Vận hành và chất lượng

### 11.1. Quan sát hệ thống

Inuz thu thập chỉ số hoạt động, nhật ký và thông tin về quá trình một yêu cầu đi qua các thành phần (tracing), theo [bộ công nghệ quan sát hệ thống](TECHNOLOGY_STACK.md#310-quan-sát-hệ-thống-và-vận-hành). Spring Boot Actuator và Micrometer xuất chỉ số theo định dạng Prometheus; Micrometer Tracing tạo thông tin theo dõi và xuất theo OpenTelemetry [22](https://docs.micrometer.io/)[23](https://opentelemetry.io/docs/). Nhật ký có định dạng JSON. Nếu yêu cầu có mã theo dõi `traceId` và mã tổ chức `tenantId`, ghi chúng vào nhật ký để người vận hành có thể lần theo quá trình xử lý. Ghi tên thao tác GraphQL nếu xác định được, thời gian thực thi và số trường được xử lý để phát hiện truy vấn chậm; không ghi toàn bộ truy vấn, biến đầu vào hoặc thông tin xác thực nếu chúng chứa dữ liệu nhạy cảm. Không dùng mã tenant, mã người dùng hoặc mã theo dõi làm nhãn chỉ số có số lượng giá trị không giới hạn. Lỗi chưa được xử lý được gửi đến Sentry khi sản phẩm sử dụng công cụ này.

### 11.2. Đóng gói và triển khai

Ứng dụng Spring Boot được đóng gói thành Docker image bằng Cloud Native Buildpacks thông qua tác vụ `bootBuildImage` của project Gradle khởi chạy. Ví dụ ứng dụng thương mại điện tử dùng `./gradlew :app:ecommerce:bootBuildImage` khi project đó được khai báo. Chỉ đóng gói project đã có cấu hình xây dựng; không giả định mọi module là một ứng dụng có thể khởi chạy. Môi trường phát triển khai báo các dịch vụ cần dùng trong `compose.yaml`, trong đó có PostgreSQL khi ứng dụng cần truy cập dữ liệu; chỉ bật Redis hoặc MinIO khi module được sử dụng cần đến dịch vụ đó. Docker Compose quản lý các dịch vụ theo cấu hình môi trường đã chọn; [hợp đồng CLI](CLI_CONTRACT.md) quy định cách khởi động và dừng. Chỉ sử dụng tính năng tích hợp Docker Compose của Spring Boot trong môi trường phát triển nếu nó không điều khiển cùng dịch vụ với CLI hoặc công cụ quản lý khác. Mỗi môi trường có một cơ chế chịu trách nhiệm tạo, khởi động và dừng dịch vụ. Tách trạng thái container đang chạy khỏi khả năng ứng dụng tiếp nhận yêu cầu; chỉ chuyển sang bước phụ thuộc khi kiểm tra trạng thái sẵn sàng thành công.

### Cấu hình môi trường

Mỗi môi trường có một cấu hình xác định rõ ứng dụng, tên dự án Docker Compose, những dịch vụ được bật, đường dẫn cấu hình, vùng lưu dữ liệu và địa chỉ kết nối. Cấu hình phải cho phép xác định duy nhất phạm vi của một bộ dịch vụ. Môi trường phát triển, kiểm thử và vận hành chính thức không dùng chung thông tin xác thực hoặc vùng lưu dữ liệu nếu chưa xác định và chấp thuận nhu cầu. Phân biệt cấu hình môi trường của Inuz với profile của Docker Compose và Spring Boot; [hợp đồng CLI](CLI_CONTRACT.md#9-profile-môi-trường) mô tả cách chọn môi trường.

Tệp cấu hình mẫu nêu tên biến, công dụng, kiểu giá trị, điều kiện bắt buộc và giá trị minh họa an toàn. Đặt cấu hình không nhạy cảm dùng chung ở một nơi, không ghi lại cùng số cổng hay địa chỉ kết nối trong nhiều script. Tệp cấu hình thực tế của môi trường không được ghi vào kho mã khi chứa bí mật. Không mặc nhiên cấp giá trị cho biến bắt buộc bị thiếu. Chỉ tạo bí mật mới khi chưa có giá trị và thao tác được phép thực hiện; không ghi đè xác thực đang được dùng bởi dịch vụ hay dữ liệu hiện có.

Dùng biến môi trường hoặc kho bí mật được chủ dự án chọn; không đưa bí mật vào đối số dòng lệnh, Docker image, tài nguyên bản dịch, nhật ký hoặc kết quả kiểm tra cấu hình. Giới hạn quyền đọc tệp chứa bí mật. Kiểm tra cả dữ liệu truyền vào công cụ xây dựng và nội dung gói phân phối theo [nguyên tắc bảo vệ nguồn](DEVELOPMENT_GUIDE.md#đóng-góp-review-và-bảo-vệ-nguồn). Khi thay cấu hình kết nối, xác nhận ứng dụng và dịch vụ đọc cùng giá trị, kiểm tra lại quyền truy cập và trạng thái sẵn sàng.

### Phân bổ cổng dịch vụ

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

### Sao lưu và phục hồi

Bản sao lưu có thể chứa dữ liệu nhạy cảm của nhiều tenant; lưu bên ngoài vùng dữ liệu sẽ bị thay đổi hoặc xóa, giới hạn quyền đọc và bảo vệ thông tin xác thực. Ghi loại dữ liệu, môi trường nguồn, thời điểm tạo, phiên bản cấu trúc dữ liệu, tên công cụ, phạm vi dữ liệu và giá trị kiểm tra tính toàn vẹn. Không lưu thông tin kết nối chứa mật khẩu trong phần mô tả bản sao lưu. Chỉ coi bản sao lưu có thể sử dụng khi đã kiểm tra định dạng, toàn vẹn và khả năng phục hồi phù hợp với dữ liệu cần giữ.

Trước khi thay đổi cấu trúc cơ sở dữ liệu có nguy cơ mất dữ liệu, kiểm tra các bước migration trên bản dữ liệu thử nghiệm. Xác định khả năng tương thích giữa mã ứng dụng trước/sau và cấu trúc dữ liệu; chuẩn bị cách phục hồi nếu bước thay đổi thất bại. Không chạy tự động công việc đảo ngược chỉ vì tên lệnh là `rollback`; chỉ phục hồi theo quy trình đã được xác nhận. Khi cần sao lưu đồng thời cơ sở dữ liệu và kho tệp, xác định cách bảo đảm hai phần dữ liệu nhất quán, tránh tuyên bố có thể phục hồi hoàn chỉnh từ hai bản sao ở các thời điểm không phù hợp.

Với việc phục hồi, xác minh môi trường đích, phạm vi, phiên bản dữ liệu và tình trạng bản sao lưu; dừng các dịch vụ có thể ghi dữ liệu vào đích. Giữ bản sao lưu của dữ liệu hiện tại nếu cần bảo toàn. Thử phục hồi trong môi trường biệt lập trước khi phục hồi dữ liệu quan trọng. Sau khi thực hiện, xác nhận kết nối, cấu trúc, dữ liệu cần giữ và quyền truy cập theo tenant, rồi mới cho phép dịch vụ nhận yêu cầu. Hành vi lệnh được quy định trong [hợp đồng CLI](CLI_CONTRACT.md).

### Xử lý sự cố

| Dấu hiệu | Kiểm tra | Cách xử lý |
|---|---|---|
| Thiếu biến hoặc cổng không hợp lệ | Đối chiếu tên môi trường, tệp cấu hình và bảng cổng; xác định biến còn thiếu. | Bổ sung giá trị hợp lệ trong cấu hình đã chọn; không dùng cổng mặc định. |
| Cổng bị chiếm | Xác định tiến trình hoặc container đang sử dụng, địa chỉ và cổng công bố. | Chỉ giải phóng cổng nếu tài nguyên thuộc phạm vi quản lý và thao tác được phép, hoặc sửa cấu hình sau khi xác nhận một cổng phù hợp. Không tự dừng tiến trình khác. |
| Container đang chạy nhưng ứng dụng chưa sẵn sàng | Đọc kết quả kiểm tra trạng thái hoạt động, nhật ký đã che dữ liệu bí mật, kết nối cơ sở dữ liệu và tình trạng migration. | Khắc phục nguyên nhân; không bỏ kiểm tra trạng thái để báo khởi động thành công. |
| Cơ sở dữ liệu từ chối truy cập | Kiểm tra kết nối, tài khoản ứng dụng, tenant đã xác thực, giao dịch và chính sách RLS. | Sửa cách thiết lập quyền hoặc ngữ cảnh; không cấp quyền vượt RLS để xử lý lỗi thông thường. |
| Migration thất bại | Xác định phiên bản, trạng thái giao dịch, lịch sử Flyway và phần dữ liệu đã thay đổi. | Dừng bước phụ thuộc; chọn sửa tiếp hoặc phục hồi theo tình trạng thực tế và bản sao lưu đã kiểm tra. Không xóa hoặc chỉnh lịch sử migration để bỏ qua lỗi. |
| Thông báo hoặc sự kiện chưa được xử lý | Kiểm tra trạng thái công bố, tenant, lỗi của thành phần nhận và tác động đã phát sinh. | Gửi lại theo cơ chế có kiểm soát đã kiểm chứng; không gửi lặp nếu chưa xác định kết quả tác động ngoài hệ thống. |

Các bước trên mô tả cách xác minh vấn đề. Dùng những lệnh CLI tương ứng khi các lệnh đã được triển khai; không xem ví dụ hợp đồng là bằng chứng đã có công cụ chạy được.

### 11.3. Chiến lược kiểm thử

Kiểm thử được tổ chức theo bốn phần của kiến trúc Hexagonal. Kiểm thử quy tắc nghiệp vụ (`domain`) chạy bằng Java thuần, không cần Spring. Kiểm thử phần điều phối chức năng (`application`) sử dụng các lớp giả lập giao diện kết nối ra bên ngoài trong bộ nhớ, vì vậy không cần cơ sở dữ liệu. Kiểm thử các lớp kết nối công nghệ (`adapter`) sử dụng công nghệ thực tế: kiểm tra lớp lưu trữ dữ liệu và chính sách bảo vệ từng dòng (RLS) trên PostgreSQL bằng Testcontainers [21](https://testcontainers.com/), còn lớp GraphQL sử dụng `GraphQlTester` để gửi truy vấn và đối chiếu kết quả. Kiểm thử module bằng `@ApplicationModuleTest` để kiểm tra việc phối hợp thành phần và sự kiện trong module. Khi kiểm tra tương tác nhiều module, chọn phạm vi nạp phù hợp hoặc dùng kiểm thử ứng dụng; không coi việc nạp một module là nghiệm thu toàn hệ thống.

Các trường hợp phải kiểm tra khi chức năng tương ứng được triển khai:

- Tenant A không đọc, ghi hoặc liên kết dữ liệu của tenant B, kể cả truy vấn SQL trực tiếp; thiếu tenant hoặc ngữ cảnh sai phải bị từ chối. Kiểm tra kết nối được tái sử dụng, giao dịch mới, tác vụ nền và sự kiện.
- Các thao tác có quyền và không có quyền, truy vấn lồng nhau, phân trang, giới hạn truy vấn và lỗi GraphQL theo hợp đồng; đổi ngôn ngữ không đổi mã lỗi.
- Khi ứng dụng chỉ dùng một phần module, schema, tài nguyên dịch, migration và các thành phần được chọn được nạp đầy đủ; không cần dịch vụ từ module không được chọn.
- Sự kiện bị lỗi, gửi lại và xử lý trùng không tạo thêm tác động; giao dịch bị hủy không công bố thành công nghiệp vụ.
- CLI từ chối cấu hình sai, phạm vi xung đột, cổng mặc định hoặc bị chiếm, bảo toàn dữ liệu và bí mật; kiểm tra sao lưu/phục hồi bằng dữ liệu thử nghiệm. Không nghiệm thu công cụ ghi/xóa bằng môi trường chứa dữ liệu thật cần giữ.

Chạy `ApplicationModules.of(...).verify()` và kiểm tra ArchUnit trong quy trình tích hợp liên tục để chặn phụ thuộc sai giữa module và các gói. Dùng JaCoCo để theo dõi phần mã nguồn `domain` và `application` được thực thi trong kiểm thử; tỷ lệ bao phủ không thay thế các trường hợp kiểm tra đúng hành vi và quyền. PIT áp dụng cho module có nghiệp vụ phức tạp theo [điều kiện lựa chọn thư viện](TECHNOLOGY_STACK.md#311-kiểm-thử-và-chất-lượng-mã).

[Điều hướng tài liệu](../NAVIGATION.md)
