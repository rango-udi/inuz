[Điều hướng tài liệu](../INDEX.md)

# Cấu hình ứng dụng theo tenant

`platform/settings` lưu giá trị ứng dụng cho từng tenant và kiểm soát các chức năng đã được đưa vào ứng dụng. Module không đọc hoặc thay thế tệp [inuz.settings](../operations/SETTINGS.md): tệp này tiếp tục quản lý cổng, DB, logging, khóa và bí mật vận hành. Cấu hình tenant chỉ dành cho giá trị không bí mật do module đăng ký trong mã.

Ứng dụng mẫu dùng khóa `sample.entries.create-enabled` để cho phép hoặc tắt thao tác tạo bản ghi. Mặc định là `true`; tắt ở tenant A không tắt tenant B, không thu hồi quyền đọc và không chặn cập nhật hoặc xóa bản ghi đã có. Cờ được đọc từ DB trong giao dịch tạo bản ghi, không dùng bộ nhớ đệm. Một thao tác đã đọc cờ trước khi quản trị viên tắt có thể tiếp tục hoàn tất; thay đổi không hủy công việc đang thực hiện.

## Đăng ký khóa và ghép module

Ứng dụng chọn `:platform:settings` trong Gradle; module chức năng sử dụng [hợp đồng công khai](../../platform/settings/src/main/java/els/inuz/platform/settings/contract/). Các gói `contract.definition`, `contract.value`, `contract.error` cùng công bố giao diện Modulith `contract`. Module không phụ thuộc ngược vào tính năng mẫu.

Một bean `SettingDefinitionProvider` của module khai báo các định nghĩa. Ví dụ dưới dùng đúng các kiểu đã có; cần import từ `els.inuz.platform.settings.contract.definition`, `java.util.Collection`, `java.util.List` và `org.springframework.stereotype.Component`:

