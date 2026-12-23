[Điều hướng tài liệu](../NAVIGATION.md)

# Hợp đồng giao diện dòng lệnh Inuz

Inuz CLI quy định giao diện quản lý vòng đời backend API và dịch vụ chạy bằng Docker Compose. Hợp đồng xác định command, cú pháp, option, tác động, mã thoát và điều kiện an toàn. Ví dụ cú pháp mô tả hợp đồng; hướng dẫn vận hành thuộc phiên bản phần mềm hỗ trợ command tương ứng.

## Phạm vi và trách nhiệm

Bộ lệnh dùng một entry point duy nhất: `./inuz`. Docker Compose điều phối container. CLI chịu trách nhiệm kiểm tra điều kiện, chuẩn bị cấu hình, gọi tác vụ phù hợp và trình bày kết quả; Docker Compose vẫn là nguồn khai báo dịch vụ và dependency.

CLI lấy tên service, profile, đường dẫn volume và biến môi trường từ cấu hình của môi trường được chọn. Redis, MinIO và dịch vụ quan sát chỉ thuộc phạm vi thao tác nếu được khai báo và bật.

## Quy ước cú pháp

```sh
./inuz <command> [subcommand] [options] [arguments]
```

- `command`: nhóm thao tác cấp cao, ví dụ `start`, `logs` hoặc `db`.
- `subcommand`: thao tác con của nhóm, ví dụ `db migrate` hoặc `env check`.
- `options`: cờ điều khiển, viết theo dạng `--option`.
- `arguments`: giá trị đi kèm option, ví dụ đường dẫn tệp backup.

Mọi lệnh hỗ trợ `--help` để in hướng dẫn ngắn. `help` hiển thị danh mục lệnh; `manual <command>` hiển thị tài liệu chi tiết. Khi một option cần giá trị, cú pháp phải ghi rõ giá trị đó dưới dạng `<value>` hoặc `<path>`.

### Quy ước phạm vi

| Option | Ý nghĩa |
|---|---|
| `--all` | Áp dụng cho toàn bộ đối tượng thuộc phạm vi của command hiện tại. Ý nghĩa cụ thể phụ thuộc command. |
| `--app` | Chọn dịch vụ backend application. |
| `--db` | Chọn dịch vụ hoặc dữ liệu database. |
| `--infra` | Chọn các dịch vụ hạ tầng được khai báo. |
| `--env` | Chọn thao tác hoặc tài nguyên environment. |
| `--storage` | Chọn vùng lưu trữ tệp và object storage. |
| `--cache` | Chọn dữ liệu cache. |
| `--force` | Cho phép bỏ qua một số xác nhận không mang tính phá hủy; không được vô hiệu hóa các chốt an toàn khi xóa dữ liệu. |
| `--dry-run` | Hiển thị kế hoạch thực thi mà không thay đổi trạng thái hệ thống. |
| `--verbose` | Hiển thị thêm thông tin chẩn đoán. |

Không dùng `--all` với một ý nghĩa toàn cục cố định. Ví dụ, `start --all` khởi động các dịch vụ; `destroy --all` xóa các tài nguyên runtime thuộc phạm vi Inuz.

## Danh mục lệnh

| Nhóm | Lệnh | Mục đích |
|---|---|---|
| Cốt lõi | `help`, `manual`, `version` | Tra cứu cách dùng và phiên bản CLI. |
| Vòng đời | `bootstrap`, `start`, `stop`, `restart`, `down` | Khởi tạo và điều khiển dịch vụ. |
| Giám sát | `status`, `ps`, `logs`, `health` | Quan sát container và tình trạng ứng dụng. |
| Tài liệu | `docs` | Mở tài liệu dự án tương ứng. |
| Cấu hình | `env`, `config`, `validate` | Quản lý và kiểm tra cấu hình. |
| Dữ liệu | `db`, `backup`, `restore` | Quản lý database và bản sao lưu. |
| Bảo trì | `update`, `rebuild`, `clean` | Cập nhật và dọn tài nguyên. |
| Tiêu hủy | `destroy` | Xóa dữ liệu hoặc tài nguyên được chỉ định. |

---

## 1. Lệnh cốt lõi

### `help` — Xem danh mục lệnh

