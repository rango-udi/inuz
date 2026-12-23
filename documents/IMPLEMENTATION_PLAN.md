[Điều hướng tài liệu](../NAVIGATION.md)

# Kế hoạch khởi tạo và giới hạn phạm vi

Tài liệu làm việc dành cho chủ dự án và người triển khai. Đây là kế hoạch đề xuất, không phải trạng thái đã nghiệm thu. Mục tiêu của giai đoạn đầu là một backend nhỏ có thể build và kiểm thử, không phải toàn bộ nền đa sản phẩm.

## Các mức bàn giao

| Giai đoạn | Phạm vi | Điều kiện chuyển tiếp |
|---|---|---|
| Chuẩn bị tài liệu | Quy tắc dùng chung, kiến trúc Inuz, phạm vi CLI, câu hỏi cần xác nhận. | Chủ dự án duyệt các quyết định chặn bước tiếp theo. |
| 0. Khung | Gradle Wrapper, version catalog, cấu hình build, một app khởi chạy và module mẫu tối thiểu, CI, Modulith/ArchUnit và Testcontainers. | Build + test chạy được; xác nhận phát hiện đủ module, vi phạm ranh giới bị chặn, app nạp đúng module và một kiểm tra PostgreSQL thật. |
| 1. Lõi | core, graphql, tenancy, iam theo lát cắt nhỏ từ xác thực đến một truy vấn có quyền. | Hai tenant không đọc/ghi dữ liệu của nhau (cả ORM và SQL native), thiếu context và sai quyền bị từ chối; luồng đăng nhập/token theo quyết định đã duyệt. |
| 2. Dịch vụ dùng chung | Chỉ thêm storage, notification, jobs, settings, search khi use case cần. | Mỗi dịch vụ có một luồng dùng thật, test lỗi và kiểm chứng chi phí vận hành. |
| 3. Sản phẩm thứ nhất | Chọn một app; một luồng nghiệp vụ hoàn chỉnh, ví dụ danh mục đến đặt hàng và thanh toán nếu phù hợp. | Có demo chạy được, dữ liệu kiểm thử và quy tắc nghiệp vụ rõ. |
| 4. Kiểm chứng tái sử dụng | Sản phẩm thứ hai với một nhóm nghiệp vụ khác. | Đánh giá phần lõi tái sử dụng được và phần phải thay; chỉ trừu tượng hóa khác biệt đã quan sát. |
| 5. Mở rộng theo số đo | Realtime, multi-node, Redis, replica, broker hoặc search ngoài. | Có tải mục tiêu, baseline, đánh đổi, benchmark và kiểm chứng vận hành. |

## Phạm vi cụ thể của giai đoạn 0

- Chọn Java/toolchain, Gradle và các plugin tương thích; pin phiên bản sau khi kiểm tra. Thêm wrapper và tối thiểu convention build, không dựng plugin framework tổng quát. Chưa cần BOM phát hành nếu chưa xuất bản artifact.
- Dùng một app kiểm chứng (tên tạm `app/sample`) với một module `platform/core` ở mức thiết yếu và một module mẫu `feature/sample` nhỏ. Tên mẫu chưa phải sản phẩm công khai. Chỉ giữ mẫu nếu có ích sau khi kiểm chứng.
- Kiểm tra module discovery, dependency, package, classpath scan và test âm (vi phạm phải bị bắt). Testcontainers dùng PostgreSQL với test smoke nhỏ; giai đoạn này chưa tuyên bố RLS/tenancy đã chạy.
- Một môi trường dev, một PostgreSQL khi cần DB. Docker Compose chỉ được bổ sung khi app và DB có cấu hình thực; CLI chỉ hỗ trợ phần kiểm chứng được theo [phạm vi CLI](CLI_SCOPE.md).
- Không triển khai auth thật, email, file upload, payment, workflow engine, cache, broker, search engine hoặc UI ở bước khung. Không tạo toàn bộ 22 project Gradle trống.

## Đánh giá độ phức tạp

