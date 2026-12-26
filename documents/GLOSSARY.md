[Điều hướng tài liệu](../NAVIGATION.md)

# Thuật ngữ Inuz

Bảng thuật ngữ giải thích các khái niệm sử dụng trong tài liệu kỹ thuật của Inuz.

**Thuật ngữ và giải thích**

| **Thuật ngữ** | **Giải thích** |
| --- | --- |
| Hexagonal Architecture (Ports and Adapters) | Kiến trúc đặt logic nghiệp vụ ở trung tâm, giao tiếp với bên ngoài qua các giao diện do phần lõi định nghĩa (port) và các lớp hiện thực chúng bằng công nghệ cụ thể (adapter). |
| Port vào, port ra | Port vào là giao diện xác định thao tác nghiệp vụ mà thành phần bên ngoài có thể yêu cầu. Port ra là giao diện xác định công việc mà phần nghiệp vụ cần thành phần khác thực hiện, như lưu dữ liệu hoặc gửi email. |
| Adapter vào, adapter ra | Adapter vào chuyển yêu cầu từ GraphQL, sự kiện hay tác vụ thành lời gọi port vào. Adapter ra hiện thực port ra bằng JPA, client dịch vụ ngoài hoặc công nghệ khác. |
| Domain-Driven Design (DDD) | Phương pháp thiết kế phần mềm lấy mô hình nghiệp vụ làm trung tâm, gồm nhóm kỹ thuật chiến lược (chia ngữ cảnh) và chiến thuật (viết mô hình). |
| Bounded context | Ranh giới trong đó mỗi thuật ngữ nghiệp vụ có đúng một nghĩa; trong Inuz mỗi module là một bounded context. |
| Aggregate, aggregate root | Nhóm đối tượng cùng thay đổi trong một transaction; aggregate root là đối tượng duy nhất mà bên ngoài được truy cập. |
| Value object | Đối tượng bất biến, xác định bởi giá trị và không có định danh, ví dụ số tiền kèm loại tiền tệ. |
| Anti-corruption layer | Lớp chuyển đổi dữ liệu và khái niệm từ hệ thống bên ngoài sang mô hình nghiệp vụ của ứng dụng. Nhờ đó, phần nghiệp vụ không phải sử dụng trực tiếp kiểu dữ liệu hay thuật ngữ của hệ thống bên ngoài. |
| Eventual consistency | Nhất quán sau cùng: dữ liệu giữa các aggregate hoặc module có thể chưa đồng nhất trong khoảng thời gian chờ xử lý sự kiện. Khi các sự kiện được xử lý thành công, dữ liệu đạt trạng thái nhất quán. |
| Idempotent | Tính chất của một thao tác cho cùng kết quả dù được thực hiện một hay nhiều lần. |
| Modular Monolith | Ứng dụng triển khai thành một khối duy nhất nhưng mã nguồn chia thành các module có ranh giới và dữ liệu riêng, kiểm tra được bằng công cụ. |
| Microservices | Kiến trúc chia hệ thống thành nhiều dịch vụ độc lập, mỗi dịch vụ triển khai và mở rộng riêng, giao tiếp qua mạng. |
| Tenant, multi-tenancy | Tenant là một khách hàng hoặc tổ chức thuê hệ thống. Multi-tenancy là cách nhiều tenant dùng chung một hệ thống mà dữ liệu vẫn tách biệt. |
| Row-Level Security (RLS) | Tính năng của PostgreSQL cho phép bảng khai báo chính sách lọc dòng, để cơ sở dữ liệu tự quyết định phiên làm việc nào được thấy hoặc ghi dòng nào. |
| Domain event | Thông điệp mô tả một điều đã xảy ra trong nghiệp vụ, ví dụ thanh toán thành công, để module khác phản ứng mà không phải gọi trực tiếp. |
| Event publication registry | Bảng của Spring Modulith lưu các sự kiện chưa xử lý xong, giúp gửi lại sau khi ứng dụng khởi động lại. |
| DataLoader | Cơ chế gom nhiều yêu cầu lấy dữ liệu cùng loại trong một request thành một truy vấn. |
| Vấn đề N+1 | Tình huống một truy vấn lấy N bản ghi rồi phát sinh thêm N truy vấn con, làm tổng số truy vấn tăng theo N. |
| Relay Cursor Connections | Đặc tả phân trang GraphQL dùng con trỏ (`cursor`) để xác định vị trí trong tập kết quả; kết quả gồm `edges`, `node` và `pageInfo`. |
| Schema-first | Cách làm viết tệp mô tả schema GraphQL trước, rồi viết mã khớp với schema. |
| JWT, OIDC, Resource Server | JWT là token chứa thông tin đã ký. OIDC là giao thức đăng nhập chuẩn dựa trên OAuth2. Resource Server là bên chỉ xác minh token để cho phép truy cập tài nguyên. |
| Khóa lạc quan (optimistic locking) | Cách chống ghi đè đồng thời bằng một bộ đếm; giao dịch ghi sau bị từ chối nếu dòng đã đổi kể từ lúc đọc. |
| Xóa mềm (soft delete) | Đánh dấu dòng là đã xóa bằng một cột thời điểm thay vì xóa khỏi bảng. |
| Observability | Khả năng theo dõi trạng thái hệ thống thông qua chỉ số đo lường, nhật ký và thông tin theo dõi quá trình xử lý một yêu cầu qua các thành phần. |
| Convention plugin | Plugin Gradle viết trong build-logic/ để gom cấu hình build lặp lại, dùng chung cho nhiều module. |
| Version catalog | Tệp libs.versions.toml của Gradle khai báo tập trung phiên bản và tên artifact của các thư viện. |
| BOM (Bill of Materials) | Gói thông tin phiên bản giúp các thư viện dùng cùng nhau có phiên bản tương thích. |
| Feature flag | Công tắc cấu hình bật hoặc tắt một chức năng mà không đổi mã. |
| Persisted queries | Cách máy khách gửi mã định danh của truy vấn đã đăng ký thay vì nội dung truy vấn, để máy chủ chỉ chạy truy vấn đã biết. |
| ADR (Architecture Decision Record) | Ghi chú ngắn lưu một quyết định kiến trúc, bối cảnh và lý do. |

[Điều hướng tài liệu](../NAVIGATION.md)