Hiển thị danh sách command, mô tả ngắn, nhóm chức năng và ví dụ cú pháp. Không thay đổi cấu hình hoặc trạng thái dịch vụ.

**Cú pháp**

```sh
./inuz help [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--all` | Hiển thị toàn bộ lệnh, kể cả lệnh nâng cao hoặc ít dùng. |
| `--lifecycle` | Chỉ hiển thị lệnh thuộc nhóm vòng đời dịch vụ. |
| `--database` | Chỉ hiển thị lệnh liên quan database và backup. |
| `--monitoring` | Chỉ hiển thị lệnh giám sát. |
| `--configuration` | Chỉ hiển thị lệnh cấu hình và environment. |

Các option lọc nhóm loại trừ lẫn nhau. Nếu không truyền option, CLI hiển thị danh mục tổng quan.

**Ví dụ**

```sh
./inuz help
./inuz help --all
./inuz help --database
```

### `manual` — Xem hướng dẫn chi tiết của một lệnh

Mở hoặc in tài liệu chi tiết cho command được chỉ định. Nội dung gồm mô tả, cú pháp, từng option, giá trị option, điều kiện tiên quyết, tác động, kết quả, lỗi thường gặp và ví dụ.

**Cú pháp**

```sh
./inuz manual <command>
```

**Đối số**

| Đối số | Bắt buộc | Mô tả |
|---|---:|---|
| `<command>` | Có | Tên command cần tra cứu, ví dụ `bootstrap`, `destroy` hoặc `docs`. |

**Ví dụ**

```sh
./inuz manual bootstrap
./inuz manual logs
./inuz manual destroy
```

Nếu tên command không tồn tại, CLI thông báo lỗi, gợi ý `help` và không thực thi thao tác nào.

### `version` — Xem phiên bản

Hiển thị phiên bản Inuz CLI, phiên bản schema cấu hình và thông tin phiên bản Docker Compose mà CLI phát hiện được. Thông tin thành phần không xác định được phải hiển thị là chưa có dữ liệu, không tự suy đoán.

**Cú pháp**

```sh
./inuz version
```

**Ví dụ**

```sh
./inuz version
```

---

## 2. Lệnh quản lý vòng đời

### `bootstrap` — Khởi tạo môi trường

Chuẩn bị môi trường để backend có thể được build và khởi chạy. Lệnh kiểm tra công cụ phụ thuộc, tạo cấu trúc runtime, khởi tạo file biến môi trường, sinh secret còn thiếu, kiểm tra port, chuẩn bị Docker resources và tùy chọn build image.

Kiểm tra [quy tắc phân bổ cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ) của profile trước khi chuẩn bị tài nguyên; chỉ khởi tạo từ giá trị phân bổ hợp lệ, giữ cấu hình đã có và báo lỗi nếu cổng thiếu, dùng giá trị mặc định của công nghệ hoặc xung đột.

Bootstrap không được tự xóa dữ liệu, ghi đè secret đã tồn tại hoặc khởi động dịch vụ ngoài phạm vi option được chọn.

**Cú pháp**

```sh
./inuz bootstrap [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--env` | Chỉ khởi tạo các file và biến môi trường còn thiếu. Giữ nguyên giá trị đã có. |
| `--docker` | Kiểm tra Docker Engine, Docker Compose và chuẩn bị network hoặc volume cần thiết theo cấu hình. |
| `--build` | Build image ứng dụng sau khi kiểm tra cấu hình và dependency. |
| `--all` | Thực hiện toàn bộ các bước bootstrap được hỗ trợ. Đây là lựa chọn mặc định khi chạy không kèm option. |
| `--force` | Cho phép tạo lại các thành phần có thể tái tạo an toàn. Không được ghi đè secret hoặc xóa volume hiện hữu. |
| `--dry-run` | In kế hoạch khởi tạo, không tạo hoặc sửa tài nguyên. |

**Điều kiện và kết quả**

Docker phải được cài đặt và có thể truy cập nếu chọn `--docker` hoặc `--build`. CLI báo rõ biến nào được tạo, biến nào còn thiếu và bước nào thất bại. Secret được sinh bằng nguồn ngẫu nhiên an toàn, chỉ hiển thị trạng thái tạo thành công; không in giá trị secret ra terminal hoặc log.

