[Điều hướng tài liệu](../NAVIGATION.md)

# Danh tính, phân quyền và bảo mật

Các ứng dụng cần xác định danh tính người sử dụng, kiểm tra những thao tác họ được phép thực hiện và bảo vệ dữ liệu. Lựa chọn cách xác thực dựa trên yêu cầu của từng sản phẩm.

## 5. Xác thực, phân quyền và quản lý người dùng

Module `platform/iam` xác định danh tính người gọi API và kiểm tra quyền thực hiện thao tác. Về xác thực có hai hướng triển khai, chọn theo quy mô và yêu cầu của sản phẩm [11](https://docs.spring.io/spring-security/reference/).

**Hai hướng triển khai xác thực**

| **Hướng** | **Mô tả** | **Khi dùng** |
| --- | --- | --- |
| Inuz tự phát hành JWT | Backend xử lý đăng ký và đăng nhập bằng mật khẩu, cấp access token ngắn hạn và refresh token. Mật khẩu được băm bằng bcrypt (hoặc Argon2id khi đã thêm BouncyCastle), và chính sách mật khẩu kiểm tra bằng Passay. | Sản phẩm nhỏ và vừa, muốn ít thành phần nhất. |
| Nhà cung cấp OIDC bên ngoài | Keycloak, Auth0, Cognito hoặc Entra ID cấp token; backend xác minh JWT với vai trò OAuth2 Resource Server. | Cần đăng nhập mạng xã hội, SSO doanh nghiệp hoặc xác thực nhiều lớp (MFA). |

Cả hai hướng cùng cung cấp một đối tượng CurrentUser thống nhất, nên mã nghiệp vụ không phụ thuộc vào hướng đã chọn. Mô hình quyền có ba khái niệm. Vai trò (role) gồm một nhóm quyền. Người dùng được gán vai trò theo từng tổ chức sử dụng hệ thống (tenant). Quyền (permission) có dạng tài-nguyên:hành-động, ví dụ order:read và order:cancel. Chính sách theo ngữ cảnh, ví dụ chỉ chủ đơn hoặc vendor sở hữu mới được xem đơn, được viết bằng biểu thức SpEL trong @PreAuthorize. Mỗi module khai báo các quyền của mình qua giao diện PermissionProvider, để `platform/iam` tập hợp quyền của các module được sử dụng mà không cần sửa mã mỗi khi thêm module.

**Kiểm tra quyền và chính sách ngữ cảnh ở service ứng dụng (Java)**

```java
@Service
@RequiredArgsConstructor
class OrderQueryService implements OrderQueryUseCase {

    private final OrderRepository orders;

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('order:read') and @orderPolicy.canView(#id, authentication)")
    public Order getById(UUID id) {
        return orders.findById(id).orElseThrow(() -> new BusinessException(OrderError.NOT_FOUND));
    }
}
```

Khi xảy ra hoạt động quan trọng như đăng nhập, đổi quyền, xóa dữ liệu hoặc thanh toán, module thực hiện phát một thông điệp mô tả hoạt động đó (domain event). Module `platform/core` nhận sự kiện và ghi người thực hiện, tenant, thời điểm và dữ liệu trước và sau khi thay đổi vào bảng `audit_log`.

## 10. Bảo mật

Áp dụng các biện pháp bảo mật sau và kiểm tra kết quả của từng biện pháp trước khi đưa ứng dụng vào môi trường sản xuất.

**Biện pháp bảo mật và kết quả cần kiểm tra**

| **Hạng mục** | **Biện pháp và thành phần thực hiện** | **Kết quả kiểm tra được** |
| --- | --- | --- |
| Cô lập tenant | @TenantId của Hibernate cộng chính sách PostgreSQL RLS [13](https://www.postgresql.org/docs/current/ddl-rowsecurity.html). | Kiểm thử với hai tenant: tenant A không đọc được dòng của tenant B kể cả bằng SQL viết tay. |
| Mật khẩu | bcrypt qua DelegatingPasswordEncoder, chuyển sang Argon2id khi có BouncyCastle; chính sách bằng Passay [17](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html). | Mật khẩu không bao giờ lưu ở dạng gốc; đổi thuật toán không làm hỏng mật khẩu cũ. |
| Token | Access token sống 15 phút; refresh token xoay vòng sau mỗi lần dùng và thu hồi được. | Refresh token đã dùng bị từ chối khi gửi lại. |
| Giới hạn tốc độ | Bucket4j theo người dùng, theo tenant và theo địa chỉ IP. | Vượt hạn mức nhận mã lỗi 429. |
| Truy vấn GraphQL | Giới hạn độ sâu, độ phức tạp, kích thước tài liệu truy vấn; tắt introspection cho người dùng chưa đăng nhập ở sản xuất [16](https://cheatsheetseries.owasp.org/cheatsheets/GraphQL_Cheat_Sheet.html). | Truy vấn vượt ngưỡng bị từ chối trước khi chạy. |
| Nội dung do người dùng nhập | jsoup làm sạch HTML bằng danh sách thẻ cho phép. | Thẻ script và thuộc tính sự kiện bị loại bỏ. |
| Tệp tải lên | Apache Tika kiểm tra loại tệp theo nội dung; giới hạn dung lượng; quét virus bằng ClamAV khi cần. | Tệp đổi đuôi giả mạo bị từ chối. |
| Dữ liệu nhạy cảm | Mã hóa cột bằng pgcrypto hoặc Jasypt; bí mật cấu hình lấy từ biến môi trường hoặc Vault. | Không có bí mật trong kho mã nguồn. |
| Nhật ký | Bảng audit_log chỉ thêm, không sửa, cho thao tác quan trọng. | Mọi thao tác nhạy cảm truy ngược được người thực hiện. |
| Thư viện phụ thuộc | Dependabot hoặc Renovate cùng OWASP Dependency-Check trong CI. | Lỗ hổng đã biết làm CI thất bại. |

[Điều hướng tài liệu](../NAVIGATION.md)
