[Điều hướng tài liệu](../INDEX.md)

# Hiểu tenant trước khi sử dụng Inuz

Tenant là một tổ chức hoặc nhóm khách hàng được hệ thống quản lý như một phạm vi dữ liệu độc lập. Ví dụ, hai công ty cùng dùng một ứng dụng Inuz có thể là hai tenant: nhân viên công ty A làm việc với dữ liệu của A, nhân viên công ty B làm việc với dữ liệu của B. Việc dùng chung ứng dụng không cho phép hai bên xem hoặc thay đổi dữ liệu của nhau.

Nếu lần đầu gặp khái niệm này, đọc phần giải thích dưới đây trước khi thực hiện [hướng dẫn cấu hình theo tenant](../development/TENANT_SETTINGS_GUIDE.md). Người phát triển cần cơ chế lưu trữ và kiểm tra giao dịch có thể đọc tiếp [thiết kế cô lập dữ liệu](../design/TENANCY_AND_DATA.md).

## Một ví dụ với hai tổ chức

Giả sử một ứng dụng phục vụ hai công ty có mã tenant là `tenant-a` và `tenant-b`. Mỗi công ty có người dùng, dữ liệu và lựa chọn cấu hình của mình. Các tên trong ví dụ chỉ dùng để giải thích; ứng dụng không tự tạo hai tenant này khi khởi động.

```mermaid
flowchart TB
    app["Một ứng dụng Inuz"]
    a["Tenant A: tenant-a"]
    b["Tenant B: tenant-b"]
    ad["Dữ liệu và cấu hình của A"]
    bd["Dữ liệu và cấu hình của B"]
    app --> a
    app --> b
    a --> ad
    b --> bd
```

| Tình huống | Tenant A | Tenant B |
|---|---|---|
| Có người dùng được cấp vai trò quản trị | Người quản trị của A quản lý trong A. | Người quản trị của B quản lý trong B. |
| A tắt việc tạo bản ghi mẫu | Những yêu cầu tạo mới của A bị từ chối khi cờ đã có hiệu lực. | B tiếp tục tạo nếu cờ của B đang bật và người gọi có quyền. |
| Người dùng A gửi mã bản ghi của B | Không được dùng mã đó để truy cập dữ liệu B. | Dữ liệu B tiếp tục nằm trong phạm vi B. |