**Ví dụ**

```sh
./inuz bootstrap
./inuz bootstrap --env
./inuz bootstrap --docker
./inuz bootstrap --build
./inuz bootstrap --all
./inuz bootstrap --all --dry-run
```

### `start` — Khởi động dịch vụ

Khởi động container theo dependency được khai báo trong Docker Compose. Nếu không chọn phạm vi, lệnh khởi động toàn bộ stack của profile hiện tại. Có thể yêu cầu build image trước và chờ health check hoàn tất.

**Cú pháp**

```sh
./inuz start [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--all` | Khởi động tất cả dịch vụ được khai báo và bật trong profile hiện tại. |
| `--app` | Chỉ khởi động backend API cùng dependency bắt buộc của ứng dụng. |
| `--db` | Chỉ khởi động database và dependency trực tiếp của database. |
| `--infra` | Khởi động các dịch vụ hạ tầng tùy chọn được cấu hình. |
| `--build` | Build image trước khi khởi động. |
| `--wait` | Chờ các health check đạt trạng thái sẵn sàng hoặc hết thời gian chờ. |
| `--dry-run` | Hiển thị các dịch vụ dự kiến khởi động mà không thực thi. |

Trước khi khởi động, kiểm tra cổng của dịch vụ trong phạm vi được chọn theo [quy tắc phân bổ cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ). Nếu cổng không hợp lệ hoặc bị chiếm bởi tài nguyên khác, dừng thao tác và trả mã thoát 3; không tự đổi port, dừng dịch vụ khác hoặc dùng cổng mặc định.

Không kết hợp các option phạm vi loại trừ nhau như `--all` và `--db`. CLI phải báo lỗi cú pháp thay vì tự chọn một option.

**Ví dụ**

```sh
./inuz start
./inuz start --all
./inuz start --app --wait
./inuz start --db
./inuz start --infra
./inuz start --all --build --wait
```

### `stop` — Dừng dịch vụ

Dừng container đang chạy một cách có trật tự. Lệnh không xóa container, network, volume, database hoặc dữ liệu lưu trữ. Thời gian chờ shutdown phải cho phép ứng dụng hoàn tất xử lý và đóng kết nối.

**Cú pháp**

```sh
./inuz stop [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--all` | Dừng tất cả dịch vụ trong profile hiện tại. |
| `--app` | Chỉ dừng backend API. |
| `--db` | Chỉ dừng database. Cần cân nhắc dịch vụ đang phụ thuộc database. |
| `--infra` | Chỉ dừng các dịch vụ hạ tầng. |
| `--timeout <seconds>` | Thời gian chờ tối đa để container dừng trước khi CLI báo không hoàn tất graceful shutdown. |
| `--dry-run` | Hiển thị dịch vụ sẽ dừng mà không thực thi. |

**Ví dụ**

```sh
./inuz stop
./inuz stop --all
./inuz stop --app
./inuz stop --db --timeout 30
```

### `restart` — Khởi động lại dịch vụ

Thực hiện dừng rồi khởi động lại phạm vi dịch vụ đã chọn. CLI phải giữ thứ tự dependency phù hợp và chờ health check nếu người dùng yêu cầu. Restart không xóa dữ liệu.

**Cú pháp**

```sh
./inuz restart [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--all` | Khởi động lại toàn bộ dịch vụ. |
| `--app` | Chỉ khởi động lại backend API. |
| `--db` | Khởi động lại database. Thao tác này có thể làm gián đoạn kết nối của ứng dụng. |
| `--infra` | Khởi động lại các dịch vụ hạ tầng. |
| `--build` | Build image trước khi khởi động lại. |
| `--wait` | Chờ dịch vụ trở lại trạng thái healthy. |
| `--timeout <seconds>` | Thời gian chờ dừng dịch vụ. |
| `--dry-run` | Hiển thị kế hoạch restart mà không thực thi. |

**Ví dụ**

```sh
./inuz restart
./inuz restart --app --wait
./inuz restart --all --build --wait
```

### `down` — Gỡ container và network

