# Inuz

[Điều hướng tài liệu](documents/INDEX.md)

Inuz là nền tảng xây dựng phần mềm sử dụng Spring Boot, PostgreSQL và GraphQL. Các ứng dụng sử dụng chung những chức năng như quản lý người dùng, phân quyền và tách dữ liệu giữa các tổ chức sử dụng hệ thống. Mục tiêu là để mỗi sản phẩm sử dụng những chức năng nghiệp vụ cần thiết, chẳng hạn đặt hàng hoặc đặt chỗ; không yêu cầu triển khai toàn bộ danh mục module.

Kiến trúc tổ chức mã nguồn theo module và triển khai mỗi ứng dụng dưới dạng một chương trình duy nhất. Cách tổ chức này được gọi là Modular Monolith và được mô tả tại [kiến trúc Inuz](documents/design/ARCHITECTURE.md).

## Khởi chạy khung dự án

Cần Bash và JDK 21 đầy đủ. Khởi tạo cấu hình cục bộ rồi kiểm thử và đóng gói:

```sh
./inuz bootstrap --env
./gradlew test :app:sample:bootJar
```

Đọc [hướng dẫn khởi tạo và chạy trực tiếp](documents/development/PROJECT_SETUP.md) để chuẩn bị PostgreSQL, thông tin kết nối và sử dụng `start --app --wait`. Khung đã có CLI, cấu hình tập trung, ghi nhật ký dạng tệp và phần lõi platform. Sau khi tạo cấu trúc dữ liệu và chủ tenant, ứng dụng xác thực bằng JWT, kiểm tra quyền và truy cập dữ liệu mẫu qua GraphQL với PostgreSQL RLS. Xem [hướng dẫn platform](documents/development/PLATFORM_GUIDE.md) về migration, khóa, tài khoản và API. Bộ điều khiển Docker tiếp tục thuộc phần chưa triển khai.

## Tài liệu

- [Hiểu tenant lần đầu](documents/reference/TENANT_CONCEPTS.md) và [cấu hình ứng dụng theo tenant](documents/development/TENANT_SETTINGS_GUIDE.md).
- [Thiết kế hệ thống, API và dữ liệu](documents/design/INDEX.md).
- [Vận hành dịch vụ](documents/operations/INDEX.md).
- [Cấu hình tập trung](documents/operations/SETTINGS.md), [nhật ký dạng tệp](documents/operations/LOGGING.md) và [mã lỗi, cảnh báo](documents/reference/diagnostics/INDEX.md).
- [Phát triển và quản lý thay đổi](documents/development/INDEX.md).
- [Biên soạn tài liệu và hành văn](documents/writing/INDEX.md).
- [Kế hoạch xây dựng](documents/records/plans/INDEX.md) và [lịch sử cập nhật](documents/records/updates/INDEX.md).
- [Thuật ngữ và nguồn kỹ thuật](documents/reference/INDEX.md).

## Đóng góp

Dự án hiện chưa có kế hoạch tiếp nhận đóng góp bên ngoài. Tra cứu [Contributing bằng tiếng Việt và tiếng Anh](CONTRIBUTING.md), [quy tắc ứng xử](CODE_OF_CONDUCT.md) và các mẫu issue/PR trước khi gửi nội dung. Dự án hiện chưa hỗ trợ bảo mật và chưa tiếp nhận báo cáo lỗ hổng; đọc [Security policy bằng tiếng Việt và tiếng Anh](SECURITY.md). Việc cung cấp mẫu không cam kết nhận contributor hoặc hợp nhất PR bên ngoài.

Chọn [tạo PR tiếng Việt](https://github.com/rango-udi/inuz/compare?expand=1&template=pull_request_vi.md) hoặc [tạo PR tiếng Anh](https://github.com/rango-udi/inuz/compare?expand=1&template=pull_request_en.md), rồi chọn nhánh cần hợp nhất. Cách sử dụng mẫu được nêu trong [quy trình GitHub](documents/development/GITHUB_WORKFLOW.md#chọn-mẫu-và-ngôn-ngữ).

Người đóng góp duy nhất của dự án là `rango-udi`. Việc phát triển và bảo trì tuân theo [nguyên tắc phát triển và bảo trì mã nguồn](documents/development/DEVELOPMENT_GUIDE.md), [quản lý công việc trên GitHub](documents/development/GITHUB_WORKFLOW.md), [nguyên tắc biên soạn và bảo trì tài liệu](documents/writing/DOCUMENTATION_GUIDE.md), đồng thời giữ quyền tác giả, thông báo giấy phép cùng điều kiện sử dụng của từng thành phần.

## Giấy phép

Copyright (c) 2026 rango-udi. Inuz được cấp phép theo **GNU Affero General Public License, phiên bản 3 duy nhất (`AGPL-3.0-only`)**; đọc toàn bộ điều kiện trong [LICENSE](LICENSE). Giữ thông báo và giấy phép riêng của thành phần bên thứ ba. AGPL bao gồm điều kiện cung cấp Corresponding Source cho người dùng tương tác từ xa với phiên bản đã sửa đổi theo mục 13; đoạn giới thiệu này không thay thế toàn văn giấy phép. Chính sách chưa nhận đóng góp không hạn chế các quyền mà AGPL cấp.

[Điều hướng tài liệu](documents/INDEX.md)
