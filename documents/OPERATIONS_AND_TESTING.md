[Điều hướng tài liệu](../NAVIGATION.md)

# Vận hành và kiểm thử



## 11. Vận hành và chất lượng

### 11.1. Quan sát hệ thống

Inuz thu thập chỉ số hoạt động, nhật ký và thông tin về quá trình một yêu cầu đi qua các thành phần (tracing), theo [bộ công nghệ quan sát hệ thống](TECHNOLOGY_STACK.md#310-quan-sát-hệ-thống-và-vận-hành). Spring Boot Actuator và Micrometer xuất chỉ số theo định dạng Prometheus; Micrometer Tracing tạo thông tin theo dõi và xuất theo OpenTelemetry [22](https://docs.micrometer.io/)[23](https://opentelemetry.io/docs/). Nhật ký có định dạng JSON. Nếu yêu cầu có mã theo dõi `traceId` và mã tổ chức `tenantId`, ghi chúng vào nhật ký để người vận hành có thể lần theo quá trình xử lý. Mỗi yêu cầu GraphQL ghi tên thao tác, thời gian thực thi và số trường được xử lý để phát hiện truy vấn chậm. Lỗi chưa được xử lý được gửi đến Sentry khi sản phẩm sử dụng công cụ này.

### 11.2. Đóng gói và triển khai

Ứng dụng được đóng gói thành Docker image bằng Cloud Native Buildpacks với lệnh `./gradlew bootBuildImage`. Môi trường phát triển khai báo PostgreSQL trong `compose.yaml`; chỉ bật Redis hoặc MinIO khi module được sử dụng cần đến dịch vụ đó. Docker Compose quản lý các dịch vụ theo cấu hình môi trường đã chọn; [hợp đồng CLI](CLI_CONTRACT.md) quy định cách khởi động và dừng. Chỉ sử dụng tính năng tích hợp Docker Compose của Spring Boot trong môi trường phát triển nếu nó không điều khiển cùng dịch vụ với một cơ chế khác.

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

Khi thêm dịch vụ, chọn cổng khác cổng mặc định của công nghệ và các cổng đã được phân bổ. Kiểm tra giá trị nằm trong phạm vi hợp lệ, không bị hệ điều hành dành trước và không bị tiến trình khác sử dụng. Bảng phân bổ không xác nhận cổng đang rảnh trên từng máy. Mỗi môi trường phải có cấu hình cổng trước khi khởi động. Nếu thiếu hoặc sai giá trị, từ chối khởi động; không dùng cổng mặc định, chọn cổng cố định khác hoặc ghi đè cấu hình. Khi một máy chạy nhiều bộ dịch vụ, mỗi bộ phải có cổng công bố không xung đột; nếu cổng trên máy chủ khác cổng tiếp nhận kết nối trong container, khai báo biến như `INUZ_API_HOST_PORT` thay vì viết số cổng trực tiếp trong nhiều tập lệnh.

Cấu hình Docker Compose phải xác định cổng mà mỗi dịch vụ sử dụng để tiếp nhận kết nối. Nếu dịch vụ cần được truy cập từ bên ngoài container, cấu hình phải xác định thêm cổng công bố trên máy chủ. Chỉ đổi cổng công bố trong Docker Compose nhưng giữ cổng mặc định của dịch vụ trong container không đáp ứng quy tắc.

Khi thay đổi cổng của dịch vụ, cần cập nhật địa chỉ kết nối được sử dụng bởi ứng dụng, các lệnh kiểm tra trạng thái hoạt động, công cụ thay đổi cấu trúc cơ sở dữ liệu, công cụ sao lưu và phục hồi dữ liệu, hệ thống thu thập chỉ số và máy chủ chuyển tiếp yêu cầu. Ví dụ Spring Boot đọc `server.port` từ `${INUZ_API_PORT}`; PostgreSQL đọc cổng được cấp từ cấu hình máy chủ cơ sở dữ liệu. Các ứng dụng kết nối tới dịch vụ bằng tên dịch vụ trong mạng Docker và cổng tiếp nhận kết nối của nó.

Không công bố cổng cơ sở dữ liệu, bộ nhớ đệm, giao diện quản trị lưu trữ hoặc quản trị ứng dụng ra máy chủ nếu không cần truy cập từ bên ngoài mạng Docker. Khi cần truy cập cục bộ, giới hạn cổng trên địa chỉ loopback và kiểm soát quyền truy cập. Đổi số cổng không thay thế tường lửa, xác thực, TLS hoặc phân tách mạng.

Đối với dịch vụ bên ngoài mà Inuz không quản lý, lưu cổng kết nối do giao thức hoặc nhà cung cấp quy định trong cấu hình. Nếu thành phần bắt buộc sử dụng cổng theo giao thức hoặc không cho phép đổi cổng tiếp nhận kết nối, chủ dự án phải chấp thuận ngoại lệ cụ thể trước khi đưa thành phần vào môi trường. Khi kiểm thử biệt lập, hệ điều hành có thể cấp cổng tạm thời trên máy chủ; kiểm thử đọc giá trị được cấp thay vì ghi cứng cổng mặc định. Kiểm thử triển khai phải xác nhận các dịch vụ thực sự tiếp nhận kết nối trên cổng đã phân bổ.

Trước khi khởi động, các kiểm tra theo [hợp đồng CLI](CLI_CONTRACT.md#validate--kiểm-tra-điều-kiện-vận-hành) phải phát hiện cấu hình cổng thiếu, sai, sử dụng cổng mặc định, xung đột giữa dịch vụ hoặc bị tiến trình khác chiếm trên máy chủ. Khi kiểm tra thất bại, báo tên dịch vụ, biến môi trường, cổng, cấu hình môi trường và nguyên nhân. Không dừng tiến trình khác hoặc thay đổi giá trị đã khai báo thay cho người vận hành. Sau khi khởi chạy, xác nhận cổng thực tế, địa chỉ kết nối và trạng thái sẵn sàng của từng dịch vụ.

### 11.3. Chiến lược kiểm thử

Kiểm thử được tổ chức theo bốn phần của kiến trúc Hexagonal. Kiểm thử quy tắc nghiệp vụ (`domain`) chạy bằng Java thuần, không cần Spring. Kiểm thử phần điều phối chức năng (`application`) sử dụng các lớp giả lập giao diện kết nối ra bên ngoài trong bộ nhớ, vì vậy không cần cơ sở dữ liệu. Kiểm thử các lớp kết nối công nghệ (`adapter`) sử dụng công nghệ thực tế: kiểm tra lớp lưu trữ dữ liệu và chính sách bảo vệ từng dòng (RLS) trên PostgreSQL bằng Testcontainers [21](https://testcontainers.com/), còn lớp GraphQL sử dụng `GraphQlTester` để gửi truy vấn và đối chiếu kết quả. Kiểm thử module bằng `@ApplicationModuleTest` nạp cả module để kiểm tra cách những thành phần phối hợp qua sự kiện.

Chạy `ApplicationModules.of(...).verify()` và kiểm tra ArchUnit trong quy trình tích hợp liên tục để chặn phụ thuộc sai giữa module và các gói. JaCoCo kiểm tra tỷ lệ mã nguồn `domain` và `application` được thực thi trong kiểm thử. PIT áp dụng cho module có nghiệp vụ phức tạp theo [điều kiện lựa chọn thư viện](TECHNOLOGY_STACK.md#311-kiểm-thử-và-chất-lượng-mã).

[Điều hướng tài liệu](../NAVIGATION.md)
