[Điều hướng tài liệu](../NAVIGATION.md)

# Vận hành và kiểm thử

Quy định cách quan sát, đóng gói và kiểm thử một ứng dụng Inuz. Điều kiện nghiệm thu được xác định theo hành vi và phạm vi thay đổi.

## 11. Vận hành và chất lượng

### 11.1. Quan sát hệ thống

Inuz thu ba loại tín hiệu quan sát là chỉ số, vết và log, theo [bộ công nghệ quan sát hệ thống](TECHNOLOGY_STACK.md#310-quan-sát-hệ-thống-và-vận-hành). Spring Boot Actuator và Micrometer xuất chỉ số theo định dạng Prometheus. Vết được tạo bằng Micrometer Tracing và xuất theo OpenTelemetry. Log được ghi ở dạng JSON, và log gắn `traceId` và `tenantId` khi ngữ cảnh tương ứng tồn tại để một request có thể lần theo từ log sang vết [22](https://docs.micrometer.io/)[23](https://opentelemetry.io/docs/). Mỗi request GraphQL ghi nhận tên operation, thời gian thực thi và số trường được giải quyết, giúp phát hiện truy vấn chậm. Lỗi chưa xử lý được gửi đến Sentry khi sản phẩm bật công cụ này.

### 11.2. Đóng gói và triển khai

Ứng dụng được đóng gói thành Docker image bằng Cloud Native Buildpacks với lệnh ./gradlew bootBuildImage. Môi trường phát triển khai báo PostgreSQL trong `compose.yaml`; Redis và MinIO chỉ được bật theo nhu cầu của module và profile. Compose quản lý vòng đời service theo profile; [hợp đồng CLI](CLI_CONTRACT.md) quy định cách khởi động và dừng. Chỉ dùng tích hợp Compose của Spring Boot ở môi trường phát triển khi không tạo hai cơ chế điều phối đồng thời.

### Phân bổ cổng dịch vụ

Mọi dịch vụ thuộc môi trường do Inuz quản lý phải khai báo cổng lắng nghe theo cấu hình được xác định cho dự án và profile, không sử dụng cổng mà framework, image hoặc dịch vụ cung cấp theo cấu hình mặc định. Quy tắc áp dụng cho ứng dụng, database, cache, storage, công cụ quản trị, gateway, frontend và hệ thống quan sát khi có sử dụng, cả cổng lắng nghe trong container lẫn cổng công bố trên host. Các giá trị `80`, `443`, `8080`, `8000`, `3000`, `5173`, `5432`, `3306`, `6379`, `9000`, `9001`, `9090` và các cổng mặc định khác của từng công nghệ không được dùng làm giá trị cấu hình của Inuz. Danh sách ví dụ không phải danh sách đầy đủ.

Các cổng được cấp theo một bảng phân bổ của project. Giá trị dưới đây là phân bổ cho một stack development; dịch vụ tùy chọn chỉ được khai báo khi profile sử dụng nó. Cấu hình thực tế sử dụng các biến sau làm nguồn cho cổng lắng nghe.

| Dịch vụ | Biến môi trường | Cổng phân bổ |
|---|---|---:|
| Backend API | `INUZ_API_PORT` | 18720 |
| Actuator trên listener độc lập (nếu dùng) | `INUZ_MANAGEMENT_PORT` | 18721 |
| PostgreSQL | `INUZ_DB_PORT` | 18722 |
| Redis | `INUZ_REDIS_PORT` | 18723 |
| MinIO API | `INUZ_STORAGE_API_PORT` | 18724 |
| MinIO Console | `INUZ_STORAGE_CONSOLE_PORT` | 18725 |

Khi thêm dịch vụ, chọn giá trị khác với các cổng mặc định của công nghệ và cổng đã phân bổ; kiểm tra dải cổng hợp lệ, cổng được hệ điều hành hoặc môi trường dành riêng và xung đột thực tế. Không coi bảng là bằng chứng cổng đang rảnh. Mỗi profile khai báo rõ cổng trước khi khởi chạy; khi thiếu hoặc sai giá trị, từ chối khởi động thay vì rơi về cổng mặc định, tự chọn cổng cố định khác hoặc ghi đè cấu hình. Khi một máy chạy nhiều stack, xác định cổng công bố riêng theo từng stack. Nếu cần khác cổng lắng nghe, khai báo biến cổng host riêng (ví dụ `INUZ_API_HOST_PORT`), không rải số cổng trong script.

Cấu hình Compose phải truyền cổng lắng nghe vào ứng dụng và từng dịch vụ, đồng bộ mapping host/container, URL hoặc DSN kết nối, health check, migration, backup, restore, metrics và reverse proxy. Chỉ đổi host mapping mà giữ cổng lắng nghe mặc định của dịch vụ không đáp ứng quy tắc. Ví dụ Spring Boot đọc `server.port` từ `${INUZ_API_PORT}`, PostgreSQL đọc cổng đã cấp từ cấu hình server; client kết nối bằng service name và cổng lắng nghe của nó trên network. Cổng DB, cache, storage console và management không được công bố ra host nếu không có nhu cầu; khi cần truy cập cục bộ, bind loopback và áp dụng kiểm soát quyền. Đổi số cổng không thay thế tường lửa, xác thực, TLS hay phân vùng network.

Cổng của dịch vụ bên ngoài không do Inuz quản lý có thể bị quy định bởi giao thức hoặc nhà cung cấp; lưu giá trị đích trong cấu hình kết nối. Nếu một thành phần bắt buộc chạy trên cổng quy định của giao thức hoặc không thể đổi listener, trình chủ dự án quyết định ngoại lệ cụ thể trước khi đưa thành phần vào stack; không tự chọn ngoại lệ. Cổng host động do hệ thống cấp khi kiểm thử cô lập không phải cổng cố định của môi trường triển khai; test lấy cổng được cấp từ môi trường và không hardcode cổng mặc định. Cấu hình kiểm thử deployment xác nhận các listener thực tế theo bảng phân bổ.

Trước khi chạy, [hợp đồng CLI](CLI_CONTRACT.md#validate--kiểm-tra-điều-kiện-vận-hành) kiểm tra cổng bắt buộc, cổng mặc định theo từng công nghệ, giá trị không hợp lệ, xung đột trong cấu hình và endpoint đang bị chiếm trên host. Nếu kiểm tra thất bại, báo dịch vụ, biến, cổng, profile và nguyên nhân; không dừng tiến trình khác hoặc thay đổi giá trị thay người vận hành. Sau khi khởi chạy, xác nhận listener, endpoint kết nối và health check theo cấu hình.

### 11.3. Chiến lược kiểm thử

Kiểm thử bám theo cấu trúc Hexagonal và chia thành bốn tầng. Kiểm thử domain chạy bằng Java thuần, không cần Spring. Kiểm thử use case tạo service ứng dụng với bản giả (fake) trong bộ nhớ của các port ra, nên chạy nhanh và không cần cơ sở dữ liệu. Kiểm thử adapter dùng công nghệ thật: adapter persistence và chính sách RLS chạy trên PostgreSQL bằng Testcontainers [21](https://testcontainers.com/), còn adapter GraphQL dùng GraphQlTester để gửi truy vấn và so sánh kết quả. Kiểm thử module bằng @ApplicationModuleTest nạp cả module để kiểm tra việc phối hợp qua sự kiện.
ApplicationModules.of(...).verify() và các quy tắc ArchUnit chạy trong CI để chặn vi phạm ranh giới module và cấu trúc Hexagonal. JaCoCo đặt ngưỡng độ phủ cho domain và application, PIT áp dụng cho module có domain phức tạp theo [điều kiện lựa chọn thư viện](TECHNOLOGY_STACK.md#311-kiểm-thử-và-chất-lượng-mã).

[Điều hướng tài liệu](../NAVIGATION.md)
