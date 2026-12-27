# Inuz

[Điều hướng tài liệu](NAVIGATION.md)

Inuz là nền tảng xây dựng phần mềm sử dụng Spring Boot, PostgreSQL và GraphQL. Các ứng dụng sử dụng chung những chức năng như quản lý người dùng, phân quyền và tách dữ liệu giữa các tổ chức sử dụng hệ thống. Mục tiêu là để mỗi sản phẩm sử dụng những chức năng nghiệp vụ cần thiết, chẳng hạn đặt hàng hoặc đặt chỗ; không yêu cầu triển khai toàn bộ danh mục module.

Kiến trúc tổ chức mã nguồn theo module và triển khai mỗi ứng dụng dưới dạng một chương trình duy nhất. Cách tổ chức này được gọi là Modular Monolith và được mô tả tại [kiến trúc Inuz](documents/ARCHITECTURE.md).

## Tài liệu

- [Kiến trúc và quy tắc phụ thuộc](documents/ARCHITECTURE.md).
- [Module nền tảng, chức năng và ứng dụng](documents/MODULE_DESIGN.md).
- [Công nghệ và thư viện](documents/TECHNOLOGY_STACK.md).
- [Hợp đồng giao diện dòng lệnh](documents/CLI_CONTRACT.md).
- [Kế hoạch xây dựng và điều kiện triển khai](documents/records/plans/INDEX.md).

## Đóng góp

Người đóng góp duy nhất của dự án là `rango-udi`. Việc phát triển và bảo trì tuân theo [nguyên tắc phát triển và bảo trì mã nguồn](documents/DEVELOPMENT_GUIDE.md), [quản lý công việc trên GitHub](documents/GITHUB_WORKFLOW.md), [nguyên tắc biên soạn và bảo trì tài liệu](documents/DOCUMENTATION_GUIDE.md), đồng thời giữ quyền tác giả, thông báo giấy phép cùng điều kiện sử dụng của từng thành phần.

[Điều hướng tài liệu](NAVIGATION.md)