```java
@Component
final class ExampleSettings implements SettingDefinitionProvider {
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

API lấy tenant từ danh tính đã được máy chủ xác minh theo [hướng dẫn IAM](PLATFORM_GUIDE.md#đăng-nhập-và-quản-lý-thành-viên). Input không có `tenantId`, vai trò hoặc chủ sở hữu. Quyền `settings:read` cho phép tra cứu; `settings:write` cho phép đặt và khôi phục mặc định. Các quyền được khai báo qua `PermissionProvider`; khởi tạo tenant mới cấp cả hai cho `owner`, chỉ cấp quyền đọc cho `viewer`. Thêm module không tự sửa vai trò của tenant đã tồn tại.

Mã nội bộ dùng `TenantSettings` trong `TenantContext` đã được xác minh. Trong lambda ghi của `TenantTransactions`, câu lệnh sau kiểm tra cờ trước khi lưu dữ liệu:

```java
settings.requireEnabled("sample.entries.create-enabled");
```

Ở đây `settings` là bean `TenantSettings` được Spring cấp qua constructor, không phải bộ đọc `inuz.settings`. [SampleService.create](../../feature/sample/src/main/java/els/inuz/feature/sample/application/SampleService.java) kiểm tra `sample:write`, mở giao dịch tenant, kiểm tra cờ rồi mới lưu bản ghi và công bố sự kiện. Cờ không thay thế kiểm tra quyền. Tác vụ nền cũng phải xác minh nguồn tenant trước khi mở phạm vi; không lấy mã tenant tùy ý từ dữ liệu người dùng.

## Tra cứu và thay đổi qua GraphQL

Chuẩn bị DB, khóa và tài khoản owner theo [hướng dẫn khởi tạo](PROJECT_SETUP.md) và [lệnh khởi tạo danh tính](PLATFORM_GUIDE.md). Gửi các truy vấn sau đến `/graphql` với `Authorization: Bearer <access-token>` của tenant cần quản lý; dùng token đã được cấp, không đưa token vào Git hoặc log. Định nghĩa API nằm tại [schema settings](../../platform/settings/src/main/resources/graphql/settings/schema.graphqls).

Đọc giá trị cùng phiên bản trước khi thay đổi:

```graphql
query {
  tenantSetting(key: "sample.entries.create-enabled") {
    key type value defaultValue version overridden
  }
}
```

Với tenant chưa từng ghi khóa này, kết quả có `type: BOOLEAN`, `value: "true"`, `defaultValue: "true"`, `version: 0`, `overridden: false`. `tenantSettings` trả danh sách các khóa đang được ứng dụng đăng ký, tối đa 100 phần tử; không trả hàng của khóa đã bị gỡ khỏi mã. Giá trị luôn là chuỗi; trường `type` xác định cách hiểu chuỗi đó.

Khi đã xác nhận phiên bản là 0, tắt tạo bản ghi bằng:

```graphql
mutation {
  setTenantSetting(input: {
    key: "sample.entries.create-enabled", value: "false", version: 0
  }) {
    setting { value version overridden }
    userErrors { code message action }
  }
}
```

Kết quả thành công có giá trị `"false"`, phiên bản 1 và `overridden: true`. Tạo bản ghi ở tenant này trả `INUZ-TENANTSETTINGS-E0003` và không lưu bản ghi hoặc sự kiện tạo. Cùng khóa ở tenant khác vẫn lấy giá trị của tenant đó.

Để khôi phục mặc định khi phiên bản vừa đọc là 1:

```graphql
mutation {
  resetTenantSetting(input: {
    key: "sample.entries.create-enabled", version: 1
  }) {
    setting { value defaultValue version overridden }
    userErrors { code message action }
  }
}
```

Kết quả có giá trị `"true"`, phiên bản 2 và `overridden: false`. Khôi phục mặc định không xóa hàng hoặc đưa phiên bản về 0: yêu cầu cũ mang phiên bản 0 vẫn bị từ chối sau khi đặt giá trị rồi khôi phục mặc định. Đặt lại cùng giá trị hoặc khôi phục một khóa chưa có hàng vẫn là một lần ghi, tăng phiên bản và có kiểm toán. Mặc định thuộc mã; khi triển khai mặc định mới, những hàng không có giá trị ghi đè sẽ dùng mặc định mới.

Mỗi lần ghi phải gửi phiên bản vừa đọc. Nếu hai yêu cầu cùng dùng một phiên bản, chỉ một yêu cầu thành công; yêu cầu còn lại nhận `INUZ-TENANTSETTINGS-W0001`. Đọc lại trước khi quyết định thay đổi tiếp, không tự gửi lại thao tác chưa biết kết quả. `Accept-Language` chọn thông báo theo [quy tắc bản dịch](../design/LOCALIZATION.md), mã lỗi không đổi.

## Lưu trữ, giao dịch và kiểm toán

[Migration V10000](../../platform/settings/src/main/resources/db/migration/platform/settings/V10000__tenant_settings.sql) tạo bảng `tenant_settings`, khóa duy nhất `(tenant_id, setting_key)`, tham chiếu tenant IAM và RLS bắt buộc. Tài khoản ứng dụng chỉ được cấp các quyền SELECT, INSERT và UPDATE; không có DELETE, TRUNCATE hoặc quyền tắt RLS. JDBC có điều kiện tenant rõ ràng và dùng cùng kết nối giao dịch đã được `TenantTransactions` thiết lập; RLS tiếp tục bảo vệ SQL không có điều kiện tenant.

Mỗi hàng có ID UUIDv7 ổn định, giá trị ghi đè có thể null và bộ đếm phiên bản dương. Khi khóa chưa từng được ghi cho một tenant, API trả giá trị mặc định và phiên bản 0; không cần tạo sẵn hàng cho mọi tenant. Giá trị null đánh dấu việc khôi phục mặc định; chuỗi rỗng là một giá trị STRING riêng. Giá trị được đọc lại theo kiểu đăng ký; dữ liệu lưu không hợp lệ bị từ chối trước khi áp dụng.

Thay đổi giá trị và ghi kiểm toán cùng thành công; nếu một bước thất bại, giao dịch hủy cả hai thay đổi. Kiểm toán chỉ ghi tenant, người thực hiện, thao tác `settings.value.changed`/`settings.value.reset` và ID hàng, không ghi giá trị hoặc mặc định. Nhật ký kỹ thuật của module có chủ sở hữu `platform.settings`, dùng các nhãn backend hiện có theo [quy tắc ghi nhật ký](../operations/LOGGING.md); khi dùng tệp cấu hình cũ, bổ sung chủ sở hữu này vào `INUZ_LOG_PACKAGES` nếu cần phân loại theo gói.

Ứng dụng mẫu đưa vị trí migration mới vào thao tác offline, nạp tài nguyên thông báo và từ chối phục vụ khi bảng settings thiếu hoặc mất RLS. `db migrate` vẫn chỉ hỗ trợ cài mới hoặc bộ đã áp dụng đầy đủ, không tự nâng DB đã có dữ liệu khi có migration chờ. Giữ các tệp đã áp dụng và thực hiện quy trình nâng cấp/sao lưu riêng theo [quy tắc vận hành](../operations/OPERATIONS_AND_TESTING.md#sao-lưu-và-phục-hồi).

## Lỗi và kiểm chứng

[Danh mục lỗi cấu hình theo tenant](../reference/diagnostics/TENANT_SETTINGS.md) phân biệt khóa chưa đăng ký, giá trị hoặc phiên bản không hợp lệ, cờ bị tắt và xung đột phiên bản. Các lỗi này khác lỗi đọc tệp của `tools.settings`. Lỗi quyền dùng IAM; lỗi DB hoặc hạ tầng ngoài dự kiến dùng cơ chế GraphQL hiện có, không trả SQL hoặc giá trị cấu hình trong phản hồi.

Chạy bộ kiểm thử và sinh Javadoc theo [hướng dẫn phát triển](SOURCE_DOCUMENTATION.md). Bộ kiểm thử chạy ứng dụng trực tiếp qua [native_smoke.py](../../tools/testing/native_smoke.py) và thực hiện các phép kiểm tra tại [tenant_settings_assertions.py](../../tools/testing/tenant_settings_assertions.py) trên PostgreSQL biệt lập. Các phép kiểm tra gồm RLS, hai yêu cầu ghi cùng phiên bản, hủy thay đổi khi ghi kiểm toán thất bại, khôi phục mặc định và khởi động lại. Bộ kiểm thử thay đổi chính sách RLS hoặc bảng và tạo trigger gây lỗi có chủ đích; chỉ chạy trên DB thử nghiệm do bộ kiểm thử tạo.

[Điều hướng tài liệu](../INDEX.md)