Gỡ các container và network do Docker Compose quản lý trong phạm vi được chọn. Mặc định giữ lại named volumes và dữ liệu. Lệnh này khác `stop`: stop chỉ dừng container, còn down loại bỏ container và network để có thể tạo lại ở lần start tiếp theo.

**Cú pháp**

```sh
./inuz down [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--all` | Gỡ container và network của toàn bộ stack. |
| `--app` | Gỡ container thuộc backend API. |
| `--db` | Gỡ container database nhưng giữ volume dữ liệu. |
| `--infra` | Gỡ container của các dịch vụ hạ tầng. |
| `--dry-run` | Hiển thị tài nguyên sẽ bị gỡ. |

Không cung cấp option xóa volume trong `down`. Việc xóa dữ liệu phải đi qua `destroy` với xác nhận riêng.

**Ví dụ**

```sh
./inuz down
./inuz down --all
./inuz down --app
```

---

## 3. Lệnh giám sát

### `status` — Xem tổng quan hệ thống

Hiển thị trạng thái dịch vụ, container, health check, port công bố và profile đang hoạt động. Đây là bản tóm tắt để xác định stack có đang vận hành hay không.

**Cú pháp**

```sh
./inuz status [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--all` | Hiển thị toàn bộ dịch vụ được cấu hình. |
| `--app` | Chỉ hiển thị backend API. |
| `--db` | Chỉ hiển thị database. |
| `--verbose` | Bổ sung trạng thái health check, port và thông tin chẩn đoán. |

**Ví dụ**

```sh
./inuz status
./inuz status --all
./inuz status --db
./inuz status --app --verbose
```

### `ps` — Liệt kê container

Hiển thị container thuộc stack Inuz, bao gồm tên, image, trạng thái, port và thời gian hoạt động. Không liệt kê container không thuộc project Compose đang quản lý.

**Cú pháp**

```sh
./inuz ps [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--all` | Hiển thị cả container đã dừng. |
| `--running` | Chỉ hiển thị container đang chạy. |
| `--stopped` | Chỉ hiển thị container đã dừng hoặc thoát. |

Mặc định hiển thị container hiện có trong stack.

**Ví dụ**

```sh
./inuz ps
./inuz ps --all
./inuz ps --running
./inuz ps --stopped
```

### `logs` — Xem nhật ký dịch vụ

Đọc log từ container thuộc stack Inuz. CLI không được làm lộ secret: cần hạn chế in biến môi trường, token hoặc dữ liệu nhạy cảm nếu chúng xuất hiện trong log.

**Cú pháp**

```sh
./inuz logs [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--all` | Gộp log từ tất cả dịch vụ. |
| `--app` | Chỉ xem log backend API. |
| `--db` | Chỉ xem log database. |
| `--follow` | Tiếp tục theo dõi log mới phát sinh cho đến khi người dùng ngắt. |
| `--tail <count>` | Số dòng cuối cần hiển thị. Giá trị phải là số nguyên dương. |
| `--since <duration>` | Chỉ hiển thị log mới hơn khoảng thời gian chỉ định, ví dụ `30m`, `2h`. |

**Ví dụ**

```sh
./inuz logs
./inuz logs --app
./inuz logs --all --tail 100
./inuz logs --app --follow
./inuz logs --db --since 30m
```

### `health` — Kiểm tra sức khỏe dịch vụ

Thực hiện kiểm tra chủ động thay vì chỉ đọc trạng thái container. Với backend, có thể gọi endpoint health đã cấu hình; với database, kiểm tra khả năng kết nối và truy vấn đơn giản; với hạ tầng khác, dùng health check tương ứng.

**Cú pháp**

```sh
./inuz health [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--all` | Kiểm tra tất cả dịch vụ có health check. |
| `--app` | Kiểm tra endpoint sức khỏe backend API. |
| `--db` | Kiểm tra khả năng kết nối và phản hồi của database. |

Kết quả phải phân biệt rõ healthy, unhealthy, starting và không hỗ trợ health check.

**Ví dụ**

```sh
./inuz health
./inuz health --all
./inuz health --app
./inuz health --db
```

---

## 4. Lệnh tài liệu

### `docs` — Mở tài liệu dự án

