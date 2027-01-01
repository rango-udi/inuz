[Điều hướng tài liệu](../INDEX.md)

# Tích hợp cấu hình tenant vào module

Tài liệu dành cho người phát triển thêm một khóa cấu hình hoặc gọi cấu hình từ mã nghiệp vụ. Đọc [khái niệm tenant](../reference/TENANT_CONCEPTS.md) để phân biệt tổ chức, thành viên và quyền; đọc [hướng dẫn quản trị cấu hình](TENANT_SETTINGS_GUIDE.md) để hiểu giá trị mặc định, ghi đè, phiên bản và các bước GraphQL. Module `platform/settings` chỉ quản lý cấu hình ứng dụng không bí mật.

## Đăng ký khóa và ghép module

Ứng dụng chọn `:platform:settings` trong Gradle; module chức năng sử dụng [hợp đồng công khai](../../platform/settings/src/main/java/els/inuz/platform/settings/contract/). Các gói `contract.definition`, `contract.value`, `contract.error` cùng công bố giao diện Modulith `contract`. Module không phụ thuộc ngược vào tính năng mẫu.

Một bean `SettingDefinitionProvider` của module khai báo các định nghĩa. Ví dụ sau có đủ import; đặt lớp trong gói của module đã được cấu hình Spring quét hoặc đăng ký bean bằng cấu hình của module. Chỉ tạo tệp Java mà chưa đăng ký bean không làm khóa xuất hiện trong danh mục.

```java
import els.inuz.platform.settings.contract.definition.SettingDefinition;
import els.inuz.platform.settings.contract.definition.SettingDefinitionProvider;
import els.inuz.platform.settings.contract.definition.SettingType;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Component;

/** Registers a non-secret creation policy for the selected example module. */
@Component
final class ExampleSettings implements SettingDefinitionProvider {
    /** Returns the code-owned key, type and default; it does not change tenant values. */
    public Collection<SettingDefinition> definitions() {
        return List.of(new SettingDefinition(
                "example.orders.create-enabled", SettingType.BOOLEAN, "true"));
    }
}
```

Đây là ví dụ thêm khóa cho một module mới, không phải khóa đã đăng ký trong ứng dụng mẫu. [Khai báo thực tế của tính năng mẫu](../../feature/sample/src/main/java/els/inuz/feature/sample/config/SampleSettingDefinitions.java) chỉ đăng ký `sample.entries.create-enabled`. Ứng dụng khách không được tạo định nghĩa hoặc thay mặc định qua API. Khóa trùng, mặc định sai kiểu hoặc hơn 100 khóa trong ứng dụng làm khởi động thất bại; danh mục được cố định khi ứng dụng khởi động và sắp xếp theo tên khóa.

| Thành phần | Giới hạn |
|---|---|
| Khóa | Không quá 128 ký tự ASCII, có ít nhất hai phần phân cách bằng dấu chấm. Mỗi phần bắt đầu bằng chữ thường, tiếp theo là chữ thường, số hoặc dấu gạch ngang. |
| `BOOLEAN` | Chuỗi đúng `true` hoặc `false`; không chấp nhận `TRUE`, `1`, khoảng trắng hoặc dòng mới. |
| `INTEGER` | Chuỗi số nguyên có dấu trong miền `long` của Java: −9223372036854775808 đến 9223372036854775807. Không có dấu `+`, số 0 đệm, `-0` hoặc phần thập phân. |
| `STRING` | Văn bản Unicode hợp lệ, có thể rỗng hoặc chứa dòng mới. Không thực thi, nội suy hoặc tra cứu tệp từ nội dung. |
| Mọi giá trị và mặc định | Tối đa 4096 byte UTF-8; từ chối NUL và cặp surrogate không hợp lệ. Giá trị được giữ nguyên văn; chương trình không tự cắt khoảng trắng hoặc chuyển kiểu. |

Định nghĩa không đánh dấu hoặc che bí mật: người phát triển phải giữ mật khẩu, token và khóa trong cơ chế cấu hình vận hành. Quyền `settings:read` cho phép đọc cả giá trị và mặc định của các khóa đã đăng ký.

## Quyền và nguồn tenant

Các API quản trị dùng danh tính do `CurrentUserProvider` cung cấp, kiểm tra `settings:read` hoặc `settings:write`, rồi mở giao dịch bằng tenant đã xác minh. Các quyền được đăng ký qua `PermissionProvider`; `owner` mới nhận cả hai, `viewer` mới nhận quyền đọc. Chọn module mới không tự cập nhật vai trò đã có. `SettingDefinitionProvider` chỉ đăng ký định nghĩa, không cấp quyền cho tài khoản.

Mã nội bộ dùng `TenantSettings` trong `TenantContext` đã được xác minh. Trong lambda ghi của `TenantTransactions`, câu lệnh sau kiểm tra cờ trước khi lưu dữ liệu:

```java
settings.requireEnabled("sample.entries.create-enabled");
```

Ở đây `settings` là bean `TenantSettings` được Spring cấp qua constructor, không phải bộ đọc `inuz.settings`. [SampleService.create](../../feature/sample/src/main/java/els/inuz/feature/sample/application/SampleService.java) kiểm tra `sample:write`, mở giao dịch tenant, kiểm tra cờ rồi mới lưu bản ghi và công bố sự kiện. Cờ không thay thế kiểm tra quyền. Tác vụ nền cũng phải xác minh nguồn tenant trước khi mở phạm vi; không lấy mã tenant tùy ý từ dữ liệu người dùng.

