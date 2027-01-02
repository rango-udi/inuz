[Điều hướng tài liệu](../INDEX.md)

# Sử dụng hộp thư thông báo trong ứng dụng

`platform/notification` lưu thông báo trong hộp thư của từng người dùng thuộc một [tenant](../reference/TENANT_CONCEPTS.md). Khi người dùng tạo bản ghi mẫu thành công, ứng dụng gửi một thông báo cho chính người đó. Người dùng có thể xem hộp thư, lọc thông báo chưa đọc, xem số chưa đọc và đánh dấu đã đọc qua GraphQL.

Đây là hộp thư lưu trong PostgreSQL, không phải thông báo đẩy tới trình duyệt hoặc điện thoại. Email, push, subscription, xóa thông báo và lịch hết hạn nằm ngoài phạm vi này. Các thao tác dưới đây dùng ứng dụng khách HTTP theo [cách gửi GraphQL](TENANT_SETTINGS_GUIDE.md#chuẩn-bị-yêu-cầu-graphql); ứng dụng mẫu không cung cấp màn hình hộp thư.

## Vì sao thông báo xuất hiện sau khi tạo bản ghi?

Thông báo cho người tạo biết ứng dụng đã xử lý một hoạt động của họ. Chức năng mẫu kiểm chứng cách đưa một hoạt động đã hoàn tất vào hộp thư mà không để module nền tảng phụ thuộc nghiệp vụ mẫu.

```mermaid
flowchart LR
    a["Yêu cầu tạo bản ghi"] --> b["Giao dịch tạo: bản ghi và sự kiện"]
    b --> c["Xác nhận giao dịch"]
    c --> d["Bộ nhận sự kiện"]
    d --> e["Giao dịch nhận: kiểm toán và hộp thư"]
    e --> f["Người nhận đọc hộp thư"]
```

Giao dịch đầu lưu bản ghi cùng trạng thái công bố sự kiện. Sau khi giao dịch thành công, bộ nhận của ứng dụng mở giao dịch tenant mới, ghi kiểm toán và đưa thông báo vào hộp thư. Hai bước sau cùng này cùng thành công hoặc cùng bị hủy. Nếu giao thông báo thất bại, bản ghi đã tạo vẫn tồn tại; bộ công bố giữ sự kiện chưa hoàn tất để gửi lại khi ứng dụng đơn lẻ khởi động lại.

Vì có bước xử lý sau giao dịch, phản hồi tạo bản ghi thành công không có nghĩa thông báo đã được giao ngay trước lúc trả HTTP. Ứng dụng khách cần đọc lại hộp thư hoặc số chưa đọc.

Nếu [cờ tạo bản ghi](TENANT_SETTINGS_GUIDE.md#vì-sao-có-cấu-hình-theo-tenant) đang tắt, thao tác tạo bị từ chối trước khi lưu bản ghi và công bố sự kiện; cũng không phát sinh thông báo tạo mới.

## Ai được đọc và đánh dấu đã đọc?

Quyền `notification:read` cho phép đọc hộp thư và ghi nhận đã đọc đối với thông báo của chính người gọi. Quyền này không cho gửi thông báo, sửa nội dung hoặc truy cập hộp thư người khác. Khi khởi tạo tenant mới, cả `owner` và `viewer` nhận quyền đọc được module đăng ký. Vai trò đã có trước khi thêm module không tự nhận quyền mới; xem [quy tắc cấp quyền](PLATFORM_GUIDE.md#tạo-cấu-trúc-dữ-liệu-và-tài-khoản-ban-đầu).

Tenant và người nhận được lấy từ danh tính đã xác minh. API không nhận `tenantId` hoặc `recipientId` để chọn hộp thư. Kể cả người có vai trò `owner` cũng không dùng API này để đọc thông báo của một tài khoản khác. Cùng một tài khoản ở hai tenant vẫn có hai phạm vi hộp thư độc lập.

`resourceId` chỉ là định danh bản ghi liên quan. Nó không cấp quyền đọc hoặc sửa bản ghi đó; API của chức năng mẫu tiếp tục kiểm tra tenant, người tạo và quyền của tài nguyên.

## Chuẩn bị và tạo thông báo mẫu

Chuẩn bị DB, khóa, tenant và tài khoản theo [khởi tạo ứng dụng](PROJECT_SETUP.md), rồi đăng nhập theo [hướng dẫn platform](PLATFORM_GUIDE.md#đăng-nhập-và-quản-lý-thành-viên). Ứng dụng mẫu đã chọn module notification trong Gradle. Để thử tạo thông báo, tài khoản cần `sample:write`; để đọc và đánh dấu cần `notification:read`.

Gửi `POST` tới `/graphql` với `Content-Type: application/json` và `Authorization: Bearer <access-token>`. Ví dụ địa chỉ chạy trực tiếp với cổng mẫu là `http://127.0.0.1:18720/graphql`; dùng địa chỉ thực tế đã được cấp nếu môi trường khác. Khi muốn thông báo mẫu bằng tiếng Việt, đặt `Accept-Language: vi-VN` ở yêu cầu tạo:

```graphql
mutation CreateEntryForInbox {
  createSampleEntry(input: {title: "Inbox example", body: "Example"}) {
    entry { id }
    userErrors { code message action }
  }
}
```

Đây là thao tác ghi thật trong tenant đang đăng nhập. Khi thành công, lưu ID bản ghi vừa nhận để đối chiếu `resourceId` của thông báo. Sau bước xử lý sự kiện, thông báo tiếng Việt có tiêu đề `Đã tạo bản ghi mẫu` và phần thân chứa định danh bản ghi; ứng dụng không sao chép tiêu đề hoặc nội dung bản ghi mẫu vào thông báo.

Nếu công cụ chỉ gửi JSON thông thường, bọc truy vấn trong trường `query`:

```json
{
  "query": "query ReadInbox { notifications(first: 10) { edges { cursor node { id title body languageTag resourceId createdAt readAt read } } pageInfo { hasNextPage endCursor } } unreadNotificationCount }"
}
```

Ví dụ này đọc hộp thư, không tạo thêm dữ liệu. Các khối GraphQL ở phần sau có thể gửi bằng trình soạn GraphQL của công cụ, hoặc theo cùng dạng JSON với trường `query` và `variables` như [hướng dẫn yêu cầu đầy đủ](TENANT_SETTINGS_GUIDE.md#đọc-giá-trị-đang-có-hiệu-lực).

## Đọc hộp thư và số chưa đọc

```graphql
query ReadInbox {
  notifications(first: 10) {
    edges {
      cursor
      node { id title body languageTag resourceId createdAt readAt read }
    }
    pageInfo { hasNextPage endCursor }
  }
  unreadNotificationCount
}
```

| Trường | Ý nghĩa |
|---|---|
| `id` | ID UUIDv7 của thông báo; dùng để đọc riêng hoặc đánh dấu. |
| `title`, `body` | Nội dung văn bản đã chọn ngôn ngữ khi giao. Giao diện phải hiển thị dưới dạng văn bản, không coi đây là HTML đáng tin cậy. |
| `languageTag` | Ngôn ngữ đã lưu: `en` hoặc `vi`. |
| `resourceId` | ID tài nguyên liên quan; chức năng sở hữu tài nguyên kiểm tra quyền khi truy cập. |
| `createdAt` | Thời điểm giao vào hộp thư, biểu diễn với UTC. |
| `readAt` | Thời điểm xác nhận đọc đầu tiên; null nghĩa là chưa đọc. |
| `read` | Boolean cho biết đã có `readAt` hay chưa. |
| `unreadNotificationCount` | Tổng thông báo chưa đọc của người gọi trong tenant hiện tại. |

Danh sách mới nhất đứng trước, theo ID UUIDv7 giảm dần. `first` nhận từ 0 đến `INUZ_GRAPHQL_MAX_PAGE_SIZE`; giá trị 0 không trả cạnh dữ liệu. Khi `hasNextPage` là true, dùng nguyên `endCursor` cho trường `after` của yêu cầu sau. Không sửa hoặc tự tạo con trỏ; con trỏ gắn với tenant, tài khoản và lựa chọn lọc chưa đọc.

```graphql
query NextUnreadPage($after: String) {
  notifications(first: 10, after: $after, unreadOnly: true) {
    edges { cursor node { id title readAt read } }
    pageInfo { hasNextPage endCursor }
  }
}
```

Lần đầu dùng biến `{"after": null}`; những lần sau dùng con trỏ của chính truy vấn lọc chưa đọc đó. Không lấy con trỏ từ danh sách tất cả để dùng cho danh sách chưa đọc. Khi đánh dấu một thông báo, nó rời danh sách chưa đọc; thông báo mới cũng có thể đến giữa hai trang. Danh sách không bảo đảm một ảnh chụp cố định qua nhiều yêu cầu; đọc lại trang đầu để nhận các thông báo mới hơn.

Đọc riêng theo ID bằng `notification(id: ID!)`. Trường trả null cho cả thông báo không tồn tại và thông báo ngoài phạm vi người nhận, không tiết lộ tài khoản khác có thông báo đó hay không.

## Đánh dấu đã đọc

Lấy `id` từ hộp thư của chính tài khoản, rồi gửi:

```graphql
mutation ReadOneNotification($id: ID!) {
  markNotificationRead(input: {id: $id}) {
    notification { id readAt read }
    userErrors { code message action }
  }
}
```

Biến minh họa, cần thay bằng ID thực tế vừa nhận:

```json
{"id": "01940000-0000-7000-8000-000000000001"}
```

Khi thành công, `read` là true, `readAt` có thời điểm đầu tiên và `userErrors` rỗng. Đọc lại `unreadNotificationCount` để cập nhật số hiển thị; hai truy vấn riêng có thể quan sát thời điểm khác nhau nếu có thông báo mới đến đồng thời.

Gửi lại hoặc hai yêu cầu đánh dấu đồng thời đều giữ nguyên lần đọc đầu; chỉ lần chuyển từ chưa đọc sang đã đọc mới ghi kiểm toán. API không yêu cầu `version` vì nội dung thông báo bất biến và trạng thái đọc chỉ chuyển một chiều. Không có thao tác đưa về chưa đọc, sửa nội dung hoặc xóa thông báo. Cơ sở dữ liệu cũng chặn việc đổi hoặc xóa một thời điểm đọc đã có, và tài khoản runtime chỉ được cấp quyền UPDATE cho cột `read_at`.

HTTP 200 không tự chứng minh thao tác thành công. Kiểm tra `errors` ở cấp GraphQL và `userErrors` của mutation. ID không có sẵn hoặc thuộc tài khoản khác nhận `INUZ-NOTIFICATION-E0001`; thiếu quyền dùng mã IAM.

## Ngôn ngữ và sự kiện được gửi lại

Ứng dụng chụp ngôn ngữ đã chọn ở yêu cầu tạo và lưu cùng sự kiện. `vi-VN` được chuẩn hóa về `vi`; ngôn ngữ không được hỗ trợ và sự kiện cũ thiếu thông tin ngôn ngữ dùng `en`. Bộ nhận không lấy ngôn ngữ từ luồng HTTP đã kết thúc hoặc ngôn ngữ mặc định của máy chủ. Xem [quy tắc bản địa hóa](../design/LOCALIZATION.md#tra-cứu-nội-dung-và-locale).

Đổi `Accept-Language` ở yêu cầu đọc không dịch lại thông báo đã lưu. Chẳng hạn, thông báo tạo bằng tiếng Việt vẫn có nội dung tiếng Việt khi đọc với `en`; thông báo lỗi của chính yêu cầu đọc có thể dùng ngôn ngữ mới. `languageTag` giúp giao diện nhận biết ngôn ngữ nội dung.

Mỗi thông báo có khóa duy nhất theo tenant, mã sự kiện và người nhận. Khi nhận lại cùng sự kiện, bộ giao giữ ID, nội dung đã tạo lần đầu và thời điểm đọc, không tạo thông báo hoặc kiểm toán giao lặp. Cách này giữ nguyên thông báo cũ ngay cả khi mẫu câu được sửa trong một bản triển khai sau. Nếu cùng cặp mã sự kiện và người nhận nhưng khác người thực hiện, tài nguyên hoặc ngôn ngữ, bộ giao từ chối vì định danh nguồn mâu thuẫn.

## Tích hợp từ module hoặc ứng dụng

Hợp đồng công khai nằm trong `contract.delivery`, `contract.inbox`, `contract.error` của [module notification](../../platform/notification/src/main/java/els/inuz/platform/notification/contract/). Một thành phần tin cậy dùng `InAppNotifications`, thiết lập tenant đã xác minh qua `TenantTransactions`, chuẩn bị nội dung đã chọn ngôn ngữ rồi gọi `deliver(Delivery)`. Không đưa API giao thông báo trực tiếp ra cho máy khách tự chọn người nhận hoặc tenant.

`Delivery` yêu cầu mã sự kiện, người thực hiện, người nhận và tài nguyên; tiêu đề tối đa 256 byte UTF-8, thân tối đa 4096 byte. Nội dung không được rỗng hoặc chỉ có khoảng trắng; tiêu đề một dòng; thân cho phép LF và TAB. Từ chối NUL, các ký tự điều khiển khác và Unicode không hợp lệ. Chỉ nhận ngôn ngữ chuẩn `en` hoặc `vi`; thành phần tạo thông báo phải chọn ngôn ngữ trước khi đưa vào hợp đồng.

[Khai báo sự kiện mẫu](../../feature/sample/src/main/java/els/inuz/feature/sample/contract/SampleEntryCreated.java) giữ nguyên tên kiểu đã được lưu; trường ngôn ngữ bổ sung có giá trị mặc định tiếng Anh cho JSON cũ. [Bộ nhận của ứng dụng](../../app/sample/src/main/java/els/inuz/app/sample/SampleAuditListener.java) giữ định danh bộ nhận `sample-entry-audit` đã công bố và phối hợp hai module. Tài nguyên câu mẫu nằm trong [messages.properties](../../feature/sample/src/main/resources/inuz/sample/messages.properties) và [bản tiếng Việt](../../feature/sample/src/main/resources/inuz/sample/messages_vi.properties); mẫu nội dung do tính năng mẫu sở hữu, không đặt vào core hoặc module hộp thư.

[Migration V11000](../../platform/notification/src/main/resources/db/migration/platform/notification/V11000__in_app_notifications.sql) tạo bảng, khóa người nhận trong tenant, ràng buộc duy nhất, chỉ mục hộp thư và chỉ mục thông báo chưa đọc, RLS bắt buộc và bảo vệ lần đọc đầu. Tài khoản ứng dụng không có quyền sửa nội dung, DELETE, TRUNCATE hoặc tắt RLS. API thêm điều kiện người nhận trên mỗi thao tác; RLS theo tenant không thay kiểm tra người nhận ở ứng dụng.

Ứng dụng mẫu kiểm tra thiếu bảng hoặc mất RLS trước công việc mới. `db migrate` tiếp tục hỗ trợ cài mới hoặc bộ migration đã áp dụng đầy đủ; chưa tự nâng DB có dữ liệu khi còn migration chờ. Nhật ký kỹ thuật dùng chủ sở hữu `platform.notification` và các nhãn backend hiện có; thêm tên gói vào `INUZ_LOG_PACKAGES` của cấu hình cũ nếu cần phân loại theo gói. Hộp thư không bị xóa theo chính sách dung lượng tệp nhật ký.

## Khi gặp lỗi hoặc chưa thấy thông báo

Đọc [danh mục lỗi notification](../reference/diagnostics/NOTIFICATION.md) để phân biệt ID không có sẵn, đầu vào hoặc con trỏ sai, nguồn giao mâu thuẫn và người nhận chưa thuộc tenant. Thiếu quyền dùng IAM; lỗi DB hoặc hạ tầng dùng cơ chế GraphQL chung và không trả SQL hoặc nội dung thông báo trong lỗi.

Nếu thao tác tạo bản ghi thành công mà chưa thấy thông báo, trước tiên kiểm tra đúng tài khoản, tenant và bộ lọc, rồi đọc lại trang đầu. Người vận hành cần kiểm tra bộ nhận sự kiện, nhật ký và trạng thái công bố khi thông báo chưa đến. Sau khi sửa nguyên nhân, ứng dụng đơn lẻ gửi lại sự kiện chưa hoàn tất khi khởi động lại; cơ chế này đã được kiểm chứng với trạng thái `FAILED`. Chưa có lịch tự thử lại khi tiến trình tiếp tục chạy hoặc cơ chế điều phối nhiều máy. Hộp thư không cung cấp lệnh CLI gửi lại hoặc tự sửa lịch sử; thực hiện phục hồi theo cơ chế sự kiện và quy trình vận hành đã được phép, không xóa bản ghi công bố hoặc tắt RLS để bỏ qua lỗi.

Các [kiểm tra PostgreSQL biệt lập](../../tools/testing/notification_assertions.py) cố ý đổi quyền, chính sách RLS và tạo trigger gây lỗi; chỉ chạy qua [fixture native](../../tools/testing/native_smoke.py) do dự án cấp DB thử nghiệm. Không chạy các phép thử này trên dữ liệu đang sử dụng.

[Điều hướng tài liệu](../INDEX.md)