Mở tài liệu Markdown tương ứng bằng ứng dụng mặc định của hệ điều hành. Nếu môi trường không có giao diện đồ họa hoặc không tìm thấy ứng dụng mở file, CLI in đường dẫn tuyệt đối và hướng dẫn mở thủ công. Lệnh không sửa nội dung tài liệu.

**Cú pháp**

```sh
./inuz docs [option]
```

**Option**

| Option | Tài liệu | Mô tả |
|---|---|---|
| Không có option | Trang điều hướng | Mở trang tổng quan, chỉ dẫn đến các tài liệu khác. |
| `--architecture` | Kiến trúc | Mô tả thành phần, module và luồng giao tiếp. |
| `--deployment` | Triển khai | Hướng dẫn triển khai backend và các dịch vụ. |
| `--docker` | Docker | Mô tả Dockerfile, Compose, network, volume và profile. |
| `--environment` | Environment | Danh sách biến môi trường, ý nghĩa và quy tắc quản lý secret. |
| `--database` | Database | Mô tả schema, migration, backup và restore. |
| `--security` | Bảo mật | Quy tắc secret, quyền truy cập và dữ liệu nhạy cảm. |
| `--commands` | CLI | Tài liệu cú pháp và hành vi của các command. |
| `--troubleshooting` | Xử lý sự cố | Các lỗi thường gặp, nguyên nhân và cách khắc phục. |

Mỗi lần chỉ chọn một option tài liệu. Nếu file chưa tồn tại, CLI báo chính xác tài liệu bị thiếu thay vì mở một file khác.

**Ví dụ**

```sh
./inuz docs
./inuz docs --architecture
./inuz docs --database
./inuz docs --troubleshooting
```

---

## 5. Lệnh cấu hình

### `env` — Quản lý biến môi trường

Quản lý các file environment được CLI hỗ trợ. Lệnh phân biệt tên biến, giá trị mặc định, trạng thái bắt buộc và giá trị secret. Mặc định không in giá trị secret ra màn hình.

**Cú pháp**

```sh
./inuz env <subcommand> [options]
```

**Subcommand**

| Subcommand | Mô tả |
|---|---|
| `list` | Liệt kê tên biến, nhóm cấu hình, trạng thái bắt buộc và trạng thái đã khai báo. |
| `check` | Kiểm tra biến bắt buộc còn thiếu hoặc có định dạng không hợp lệ. |
| `generate` | Tạo file environment từ mẫu; không ghi đè file đã tồn tại. |
| `show` | Hiển thị tên biến và trạng thái. Giá trị secret được che hoặc ẩn. |

**Option áp dụng**

| Option | Mô tả |
|---|---|
| `--db` | Giới hạn thao tác ở nhóm biến database. |
| `--app` | Giới hạn thao tác ở nhóm biến backend API. |
| `--reveal` | Không hỗ trợ trong thiết kế mặc định; không dùng để in secret ra terminal. |

**Ví dụ**

```sh
./inuz env list
./inuz env check
./inuz env generate
./inuz env show --db
```

### `config` — Xem và kiểm tra cấu hình

Kiểm tra cấu hình ứng dụng và Docker Compose sau khi nội suy biến môi trường. Lệnh có thể hiển thị cấu hình đã chuẩn hóa nhưng phải che giá trị nhạy cảm trước khi in.

**Cú pháp**

```sh
./inuz config <subcommand>
```

**Subcommand**

| Subcommand | Mô tả |
|---|---|
| `show` | Hiển thị cấu hình đã chuẩn hóa, che secret và password. |
| `validate` | Kiểm tra schema và tính hợp lệ của cấu hình. |
| `check` | Kiểm tra các tham chiếu giữa dịch vụ, network, port và volume; đối chiếu port với phân bổ và kiểm tra xung đột. |

**Ví dụ**

```sh
./inuz config show
./inuz config validate
./inuz config check
```

### `validate` — Kiểm tra điều kiện vận hành

Chạy các bước kiểm tra trước khi bootstrap hoặc start. Lệnh chỉ đọc trạng thái và cấu hình; không tự sửa lỗi. Với phạm vi kiểm tra mạng và cấu hình, xác nhận port lắng nghe, port công bố, endpoint kết nối, giá trị mặc định bị cấm và xung đột theo [quy tắc phân bổ cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ). Báo mã thoát 3 nếu cấu hình không đạt.