| Hạng mục | Mức dự kiến | Giới hạn ban đầu và điều kiện mở rộng |
|---|---|---|
| Gradle/Modulith/Hexagonal | Vừa | Một luồng mẫu; xác nhận cấu trúc trước khi mở rộng. |
| GraphQL + JPA/Flyway | Vừa | Một schema và truy vấn có kiểu; chưa tạo generic CRUD generator hoặc DSL riêng. |
| Tenant + IAM | Cao, bắt buộc | Chia quyền và cô lập thành test nhỏ; kiểm tra PostgreSQL thật trước khi mở dữ liệu tenant. |
| Logic ordering/payment | Cao | Chỉ khi chọn sản phẩm, xác định trạng thái/quyền và phục hồi lỗi; trước hết dùng môi trường thử nghiệm. |
| CLI | Thấp đến cao | Bắt đầu chỉ với help và kiểm tra; lệnh ghi/xóa dữ liệu cần cơ chế an toàn riêng. |
| Hạ tầng nhiều node | Cao | Ngoài phạm vi cho đến khi phép đo hoặc yêu cầu cụ thể chứng minh cần. |

Giới hạn đề xuất cho một đợt thay đổi: một mục tiêu kiểm chứng được, một công nghệ mới chính nếu có, một ứng dụng đang được xây. Nếu một thay đổi buộc người đọc học nhiều khái niệm mới, đụng nhiều ranh giới cùng lúc hoặc cần thêm dịch vụ, chia nhỏ theo kết quả trung gian. Đây là tiêu chí review, không phải ngưỡng cứng để bỏ test hay tách transaction sai.

## Quyết định cần xác nhận

| Quyết định | Đề xuất hiện tại | Cần làm rõ trước |
|---|---|---|
| Runtime và build | Java (không đổi sang Kotlin ngoài Gradle DSL), Spring Boot 4, Gradle | Giai đoạn 0: phiên bản JDK/Gradle/Modulith, tương thích thực tế. |
| Namespace | `els.inuz` | Giai đoạn 0: xác nhận group/package; quyền namespace nếu phát hành. |
| Giấy phép | Chưa lựa chọn | Trước khi công bố/phân phối mã có điều kiện sử dụng; không lấy giấy phép của dự án tham chiếu làm mặc định. |
| Tenant | Shared schema + tenant_id + RLS | Giai đoạn 1: nguồn tenant, kiểu ID, quyền role, context async và xử lý chế độ single. |
| Danh tính | JWT tự cấp hoặc OIDC | Giai đoạn 1: chốt nguồn cấp, vòng đời token, bảo mật và yêu cầu SSO. |
| Sản phẩm | Ecommerce hoặc restaurant theo tài liệu kiến trúc | Trước giai đoạn 3: chọn luồng có giá trị và phạm vi nhỏ; chưa chọn thay chủ dự án. |
| CLI | Một entry point `./inuz`, Compose | Trước khi triển khai CLI: nền tảng shell/runtime, tên service, profile, cấu hình và exit code thực tế. |
| WatchDog | Chưa thêm | Chỉ đánh giá khi có artifact Java cụ thể và nhu cầu; ưu tiên Actuator cơ bản. |

Quyết định thay đổi kiến trúc phải ghi lý do, phương án bị loại, ảnh hưởng, kiểm tra và link đến phần hợp đồng thay đổi. Chỉ tách ADR (ghi quyết định kiến trúc) thành file khi cần tra cứu độc lập; không tạo một hệ thống quản trị mới cho từng quyết định nhỏ.

## Tiêu chí dừng

Dừng trước khi tăng phạm vi nếu chưa khẳng định cấu trúc module bằng test, chưa rõ nguồn xác thực/quyền, thiếu môi trường kiểm thử bảo mật, hoặc thay đổi đòi hỏi hạ tầng chưa có yêu cầu. Ghi phần còn mở và tiếp tục tác vụ độc lập có thể thực hiện. Hoàn thành tài liệu không có nghĩa đã hoàn thành khung, lõi hoặc bản phát hành.

[Điều hướng tài liệu](../NAVIGATION.md)
