[Điều hướng tài liệu](../INDEX.md)

# Thuật ngữ Inuz

| **Thuật ngữ** | **Giải thích** |
| --- | --- |
| Hexagonal Architecture (Ports and Adapters) | Kiến trúc đặt logic nghiệp vụ ở trung tâm, giao tiếp với bên ngoài qua các giao diện do phần lõi định nghĩa (port) và các lớp hiện thực chúng bằng công nghệ cụ thể (adapter). |
| Port vào, port ra | Port vào là giao diện xác định thao tác nghiệp vụ mà thành phần bên ngoài có thể yêu cầu. Port ra là giao diện xác định công việc mà phần nghiệp vụ cần thành phần khác thực hiện, như lưu dữ liệu hoặc gửi email. |
| Adapter vào, adapter ra | Adapter vào tiếp nhận yêu cầu GraphQL, sự kiện hoặc tác vụ và gọi giao diện thực hiện nghiệp vụ. Adapter ra thực hiện công việc mà nghiệp vụ cần, chẳng hạn truy vấn cơ sở dữ liệu bằng JPA hoặc gọi dịch vụ bên ngoài. |
| Domain-Driven Design (DDD) | Phương pháp thiết kế phần mềm lấy mô hình nghiệp vụ làm trung tâm, gồm nhóm kỹ thuật chiến lược (chia ngữ cảnh) và chiến thuật (viết mô hình). |
| Bounded context | Ranh giới trong đó mỗi thuật ngữ nghiệp vụ có đúng một nghĩa; trong Inuz mỗi module là một bounded context. |
| Aggregate, aggregate root | Nhóm đối tượng có quy tắc nhất quán cần được giữ khi thay đổi dữ liệu. Aggregate root là đối tượng đại diện quản lý những thay đổi đó, ví dụ đơn hàng quản lý các dòng hàng. |
| Value object | Đối tượng bất biến, xác định bởi giá trị và không có định danh, ví dụ số tiền kèm loại tiền tệ. |
| Anti-corruption layer | Lớp chuyển đổi dữ liệu và khái niệm từ hệ thống bên ngoài sang mô hình nghiệp vụ của ứng dụng. Nhờ đó, phần nghiệp vụ không phải sử dụng trực tiếp kiểu dữ liệu hay thuật ngữ của hệ thống bên ngoài. |
| Eventual consistency | Nhất quán sau cùng: dữ liệu giữa các aggregate hoặc module có thể chưa đồng nhất trong khoảng thời gian chờ xử lý sự kiện. Khi các sự kiện được xử lý thành công, dữ liệu đạt trạng thái nhất quán. |
| Idempotent | Tính chất của thao tác mà việc thực hiện lại cùng một yêu cầu không tạo thêm thay đổi ngoài kết quả đã đạt, chẳng hạn đánh dấu đơn đã thanh toán lần thứ hai không thu tiền thêm. |
| Modular Monolith | Ứng dụng triển khai thành một khối duy nhất nhưng mã nguồn chia thành các module có ranh giới và dữ liệu riêng, kiểm tra được bằng công cụ. |
| Microservices | Kiến trúc chia hệ thống thành nhiều dịch vụ độc lập, mỗi dịch vụ triển khai và mở rộng riêng, giao tiếp qua mạng. |
| Tenant, multi-tenancy | Tenant là một tổ chức hoặc nhóm khách hàng được quản lý như phạm vi dữ liệu độc lập. Multi-tenancy là cách nhiều tenant dùng chung một hệ thống mà dữ liệu vẫn tách biệt; xem [ví dụ cho người mới](TENANT_CONCEPTS.md#một-ví-dụ-với-hai-tổ-chức). |
| Thành viên, vai trò, quyền | Thành viên xác định tài khoản có thuộc tenant hay không; vai trò tập hợp quyền; quyền cho phép thao tác cụ thể. Xem [cách phân biệt](TENANT_CONCEPTS.md#tài-khoản-thành-viên-vai-trò-và-quyền). |
| Cấu hình tenant (tenant setting) | Lựa chọn ứng dụng chung của một tenant, chẳng hạn cho phép tạo bản ghi mới. Xem [mục đích và ví dụ](../development/TENANT_SETTINGS_GUIDE.md#vì-sao-có-cấu-hình-theo-tenant). |
| Mặc định và giá trị ghi đè | Mặc định do mã module đăng ký; giá trị ghi đè là lựa chọn tenant đã đặt thay mặc định. Xem [các trường API và ví dụ phiên bản](../development/TENANT_SETTINGS_GUIDE.md#giá-trị-mặc-định-giá-trị-ghi-đè-và-phiên-bản). |
| GraphQL, query, mutation, variables | GraphQL cho phép ứng dụng khách mô tả dữ liệu cần đọc hoặc thay đổi; query dùng đọc, mutation dùng thay đổi, variables cung cấp giá trị đầu vào cho thao tác. Xem [cách gửi yêu cầu](../development/TENANT_SETTINGS_GUIDE.md#chuẩn-bị-yêu-cầu-graphql) và [hợp đồng kỹ thuật](../design/GRAPHQL_CONTRACT.md). |
| Row-Level Security (RLS) | Tính năng của PostgreSQL cho phép bảng khai báo chính sách lọc dòng, để cơ sở dữ liệu tự quyết định phiên làm việc nào được thấy hoặc ghi dòng nào. |
| Domain event | Thông điệp mô tả một điều đã xảy ra trong nghiệp vụ, ví dụ thanh toán thành công, để module khác phản ứng mà không phải gọi trực tiếp. |
| Event publication registry | Nơi Spring Modulith ghi trạng thái công bố sự kiện đến thành phần nhận; có thể gửi lại sự kiện chưa xử lý nếu cấu hình cơ chế gửi lại phù hợp. |
| DataLoader | Cơ chế gom các yêu cầu lấy dữ liệu cùng loại trong một yêu cầu GraphQL thành các lượt lấy dữ liệu theo lô. |
| Vấn đề N+1 | Tình huống một truy vấn lấy N bản ghi rồi phát sinh thêm N truy vấn con, làm tổng số truy vấn tăng theo N. |
| Relay Cursor Connections | Đặc tả phân trang GraphQL dùng con trỏ (`cursor`) để xác định vị trí trong tập kết quả; kết quả gồm `edges`, `node` và `pageInfo`. |
| Schema-first | Cách làm viết tệp mô tả schema GraphQL trước, rồi viết mã khớp với schema. |
| JWT, OIDC, Resource Server | JWT là token chứa thông tin đã ký. OIDC là giao thức đăng nhập chuẩn dựa trên OAuth2. Resource Server là ứng dụng bảo vệ tài nguyên, xác minh token truy cập và kiểm tra quyền. |
| Khóa lạc quan (optimistic locking) | Cách chống ghi đè đồng thời bằng một bộ đếm; giao dịch ghi sau bị từ chối nếu dòng đã đổi kể từ lúc đọc. |
| Xóa mềm (soft delete) | Đánh dấu dòng là đã xóa bằng một cột thời điểm thay vì xóa khỏi bảng. |
| Observability | Khả năng theo dõi trạng thái hệ thống thông qua chỉ số đo lường, nhật ký và thông tin theo dõi quá trình xử lý một yêu cầu qua các thành phần. |
| Convention plugin | Plugin Gradle chứa cấu hình xây dựng lặp lại giữa nhiều module; có thể đặt tại `build-logic/`. |
| Version catalog | Tệp `libs.versions.toml` của Gradle khai báo tập trung tên và phiên bản thư viện; không tự khóa mọi phiên bản phụ thuộc gián tiếp. |
| BOM (Bill of Materials) | Gói thông tin phiên bản giúp các thư viện dùng cùng nhau có phiên bản tương thích. |
| Feature flag | Giá trị cấu hình cho phép dùng hoặc tắt một chức năng đã được ứng dụng cung cấp, không tự thêm hay gỡ module khỏi gói ứng dụng. Xem [cờ tạo bản ghi mẫu](../development/TENANT_SETTINGS_GUIDE.md#vì-sao-có-cấu-hình-theo-tenant). |
| Persisted queries | Cách máy khách gửi mã định danh của truy vấn đã đăng ký thay vì nội dung truy vấn, để máy chủ chỉ chạy truy vấn đã biết. |
| Locale | Mã ngôn ngữ và vùng sử dụng khi chọn bản dịch và định dạng hiển thị; ví dụ `vi-VN`. |
| Migration | Tệp hoặc thao tác có phiên bản để chuyển cấu trúc và dữ liệu cơ sở dữ liệu từ trạng thái trước sang trạng thái sau. |
| Readiness | Trạng thái dịch vụ đã đáp ứng điều kiện tiếp nhận yêu cầu; container đang chạy chưa đủ chứng minh dịch vụ sẵn sàng. |
| ADR (Architecture Decision Record) | Ghi chú ngắn lưu một quyết định kiến trúc, bối cảnh và lý do. |
| Chạy trực tiếp (native) | Trong CLI Inuz, chạy tệp JAR bằng JVM trên máy. Cách gọi này không có nghĩa là đã biên dịch thành chương trình máy độc lập như GraalVM Native Image. |
| Artifact | Tệp được phân phối theo một tọa độ thư viện hoặc sản phẩm, chẳng hạn JAR. Khi hướng dẫn thao tác, gọi rõ loại tệp thực tế để phân biệt với tệp mô tả hoặc kết quả khác. |
| Metadata | Thông tin mô tả dùng để quản lý một đối tượng. Phải nêu ngữ cảnh, chẳng hạn thông tin quyền sở hữu tiến trình hoặc thông tin kiểm tra thư viện, vì các loại này có dữ liệu và mục đích khác nhau. |
| SHA-256 và Git blob SHA | SHA-256 được dùng để kiểm tra nội dung tệp phân phối hoặc cấu hình. Git blob SHA là mã đối tượng tệp trong Git, dùng đối chiếu bản ghi trước và sau; không gọi hai loại mã này thay cho nhau. |
| Segment nhật ký | Một tệp thuộc luồng nhật ký, được tạo khi đổi kỳ hoặc chạm ngưỡng dung lượng. Một luồng có thể có nhiều tệp; xóa tệp cũ không có nghĩa là sửa hoặc xóa một phần dòng đang ghi. |
| Scalar GraphQL | Kiểu dữ liệu biểu diễn một giá trị trong GraphQL. Ngoài các kiểu có sẵn, thư viện có thể bổ sung kiểu như DateTime hoặc BigDecimal; tên và quy tắc chuyển đổi phải khớp hợp đồng. |

[Điều hướng tài liệu](../INDEX.md)