**Cú pháp**

```sh
./inuz validate [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--env` | Kiểm tra file environment và biến bắt buộc. |
| `--docker` | Kiểm tra Docker Engine, Compose và quyền truy cập. |
| `--all` | Chạy toàn bộ các kiểm tra được hỗ trợ. |

**Ví dụ**

```sh
./inuz validate
./inuz validate --env
./inuz validate --docker
./inuz validate --all
```

---

## 6. Lệnh database và lưu trữ

### `db` — Quản lý database

Cung cấp các thao tác kiểm tra và quản lý migration. Với Flyway, migrate áp dụng migration mới theo lịch sử đã ghi nhận. Không giả định mọi migration đều có thể rollback tự động; rollback chỉ được hỗ trợ khi dự án có migration bù hoặc quy trình phục hồi được kiểm soát.

**Cú pháp**

```sh
./inuz db <subcommand> [options]
```

**Subcommand**

| Subcommand | Mô tả |
|---|---|
| `status` | Kiểm tra trạng thái kết nối và khả năng truy vấn database. |
| `migrate` | Chạy các migration đang chờ áp dụng. |
| `rollback` | Chạy quy trình rollback được dự án định nghĩa. Nếu không có migration bù hoặc quy trình an toàn, CLI từ chối thực hiện. |
| `info` | Hiển thị thông tin database và lịch sử migration, không hiển thị thông tin xác thực. |

**Ví dụ**

```sh
./inuz db status
./inuz db migrate
./inuz db info
./inuz db rollback
```

### `backup` — Sao lưu dữ liệu

Tạo bản sao lưu theo phạm vi chỉ định. Bản backup phải có tên duy nhất, thời điểm tạo, loại dữ liệu, phiên bản schema và thông tin kiểm tra toàn vẹn. Không ghi secret kết nối vào metadata công khai.

**Cú pháp**

```sh
./inuz backup [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--db` | Sao lưu database. |
| `--all` | Sao lưu toàn bộ dữ liệu có hỗ trợ backup trong cấu hình hiện tại. |
| `--output <path>` | Chỉ định thư mục hoặc đường dẫn lưu bản backup. |

**Ví dụ**

```sh
./inuz backup --db
./inuz backup --all
./inuz backup --db --output ./backups
```

### `restore` — Phục hồi dữ liệu

Phục hồi dữ liệu từ một bản backup đã tồn tại và vượt qua kiểm tra toàn vẹn. Vì restore có thể ghi đè dữ liệu hiện tại, CLI phải hiển thị đích phục hồi, nguồn backup và yêu cầu xác nhận trước khi thay đổi dữ liệu.

**Cú pháp**

```sh
./inuz restore [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--db` | Phục hồi database từ bản backup được chỉ định. |
| `--file <path>` | Đường dẫn đến file hoặc bộ backup cần phục hồi. |

**Ví dụ**

```sh
./inuz restore --db --file ./backups/database.dump
```

Không hỗ trợ restore khi thiếu file nguồn, sai định dạng, checksum không khớp hoặc phiên bản backup không tương thích mà chưa có quy trình chuyển đổi rõ ràng.

---

## 7. Lệnh bảo trì

### `update` — Cập nhật image và thành phần

Tải phiên bản image mới theo tag đã cấu hình và cập nhật thành phần được chọn. Lệnh không tự ý thay đổi tag sang phiên bản mới nhất nếu dự án yêu cầu pin phiên bản. Cần kiểm tra thay đổi cấu hình và migration trước khi triển khai.

**Cú pháp**

```sh
./inuz update [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--images` | Pull các image Docker theo phiên bản được khai báo. |
| `--app` | Cập nhật image backend API. |
| `--dry-run` | Hiển thị phiên bản hiện tại và phiên bản dự kiến mà không tải hoặc thay đổi image. |

**Ví dụ**

```sh
./inuz update --images
./inuz update --app
./inuz update --images --dry-run
```

### `rebuild` — Build lại image

Build lại image từ mã nguồn và cấu hình build hiện tại. Với backend sử dụng Gradle và Cloud Native Buildpacks, quy trình build cần tuân theo cấu hình build được dự án khai báo.

