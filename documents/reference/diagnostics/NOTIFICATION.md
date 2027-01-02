[Điều hướng tài liệu](../../INDEX.md)

# Chẩn đoán hộp thư thông báo

Các mã thuộc `platform.notification`, có tiền tố `INUZ-NOTIFICATION-`, được khai báo trong [contract.error](../../../platform/notification/src/main/java/els/inuz/platform/notification/contract/error/NotificationError.java). Đối chiếu [hướng dẫn hộp thư](../../development/NOTIFICATION_GUIDE.md) để thực hiện truy vấn, xác nhận đã đọc và tích hợp giao thông báo từ thành phần tin cậy.

| Mã | Mức | Điều kiện | Thông báo nguồn | Cách xử lý | CLI |
|---|---|---|---|---|---|
| `INUZ-NOTIFICATION-E0001` | ERROR | Đánh dấu đã đọc đối với ID không có sẵn, thuộc người nhận khác hoặc tenant khác | `The notification is not available.` | Đọc lại hộp thư của chính tài khoản và dùng ID trả về; không tìm hộp thư khác bằng ID đoán trước. | — |
| `INUZ-NOTIFICATION-E0002` | ERROR | Giới hạn trang ngoài phạm vi cho phép; ID hoặc đối tượng giao là null; trường định danh thiếu; nội dung rỗng, vượt giới hạn UTF-8, chứa ký tự điều khiển không cho phép hoặc Unicode không hợp lệ; ngôn ngữ giao không phải `en` hoặc `vi` | `The notification input is invalid.` | Kiểm tra `first`, các định danh và giới hạn của `Delivery`: tiêu đề 256 byte, thân 4096 byte, chỉ nhận nội dung văn bản đã chọn ngôn ngữ. | — |
| `INUZ-NOTIFICATION-E0003` | ERROR | Con trỏ quá 1024 ký tự, sai định dạng hoặc phiên bản, ID vị trí không phải UUIDv7, hoặc khác tenant, tài khoản hay bộ lọc chưa đọc | `The notification cursor is invalid.` | Đọc lại trang đầu và chuyển nguyên con trỏ đã nhận, với cùng tài khoản, tenant và bộ lọc. | — |
| `INUZ-NOTIFICATION-E0004` | ERROR | Giao lại cùng cặp mã sự kiện và người nhận trong tenant, nhưng khác người thực hiện, tài nguyên hoặc ngôn ngữ | `The delivery identity conflicts with an existing notification.` | Sửa thành phần tạo sự kiện để giữ định danh nguồn. Không đổi mã sự kiện để né lỗi khi chưa xác định thông báo ban đầu; thay câu chữ khi gửi lại vẫn giữ nội dung đã giao lần đầu. | — |
| `INUZ-NOTIFICATION-E0005` | ERROR | Thành phần tin cậy giao cho tài khoản chưa có thành viên trong tenant hiện tại | `The notification recipient is not a member of this tenant.` | Xác minh người nhận và tenant trước khi công bố sự kiện. Không tự thêm thành viên hoặc đổi tenant để làm thao tác giao thành công. | — |

API không có thao tác gửi thông báo công khai. E0004, E0005 và các giới hạn nội dung của E0002 phục vụ hợp đồng Java `InAppNotifications`; không hướng dẫn máy khách gửi `recipientId` hoặc `tenantId` vào GraphQL.

Truy vấn `notification(id)` trả null khi ID không có sẵn hoặc ngoài phạm vi; chỉ mutation đánh dấu trả E0001 qua `userErrors`. Truy vấn gặp lỗi nghiệp vụ dùng `errors` với mã, hành động và `traceId`; mutation chuyển lỗi nghiệp vụ thành `userErrors`. Thiếu quyền `notification:read` dùng `INUZ-IAM-E0004`. ID sai kiểu GraphQL bị từ chối ở lớp schema trước khi vào dịch vụ, không phải mọi đầu vào sai đều trả E0002.

Thông báo nguồn và hướng xử lý được lưu bằng [tiếng Anh](../../../platform/notification/src/main/resources/inuz/notification/messages.properties) và [tiếng Việt](../../../platform/notification/src/main/resources/inuz/notification/messages_vi.properties). Phản hồi không chứa nội dung đã gửi, SQL hoặc danh tính người nhận khác. Ngôn ngữ lỗi của yêu cầu hiện tại độc lập với ngôn ngữ thông báo đã lưu trong hộp thư.

Lỗi DB, kiểm toán hoặc hạ tầng ngoài dự kiến dùng mã an toàn của GraphQL, không chuyển thành E0004 chỉ vì ghi dữ liệu thất bại. Giao dịch nhận sự kiện hủy cả kiểm toán tạo bản ghi và thông báo khi một bước lỗi; giao dịch xác nhận đọc hủy cả thời điểm đọc và kiểm toán khi ghi kiểm toán lỗi. Bộ công bố giữ trạng thái chưa hoàn tất để phục hồi. Tra thêm [IAM, GraphQL và tenancy](PLATFORM.md), cùng [lỗi cấu hình và nhật ký](CONFIGURATION_AND_LOGGING.md) theo nguyên nhân gốc.

[Danh mục chẩn đoán](INDEX.md) · [Điều hướng tài liệu](../../INDEX.md)
