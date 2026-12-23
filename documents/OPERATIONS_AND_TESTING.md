[Điều hướng tài liệu](../NAVIGATION.md)

# Vận hành và kiểm thử

Quy định cách quan sát, đóng gói và kiểm thử một ứng dụng Inuz. Điều kiện nghiệm thu được xác định theo hành vi và phạm vi thay đổi.

## 11. Vận hành và chất lượng

### 11.1. Quan sát hệ thống

Inuz thu ba loại tín hiệu quan sát là chỉ số, vết và log, theo [bộ công nghệ quan sát hệ thống](TECHNOLOGY_STACK.md#310-quan-sát-hệ-thống-và-vận-hành). Spring Boot Actuator và Micrometer xuất chỉ số theo định dạng Prometheus. Vết được tạo bằng Micrometer Tracing và xuất theo OpenTelemetry. Log được ghi ở dạng JSON, và log gắn `traceId` và `tenantId` khi ngữ cảnh tương ứng tồn tại để một request có thể lần theo từ log sang vết [22](https://docs.micrometer.io/)[23](https://opentelemetry.io/docs/). Mỗi request GraphQL ghi nhận tên operation, thời gian thực thi và số trường được giải quyết, giúp phát hiện truy vấn chậm. Lỗi chưa xử lý được gửi đến Sentry khi sản phẩm bật công cụ này.

### 11.2. Đóng gói và triển khai

Ứng dụng được đóng gói thành Docker image bằng Cloud Native Buildpacks với lệnh ./gradlew bootBuildImage. Môi trường phát triển khai báo PostgreSQL trong `compose.yaml`; Redis và MinIO chỉ được bật theo nhu cầu của module và profile. Compose quản lý vòng đời service theo profile; [hợp đồng CLI](CLI_CONTRACT.md) quy định cách khởi động và dừng. Chỉ dùng tích hợp Compose của Spring Boot ở môi trường phát triển khi không tạo hai cơ chế điều phối đồng thời.

### 11.3. Chiến lược kiểm thử

Kiểm thử bám theo cấu trúc Hexagonal và chia thành bốn tầng. Kiểm thử domain chạy bằng Java thuần, không cần Spring. Kiểm thử use case tạo service ứng dụng với bản giả (fake) trong bộ nhớ của các port ra, nên chạy nhanh và không cần cơ sở dữ liệu. Kiểm thử adapter dùng công nghệ thật: adapter persistence và chính sách RLS chạy trên PostgreSQL bằng Testcontainers [21](https://testcontainers.com/), còn adapter GraphQL dùng GraphQlTester để gửi truy vấn và so sánh kết quả. Kiểm thử module bằng @ApplicationModuleTest nạp cả module để kiểm tra việc phối hợp qua sự kiện.
ApplicationModules.of(...).verify() và các quy tắc ArchUnit chạy trong CI để chặn vi phạm ranh giới module và cấu trúc Hexagonal. JaCoCo đặt ngưỡng độ phủ cho domain và application, PIT áp dụng cho module có domain phức tạp theo [điều kiện lựa chọn thư viện](TECHNOLOGY_STACK.md#311-kiểm-thử-và-chất-lượng-mã).

[Điều hướng tài liệu](../NAVIGATION.md)