**Cú pháp**

```sh
./inuz rebuild [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--app` | Chỉ build image backend API. |
| `--no-cache` | Không sử dụng cache build nếu builder hỗ trợ. |
| `--dry-run` | Hiển thị kế hoạch build mà không thực hiện. |

**Ví dụ**

```sh
./inuz rebuild
./inuz rebuild --app
./inuz rebuild --app --no-cache
```

### `clean` — Dọn tài nguyên không sử dụng

Dọn cache hoặc tài nguyên build không còn cần thiết thuộc phạm vi Inuz. Lệnh không được xóa database volume, object storage, file upload hoặc dữ liệu người dùng.

**Cú pháp**

```sh
./inuz clean [options]
```

**Option**

| Option | Mô tả |
|---|---|
| `--images` | Dọn image không còn được stack tham chiếu, sau khi liệt kê đối tượng bị ảnh hưởng. |
| `--cache` | Dọn cache build hoặc cache công cụ được Inuz quản lý. |
| `--build` | Dọn artifact build có thể tái tạo. |
| `--dry-run` | Liệt kê tài nguyên dự kiến dọn mà không xóa. |

**Ví dụ**

```sh
./inuz clean --cache
./inuz clean --build
./inuz clean --images --dry-run
```

---

## 8. Lệnh tiêu hủy

### `destroy` — Xóa dữ liệu hoặc tài nguyên được chọn

Đây là nhóm lệnh có mức độ rủi ro cao nhất. Destroy chỉ được phép tác động lên tài nguyên thuộc quyền quản lý của Inuz và phải nêu rõ danh sách đối tượng trước khi xóa.

Mặc định, lệnh không chạy ngay sau khi nhận option. CLI phải hiển thị phạm vi, vị trí lưu trữ, số lượng đối tượng có thể xác định và hậu quả. Người dùng phải xác nhận bằng thao tác riêng. `--force` không được phép bỏ qua xác nhận phá hủy dữ liệu.

**Cú pháp**

```sh
./inuz destroy <option> [--dry-run]
```

**Option**

| Option | Phạm vi xóa | Những gì không được xóa |
|---|---|---|
| `--db` | Database và dữ liệu database thuộc môi trường đang chọn. | File environment, source code, tài liệu và object storage. |
| `--storage` | Dữ liệu tệp hoặc object storage do Inuz quản lý. | Database và file cấu hình. |
| `--cache` | Dữ liệu cache có thể tái tạo. | Database và dữ liệu lưu trữ bền vững. |
| `--env` | File environment và secret cục bộ do Inuz quản lý. | Source code, tài liệu, database volume và backup. |
| `--all` | Toàn bộ dữ liệu và tài nguyên runtime do Inuz quản lý, bao gồm environment. | Source code, lịch sử Git và tài liệu dự án. |
| `--dry-run` | Chỉ liệt kê phạm vi tiêu hủy, không xóa dữ liệu. | Không áp dụng thay đổi nào. |

**Quy trình xác nhận bắt buộc**

1. Kiểm tra profile và project directory hiện tại.
2. Liệt kê tài nguyên nằm trong phạm vi option.
3. Kiểm tra tài nguyên có được mount hoặc chia sẻ với hệ thống khác không.
4. Cảnh báo rõ dữ liệu không thể khôi phục nếu không có backup.
5. Yêu cầu người dùng nhập chuỗi xác nhận tương ứng. Với `--all`, chuỗi xác nhận là `DESTROY ALL`.
6. Chỉ thực hiện sau khi xác nhận chính xác; ghi log thao tác nhưng không ghi nội dung secret.

**Ví dụ**

```sh
./inuz destroy --db --dry-run
./inuz destroy --db
./inuz destroy --storage
./inuz destroy --cache
./inuz destroy --env
./inuz destroy --all
```

Trước khi xóa database hoặc storage quan trọng, nên tạo và kiểm tra bản backup. Backup chỉ có ý nghĩa khi có thể đọc và phục hồi được.

---

## 9. Profile môi trường

Khi cấu hình có nhiều môi trường, chọn profile bằng option toàn cục `--profile <name>` trước command:

```sh
./inuz --profile dev start
./inuz --profile staging status
./inuz --profile prod health
```

