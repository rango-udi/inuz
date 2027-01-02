[Điều hướng tài liệu](../INDEX.md)

# Sử dụng phần lõi platform

Phần lõi kết hợp cấu hình dùng chung, tài khoản và quyền theo tổ chức sử dụng hệ thống ([tenant](../reference/TENANT_CONCEPTS.md)), giao dịch có phạm vi tenant, GraphQL và nhật ký kiểm toán. Ứng dụng mẫu dùng `feature/sample` để minh họa tạo, đọc, sửa và xóa mềm dữ liệu. Chức năng này phục vụ kiểm chứng cách ghép module; nghiệp vụ của sản phẩm được bổ sung theo cùng các ranh giới.

Chuẩn bị JDK, PostgreSQL, khóa và cấu hình theo [hướng dẫn khởi tạo](PROJECT_SETUP.md). Các lệnh dưới đây dùng một tệp `inuz.settings`; thông tin xác thực không được đặt trong đối số lệnh hoặc đưa vào Git.

## Trách nhiệm và giao diện dùng chung

| Module | Trách nhiệm | Giao diện được thành phần khác sử dụng |
|---|---|---|
| `platform/core` | Mã lỗi, thông báo theo ngôn ngữ, định danh và phiên bản dữ liệu, kiểu tiền, ghi kiểm toán trong giao dịch. | `ErrorCode`, `BusinessException`, `ErrorMessages`, `BaseEntity`, `Money`, `AuditTrail`, `OperationalGuard`. |
| `platform/tenancy` | Mở phạm vi tenant cho Hibernate và PostgreSQL trên cùng kết nối giao dịch; xóa ngữ cảnh khi kết thúc. | `TenantTransactions`, `TenantScopedEntity`; `TenantContext` chỉ dùng cho công việc nội bộ có tenant đã xác minh. |
| `platform/iam` | Mật khẩu, JWT, token làm mới, thành viên và quyền; cung cấp danh tính đã được máy chủ xác minh. | `CurrentUser`, `CurrentUserProvider`, `PermissionProvider`, `IdentityAdministration`. |
| `platform/graphql` | Kiểu dùng chung, chuyển lỗi, ngôn ngữ và giới hạn thực thi GraphQL. | Các kiểu trong schema; không công bố entity JPA qua ranh giới module. |
| `platform/settings` | Cấu hình ứng dụng không bí mật theo tenant, kiểm tra kiểu, phiên bản ghi và kiểm toán. | `SettingDefinitionProvider`, `SettingDefinition`, `SettingType`, `SettingValue`, `TenantSettings`; xem [hướng dẫn cấu hình tenant](TENANT_SETTINGS_GUIDE.md). |
| `platform/notification` | Hộp thư theo tenant và người nhận; giao thông báo không lặp, phân trang và xác nhận đã đọc. | `InAppNotifications`, `Delivery`, `NotificationView`; xem [hướng dẫn hộp thư](NOTIFICATION_GUIDE.md). |
| `feature/sample` | Dữ liệu mẫu thuộc tenant và người tạo; phân trang, kiểm tra phiên bản, xóa mềm và sự kiện sau khi tạo. | Sự kiện `SampleEntryCreated`; giao diện GraphQL của chức năng mẫu. |

Các thư viện đăng ký cấu hình qua `AutoConfiguration.imports`. Mỗi module có dữ liệu đăng ký phạm vi entity của mình; ứng dụng không phải quét toàn bộ các gói `els.inuz`. Ứng dụng mẫu bổ sung entity lưu sự kiện của Modulith theo chế độ `UPDATE` và bộ phiên bản đã chọn. Thay phiên bản hoặc chế độ lưu sự kiện cần đối chiếu ánh xạ entity với migration tương ứng.

Gói `contract` là giao diện giữa các module. Lớp nghiệp vụ không phụ thuộc Spring hoặc lớp truy cập dữ liệu; phần điều phối gọi giao diện lưu trữ, còn thành phần kết nối thực hiện bằng JPA hoặc JDBC. Kiểm thử Modulith và ArchUnit kiểm tra những ranh giới này. Các lớp cố ý vi phạm trong `architectureFixtures` chỉ phục vụ kiểm thử và không được đóng gói vào ứng dụng.

