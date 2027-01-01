[Điều hướng tài liệu](../../INDEX.md)

# Chẩn đoán cấu hình ứng dụng theo tenant

Các mã thuộc gói `platform.settings`, có tiền tố `INUZ-TENANTSETTINGS-`, dùng trong [hợp đồng cấu hình tenant](../../development/TENANT_SETTINGS_GUIDE.md). Chúng được khai báo tại [contract.error](../../../platform/settings/src/main/java/els/inuz/platform/settings/contract/error/SettingsError.java), khác các mã đọc tệp `INUZ-SETTINGS-*` của [tools.settings](CONFIGURATION_AND_LOGGING.md#toolssettings).

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-TENANTSETTINGS-E0001` | ERROR | Khóa chưa được module đã chọn đăng ký, kể cả khóa null trong lời gọi nội bộ | `The tenant setting key is not registered.` | Chọn khóa trong danh mục ứng dụng; ứng dụng khách không được tạo định nghĩa. | — |
| `INUZ-TENANTSETTINGS-E0002` | ERROR | Giá trị sai kiểu hoặc định dạng, vượt 4096 byte UTF-8, chứa NUL hoặc Unicode không hợp lệ; phiên bản ghi là số âm hoặc bằng `Long.MAX_VALUE`; hoặc dùng khóa không phải BOOLEAN để kiểm tra cờ | `The tenant setting value or version is invalid.` | Kiểm tra kiểu và phiên bản vừa đọc. Nếu dữ liệu lưu không hợp lệ và API không đọc được, nhờ người vận hành kiểm tra phiên bản qua quy trình quản trị DB, rồi khôi phục mặc định hoặc ghi giá trị đúng kiểu. | — |
| `INUZ-TENANTSETTINGS-E0003` | ERROR | Cờ BOOLEAN đã đăng ký có giá trị false khi chức năng yêu cầu cờ bật | `This operation is disabled by tenant configuration.` | Quản trị viên tenant kiểm tra quyền, đọc lại cấu hình và bật thao tác nếu phù hợp. | — |
| `INUZ-TENANTSETTINGS-E0004` | ERROR | Đối tượng `SettingDefinitionProvider`, tập định nghĩa hoặc một định nghĩa là null; khóa sai hoặc trùng; mặc định sai kiểu; hoặc danh mục vượt 100 khóa khi khởi động | `Registered tenant setting definitions are invalid.` | Sửa đăng ký trong mã của module; không tạo hoặc sửa khóa qua API để vượt kiểm tra. | — |
| `INUZ-TENANTSETTINGS-W0001` | WARN | Phiên bản lưu không khớp phiên bản ứng dụng khách gửi, kể cả sau khi ghi hoặc khôi phục mặc định; thao tác không cập nhật được hàng tại phiên bản đã gửi | `The tenant setting was changed by another request.` | Đọc lại giá trị và phiên bản trước khi quyết định ghi tiếp; không tự gửi lại thao tác khi chưa xác định kết quả của lần trước. | — |

Thao tác thay đổi dữ liệu (mutation) đưa lỗi nghiệp vụ vào `userErrors`; truy vấn dùng bộ chuyển lỗi GraphQL với `code`, `action`, `traceId`. Khi quyền đọc hoặc ghi bị từ chối, API dùng `INUZ-IAM-E0004`; thiếu tenant dùng mã của tenancy. Lỗi DB không được chuyển thành xung đột phiên bản nếu chưa xác định điều kiện đó: cơ chế GraphQL trả mã hệ thống an toàn và cho phép giao dịch hủy toàn bộ thay đổi (rollback).

Khóa trùng giữa các `SettingDefinitionProvider`, định nghĩa sai hoặc vượt 100 khóa là lỗi cấu hình mã làm khởi động thất bại, không phải yêu cầu API có thể tự sửa. Thông báo lỗi trong nhật ký và phản hồi không chứa giá trị hoặc mặc định. Danh mục không thay thế các lỗi chung của GraphQL, IAM, tenancy, DB hoặc bộ ghi log; đối chiếu [danh mục chẩn đoán](INDEX.md) theo thành phần sở hữu nguyên nhân.

[Danh mục chẩn đoán](INDEX.md) · [Điều hướng tài liệu](../../INDEX.md)