## Kiểm tra trước khi thêm một khóa

Trước khi đăng ký, xác định thao tác nào đọc khóa, ai được thay đổi và điều gì xảy ra khi giá trị đổi. Cấu hình chỉ có tác dụng khi mã sử dụng giá trị để quyết định hành vi; đăng ký khóa hoặc đặt tên có hậu tố `enabled` không tự chặn một chức năng.

Thay đổi được xác nhận trong DB có hiệu lực với lần đọc tiếp theo; không có bộ nhớ đệm giá trị theo tiến trình. Thao tác đã đọc cờ trước khi cờ bị tắt có thể tiếp tục hoàn tất. Các thao tác đọc, sửa hoặc xóa bản ghi cũ không kiểm tra cờ tạo mới.

Danh mục định nghĩa được cố định lúc khởi động. Khi gỡ định nghĩa khỏi mã, API danh sách không trả hàng của khóa đó; hàng còn trong DB không trở thành một khóa mà khách hàng được tự sử dụng. Thay kiểu hoặc ý nghĩa của khóa đang có dữ liệu cần đánh giá dữ liệu cũ và cách áp dụng; module không cung cấp công cụ chuyển đổi kiểu tự động.

## Lưu trữ, giao dịch và kiểm toán

[Migration V10000](../../platform/settings/src/main/resources/db/migration/platform/settings/V10000__tenant_settings.sql) tạo bảng `tenant_settings`, khóa duy nhất `(tenant_id, setting_key)`, tham chiếu tenant IAM và RLS bắt buộc. Tài khoản ứng dụng chỉ được cấp các quyền SELECT, INSERT và UPDATE; không có DELETE, TRUNCATE hoặc quyền tắt RLS. JDBC có điều kiện tenant rõ ràng và dùng cùng kết nối giao dịch đã được `TenantTransactions` thiết lập; RLS tiếp tục bảo vệ SQL không có điều kiện tenant.

Mỗi hàng có ID UUIDv7 ổn định, giá trị ghi đè có thể null và bộ đếm phiên bản dương. Khi khóa chưa từng được ghi cho một tenant, API trả giá trị mặc định và phiên bản 0; không cần tạo sẵn hàng cho mọi tenant. Giá trị null đánh dấu việc khôi phục mặc định; chuỗi rỗng là một giá trị STRING riêng. Giá trị được đọc lại theo kiểu đăng ký; dữ liệu lưu không hợp lệ bị từ chối trước khi áp dụng.

Thay đổi giá trị và ghi kiểm toán cùng thành công; nếu một bước thất bại, giao dịch hủy cả hai thay đổi. Kiểm toán chỉ ghi tenant, người thực hiện, thao tác `settings.value.changed`/`settings.value.reset` và ID hàng, không ghi giá trị hoặc mặc định. Nhật ký kỹ thuật của module có chủ sở hữu `platform.settings`, dùng các nhãn backend hiện có theo [quy tắc ghi nhật ký](../operations/LOGGING.md); khi dùng tệp cấu hình cũ, bổ sung chủ sở hữu này vào `INUZ_LOG_PACKAGES` nếu cần phân loại theo gói.

Ứng dụng mẫu đưa vị trí migration mới vào thao tác offline, nạp tài nguyên thông báo và từ chối phục vụ khi bảng settings thiếu hoặc mất RLS. `db migrate` vẫn chỉ hỗ trợ cài mới hoặc bộ đã áp dụng đầy đủ, không tự nâng DB đã có dữ liệu khi có migration chờ. Giữ các tệp đã áp dụng và thực hiện quy trình nâng cấp/sao lưu riêng theo [quy tắc vận hành](../operations/OPERATIONS_AND_TESTING.md#sao-lưu-và-phục-hồi).

## Kiểm chứng và chẩn đoán

Đối chiếu [năm mã chẩn đoán cấu hình tenant](../reference/diagnostics/TENANT_SETTINGS.md) với khai báo `SettingsError`, tài nguyên thông báo và lỗi được trả. Các lỗi quyền dùng IAM; lỗi hạ tầng dùng cơ chế GraphQL hiện có, không trả SQL hoặc giá trị cấu hình trong thông báo lỗi.

Chạy bộ kiểm thử và sinh Javadoc theo [hướng dẫn phát triển](SOURCE_DOCUMENTATION.md). Bộ kiểm thử chạy ứng dụng trực tiếp qua [native_smoke.py](../../tools/testing/native_smoke.py) và thực hiện các phép kiểm tra tại [tenant_settings_assertions.py](../../tools/testing/tenant_settings_assertions.py) trên PostgreSQL biệt lập. Các phép kiểm tra gồm RLS, hai yêu cầu ghi cùng phiên bản, hủy thay đổi khi ghi kiểm toán thất bại, khôi phục mặc định và khởi động lại. Bộ kiểm thử thay đổi chính sách RLS hoặc bảng và tạo trigger gây lỗi có chủ đích; chỉ chạy trên DB thử nghiệm do bộ kiểm thử tạo.

[Điều hướng tài liệu](../INDEX.md)