Các kiểu công khai được phân gói theo [trách nhiệm](CODE_CONVENTIONS.md#phân-gói-theo-trách-nhiệm). Trong đường dẫn dưới đây, `contract.*` được tính từ gói gốc của module tương ứng.

| Module | Các gói công khai theo trách nhiệm |
|---|---|
| `platform/core` | `contract.error`, `contract.audit`, `contract.persistence`, `contract.money`, `contract.operation`. |
| `platform/iam` | `contract.error`, `contract.identity`, `contract.permission`. |
| `platform/tenancy` | `contract.error`, `contract.context`, `contract.transaction`, `contract.persistence`. |
| `platform/settings` | `contract.error`, `contract.definition`, `contract.value`. |
| `platform/notification` | `contract.error`, `contract.delivery`, `contract.inbox`. |

Mỗi gói con công khai khai báo cùng tên giao diện Modulith `contract`; mã lỗi của IAM và tenancy vẫn thuộc module của mình. Khi dùng các lớp Java, import theo gói con, chẳng hạn `els.inuz.platform.core.contract.error.ErrorCode` hoặc `els.inuz.platform.iam.contract.identity.CurrentUser`.

Tra cứu trực tiếp các danh mục mã tại [core](../../platform/core/src/main/java/els/inuz/platform/core/contract/error/), [IAM](../../platform/iam/src/main/java/els/inuz/platform/iam/contract/error/) và [tenancy](../../platform/tenancy/src/main/java/els/inuz/platform/tenancy/contract/error/). Công cụ CLI dùng [ngoại lệ chẩn đoán vận hành](../../tools/runtime/src/main/java/els/inuz/tools/runtime/error/RuntimeFailure.java); nội dung thông báo vẫn nằm trong tài nguyên dùng chung.

Các lớp kết nối công nghệ cũng được nhóm theo chức năng: core dùng `adapter.audit` và `adapter.error`; GraphQL dùng `adapter.error` để chuyển lỗi, `adapter.execution` để áp dụng chính sách thực thi. `config` giữ các lớp cấu hình và đăng ký thành phần, không chứa các lớp xử lý chỉ vì chúng được tạo qua cấu hình.

`SampleEntryCreated` tiếp tục ở `els.inuz.feature.sample.contract` vì tên lớp đã được lưu trong dữ liệu chuyển giao sự kiện. Sự kiện mới dùng `contract.event`; việc đổi tên kiểu đã lưu cần phương án đọc dữ liệu cũ trước khi chuyển gói. Điểm gọi CLI giữ tên `els.inuz.tools.runtime.InuzCli`, còn các thành phần công cụ được nhóm thành `configuration`, `error`, `filesystem`, `logging`, `process` dưới `els.inuz.tools.runtime`.

## Tạo cấu trúc dữ liệu và tài khoản ban đầu

Tài khoản PostgreSQL của ứng dụng và tài khoản thực hiện migration phải khác nhau. Tài khoản ứng dụng không sở hữu bảng, không có quyền `SUPERUSER`, `BYPASSRLS`, sửa chính sách hoặc trở thành tài khoản migration. Tài khoản migration được cấp quyền tạo schema `inuz` trong đúng cơ sở dữ liệu đã chọn. CLI không tự tạo các tài khoản PostgreSQL này.

Sau khi cấu hình kết nối và đóng gói JAR:

```sh
./inuz db migrate --dry-run
./inuz db migrate
./inuz db status
```

`db migrate` tạo cấu trúc của lần cài đặt đầu và cho phép chạy lại khi toàn bộ migration đã được áp dụng. Khi lịch sử đã có bản áp dụng nhưng còn bản chờ, lệnh từ chối; việc nâng cấu trúc của môi trường đã có dữ liệu cần quy trình sao lưu và cập nhật riêng. Không có lệnh tự sửa lịch sử, dọn schema hoặc đảo ngược migration. Giữ `INUZ_DB_MIGRATE_ON_START=false`.

Nếu lần cài đặt dừng sau khi đã áp dụng một phần, kiểm tra lịch sử và dữ liệu trước khi tiếp tục. Không xóa schema hoặc sửa dấu kiểm tra của migration để vượt điều kiện từ chối; xác định phương án phục hồi theo [quy tắc vận hành dữ liệu](../operations/OPERATIONS_AND_TESTING.md#sao-lưu-và-phục-hồi).

Migration có số phiên bản riêng cho [kiểm toán](../../platform/core/src/main/resources/db/migration/platform/core/), [IAM](../../platform/iam/src/main/resources/db/migration/platform/iam/), [cấu hình tenant](../../platform/settings/src/main/resources/db/migration/platform/settings/), [hộp thư](../../platform/notification/src/main/resources/db/migration/platform/notification/), [dữ liệu mẫu](../../feature/sample/src/main/resources/db/migration/feature/sample/) và [lưu sự kiện](../../app/sample/src/main/resources/db/migration/app/sample/). Hibernate chỉ kiểm tra cấu trúc, không tạo hoặc sửa bảng. Để xác định ứng dụng có sẵn sàng phục vụ hay không, `DatabaseAccessPolicy` kiểm tra quyền của tài khoản ứng dụng, gồm quyền tạo trong schema, sửa hoặc xóa kiểm toán và xóa toàn bảng; đồng thời kiểm tra các bảng dữ liệu tenant đã bật RLS và bắt buộc áp dụng RLS. Những bảng quản lý danh tính được xác định riêng vì cần phục vụ xác thực trước khi chọn phạm vi dữ liệu nghiệp vụ. Khi điều kiện bảo vệ không đạt, ứng dụng từ chối công việc mới; kiểm tra cấu trúc không thay việc kiểm thử nội dung chính sách RLS.

Tạo một tệp mật khẩu cho chủ tenant, chỉ chủ sở hữu được đọc và ghi. Tệp không thuộc cấu hình được đưa vào Git. Khi ứng dụng đã dừng:

```sh
./inuz iam bootstrap --tenant local --username local-owner --password-file /private/owner-password --dry-run
./inuz iam bootstrap --tenant local --username local-owner --password-file /private/owner-password
```

Thao tác chạy trong tiến trình riêng, không mở HTTP và dùng tài khoản migration. Nó tạo tài khoản người dùng, tenant và hai vai trò `owner`, `viewer` trong một giao dịch. Từ chối tenant hoặc tên tài khoản đã có; không thay mật khẩu, chiếm tài khoản hoặc ghi đè thành viên cũ. Với chế độ một tenant, mã phải bằng `INUZ_FIXED_TENANT_ID`. Với chế độ nhiều tenant, có thể khởi tạo các tenant độc lập bằng thông tin tài khoản khác nhau.

Vai trò `owner` nhận các quyền do những module đã chọn đăng ký tại lần khởi tạo, gồm `iam:manage-members`. Vai trò `viewer` nhận các quyền có hành động `read`. Quyền mới của module bổ sung không tự được cấp cho vai trò cũ; thay đổi quyền phải được xem xét và áp dụng rõ ràng. `PermissionProvider` đăng ký tên quyền, không tự cấp quyền cho người dùng.

## Đăng nhập và quản lý thành viên

Các địa chỉ nhận yêu cầu `POST` với `Content-Type: application/json`. Gửi dữ liệu bằng ứng dụng khách có cách lưu thông tin xác thực phù hợp. Ví dụ nội dung đăng nhập:

```json
{"username":"local-owner","password":"<password>","tenantId":"local"}
```

| Địa chỉ | Đầu vào | Kết quả và điều kiện |
|---|---|---|
| `/auth/login` | `username`, `password`, `tenantId` | Kiểm tra mật khẩu, trạng thái tài khoản, tenant và tư cách thành viên; trả `accessToken`, `refreshToken`, `expiresIn`. |
| `/auth/refresh` | `refreshToken` | Thay token làm mới sau mỗi lần dùng; giữ thời điểm hết hạn cuối của nhóm token. |
| `/auth/logout` | `refreshToken` | Thu hồi nhóm token; yêu cầu lặp hoặc token không tìm thấy đều không tiết lộ nhóm có tồn tại hay không. |
| `/auth/register` | `username`, `password` | Mặc định bị tắt bằng `INUZ_IAM_REGISTRATION_ENABLED=false`. Khi bật, chỉ tạo danh tính, chưa cấp tenant hoặc quyền. |
| `/iam/members` | `userId`, `role` là `owner` hoặc `viewer` | Cần token truy cập và quyền `iam:manage-members`; đặt vai trò của người dùng trong tenant của người gọi. Không lấy tenant quản trị từ đầu vào. |

Tên tài khoản dùng từ 3 đến 128 ký tự chữ cái ASCII, số, dấu chấm, gạch dưới, `@` hoặc gạch ngang, bắt đầu bằng chữ cái hoặc số và được chuẩn hóa về chữ thường. Mật khẩu phải đáp ứng độ dài trong cấu hình và không vượt 72 byte UTF-8; hệ thống từ chối thay vì cắt bớt dữ liệu.

Lỗi HTTP trả `code`, `message`, `action`, `traceId`. Đầu vào không hợp lệ trả 400, xác thực không đạt trả 401, thiếu quyền trả 403 và vượt hạn mức trả 429. Điều kiện phục vụ không đạt trả 503. Tra [mã chẩn đoán platform](../reference/diagnostics/PLATFORM.md) để đối chiếu nguyên nhân và cách xử lý; thông báo theo ngôn ngữ không thay mã.

Token truy cập được gửi trong trường HTTP `Authorization: Bearer <access-token>`. Máy chủ kiểm tra chữ ký RS256, thời hạn, nguồn cấp, đối tượng sử dụng, mục đích token và các định danh bắt buộc. Token chỉ chọn phiên và tenant; quyền được đọc lại từ cơ sở dữ liệu. Vì vậy, thay vai trò hoặc vô hiệu hóa thành viên tác động đến yêu cầu tiếp theo mà không chờ token hết hạn.

Nếu gửi `X-Tenant-Id` cùng yêu cầu đã xác thực, mọi giá trị của trường này phải khớp tenant trong token. Chế độ `single` tiếp tục kiểm tra thành viên, quyền và RLS; token không mở quyền truy cập tenant khác. Tên miền phụ chưa phải nguồn chọn tenant của phần triển khai này.

Token làm mới là giá trị ngẫu nhiên; cơ sở dữ liệu chỉ giữ mã SHA-256. Khóa hàng của nhóm token bảo vệ các thao tác làm mới và đăng xuất đồng thời. Dùng lại token đã được thay sẽ thu hồi cả nhóm, kể cả token mới vừa cấp. Khách hàng phải điều phối việc làm mới và tránh tự gửi lại yêu cầu chưa biết kết quả.

Giới hạn yêu cầu dùng Bucket4j trên một tiến trình, theo địa chỉ kết nối, tài khoản đăng nhập và người dùng cùng tenant. Không tin trường địa chỉ chuyển tiếp do máy khách tự gửi. Khi đạt hạn mức, trả HTTP 429. Bộ nhớ lưu các khóa giới hạn có dung lượng hữu hạn; khi đầy, từ chối khóa mới thay vì xóa khóa đang hoạt động để cấp lại hạn mức. Chạy nhiều máy cần cơ chế lưu hạn mức dùng chung trước khi công bố cùng mức bảo đảm.

## Giao dịch, quyền sở hữu và GraphQL

Mọi thao tác dữ liệu tenant đi qua `TenantTransactions`. Thành phần điều phối lấy tenant từ `CurrentUser`, mở ngữ cảnh Hibernate trước khi tạo giao dịch, rồi chạy `set_config` trên chính kết nối dùng để truy cập dữ liệu. Truy vấn SQL không có điều kiện tenant vẫn chịu RLS. Kết thúc giao dịch hoặc có lỗi đều phải trả kết nối và xóa ngữ cảnh; không chuyển tenant bên trong giao dịch đã mở cho tenant khác.

Tài khoản có quyền `sample:read` đọc các bản ghi do mình tạo trong tenant hiện tại. Quyền `sample:write` cho phép tạo, sửa và xóa mềm các bản ghi đó. Tài nguyên không tồn tại và tài nguyên của người khác có cùng cách phản hồi an toàn. Quan hệ cha của dữ liệu mẫu phải thuộc cùng người dùng và tenant; khóa ngoại ghép tại cơ sở dữ liệu tiếp tục chặn quan hệ chéo tenant.

Ví dụ thao tác tạo:

```graphql
mutation {
  createSampleEntry(input: {title: "First entry", body: "Example"}) {
    entry { id title version createdAt }
    userErrors { code message action }
  }
}
```

Đọc bằng `sampleEntry(id: ID!)` hoặc `sampleEntries(first: Int!, after: String)`. Danh sách trả `edges` và `pageInfo`, sắp theo UUID phiên bản 7. Con trỏ gắn với phiên bản định dạng, tenant, người dùng và vị trí trong danh sách; máy khách chỉ chuyển lại giá trị đã nhận. Không dùng base64 làm bằng chứng cấp quyền. Bản ghi mới xuất hiện trong lúc phân trang không tạo bảo đảm về một ảnh chụp cố định của toàn danh sách.

`updateSampleEntry` nhận `id`, `title`, `body`, `version`; `deleteSampleEntry` nhận `id`, `version`. Phiên bản phải khớp dữ liệu đã đọc. Khóa lạc quan từ chối thay đổi cũ hoặc hai người ghi đồng thời; xóa mềm giữ dòng trong bảng và loại khỏi truy vấn thông thường.

Lỗi nghiệp vụ nằm trong `userErrors`; lỗi cú pháp, kiểu dữ liệu hoặc thực thi ngoài dự kiến nằm trong `errors`. Mã không đổi theo ngôn ngữ. `Accept-Language` chọn tiếng Việt khi phù hợp; ngôn ngữ chưa hỗ trợ dùng nguồn tiếng Anh. Phản hồi nêu mã, thông báo và hành động; lỗi hệ thống có mã theo dõi, không trả chi tiết cơ sở dữ liệu hoặc chuỗi lời gọi hàm.

Giới hạn dung lượng được áp dụng trước khi phân tích JSON. Độ sâu, độ phức tạp, số kết quả và thời gian xử lý lấy từ `inuz.settings`. Giao dịch tenant còn có thời hạn và giới hạn thời gian câu lệnh PostgreSQL. Mất phản hồi hoặc hết thời gian chờ vẫn yêu cầu kiểm tra kết quả trước khi gửi lại thao tác ghi; hủy việc chờ HTTP không tự chứng minh mọi công việc đã được đảo ngược.

## Sự kiện và kiểm toán

Tạo dữ liệu mẫu công bố `SampleEntryCreated` trong giao dịch ghi dữ liệu. Modulith lưu trạng thái chuyển giao trong cùng giao dịch. Thành phần nhận của ứng dụng mở phạm vi tenant riêng, ghi kiểm toán tạo bản ghi và giao thông báo cho người tạo trong cùng một giao dịch. Nếu giao thông báo hoặc ghi kiểm toán lỗi, giao dịch nhận bị hủy nhưng bản ghi nguồn đã tạo vẫn tồn tại. `eventId` ngăn ghi kiểm toán và thông báo lặp; hộp thư giữ nội dung cùng lần đọc đầu khi gửi lại.

Sự kiện chụp ngôn ngữ từ yêu cầu tạo; bộ nhận không dùng ngữ cảnh của yêu cầu HTTP đã kết thúc. Tên kiểu sự kiện và định danh bộ nhận giữ nguyên để đọc các bản công bố đã lưu; JSON cũ thiếu ngôn ngữ dùng tiếng Anh. Xem [ngôn ngữ và sự kiện được gửi lại](NOTIFICATION_GUIDE.md#ngôn-ngữ-và-sự-kiện-được-gửi-lại).

Chế độ một ứng dụng cho phép gửi lại sự kiện chưa hoàn tất khi khởi động lại. Điều này không phải bảo đảm sự kiện chỉ được nhận một lần. Việc gửi lại trên nhiều máy cần điều phối riêng. Bảng lưu sự kiện dùng migration khớp với Modulith 2.2.0 và chế độ `UPDATE`.

Các thao tác sửa và xóa mềm ghi kiểm toán trong cùng giao dịch thay đổi dữ liệu; thay đổi bị từ chối hoặc giao dịch bị hủy không tạo bản kiểm toán thành công.

`AuditTrail` ghi trong giao dịch đang hoạt động. Nhật ký kiểm toán lưu người thực hiện, tenant khi có, thời điểm, thao tác và tài nguyên; không chứa mật khẩu, token hoặc nội dung bản ghi mẫu. Đăng ký danh tính chưa thuộc tenant tạo bản kiểm toán không có tenant, chỉ người vận hành tra cứu được. Tài khoản ứng dụng không có quyền sửa hoặc xóa các bản kiểm toán. Chính sách xóa tệp nhật ký vận hành không áp dụng cho bảng này.

`OperationalGuard` là trách nhiệm của ứng dụng ghép module. Ứng dụng mẫu kiểm tra bộ ghi tệp trước khi nhận công việc. Khi chính sách là `stop`, mất khả năng ghi tệp làm ứng dụng từ chối công việc mới và dừng an toàn. Chọn `stderr` là cho phép rõ ràng việc chuyển sang đầu ra lỗi chuẩn, không phải xác nhận nhật ký đã được lưu trong tệp.

[Điều hướng tài liệu](../INDEX.md)