Trong Inuz, các tenant có thể dùng chung bảng PostgreSQL. Mỗi dòng dữ liệu thuộc tenant được gắn mã tổ chức; ứng dụng và cơ sở dữ liệu kiểm tra phạm vi trước khi cho truy cập. Vì vậy, “tách dữ liệu” không có nghĩa mỗi tenant nhất thiết có một máy chủ hoặc cơ sở dữ liệu riêng. Chi tiết hai lớp bảo vệ nằm tại [cơ chế cô lập của Inuz](../design/TENANCY_AND_DATA.md#lựa-chọn-của-inuz-shared-schema-với-hai-lớp-bảo-vệ).

## Tài khoản, thành viên, vai trò và quyền

Tenant xác định tổ chức đang được phục vụ. Các khái niệm dưới đây xác định ai đang thao tác và người đó được làm gì trong tổ chức ấy.

| Khái niệm | Câu hỏi được trả lời | Ví dụ trong Inuz |
|---|---|---|
| Tài khoản người dùng | Người đang đăng nhập là ai? | `local-owner` là tên đăng nhập của một tài khoản. |
| Tư cách thành viên | Tài khoản có thuộc tenant này và được hoạt động ở đó không? | Có tài khoản chưa đủ để đăng nhập vào mọi tenant. |
| Vai trò | Người dùng được gán nhóm quyền nào trong tenant? | `owner` và `viewer` là hai vai trò được tạo khi khởi tạo tenant. |
| Quyền | Một thao tác cụ thể có được phép thực hiện không? | `settings:read` cho đọc cấu hình; `settings:write` cho thay đổi cấu hình. |
| Quyền đối với tài nguyên | Quyền thao tác có áp dụng cho bản ghi đang được yêu cầu không? | Ở tính năng mẫu, người dùng chỉ đọc và sửa các bản ghi do mình tạo trong tenant. |

Một tenant có thể có nhiều tài khoản. Một tài khoản cũng có thể được cấp tư cách thành viên ở nhiều tenant; vai trò được xác định theo từng tenant. Khi đăng nhập, máy chủ vẫn phải kiểm tra tư cách thành viên của tài khoản tại tenant được chọn. Tạo tài khoản bằng chức năng đăng ký không tự cấp tenant hoặc vai trò.

Tên `owner` không có nghĩa là người vận hành máy chủ, chủ tài khoản PostgreSQL hoặc người có quyền truy cập mọi tenant. Khi khởi tạo, vai trò này nhận các quyền mà những module được chọn đăng ký cho tenant đó. Vai trò `viewer` nhận các quyền đọc đã được đăng ký. Quyền mới của module được thêm về sau không tự được cấp cho vai trò đã tồn tại. Xem [cách khởi tạo vai trò](../development/PLATFORM_GUIDE.md#tạo-cấu-trúc-dữ-liệu-và-tài-khoản-ban-đầu).

Cấu hình tenant là lựa chọn chung của tổ chức, không phải sở thích riêng của tài khoản đang sửa. Nếu một quản trị viên tắt việc tạo bản ghi mẫu, các thành viên khác của cùng tenant cũng chịu cờ này. Việc bật cờ vẫn không cấp quyền tạo cho tài khoản đang thiếu `sample:write`.

## Đăng nhập và tenant của yêu cầu

Khi đăng nhập, người dùng gửi tên tài khoản, mật khẩu và mã tenant tới `/auth/login`. Máy chủ kiểm tra thông tin đăng nhập cùng tư cách thành viên, rồi cấp token truy cập cho phiên làm việc tại tenant đó. Token là thông tin xác thực mà ứng dụng khách gửi ở những yêu cầu tiếp theo; [JWT](GLOSSARY.md) là định dạng token truy cập Inuz sử dụng.

Quá trình đọc cấu hình diễn ra theo thứ tự:

1. Người dùng đăng nhập vào tenant mà mình có tư cách thành viên.
2. Ứng dụng khách gửi token trong trường HTTP `Authorization`.
3. Máy chủ xác minh token, kiểm tra lại thành viên và quyền, rồi xác định tenant của yêu cầu.
4. API đọc hoặc thay đổi cấu hình trong tenant đã xác định; yêu cầu cấu hình không tự chọn một tenant khác.

Ví dụ, một token được cấp khi đăng nhập vào A không trở thành token của B chỉ vì người dùng thay trường `X-Tenant-Id`. Nếu trường đó được gửi, giá trị phải khớp tenant trong token. Để làm việc trong tenant khác, tài khoản phải có tư cách thành viên ở đó và đăng nhập để nhận token cho tenant ấy. Phần triển khai hiện tại không dùng tên miền phụ để chọn tenant; các API đăng nhập và giới hạn nguồn tenant được giải thích trong [hướng dẫn platform](../development/PLATFORM_GUIDE.md#đăng-nhập-và-quản-lý-thành-viên).

## Một tenant và nhiều tenant

| Chế độ trong `inuz.settings` | Ý nghĩa | Điều vẫn phải kiểm tra |
|---|---|---|
| `INUZ_TENANCY_MODE=single` | Ứng dụng chỉ phục vụ mã tenant trong `INUZ_FIXED_TENANT_ID`. Tệp mẫu dùng mã `local`. | Danh tính, thành viên, quyền và cô lập dữ liệu vẫn được kiểm tra. |
| `INUZ_TENANCY_MODE=multi` | Cùng ứng dụng có thể phục vụ nhiều tenant đã được khởi tạo. | Mỗi yêu cầu vẫn chỉ làm việc trong tenant đã được xác minh. |

Chuyển `single` sang `multi` không tự tạo tổ chức, tài khoản hoặc thành viên. Việc cấp tenant đầu tiên là thao tác của người vận hành qua [lệnh `iam bootstrap`](../operations/CLI_CONTRACT.md#iam--khởi-tạo-chủ-tenant), sau khi chuẩn bị DB và khóa theo [hướng dẫn khởi tạo](../development/PROJECT_SETUP.md). Không đổi chế độ hoặc xóa dữ liệu chỉ để thử một ví dụ trên môi trường đang được sử dụng.

Môi trường `dev`, `staging` hoặc `prod` cũng không phải tenant. Môi trường xác định nơi phần mềm chạy và được vận hành; trong môi trường đó có thể phục vụ một hoặc nhiều tenant, tùy chế độ đã chọn. Hai tenant không đồng nghĩa hai tệp `.env` hoặc hai bản cài đặt.

## Đọc tiếp theo nhu cầu

- Muốn biết vì sao tổ chức cần lựa chọn cấu hình và cách đổi giá trị: đọc [cấu hình ứng dụng theo tenant](../development/TENANT_SETTINGS_GUIDE.md).
- Muốn chuẩn bị phần mềm, tạo tenant và tài khoản đầu tiên: đọc [khởi tạo dự án](../development/PROJECT_SETUP.md) và [khởi tạo danh tính](../development/PLATFORM_GUIDE.md#tạo-cấu-trúc-dữ-liệu-và-tài-khoản-ban-đầu).
- Muốn cấu hình cổng, DB, khóa hoặc nhật ký: đọc [tệp cấu hình vận hành](../operations/SETTINGS.md).
- Muốn phát triển hoặc đánh giá cơ chế bảo vệ dữ liệu: đọc [tenant và dữ liệu](../design/TENANCY_AND_DATA.md), [danh tính và quyền](../design/IDENTITY_AND_SECURITY.md), cùng [tích hợp cấu hình tenant](../development/TENANT_SETTINGS_DEVELOPMENT.md).

[Điều hướng tài liệu](../INDEX.md)
