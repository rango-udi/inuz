# Tài liệu Inuz theo nhu cầu sử dụng

| Nhu cầu | Bắt đầu từ | Nội dung tra cứu |
|---|---|---|
| Tìm hiểu Inuz và cách chia module | [Tổng quan dự án](../README.md), [thiết kế hệ thống](design/INDEX.md) | Mục tiêu, nguyên tắc kiến trúc, trách nhiệm module và lựa chọn công nghệ. |
| Chọn công nghệ để xây nền tảng MVP | [Bộ công nghệ nền tảng](design/FOUNDATION_MVP.md) | Phạm vi khung và lõi, bộ phiên bản, thư viện phụ thuộc, toàn vẹn dữ liệu và điều kiện nghiệm thu. |
| Lần đầu tìm hiểu tenant | [Khái niệm tenant](reference/TENANT_CONCEPTS.md) | Ví dụ hai tổ chức, tài khoản, thành viên, vai trò, quyền và cách chọn tenant khi đăng nhập. |
| Đọc hoặc thay đổi cấu hình của tổ chức | [Hướng dẫn cấu hình tenant](development/TENANT_SETTINGS_GUIDE.md) | Mục đích, mặc định và ghi đè, thao tác GraphQL, phiên bản ghi, lỗi và kết quả cần kiểm tra. |
| Sử dụng hộp thư thông báo | [Hướng dẫn thông báo trong ứng dụng](development/NOTIFICATION_GUIDE.md) | Tạo thông báo mẫu, đọc hộp thư, phân trang, xác nhận đã đọc, ngôn ngữ và xử lý sự kiện gửi lại. |
| Thiết kế API, dữ liệu hoặc quyền truy cập | [Hợp đồng và dữ liệu](design/INDEX.md#api-dữ-liệu-và-quyền-truy-cập) | GraphQL, cô lập tenant, danh tính, phân quyền và bản dịch. |
| Chuẩn bị hoặc vận hành dịch vụ | [Vận hành](operations/INDEX.md) | Hợp đồng CLI, cấu hình môi trường, cổng, sao lưu, phục hồi và xử lý sự cố. |
| Cấu hình chế độ chạy và nhật ký | [Cấu hình](operations/SETTINGS.md), [chạy trực tiếp hoặc Docker](operations/RUNTIME_MODES.md), [nhật ký dạng tệp](operations/LOGGING.md) | Một tệp cấu hình, chính sách dung lượng, lịch tách tệp và điểm tích hợp dịch vụ. |
| Tìm cách sửa lỗi/cảnh báo | [Danh mục chẩn đoán](reference/diagnostics/INDEX.md) | Mã theo gói, mức, điều kiện, thông báo và hành động khắc phục. |
| Chuẩn bị bản mã nguồn và chạy khung trực tiếp | [Hướng dẫn khởi tạo](development/PROJECT_SETUP.md) | Công cụ, cấu trúc, cấu hình, xây dựng, PostgreSQL, CLI và giới hạn hiện có. |
| Sử dụng danh tính, quyền và dữ liệu theo tenant | [Phần lõi platform](development/PLATFORM_GUIDE.md) | Khởi tạo chủ tenant, đăng nhập, thành viên, GraphQL, giao dịch và kiểm toán. |
| Phát triển, kiểm thử hoặc đưa thay đổi lên GitHub | [Phát triển và quản lý thay đổi](development/INDEX.md) | Quy trình sửa đổi, Java, kiểm chứng, issue, PR, commit và phiên bản. |
| Tra giấy phép và chính sách tham gia | [LICENSE](../LICENSE), [Contributing](../CONTRIBUTING.md), [Code of Conduct](../CODE_OF_CONDUCT.md) | AGPL-3.0-only và chính sách song ngữ; hiện chưa có kế hoạch nhận đóng góp bên ngoài. |
| Tra trạng thái hỗ trợ bảo mật | [Security policy](../SECURITY.md) | Chính sách tiếng Việt/Anh: hiện chưa hỗ trợ bảo mật và chưa tiếp nhận báo cáo lỗ hổng. |
| Viết, rà soát hoặc quản lý tài liệu | [Biên soạn và hành văn](writing/INDEX.md) | Nguyên tắc biên soạn, ví dụ biên tập và quản lý bản ghi theo phiên bản. |
| Xem kế hoạch hoặc tìm kết quả một đợt cập nhật | [Kế hoạch](records/plans/INDEX.md), [lịch sử cập nhật](records/updates/INDEX.md) | Phạm vi dự kiến, quyết định còn mở, thay đổi đã thực hiện và bằng chứng theo thời điểm. |
| Tra thuật ngữ hoặc nguồn kỹ thuật | [Tra cứu](reference/INDEX.md) | Giải thích khái niệm và tài liệu tham khảo chính thức. |

Các trang chuyên đề trình bày quy tắc và hợp đồng của Inuz. Khi thực hiện một thao tác, đối chiếu với mã nguồn và cấu hình của revision đang sử dụng; ví dụ thiết kế không xác nhận chức năng đã được triển khai. Kế hoạch và kết quả thực hiện được tra cứu tại [nhóm bản ghi](records/INDEX.md).