| Profile | Mục đích |
|---|---|
| `dev` | Phát triển cục bộ. |
| `staging` | Kiểm thử gần với cấu hình production. |
| `prod` | Môi trường vận hành chính thức. |

Mỗi profile phải ánh xạ rõ tới Compose file, biến môi trường, project name, volume và chính sách dữ liệu. Không cho phép lệnh phá hủy production nếu chưa có cơ chế bảo vệ bổ sung.

## 10. Quy trình vận hành tham khảo

### Khởi tạo lần đầu

```sh
./inuz bootstrap
./inuz validate --all
./inuz start --all --wait
./inuz health --all
./inuz status
```

### Vận hành hằng ngày

```sh
./inuz start
./inuz status
./inuz logs --app --follow
./inuz restart --app --wait
./inuz stop
```

### Thay đổi schema database

```sh
./inuz backup --db
./inuz db status
./inuz db migrate
./inuz health --db
```

### Gỡ stack nhưng giữ dữ liệu

```sh
./inuz stop --all
./inuz down --all
```

### Xóa database có kiểm soát

```sh
./inuz backup --db
./inuz backup --db --output ./backups
./inuz destroy --db --dry-run
./inuz destroy --db
```

Các quy trình trên xác định thứ tự thao tác theo hợp đồng. Kiểm tra profile, phạm vi tài nguyên và điều kiện thực thi trước khi áp dụng.

## 11. Yêu cầu triển khai và tiêu chí nghiệm thu

- Mọi command và subcommand phải có mô tả tiếng Anh trong kết quả `help` và `manual`; phần diễn giải Markdown dùng tiếng Việt.
- Mọi option phải được giải thích riêng: mục đích, kiểu giá trị, mặc định, điều kiện dùng, tác động và ví dụ.
- Option không hợp lệ hoặc kết hợp mâu thuẫn phải trả lỗi rõ ràng, kèm cú pháp gợi ý.
- Command chỉ đọc như `status`, `ps`, `logs`, `health`, `docs`, `validate` không được làm thay đổi trạng thái dịch vụ.
- Các thao tác thay đổi trạng thái phải kiểm tra dependency và báo lỗi theo từng bước.
- Các thao tác xóa phải hỗ trợ `--dry-run`, hiển thị phạm vi và yêu cầu xác nhận không thể bị `--force` vô hiệu hóa.
- Secret không được ghi vào log, output mặc định hoặc commit.
- Không xóa volume dữ liệu trong `stop`, `restart`, `down` hoặc `clean`.
- Backup và restore phải có kiểm tra toàn vẹn và kiểm tra tương thích.
- Mã thoát phải phân biệt thành công, lỗi cú pháp, thiếu dependency, health check thất bại và thao tác bị từ chối vì an toàn.

## Mã thoát và kết quả

| Exit code | Ý nghĩa |
|---:|---|
| 0 | Thành công trong phạm vi command. |
| 1 | Lỗi thực thi chưa phân loại. |
| 2 | Sai cú pháp, option hoặc đối số. |
| 3 | Thiếu điều kiện tiên quyết hoặc cấu hình sai. |
| 4 | Service hoặc health check không đạt. |
| 5 | Hủy/xác nhận không hợp lệ. |
| 6 | Lỗi thao tác dữ liệu, backup hoặc restore. |

Giữ mã thoát khác 0 của lỗi theo hợp đồng. Output tiếng Anh, chỉ rõ command, project/profile, phạm vi, trạng thái cuối, lỗi và bước xử lý. Tài liệu tiếng Việt giải thích ví dụ. Giữ ổn định mã thoát và quy tắc lựa chọn profile; kiểm thử từng trường hợp lỗi.

CLI chỉ trả thành công cho thao tác được hỗ trợ và thực hiện đúng hợp đồng. Xác định project root an toàn, truyền đối số nguyên vẹn, không dùng `eval`. Bootstrap giữ nguyên secret đã có. Chỉ `destroy` được xóa dữ liệu đã xác nhận đúng phạm vi; `--force` không bỏ qua xác nhận đó. Kiểm thử thao tác dữ liệu trên project cô lập.

[Điều hướng tài liệu](../NAVIGATION.md)
