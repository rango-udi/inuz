[Điều hướng tài liệu](../INDEX.md)

# Danh tính, phân quyền và bảo mật

Các ứng dụng cần xác định danh tính người sử dụng, kiểm tra những thao tác họ được phép thực hiện và bảo vệ dữ liệu. Lựa chọn cách xác thực dựa trên yêu cầu của từng sản phẩm.

Trạng thái chưa hỗ trợ bảo mật và chưa tiếp nhận báo cáo lỗ hổng được nêu tại [Security policy](../../SECURITY.md); tài liệu này mô tả thiết kế xác thực, phân quyền và các biện pháp cần kiểm chứng.

## Xác thực, phân quyền và quản lý người dùng

Module `platform/iam` cung cấp danh tính và tập quyền người gọi API; lớp điều phối của module cung cấp chức năng kiểm tra quyền cụ thể đối với tài nguyên. Về xác thực có hai hướng triển khai, chọn theo quy mô và yêu cầu của sản phẩm [11](https://docs.spring.io/spring-security/reference/).

**Hai hướng triển khai xác thực**

| **Hướng** | **Mô tả** | **Khi dùng** |
| --- | --- | --- |
| Inuz tự phát hành JWT | Ứng dụng xử lý đăng ký và đăng nhập bằng mật khẩu, cấp token truy cập ngắn hạn (access token) và token làm mới (refresh token). Mật khẩu được băm bằng bcrypt (hoặc Argon2id khi đã thêm BouncyCastle), và chính sách mật khẩu kiểm tra bằng Passay. | Sản phẩm nhỏ và vừa, muốn ít thành phần nhất. |
| Nhà cung cấp OIDC bên ngoài | Keycloak, Auth0, Cognito hoặc Entra ID cấp token; ứng dụng xác minh token truy cập JWT với vai trò OAuth2 Resource Server. Không dùng ID token thay token truy cập. | Cần đăng nhập mạng xã hội, SSO doanh nghiệp hoặc xác thực nhiều lớp (MFA). |

Cả hai hướng cùng cung cấp đối tượng `CurrentUser`, nên mã nghiệp vụ không phụ thuộc nguồn cấp token. Kiểm tra chữ ký, hạn sử dụng, nguồn cấp, đối tượng sử dụng token và thuật toán được phép; không tin mã tenant hoặc quyền do máy khách gửi trực tiếp. Tập quyền phải phù hợp với thành viên của tenant đã được xác định theo [cô lập dữ liệu](TENANCY_AND_DATA.md#lựa-chọn-của-inuz-shared-schema-với-hai-lớp-bảo-vệ). Mô hình quyền có ba khái niệm. Vai trò (role) gồm một nhóm quyền. Người dùng được gán vai trò theo từng tổ chức sử dụng hệ thống (tenant). Quyền (permission) có dạng tài-nguyên:hành-động, ví dụ order:read và order:cancel. Ngoài kiểm tra quyền theo vai trò, kiểm tra tài nguyên được yêu cầu: chẳng hạn chỉ chủ đơn hoặc nhà bán được phân quyền mới được xem đơn. Có thể khai báo điều kiện bằng biểu thức Spring (SpEL) trong `@PreAuthorize`; lớp kiểm tra quyền tài nguyên chỉ truy cập dữ liệu sau khi đã thiết lập tenant trên kết nối giao dịch. Mỗi module khai báo các quyền của mình qua giao diện PermissionProvider, để `platform/iam` tập hợp quyền của các module được sử dụng mà không cần sửa mã mỗi khi thêm module.

**Kiểm tra quyền và tài nguyên tại lớp điều phối ứng dụng (Java)**

Ví dụ lớp xử lý truy vấn nội bộ kiểm tra quyền chung trước khi gọi phương thức, sau đó kiểm tra tài nguyên trong giao dịch để không truy vấn dữ liệu trước khi thiết lập tenant. Khi công bố giao diện ra module khác hoặc API, chuyển kết quả thành kiểu dữ liệu đọc theo hợp đồng, không trả entity nội bộ. `orderPolicy` là lớp kiểm tra quyền của module ordering, không cần xây dựng một công cụ phân quyền tổng quát.

```java
@Service
@RequiredArgsConstructor
class OrderQueryService implements OrderQueryUseCase {

    private final OrderRepository orders;
    private final OrderPolicy orderPolicy;

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('order:read')")
    public Order getById(UUID id) {
        Order order = orders.findById(id)
            .orElseThrow(() -> new BusinessException(OrderError.NOT_FOUND));
        if (!orderPolicy.canView(order)) {
            throw new BusinessException(OrderError.NOT_FOUND);
        }
        return order;
    }
}
```

Khi xảy ra hoạt động quan trọng như đăng nhập, đổi quyền, xóa dữ liệu hoặc thanh toán, module thực hiện phát một thông điệp mô tả hoạt động đó (domain event). Module `platform/core` cung cấp cơ chế ghi nhật ký kiểm toán dùng chung; module thực hiện ghi hoạt động qua cơ chế này mà không để core phụ thuộc sự kiện riêng của module chức năng. Ghi người thực hiện, tenant khi có, thời điểm, loại thao tác, kết quả và dữ liệu thay đổi cần thiết vào bảng `audit_log`. Không ghi mật khẩu, token, khóa bí mật hoặc toàn bộ nội dung nhạy cảm. Với thao tác ghi nghiệp vụ, nhật ký thành công phải phản ánh giao dịch đã hoàn tất, không ghi nhầm giao dịch đã bị hủy là thành công.

## Bảo mật

Tệp cấu hình cục bộ, tệp khóa và nhật ký được bảo vệ theo [hợp đồng cấu hình](../operations/SETTINGS.md) và [quy tắc ghi nhật ký dạng tệp](../operations/LOGGING.md). Nhật ký kiểm toán trong `audit_log` không dùng chính sách ghi đè nhật ký vận hành. Mã lỗi và cảnh báo của IAM và tenant được tra cứu tại [danh mục nền tảng](../reference/diagnostics/PLATFORM.md); giữ phản hồi về xác thực và tài nguyên không làm lộ thông tin cho người không có quyền.

Áp dụng các biện pháp bảo mật sau và kiểm tra kết quả của từng biện pháp trước khi đưa ứng dụng vào môi trường sản xuất.

**Biện pháp bảo mật và kết quả cần kiểm tra**

| **Hạng mục** | **Biện pháp và thành phần thực hiện** | **Kết quả kiểm tra được** |
| --- | --- | --- |
| Cô lập tenant | @TenantId của Hibernate cộng chính sách PostgreSQL RLS [13](https://www.postgresql.org/docs/current/ddl-rowsecurity.html). | Kiểm thử với hai tenant: tenant A không đọc được dòng của tenant B kể cả bằng SQL viết tay. |
| Mật khẩu | bcrypt qua DelegatingPasswordEncoder, chuyển sang Argon2id khi có BouncyCastle; chính sách bằng Passay [17](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html). | Mật khẩu không bao giờ lưu ở dạng gốc; đổi thuật toán không làm hỏng mật khẩu cũ. |
| Token | Khi Inuz tự cấp token, token truy cập có hiệu lực 15 phút; token làm mới được thay sau mỗi lần dùng và có thể thu hồi. Khi dùng nhà cung cấp bên ngoài, kiểm tra chính sách thời hạn và thu hồi của nhà cung cấp trước khi áp dụng. | Refresh token đã dùng bị từ chối khi gửi lại. |
| Giới hạn tốc độ | Bucket4j theo người dùng, theo tenant và theo địa chỉ IP. | Yêu cầu HTTP vượt hạn mức nhận HTTP 429; lỗi không làm lộ thông tin của tenant khác. |
| Truy vấn GraphQL | Áp dụng [giới hạn truy vấn](GRAPHQL_CONTRACT.md#vấn-đề-n1-và-truy-vấn-quá-tải) và kiểm tra quyền đối với trường lồng nhau và subscription. | Truy vấn vượt ngưỡng bị từ chối trước khi chạy. |
| Nội dung do người dùng nhập | jsoup làm sạch HTML bằng danh sách thẻ cho phép. | Thẻ script và thuộc tính sự kiện bị loại bỏ. |
| Tệp tải lên | Apache Tika kiểm tra loại tệp theo nội dung; giới hạn dung lượng; quét virus bằng ClamAV khi cần. URL tải tệp được cấp theo quyền, có thời hạn, giới hạn phạm vi đối tượng và không cho tải công khai tệp chưa được kiểm tra. | Tệp đổi đuôi giả mạo bị từ chối. |
| Dữ liệu nhạy cảm | Mã hóa cột nhạy cảm bằng pgcrypto hoặc Jasypt khi yêu cầu dữ liệu cần mã hóa; bảo vệ khóa và bí mật cấu hình theo [quy tắc vận hành](../operations/OPERATIONS_AND_TESTING.md#cấu-hình-môi-trường). | Không có bí mật trong kho mã nguồn. |
| Nhật ký | Bảng `audit_log` chỉ thêm, không cho tài khoản ứng dụng sửa hay xóa bản ghi đã ghi. | Truy được người thực hiện, tài nguyên và kết quả của thao tác quan trọng, không lộ bí mật. |
| Thư viện phụ thuộc | Dependabot hoặc Renovate cùng OWASP Dependency-Check trong CI. | Khi lỗ hổng thuộc ngưỡng từ chối đã định, quy trình kiểm tra không đạt; ngoại lệ cần lý do và chấp thuận theo phạm vi. |

[Điều hướng tài liệu](../INDEX.md)
