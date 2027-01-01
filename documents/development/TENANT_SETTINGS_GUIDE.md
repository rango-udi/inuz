[Điều hướng tài liệu](../INDEX.md)

# Sử dụng cấu hình ứng dụng theo tenant

Cấu hình theo [tenant](../reference/TENANT_CONCEPTS.md) là những lựa chọn chung của một tổ chức khi sử dụng ứng dụng. Ví dụ, quản trị viên có thể tạm dừng việc tạo bản ghi mẫu trong tổ chức của mình, trong khi tổ chức khác vẫn tiếp tục tạo. Tài liệu này giải thích vì sao cần các lựa chọn đó, cách đọc giá trị đang dùng và cách thay đổi qua API.

Nếu chưa quen với tenant, bắt đầu từ [ví dụ hai tổ chức](../reference/TENANT_CONCEPTS.md#một-ví-dụ-với-hai-tổ-chức) và [tài khoản, thành viên, vai trò, quyền](../reference/TENANT_CONCEPTS.md#tài-khoản-thành-viên-vai-trò-và-quyền). Người muốn thêm khóa vào mã nguồn đọc tiếp [tích hợp cấu hình tenant](TENANT_SETTINGS_DEVELOPMENT.md); người vận hành muốn đổi cổng, kết nối DB hoặc khóa xác thực đọc [inuz.settings](../operations/SETTINGS.md).

## Vì sao có cấu hình theo tenant?

Mã nguồn xác định những chức năng ứng dụng có thể thực hiện. Trong số đó, một số hành vi cần được mỗi tổ chức lựa chọn mà không phải sửa chương trình hoặc khởi động lại cả ứng dụng. Cấu hình tenant lưu lựa chọn ấy và cho mã nghiệp vụ đọc khi xử lý yêu cầu.

Ứng dụng mẫu cung cấp khóa `sample.entries.create-enabled`. Khóa là tên ổn định để API và chương trình cùng xác định một lựa chọn; ở đây lựa chọn là có tiếp nhận bản ghi mẫu mới hay không. Nó được đăng ký với kiểu `BOOLEAN`, nghĩa là chỉ nhận hai giá trị chuỗi `"true"` và `"false"`, mặc định là `"true"`.

| Lựa chọn của tenant | Hành vi của tính năng mẫu |
|---|---|
| Chưa từng thay đổi khóa | Dùng mặc định `"true"`; người có `sample:write` có thể tạo bản ghi. |
| Đặt `"false"` | Từ chối tạo mới trước khi lưu bản ghi hoặc công bố sự kiện tạo. |
| Khôi phục mặc định | Dùng mặc định do module đăng ký; với mã hiện tại là `"true"`. |

Tắt cờ tạo mới không xóa bản ghi đã có và không chặn các thao tác đọc, sửa hoặc xóa chúng theo quyền hiện hành. Bật cờ cũng không cấp quyền cho người đang thiếu `sample:write`. Đây là [cờ chức năng](../reference/GLOSSARY.md), không phải cách cài thêm hoặc gỡ module khỏi ứng dụng.

## Phân biệt với tệp inuz.settings

Hai loại cấu hình phục vụ hai công việc khác nhau:

| Câu hỏi | Cấu hình vận hành `inuz.settings` | Cấu hình ứng dụng theo tenant |
|---|---|---|
| Ai thay đổi? | Người vận hành môi trường chạy. | Người có quyền `settings:write` trong tenant. |
| Ví dụ | Cổng API, địa chỉ DB, khóa JWT, chính sách tệp nhật ký. | `sample.entries.create-enabled`. |
| Lưu ở đâu? | Một tệp cấu hình được bảo vệ; có thể nhận giá trị từ môi trường khi chính sách cho phép. | Dữ liệu PostgreSQL của tenant, qua module `platform/settings`. |
| Phạm vi | Tiến trình và môi trường được tệp cấu hình chọn. | Chỉ tenant của yêu cầu đã xác thực. |
| Áp dụng thế nào? | Theo [quy tắc kiểm tra và khởi động](../operations/SETTINGS.md#kiểm-tra-và-áp-dụng) của cấu hình vận hành. | Giá trị đã ghi thành công được đọc ở yêu cầu sử dụng tiếp theo, không cần khởi động lại ứng dụng. |
| Có chứa bí mật không? | Mật khẩu hoặc đường dẫn tới bí mật phải tuân theo quyền tệp và chính sách vận hành. | Chỉ dành cho dữ liệu không bí mật; người có quyền đọc cấu hình có thể xem giá trị và mặc định. |

Không tạo một tệp `inuz.settings` hay `.env` cho mỗi tenant để đổi cờ này. Người quản trị dùng API; `inuz.settings` vẫn là nguồn cấu hình vận hành. Module cũng không tự nhận diện hoặc che một chuỗi mà người phát triển dùng sai để lưu mật khẩu.

## Giá trị mặc định, giá trị ghi đè và phiên bản

API trả sáu trường sau cho mỗi khóa:

| Trường | Cách hiểu | Ví dụ |
|---|---|---|
| `key` | Tên lựa chọn đã được module đăng ký. | `sample.entries.create-enabled` |
| `type` | Kiểu để hiểu nội dung chuỗi giá trị. | `BOOLEAN` |
| `value` | Giá trị đang có hiệu lực ở tenant của người gọi. | `"false"` |
| `defaultValue` | Giá trị do mã module đăng ký, được dùng khi tenant không có giá trị ghi đè. | `"true"` |
| `version` | Số phiên bản ghi của khóa trong tenant, dùng để kiểm tra yêu cầu sửa có dựa trên dữ liệu vừa đọc hay không. | `1` |
| `overridden` | Có giá trị ghi đè do tenant đặt hay đang theo mặc định. | `true` là có ghi đè; `false` là theo mặc định. |

`value` và `defaultValue` luôn là chuỗi, kể cả khi `type` là `BOOLEAN` hoặc `INTEGER`. Vì vậy, dữ liệu gửi có `"value": "false"`, không phải `"value": false`. Trường `overridden` lại là boolean của JSON nên dùng `true` hoặc `false` không có dấu nháy.

Một chuỗi thao tác từ trạng thái chưa từng ghi có kết quả như sau. Bảng giả định không có người khác sửa đồng thời:

| Thời điểm | `value` | `defaultValue` | `version` | `overridden` |
|---|---|---|---|---|
| Đọc lần đầu | `"true"` | `"true"` | `0` | `false` |
| Đặt `"false"` với phiên bản vừa đọc là 0 | `"false"` | `"true"` | `1` | `true` |
| Khôi phục mặc định với phiên bản vừa đọc là 1 | `"true"` | `"true"` | `2` | `false` |

Phiên bản 0 nghĩa là khóa chưa từng được ghi cho tenant đó, không phải phiên bản phần mềm hoặc phiên bản tài liệu. Khôi phục mặc định vẫn tăng phiên bản; yêu cầu cũ dùng số 0 không được chấp nhận chỉ vì giá trị đã trở lại `"true"`.

Đặt rõ giá trị bằng mặc định cũng khác khôi phục mặc định. Nếu đặt `"true"`, `overridden` là `true`: tenant đã chọn giữ giá trị đó. Nếu khôi phục, `overridden` là `false`: tenant theo mặc định của mã. Khi một bản triển khai về sau đổi mặc định, những tenant theo mặc định dùng giá trị mới, còn giá trị ghi đè vẫn được giữ. Thay mặc định là thay đổi mã cần triển khai, không phải thao tác API của quản trị viên.

## Chuẩn bị trước khi thao tác

Người vận hành cần hoàn tất [chuẩn bị DB, khóa và chủ tenant](PROJECT_SETUP.md#chuẩn-bị-postgresql-khóa-và-chủ-tenant), chọn module settings và khởi động ứng dụng sẵn sàng phục vụ. Hướng dẫn dưới dùng tài khoản `local-owner` trong tenant `local`, tương ứng ví dụ khởi tạo và chế độ một tenant của tệp mẫu. Nếu môi trường dùng tenant hoặc tài khoản khác, thay bằng thông tin đã được cấp; ví dụ không tự tạo chúng.

Vai trò `owner` mới có quyền đọc và ghi cấu hình; `viewer` mới có quyền đọc. Quyền cần dùng thực tế là `settings:read` và `settings:write`, không chỉ tên vai trò. Một tenant đã có từ trước khi thêm module không tự nhận quyền mới; cần quy trình quản trị quyền đã được cho phép. Không bật đăng ký công khai chỉ để thử cấu hình.

Ví dụ địa chỉ khi chạy trực tiếp trên máy phát triển với cổng mẫu là `http://127.0.0.1:18720`. Nếu cổng, máy chủ hoặc phương thức truy cập khác, dùng địa chỉ triển khai đã được cấp và kết nối HTTPS khi truyền thông tin xác thực qua mạng. Các thao tác sau có thể gửi bằng ứng dụng khách HTTP có chế độ GraphQL; không cần viết mã chương trình hoặc sửa DB.

### Đăng nhập vào đúng tenant

Gửi `POST` tới `/auth/login`, đặt `Content-Type: application/json`, và dùng nội dung JSON:

```json
{
  "username": "local-owner",
  "password": "<your-owner-password>",
  "tenantId": "local"
}
```

Thay giá trị mật khẩu minh họa bằng mật khẩu đã được cấp trong công cụ có cách lưu thông tin xác thực phù hợp. Kết quả thành công chứa `accessToken`, `refreshToken` và `expiresIn`; lấy `accessToken` cho các bước dưới. Không đưa token hoặc mật khẩu vào Git, ảnh chụp chia sẻ hoặc nhật ký. Xem [cơ chế đăng nhập chọn tenant](../reference/TENANT_CONCEPTS.md#đăng-nhập-và-tenant-của-yêu-cầu) nếu tài khoản tham gia nhiều tổ chức.

### Chuẩn bị yêu cầu GraphQL

[GraphQL](../reference/GLOSSARY.md) là cách API tiếp nhận truy vấn đọc hoặc thao tác thay đổi và trả dữ liệu JSON. Truy vấn đọc dùng từ khóa `query`, thao tác thay đổi dùng `mutation`; `variables` là các giá trị đầu vào được cung cấp cho thao tác. Tất cả ví dụ dưới gửi `POST` tới `/graphql`, chẳng hạn `http://127.0.0.1:18720/graphql` trên máy phát triển đã nêu. Dùng các trường HTTP:

| Trường HTTP | Giá trị |
|---|---|
| `Content-Type` | `application/json` |
| `Authorization` | `Bearer <access-token>`; thay phần trong dấu nhọn bằng token vừa nhận. |
| `Accept-Language` | `en` để đối chiếu thông báo nguồn; có thể dùng `vi-VN` để nhận bản dịch tiếng Việt. |

Trong công cụ có trình soạn GraphQL, dán khối `graphql` vào ô truy vấn và khối biến vào ô variables. Nếu gửi JSON thông thường, dùng đối tượng có hai trường `query` và `variables` như ví dụ ở bước đọc dưới đây. Các truy vấn cấu hình không có `tenantId`: máy chủ lấy tenant từ token đã xác minh. Không thêm hoặc đổi `X-Tenant-Id` để chuyển tenant.

## Đọc giá trị đang có hiệu lực

Dùng truy vấn sau trước khi thay đổi:

```graphql
query ReadTenantSetting($key: String!) {
  tenantSetting(key: $key) {
    key type value defaultValue version overridden
  }
}
```

Biến của truy vấn:

```json
{"key": "sample.entries.create-enabled"}
```

Nếu công cụ chỉ gửi JSON, đây là toàn bộ nội dung yêu cầu tương đương:

```json
{
  "query": "query ReadTenantSetting($key: String!) { tenantSetting(key: $key) { key type value defaultValue version overridden } }",
  "variables": {"key": "sample.entries.create-enabled"}
}
```

Với tenant chưa từng ghi khóa, phản hồi là:

```json
{
  "data": {
    "tenantSetting": {
      "key": "sample.entries.create-enabled",
      "type": "BOOLEAN",
      "value": "true",
      "defaultValue": "true",
      "version": 0,
      "overridden": false
    }
  }
}
```

Nếu phiên bản khác 0, tenant đã từng ghi khóa. Dùng đúng số vừa nhận cho thao tác tiếp theo, không dùng số 0 trong ví dụ để ghi đè tình trạng hiện có. Khi cần xem toàn bộ khóa được ứng dụng đăng ký, dùng:

```graphql
query ListTenantSettings {
  tenantSettings { key type value defaultValue version overridden }
}
```

Danh sách tối đa 100 khóa, sắp theo tên. Ứng dụng mẫu hiện đăng ký một khóa đã nêu; các khóa minh họa cho module tương lai không vì xuất hiện trong tài liệu mà trở thành khóa được API chấp nhận.

## Tắt việc tạo bản ghi mẫu

Thao tác này thay đổi hành vi thật của tenant đang đăng nhập. Chỉ thử trong tenant được phép thay đổi. Giả sử bước đọc vừa trả phiên bản 0, gửi:

```graphql
mutation SetTenantSetting($input: SetTenantSettingInput!) {
  setTenantSetting(input: $input) {
    setting { value defaultValue version overridden }
    userErrors { code message action }
  }
}
```

Biến:

```json
{
  "input": {
    "key": "sample.entries.create-enabled",
    "value": "false",
    "version": 0
  }
}
```

Nếu gửi JSON thông thường, dùng toàn bộ nội dung yêu cầu:

```json
{
  "query": "mutation SetTenantSetting($input: SetTenantSettingInput!) { setTenantSetting(input: $input) { setting { value defaultValue version overridden } userErrors { code message action } } }",
  "variables": {
    "input": {"key": "sample.entries.create-enabled", "value": "false", "version": 0}
  }
}
```

Kết quả thành công:

```json
{
  "data": {
    "setTenantSetting": {
      "setting": {
        "value": "false",
        "defaultValue": "true",
        "version": 1,
        "overridden": true
      },
      "userErrors": []
    }
  }
}
```

Để kiểm tra tác động, với cùng token và tài khoản có `sample:write`, gửi thao tác tạo:

```graphql
mutation CreateSampleForSettings {
  createSampleEntry(input: {title: "Settings walkthrough", body: "Example"}) {
    entry { id }
    userErrors { code }
  }
}
```

Khi cờ đã tắt, phản hồi của thao tác trên là:

```json
{
  "data": {
    "createSampleEntry": {
      "entry": null,
      "userErrors": [{"code": "INUZ-TENANTSETTINGS-E0003"}]
    }
  }
}
```

Không có bản ghi mới hoặc sự kiện tạo được lưu bởi thao tác này. Nếu người gọi thiếu quyền tạo, lỗi quyền có thể xuất hiện trước khi chương trình đọc cờ; vì vậy không dùng tài khoản chỉ có quyền đọc để kiểm chứng tác động này.

Giá trị đã ghi thành công được đọc từ DB ở lần sử dụng tiếp theo, không cần chạy lại `start`. Một thao tác đã đọc cờ trước khi cờ bị tắt vẫn có thể hoàn tất; cờ không hủy công việc đang thực hiện.

## Khôi phục mặc định

Đọc lại khóa để lấy phiên bản hiện hành. Nếu không có thay đổi khác sau bước trên, phiên bản là 1. Gửi:

```graphql
mutation ResetTenantSetting($input: ResetTenantSettingInput!) {
  resetTenantSetting(input: $input) {
    setting { value defaultValue version overridden }
    userErrors { code message action }
  }
}
```

Biến:

```json
{
  "input": {
    "key": "sample.entries.create-enabled",
    "version": 1
  }
}
```

Nếu gửi JSON thông thường, nội dung yêu cầu là:

```json
{
  "query": "mutation ResetTenantSetting($input: ResetTenantSettingInput!) { resetTenantSetting(input: $input) { setting { value defaultValue version overridden } userErrors { code message action } } }",
  "variables": {
    "input": {"key": "sample.entries.create-enabled", "version": 1}
  }
}
```

Kết quả thành công:

```json
{
  "data": {
    "resetTenantSetting": {
      "setting": {
        "value": "true",
        "defaultValue": "true",
        "version": 2,
        "overridden": false
      },
      "userErrors": []
    }
  }
}
```

Đọc lại bằng truy vấn ở bước đầu để xác nhận. Lúc này thao tác tạo được tiếp nhận nếu người gọi có quyền và dữ liệu hợp lệ; thao tác kiểm tra tạo sẽ lưu một bản ghi thật nếu thành công.

Khôi phục không xóa lịch sử phiên bản hoặc đưa số về 0. Nếu khôi phục một khóa chưa từng ghi, hoặc đặt lại cùng giá trị đang có, chương trình vẫn coi đó là một lần ghi thành công: phiên bản tăng và có ghi kiểm toán. Chi tiết lưu hàng khôi phục nằm tại [quy tắc lưu trữ](TENANT_SETTINGS_DEVELOPMENT.md#lưu-trữ-giao-dịch-và-kiểm-toán).

## Khi hai quản trị viên sửa cùng một khóa

Phiên bản giúp tránh việc người thứ hai vô tình ghi đè quyết định mới của người thứ nhất:

| Thứ tự | Quản trị viên A | Quản trị viên B | Kết quả |
|---|---|---|---|
| 1 | Đọc phiên bản 2. | Cũng đọc phiên bản 2. | Hai người cùng biết trạng thái lúc đọc. |
| 2 | Đặt một giá trị với phiên bản 2. | Chưa gửi thao tác. | A thành công, phiên bản lên 3. |
| 3 | Không đổi thêm. | Gửi thay đổi dựa trên phiên bản 2. | B nhận `INUZ-TENANTSETTINGS-W0001`, không ghi đè giá trị của A. |

B cần đọc lại giá trị và phiên bản, xem thay đổi của A rồi mới quyết định có ghi tiếp hay không. Không chỉ thay số thành 3 và gửi lại mà chưa xem giá trị mới. Dù mã có mức WARN, thao tác nhận mã này đã bị từ chối; `setting` trong phần kết quả là null.

Khi mất kết nối hoặc hết thời gian chờ, cũng đọc lại trước khi thực hiện tiếp. Không nhận được phản hồi không chứng minh thao tác trước chưa ghi thành công.

## Kiểm tra hai tenant có lựa chọn độc lập

Trong môi trường nhiều tenant đã được người vận hành chuẩn bị, đăng nhập vào A và B bằng các tài khoản có tư cách thành viên, rồi giữ token của hai phiên tách biệt. Dùng cùng một truy vấn đọc, nhưng thay token trong `Authorization` bằng token của tenant cần kiểm tra.

| Trạng thái giả định trước khi thử | Đọc bằng token A | Đọc bằng token B |
|---|---|---|
| Cả hai chưa từng ghi khóa | `"true"`, phiên bản 0. | `"true"`, phiên bản 0. |
| A đặt `"false"` với phiên bản 0, B không sửa | `"false"`, phiên bản 1, có ghi đè. | `"true"`, phiên bản 0, theo mặc định. |
| A khôi phục với phiên bản 1 | `"true"`, phiên bản 2, theo mặc định. | Vẫn `"true"`, phiên bản 0. |

Đây là tình huống hai tenant khác với phần thao tác một tenant `local` ở trên. Chế độ `single` không cho dùng tenant thứ hai để làm phép thử này. Không đổi cấu hình hoặc tạo tài khoản trên môi trường dùng thật chỉ để tái hiện bảng minh họa.

## Kiểu giá trị, lỗi và cách xử lý

Chương trình chỉ nhận khóa đã được module đăng ký và giá trị đúng kiểu của khóa đó:

| Kiểu | Giá trị chuỗi hợp lệ để minh họa | Giá trị không hợp lệ để minh họa |
|---|---|---|
| `BOOLEAN` | `"true"`, `"false"` | `"TRUE"`, `"1"`, `" false "` |
| `INTEGER` | `"0"`, `"12"`, `"-3"` trong miền `long` của Java. | `"01"`, `"+3"`, `"-0"`, `"1.5"` |
| `STRING` | Văn bản Unicode hợp lệ, kể cả chuỗi rỗng. | Ký tự điều khiển NUL (U+0000), Unicode không hợp lệ hoặc vượt giới hạn byte. |

Các ví dụ INTEGER và STRING chỉ giải thích kiểu, không phải giá trị có thể gửi cho cờ BOOLEAN của tính năng mẫu. Mọi giá trị và mặc định tối đa 4096 byte UTF-8. Tập kiểu và giới hạn đầy đủ của khóa nằm tại [đăng ký định nghĩa](TENANT_SETTINGS_DEVELOPMENT.md#đăng-ký-khóa-và-ghép-module).

Khi đọc phản hồi, kiểm tra cả mã HTTP, trường GraphQL `errors` và `userErrors` của thao tác thay đổi. HTTP 200 không tự chứng minh thao tác ghi thành công. Ví dụ, xung đột phiên bản có thể nằm trong `userErrors`; lỗi truy vấn khóa chưa đăng ký nằm trong `errors`. Trường `setting` chỉ có giá trị khi thao tác thay đổi thành công.

| Dấu hiệu | Cách kiểm tra và thực hiện tiếp |
|---|---|
| HTTP 401 | Kiểm tra token, hạn sử dụng và cách gửi `Authorization`; đăng nhập lại theo chính sách của môi trường. |
| `INUZ-IAM-E0004` | Người gọi thiếu quyền. Đối chiếu `settings:read`, `settings:write` hoặc quyền tính năng đang thử; bật cờ không sửa lỗi quyền. |
| `INUZ-TENANTSETTINGS-E0001` | Khóa chưa được đăng ký. Đọc danh sách khóa; không tự tạo khóa mới qua API. |
| `INUZ-TENANTSETTINGS-E0002` | Kiểm tra kiểu chuỗi, giới hạn và phiên bản vừa đọc. Với BOOLEAN, thử đúng chuỗi `"true"` hoặc `"false"`. |
| `INUZ-TENANTSETTINGS-E0003` | Chức năng đang bị cờ tắt; chỉ người có quyền quản trị phù hợp mới quyết định bật lại. |
| `INUZ-TENANTSETTINGS-W0001` | Đọc lại giá trị và phiên bản, đánh giá thay đổi rồi mới quyết định ghi tiếp. |
| HTTP 503 | Ứng dụng chưa đủ điều kiện phục vụ; người vận hành kiểm tra DB, [RLS](../design/TENANCY_AND_DATA.md#lựa-chọn-của-inuz-shared-schema-với-hai-lớp-bảo-vệ) và khả năng ghi nhật ký. Không gửi lặp thao tác ghi khi chưa biết kết quả. |

[Mã chẩn đoán đầy đủ](../reference/diagnostics/TENANT_SETTINGS.md) còn nêu lỗi đăng ký định nghĩa khi khởi động và cách xử lý dữ liệu lưu sai kiểu. Không sửa trực tiếp bảng hoặc tắt RLS để bỏ qua một lỗi API. Khi cần phát triển khóa mới, theo [hướng dẫn tích hợp module](TENANT_SETTINGS_DEVELOPMENT.md).

[Điều hướng tài liệu](../INDEX.md)
