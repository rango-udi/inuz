[Điều hướng tài liệu](../NAVIGATION.md)

# Hợp đồng giao diện dòng lệnh Inuz

Inuz CLI là công cụ dòng lệnh quản lý việc chuẩn bị, khởi động, kiểm tra, bảo trì và dừng ứng dụng cùng các dịch vụ chạy bằng Docker Compose. Hợp đồng quy định cú pháp, tùy chọn, tác động, mã thoát và điều kiện an toàn của từng lệnh. Các ví dụ mô tả cách lệnh phải hoạt động; khi vận hành cần đối chiếu phiên bản phần mềm thực sự hỗ trợ lệnh.

## Phạm vi và trách nhiệm

Người dùng thực hiện các thao tác thông qua `./inuz`. CLI kiểm tra điều kiện, chuẩn bị cấu hình, gọi Docker Compose hoặc công cụ thực hiện công việc và báo kết quả. Docker Compose quản lý container, khai báo dịch vụ và thứ tự phụ thuộc giữa chúng.

CLI đọc tên dịch vụ, cấu hình môi trường, tên và đường dẫn vùng lưu dữ liệu và biến môi trường của bộ dịch vụ được chọn. Redis, MinIO và dịch vụ giám sát chỉ thuộc phạm vi thao tác nếu được khai báo và bật. Docker image là gói chứa chương trình và môi trường cần để tạo container.

## Quy ước cú pháp

```sh
./inuz [--profile <name>] <command> [subcommand] [options] [arguments]
```

- `command`: nhóm thao tác cấp cao, ví dụ `start`, `logs` hoặc `db`.
- `subcommand`: thao tác con của nhóm, ví dụ `db migrate` hoặc `env check`.
- `options`: cờ điều khiển, viết theo dạng `--option`.
- `arguments`: các giá trị theo vị trí, ví dụ tên lệnh trong `manual <command>`. Giá trị đi kèm tùy chọn được khai báo ngay sau tên tùy chọn, ví dụ `--file <path>`.

Mỗi lệnh đã được triển khai hỗ trợ `--help` để in hướng dẫn ngắn. `help` hiển thị danh mục lệnh; `manual <command>` hiển thị tài liệu chi tiết. Khi một tùy chọn cần giá trị, cú pháp phải ghi rõ giá trị đó dưới dạng `<value>` hoặc `<path>`.

### Quy ước phạm vi

| Tùy chọn | Ý nghĩa |
|---|---|
| `--all` | Áp dụng cho toàn bộ đối tượng thuộc phạm vi của lệnh hiện tại. Phạm vi cụ thể được quy định tại phần mô tả từng lệnh. |
| `--app` | Chọn dịch vụ ứng dụng máy chủ (API). |
| `--db` | Chọn dịch vụ cơ sở dữ liệu hoặc dữ liệu do dịch vụ quản lý. |
| `--infra` | Chọn các dịch vụ hạ tầng được khai báo. |
| `--env` | Chọn thao tác trên tệp, biến và cấu hình môi trường. |
| `--storage` | Chọn vùng lưu tệp hoặc kho lưu trữ đối tượng. |
| `--cache` | Chọn dữ liệu lưu đệm; loại dữ liệu được xử lý tùy theo lệnh. |
| `--force` | Chỉ có hiệu lực với lệnh công bố tùy chọn này. Không được bỏ qua xác minh quyền sở hữu, kiểm tra an toàn hoặc xác nhận xóa dữ liệu. |
| `--dry-run` | Hiển thị kế hoạch thực thi mà không thay đổi trạng thái hệ thống. |
| `--verbose` | Hiển thị thêm thông tin chẩn đoán. |

Các tùy chọn trong bảng không mặc nhiên áp dụng cho mọi lệnh. Chỉ chấp nhận những tùy chọn được nêu trong phần mô tả của lệnh. Không kết hợp nhiều tùy chọn chọn phạm vi nếu lệnh không quy định cách kết hợp. `--all` chọn toàn bộ đối tượng mà lệnh được phép xử lý trong môi trường hiện tại, không chọn toàn bộ Docker host hay các dự án khác.

`--dry-run` chỉ đọc cấu hình và trạng thái để xác định công việc dự kiến; không tạo tệp, sinh bí mật, tải image, chạy migration hoặc thay đổi dữ liệu. Nếu không xác định được đối tượng hoặc điều kiện cần thiết, báo giới hạn hoặc từ chối theo mã thoát, không trình bày kế hoạch suy đoán như kết quả thực tế. `--verbose` không làm thay đổi quy tắc che thông tin bí mật.

Với những lệnh chỉ định dịch vụ như `start`, `stop`, `restart`, `down`, `status`, `logs` và `health`, nếu không có tùy chọn chọn phạm vi thì chọn mọi dịch vụ được bật trong môi trường, theo điều kiện riêng của lệnh. Không áp dụng quy tắc này cho `destroy`.

## Danh mục lệnh

| Nhóm | Lệnh | Mục đích |
|---|---|---|
| Cốt lõi | `help`, `manual`, `version` | Tra cứu cách dùng và phiên bản CLI. |
| Vòng đời | `bootstrap`, `start`, `stop`, `restart`, `down` | Khởi tạo và điều khiển dịch vụ. |
| Giám sát | `status`, `ps`, `logs`, `health` | Quan sát container và tình trạng ứng dụng. |
| Tài liệu | `docs` | Mở tài liệu dự án tương ứng. |
| Cấu hình | `env`, `config`, `validate` | Quản lý và kiểm tra cấu hình. |
| Dữ liệu | `db`, `backup`, `restore` | Quản lý cơ sở dữ liệu và bản sao lưu. |
| Bảo trì | `update`, `rebuild`, `clean` | Cập nhật và dọn tài nguyên. |
| Tiêu hủy | `destroy` | Xóa dữ liệu hoặc tài nguyên được chỉ định. |


## 1. Lệnh cốt lõi

### `help` — Xem danh mục lệnh

Hiển thị danh sách lệnh, mô tả ngắn, nhóm chức năng và ví dụ cú pháp. Không thay đổi cấu hình hoặc trạng thái dịch vụ.

**Cú pháp**

```sh
./inuz help [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--all` | Hiển thị toàn bộ lệnh, kể cả lệnh nâng cao hoặc ít dùng. |
| `--lifecycle` | Chỉ hiển thị lệnh thuộc nhóm vòng đời dịch vụ. |
| `--database` | Chỉ hiển thị lệnh liên quan cơ sở dữ liệu và sao lưu. |
| `--monitoring` | Chỉ hiển thị lệnh giám sát. |
| `--configuration` | Chỉ hiển thị lệnh quản lý cấu hình và biến môi trường. |

Các tùy chọn lọc nhóm loại trừ lẫn nhau. Nếu không truyền tùy chọn, CLI hiển thị danh mục tổng quan.

**Ví dụ**

```sh
./inuz help
./inuz help --all
./inuz help --database
```

### `manual` — Xem hướng dẫn chi tiết của một lệnh

Mở hoặc in tài liệu chi tiết cho lệnh được chỉ định. Nội dung gồm mô tả, cú pháp, từng tùy chọn, giá trị tùy chọn, điều kiện tiên quyết, tác động, kết quả, lỗi thường gặp và ví dụ.

**Cú pháp**

```sh
./inuz manual <command>
```

**Đối số**

| Đối số | Bắt buộc | Mô tả |
|---|---:|---|
| `<command>` | Có | Tên lệnh cần tra cứu, ví dụ `bootstrap`, `destroy` hoặc `docs`. |

**Ví dụ**

```sh
./inuz manual bootstrap
./inuz manual logs
./inuz manual destroy
```

Nếu tên lệnh không tồn tại, CLI thông báo lỗi, gợi ý `help` và không thực thi thao tác nào.

### `version` — Xem phiên bản

Hiển thị phiên bản Inuz CLI, phiên bản cấu trúc cấu hình và thông tin phiên bản Docker Compose mà CLI phát hiện được. Thông tin thành phần không xác định được phải hiển thị là chưa có dữ liệu, không tự suy đoán.

**Cú pháp**

```sh
./inuz version
```


## 2. Lệnh quản lý vòng đời

### `bootstrap` — Khởi tạo môi trường

Lệnh `bootstrap` chuẩn bị môi trường để máy chủ ứng dụng có thể được đóng gói và khởi chạy. Lệnh kiểm tra công cụ cần thiết, tạo thư mục phục vụ vận hành, khởi tạo tệp biến môi trường và sinh thông tin bí mật còn thiếu. Lệnh kiểm tra cổng dịch vụ, chuẩn bị tài nguyên Docker và có thể tạo image ứng dụng theo tùy chọn của người dùng.

Đối chiếu [quy tắc phân bổ cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ) của cấu hình môi trường trước khi chuẩn bị tài nguyên; chỉ khởi tạo từ giá trị phân bổ hợp lệ, giữ cấu hình đã có và báo lỗi nếu cổng thiếu, dùng giá trị mặc định của công nghệ hoặc xung đột.

Bootstrap không được tự xóa dữ liệu, ghi đè thông tin bí mật đã tồn tại hoặc khởi động dịch vụ ngoài phạm vi tùy chọn được chọn.

**Cú pháp**

```sh
./inuz bootstrap [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--env` | Chỉ khởi tạo các tệp và biến môi trường còn thiếu. Giữ nguyên giá trị đã có. |
| `--docker` | Kiểm tra Docker Engine, Docker Compose và chuẩn bị mạng Docker hoặc vùng lưu dữ liệu cần thiết theo cấu hình. |
| `--build` | Tạo image ứng dụng sau khi kiểm tra cấu hình và các thành phần cần có. |
| `--all` | Thực hiện toàn bộ các bước bootstrap được hỗ trợ. Khi không chỉ định bước, thực hiện toàn bộ bước khởi tạo được hỗ trợ. |
| `--force` | Cho phép tạo lại các thành phần có thể tái tạo an toàn. Không được ghi đè thông tin bí mật hoặc xóa vùng lưu dữ liệu hiện hữu. |
| `--dry-run` | In kế hoạch khởi tạo, không tạo hoặc sửa tài nguyên. |

**Điều kiện và kết quả**

Các bước khởi tạo thực hiện theo thứ tự kiểm tra công cụ, chuẩn bị cấu hình, kiểm tra cấu hình đã chuẩn bị rồi mới tạo tài nguyên Docker và image. Có thể tạo giá trị còn thiếu từ cấu hình mẫu đã khai báo theo bảng phân bổ cổng; không tự tìm cổng thay thế. Với `--env`, không cần Docker nếu không thực hiện kiểm tra phụ thuộc Docker. Với `--docker` hoặc `--build`, Docker phải được cài đặt và có thể truy cập. Các bước chưa được chọn chỉ được kiểm tra như điều kiện tiên quyết, không tự chạy thay người dùng. CLI báo rõ biến nào được tạo, biến nào còn thiếu và bước nào thất bại. Thông tin bí mật được sinh bằng nguồn ngẫu nhiên an toàn, chỉ hiển thị trạng thái tạo thành công; không in giá trị thông tin bí mật ra dòng lệnh hoặc nhật ký.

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

Lệnh `start` khởi động các container theo quan hệ phụ thuộc giữa những dịch vụ được khai báo trong Docker Compose. Khi người dùng không chỉ định dịch vụ cần khởi động, lệnh khởi động tất cả dịch vụ được bật trong cấu hình môi trường đã chọn. Người dùng có thể sử dụng `--build` để tạo lại image trước khi khởi động và `--wait` để chờ các dịch vụ đạt trạng thái sẵn sàng.

**Cú pháp**

```sh
./inuz start [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--all` | Khởi động tất cả dịch vụ được khai báo và bật trong cấu hình môi trường hiện tại. |
| `--app` | Chỉ khởi động API của ứng dụng cùng thành phần phụ thuộc bắt buộc của ứng dụng. |
| `--db` | Khởi động cơ sở dữ liệu và các dịch vụ mà cơ sở dữ liệu cần. |
| `--infra` | Khởi động các dịch vụ hạ tầng tùy chọn được cấu hình. |
| `--build` | Tạo image trước khi khởi động. |
| `--wait` | Chờ các kiểm tra trạng thái hoạt động đạt trạng thái sẵn sàng hoặc hết thời gian chờ. |
| `--dry-run` | Hiển thị các dịch vụ dự kiến khởi động mà không thực thi. |

Trước khi khởi động, kiểm tra cổng của dịch vụ trong phạm vi được chọn theo [quy tắc phân bổ cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ). Nếu cổng không hợp lệ hoặc bị chiếm bởi tài nguyên khác, dừng thao tác và trả mã thoát 3; không tự đổi cổng, dừng dịch vụ khác hoặc dùng cổng mặc định.

Thời gian chờ của `--wait` lấy từ cấu hình dịch vụ, phải có giới hạn hữu hạn. Không kết hợp các tùy chọn phạm vi loại trừ nhau như `--all` và `--db`. CLI phải báo lỗi cú pháp thay vì tự chọn tùy chọn.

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

Dừng các container đang chạy theo thứ tự phù hợp. Lệnh giữ container, mạng Docker, vùng lưu dữ liệu, cơ sở dữ liệu và dữ liệu lưu trữ. Khoảng thời gian chờ trước khi dừng phải cho phép ứng dụng hoàn tất công việc đang xử lý và đóng kết nối. `--timeout <seconds>` nhận số nguyên dương; nếu không truyền, dùng thời gian chờ được khai báo trong cấu hình. Không báo dừng an toàn nếu phải dừng cưỡng bức hoặc không xác định được kết quả.

**Cú pháp**

```sh
./inuz stop [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--all` | Dừng tất cả dịch vụ trong cấu hình môi trường hiện tại. |
| `--app` | Chỉ dừng ứng dụng máy chủ API. |
| `--db` | Chỉ dừng cơ sở dữ liệu. Nếu dịch vụ đang chạy phụ thuộc cơ sở dữ liệu, từ chối và báo tên dịch vụ cần dừng trước. |
| `--infra` | Chỉ dừng các dịch vụ hạ tầng. |
| `--timeout <seconds>` | Thời gian chờ tối đa để container dừng trước khi CLI báo không hoàn tất quá trình dừng an toàn. |
| `--dry-run` | Hiển thị dịch vụ sẽ dừng mà không thực thi. |

**Ví dụ**

```sh
./inuz stop
./inuz stop --all
./inuz stop --app
./inuz stop --db --timeout 30
```

### `restart` — Khởi động lại dịch vụ

Kiểm tra điều kiện khởi động, sau đó dừng và khởi động lại các dịch vụ đã chọn theo quan hệ phụ thuộc giữa chúng. Nếu điều kiện không đạt, không dừng dịch vụ đang hoạt động. Nếu người dùng yêu cầu chờ, CLI theo dõi kết quả kiểm tra trạng thái hoạt động cho tới khi dịch vụ sẵn sàng hoặc hết thời gian chờ. Lệnh giữ nguyên dữ liệu.

**Cú pháp**

```sh
./inuz restart [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--all` | Khởi động lại toàn bộ dịch vụ. |
| `--app` | Chỉ khởi động lại ứng dụng máy chủ API. |
| `--db` | Khởi động lại cơ sở dữ liệu. Nếu dịch vụ đang chạy phụ thuộc cơ sở dữ liệu, báo nguy cơ gián đoạn và từ chối khi không thể khởi động lại an toàn trong phạm vi đã chọn. |
| `--infra` | Khởi động lại các dịch vụ hạ tầng. |
| `--build` | Tạo image trước khi khởi động lại. |
| `--wait` | Chờ dịch vụ trở lại trạng thái sẵn sàng (`healthy`). |
| `--timeout <seconds>` | Thời gian chờ dừng dịch vụ. |
| `--dry-run` | Hiển thị kế hoạch khởi động lại mà không thực thi. |

**Ví dụ**

```sh
./inuz restart
./inuz restart --app --wait
./inuz restart --all --build --wait
```

### `down` — Gỡ container và mạng Docker

Gỡ các container và mạng do Docker Compose quản lý trong phạm vi được chọn, giữ lại mọi vùng lưu dữ liệu và nội dung của chúng, kể cả thư mục trên máy chủ được gắn vào container. `stop` chỉ dừng container, còn `down` gỡ container và mạng để tạo lại khi chạy `start`.

**Cú pháp**

```sh
./inuz down [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--all` | Gỡ container và mạng Docker của toàn bộ dịch vụ trong môi trường. |
| `--app` | Gỡ container thuộc ứng dụng máy chủ API. |
| `--db` | Gỡ container cơ sở dữ liệu nhưng giữ toàn bộ vùng lưu dữ liệu. |
| `--infra` | Gỡ container của các dịch vụ hạ tầng. |
| `--dry-run` | Hiển thị tài nguyên sẽ bị gỡ. |

Nếu chỉ gỡ một nhóm dịch vụ, giữ mạng mà dịch vụ khác còn sử dụng; không gỡ container bên ngoài phạm vi. Từ chối gỡ khi dịch vụ đang chạy khác cần kết nối đến tài nguyên sẽ bị gỡ. Không cung cấp tùy chọn xóa vùng lưu dữ liệu trong `down`. Việc xóa dữ liệu phải đi qua `destroy` với xác nhận riêng.

**Ví dụ**

```sh
./inuz down
./inuz down --all
./inuz down --app
```


## 3. Lệnh giám sát

### `status` — Xem tổng quan hệ thống

Hiển thị trạng thái dịch vụ và container, kết quả kiểm tra trạng thái hoạt động, cổng công bố và cấu hình môi trường đang sử dụng.

**Cú pháp**

```sh
./inuz status [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--all` | Hiển thị toàn bộ dịch vụ được cấu hình. |
| `--app` | Chỉ hiển thị ứng dụng máy chủ API. |
| `--db` | Chỉ hiển thị cơ sở dữ liệu. |
| `--verbose` | Bổ sung kết quả chi tiết của kiểm tra trạng thái hoạt động, cổng và thông tin chẩn đoán. |

**Ví dụ**

```sh
./inuz status
./inuz status --all
./inuz status --db
./inuz status --app --verbose
```

### `ps` — Liệt kê container

Hiển thị container thuộc bộ dịch vụ Inuz, bao gồm tên, image, trạng thái, cổng và thời gian hoạt động. Không liệt kê container không thuộc dự án Compose đang quản lý.

**Cú pháp**

```sh
./inuz ps [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--all` | Hiển thị cả container đã dừng. |
| `--running` | Chỉ hiển thị container đang chạy. |
| `--stopped` | Chỉ hiển thị container đã dừng hoặc thoát. |

Khi không chỉ định cách lọc hoặc khi dùng `--all`, hiển thị các container hiện có, kể cả container đã dừng. Các tùy chọn lọc loại trừ nhau.

**Ví dụ**

```sh
./inuz ps
./inuz ps --all
./inuz ps --running
./inuz ps --stopped
```

### `logs` — Xem nhật ký dịch vụ

Đọc nhật ký từ container thuộc bộ dịch vụ Inuz. CLI không được in thông tin bí mật, token, biến chứa thông tin xác thực hoặc dữ liệu nhạy cảm trong nhật ký. Che dữ liệu trước khi in, kể cả khi theo dõi liên tục bằng `--follow`. Nếu không thể bảo đảm đầu ra an toàn, từ chối hiển thị phần đó. Ứng dụng vẫn phải tránh ghi dữ liệu nhạy cảm vào nhật ký ngay từ đầu.

**Cú pháp**

```sh
./inuz logs [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--all` | Gộp nhật ký từ tất cả dịch vụ. |
| `--app` | Chỉ xem nhật ký ứng dụng máy chủ API. |
| `--db` | Chỉ xem nhật ký cơ sở dữ liệu. |
| `--follow` | Tiếp tục theo dõi nhật ký mới phát sinh cho đến khi người dùng ngắt. |
| `--tail <count>` | Số dòng cuối cần hiển thị. Giá trị phải là số nguyên dương. |
| `--since <duration>` | Chỉ hiển thị nhật ký mới hơn khoảng thời gian chỉ định, ví dụ `30m`, `2h`. |

**Ví dụ**

```sh
./inuz logs
./inuz logs --app
./inuz logs --all --tail 100
./inuz logs --app --follow
./inuz logs --db --since 30m
```

### `health` — Kiểm tra khả năng phục vụ của dịch vụ

Lệnh kiểm tra khả năng phục vụ của dịch vụ thay vì chỉ đọc trạng thái container. Với ứng dụng, gọi địa chỉ API kiểm tra trạng thái hoạt động đã cấu hình. Với cơ sở dữ liệu, thử kết nối và thực hiện truy vấn đơn giản. Với dịch vụ hạ tầng khác, sử dụng cách kiểm tra được cấu hình cho dịch vụ đó.

**Cú pháp**

```sh
./inuz health [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--all` | Kiểm tra mọi dịch vụ được bật, báo riêng dịch vụ chưa có cách kiểm tra. |
| `--app` | Kiểm tra địa chỉ đã cấu hình để xác nhận ứng dụng sẵn sàng tiếp nhận yêu cầu. |
| `--db` | Kiểm tra khả năng kết nối và phản hồi của cơ sở dữ liệu. |

Kết quả phải phân biệt dịch vụ sẵn sàng (`healthy`), không đạt kiểm tra (`unhealthy`), đang khởi động (`starting`) và dịch vụ không có cách kiểm tra trạng thái hoạt động. Không coi thiếu phép kiểm tra là `healthy`; nếu không xác nhận được tất cả dịch vụ trong phạm vi yêu cầu, trả mã 4. `--wait` cũng áp dụng điều kiện này; hết thời gian chờ phải báo dịch vụ chưa sẵn sàng và trả mã 4.

**Ví dụ**

```sh
./inuz health
./inuz health --all
./inuz health --app
./inuz health --db
```


## 4. Lệnh tài liệu

### `docs` — Mở tài liệu dự án

Mở tài liệu Markdown tương ứng bằng ứng dụng mặc định của hệ điều hành. Nếu môi trường không có giao diện đồ họa hoặc không tìm thấy ứng dụng mở tệp, CLI in đường dẫn tuyệt đối và hướng dẫn mở thủ công. Lệnh không sửa nội dung tài liệu.

**Cú pháp**

```sh
./inuz docs [option]
```

**Tùy chọn**

| Tùy chọn | Tài liệu | Mô tả |
|---|---|---|
| Không có tùy chọn | Trang điều hướng | Mở [trang điều hướng](../NAVIGATION.md). |
| `--architecture` | [Kiến trúc](ARCHITECTURE.md) | Mô tả thành phần, module và luồng giao tiếp. |
| `--deployment` | [Vận hành](OPERATIONS_AND_TESTING.md) | Hướng dẫn triển khai ứng dụng máy chủ và các dịch vụ. |
| `--docker` | [Đóng gói và triển khai](OPERATIONS_AND_TESTING.md#112-đóng-gói-và-triển-khai) | Quy tắc Docker Compose, cấu hình dịch vụ và phân bổ cổng. |
| `--environment` | [Cấu hình môi trường](OPERATIONS_AND_TESTING.md#cấu-hình-môi-trường) | Cách khai báo cấu hình và phân tách thông tin bí mật. |
| `--database` | [Cơ sở dữ liệu](TENANCY_AND_DATA.md) | Cấu trúc bảng, dữ liệu, kiểm soát truy cập và thay đổi cấu trúc. |
| `--security` | [Bảo mật](IDENTITY_AND_SECURITY.md) | Quy tắc thông tin bí mật, quyền truy cập và dữ liệu nhạy cảm. |
| `--commands` | [CLI](CLI_CONTRACT.md) | Cú pháp và hành vi của từng lệnh. |
| `--troubleshooting` | [Xử lý sự cố](OPERATIONS_AND_TESTING.md#xử-lý-sự-cố) | Các lỗi thường gặp, nguyên nhân và cách khắc phục. |

Mỗi lần chỉ chọn một tùy chọn tài liệu. Các liên kết trong bảng xác định tệp hoặc phần tài liệu cần mở; nếu chương trình đọc Markdown không hỗ trợ mở đến một mục cụ thể, hiển thị tên mục cùng đường dẫn tệp. Nếu tệp chưa tồn tại, CLI báo chính xác tài liệu bị thiếu thay vì mở một tệp khác.

**Ví dụ**

```sh
./inuz docs
./inuz docs --architecture
./inuz docs --database
./inuz docs --troubleshooting
```


## 5. Lệnh cấu hình

### `env` — Quản lý biến môi trường

Quản lý các tệp biến môi trường được CLI hỗ trợ. Lệnh phân biệt tên biến, giá trị mặc định, trạng thái bắt buộc và giá trị bí mật. Không in giá trị thông tin bí mật ra màn hình.

**Cú pháp**

```sh
./inuz env <subcommand> [options]
```

**Lệnh con**

| Lệnh con | Mô tả |
|---|---|
| `list` | Liệt kê tên biến, nhóm cấu hình, trạng thái bắt buộc và trạng thái đã khai báo. |
| `check` | Kiểm tra biến bắt buộc còn thiếu hoặc có định dạng không hợp lệ. |
| `generate` | Tạo tệp biến môi trường từ mẫu; không ghi đè tệp đã tồn tại. |
| `show` | Hiển thị tên biến và trạng thái. Giá trị thông tin bí mật được che hoặc ẩn. |

**Tùy chọn áp dụng**

| Tùy chọn | Mô tả |
|---|---|
| `--db` | Giới hạn thao tác ở nhóm biến cơ sở dữ liệu. |
| `--app` | Giới hạn thao tác ở nhóm biến ứng dụng máy chủ API. |

Không hỗ trợ `--reveal`; nếu truyền tùy chọn này, báo lỗi cú pháp. Với từng lệnh con, chỉ cho phép giới hạn nhóm biến khi thao tác vẫn có thể thực hiện đầy đủ trong nhóm đã chọn; không sinh tệp cấu hình từng phần khiến môi trường không thể dùng. `generate` chỉ tạo tệp còn thiếu từ mẫu, không thay giá trị trong tệp đã có. Dùng `bootstrap --env` để bổ sung những giá trị còn thiếu theo quy tắc khởi tạo.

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

**Lệnh con**

| Lệnh con | Mô tả |
|---|---|
| `show` | Hiển thị cấu hình đã chuẩn hóa, che thông tin bí mật, bao gồm mật khẩu. |
| `validate` | Kiểm tra cấu trúc và tính hợp lệ của cấu hình. |
| `check` | Kiểm tra các tham chiếu giữa dịch vụ, mạng Docker, cổng và vùng lưu dữ liệu; đối chiếu cổng với phân bổ và kiểm tra xung đột. |

**Ví dụ**

```sh
./inuz config show
./inuz config validate
./inuz config check
```

### `validate` — Kiểm tra điều kiện vận hành

Chạy các bước kiểm tra trước khi bootstrap hoặc start. Lệnh chỉ đọc trạng thái và cấu hình; không tự sửa lỗi. Với phạm vi kiểm tra mạng và cấu hình, xác nhận cổng lắng nghe, cổng công bố, địa chỉ kết nối, giá trị mặc định bị cấm và xung đột theo [quy tắc phân bổ cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ). Báo mã thoát 3 nếu cấu hình không đạt.

**Cú pháp**

```sh
./inuz validate [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--env` | Kiểm tra tệp biến môi trường và biến bắt buộc. |
| `--docker` | Kiểm tra Docker Engine, Compose và quyền truy cập. |
| `--all` | Chạy toàn bộ các kiểm tra được hỗ trợ. Khi không truyền tùy chọn, áp dụng cùng phạm vi. |

**Ví dụ**

```sh
./inuz validate
./inuz validate --env
./inuz validate --docker
./inuz validate --all
```


## 6. Lệnh cơ sở dữ liệu và lưu trữ

### `db` — Quản lý cơ sở dữ liệu

Lệnh cung cấp các thao tác kiểm tra và quản lý thay đổi cấu trúc hoặc dữ liệu cơ sở dữ liệu (migration). Khi sử dụng Flyway, `migrate` áp dụng các thay đổi mới theo lịch sử đã ghi nhận; kiểm tra môi trường đích, phiên bản và điều kiện sao lưu theo [quy tắc vận hành dữ liệu](OPERATIONS_AND_TESTING.md#sao-lưu-và-phục-hồi). `rollback` chỉ được thực hiện nếu dự án có bản chuyển đổi bù hoặc quy trình phục hồi được kiểm soát; không giả định mọi thay đổi đều có thể đảo ngược.

**Cú pháp**

```sh
./inuz db <subcommand>
```

**Lệnh con**

| Lệnh con | Mô tả |
|---|---|
| `status` | Kiểm tra trạng thái kết nối và khả năng truy vấn cơ sở dữ liệu. |
| `migrate` | Chạy các thay đổi cơ sở dữ liệu đang chờ áp dụng. |
| `rollback` | Chạy quy trình đảo ngược thay đổi được dự án định nghĩa. Nếu không có thay đổi cơ sở dữ liệu bù hoặc quy trình an toàn, CLI từ chối thực hiện. |
| `info` | Hiển thị thông tin cơ sở dữ liệu và lịch sử thay đổi cơ sở dữ liệu, không hiển thị thông tin xác thực. |

**Ví dụ**

```sh
./inuz db status
./inuz db migrate
./inuz db info
./inuz db rollback
```

### `backup` — Sao lưu dữ liệu

Tạo bản sao lưu cho dữ liệu được chỉ định. Bản sao lưu phải có tên không trùng, thời điểm tạo, loại dữ liệu, phiên bản cấu trúc dữ liệu và thông tin để kiểm tra tính toàn vẹn. Không ghi thông tin bí mật dùng để kết nối vào thông tin mô tả công khai của bản sao lưu. Chọn `--db` hoặc `--all` để xác định loại dữ liệu; nếu không chọn phạm vi, từ chối thay vì tự sao lưu dữ liệu ngoài dự kiến. Khi không có `--output`, dùng đường dẫn sao lưu được khai báo trong cấu hình môi trường, không ghi đè bản sao cũ.

**Cú pháp**

```sh
./inuz backup [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--db` | Sao lưu cơ sở dữ liệu. |
| `--all` | Sao lưu toàn bộ dữ liệu có hỗ trợ bản sao lưu trong cấu hình hiện tại. |
| `--output <path>` | Chỉ định thư mục hoặc đường dẫn lưu bản sao lưu. |

**Ví dụ**

```sh
./inuz backup --db
./inuz backup --all
./inuz backup --db --output ./backups
```

### `restore` — Phục hồi dữ liệu

Phục hồi dữ liệu từ bản sao lưu đã có và đã qua kiểm tra tính toàn vẹn. Vì thao tác có thể ghi đè dữ liệu hiện tại, CLI phải hiển thị nơi dữ liệu được phục hồi, bản sao lưu được sử dụng và yêu cầu xác nhận trước khi thay đổi dữ liệu.

**Cú pháp**

```sh
./inuz restore [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--db` | Phục hồi cơ sở dữ liệu từ bản sao lưu được chỉ định. |
| `--file <path>` | Đường dẫn đến tệp hoặc bộ bản sao lưu cần phục hồi. |

**Ví dụ**

```sh
./inuz restore --db --file ./backups/database.dump
```

Cả `--db` và `--file <path>` đều bắt buộc. Không hỗ trợ phục hồi khi thiếu tệp nguồn, sai định dạng, giá trị kiểm tra tính toàn vẹn không khớp hoặc phiên bản bản sao lưu không tương thích mà chưa có quy trình chuyển đổi rõ ràng.


Phục hồi phải xác minh đích, khả năng tương thích và bản sao lưu của dữ liệu hiện tại trước khi ghi. Không thực hiện khi dịch vụ khác còn ghi dữ liệu vào đích. Quy tắc bảo toàn dữ liệu và kiểm tra sau phục hồi được nêu tại [vận hành dữ liệu](OPERATIONS_AND_TESTING.md#sao-lưu-và-phục-hồi).

## 7. Lệnh bảo trì

### `update` — Cập nhật image và thành phần

Tải Docker image theo nhãn phiên bản (`tag`) đã cấu hình và cập nhật thành phần được chọn. Nếu dự án khóa phiên bản, lệnh không chuyển sang nhãn phiên bản mới nhất. Trước khi áp dụng thành phần mới, kiểm tra thay đổi cấu hình và công việc chuyển đổi cơ sở dữ liệu. Việc tải một image không đồng nghĩa dịch vụ đang chạy đã được thay thế hay sẵn sàng; phải báo rõ phiên bản đang chạy và bước còn cần thực hiện.

**Cú pháp**

```sh
./inuz update [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--images` | Tải các image Docker theo phiên bản được khai báo. |
| `--app` | Cập nhật image ứng dụng máy chủ API. |
| `--dry-run` | Hiển thị phiên bản hiện tại và phiên bản dự kiến mà không tải hoặc thay đổi image. |

**Ví dụ**

```sh
./inuz update --images
./inuz update --app
./inuz update --images --dry-run
```

### `rebuild` — Tạo lại image

Tạo lại Docker image từ mã nguồn và cấu hình biên dịch, đóng gói của dự án. Với ứng dụng dùng Gradle và Cloud Native Buildpacks, thực hiện theo cấu hình đóng gói đã khai báo.

**Cú pháp**

```sh
./inuz rebuild [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--app` | Chỉ tạo image ứng dụng máy chủ API. |
| `--no-cache` | Không sử dụng bộ nhớ đệm biên dịch và đóng gói nếu công cụ đóng gói hỗ trợ. |
| `--dry-run` | Hiển thị kế hoạch biên dịch và đóng gói mà không thực hiện. |

**Ví dụ**

```sh
./inuz rebuild
./inuz rebuild --app
./inuz rebuild --app --no-cache
```

### `clean` — Dọn tài nguyên không sử dụng

Dọn dữ liệu lưu tạm hoặc kết quả biên dịch, đóng gói không còn cần thiết thuộc phạm vi Inuz. Liệt kê đối tượng trước khi xóa và chỉ xóa kết quả có thể tái tạo; không dùng thao tác dọn toàn máy chủ. Lệnh không được xóa vùng lưu cơ sở dữ liệu, kho lưu trữ đối tượng, tệp tải lên hoặc dữ liệu người dùng.

**Cú pháp**

```sh
./inuz clean [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--images` | Dọn image có thể xác định thuộc Inuz, không còn được container hoặc dự án nào sử dụng, sau khi liệt kê và xác nhận danh sách. |
| `--cache` | Dọn bộ nhớ đệm biên dịch và đóng gói hoặc bộ nhớ đệm công cụ được Inuz quản lý. |
| `--build` | Dọn kết quả biên dịch và đóng gói có thể tái tạo. |
| `--dry-run` | Liệt kê tài nguyên dự kiến dọn mà không xóa. |

**Ví dụ**

```sh
./inuz clean --cache
./inuz clean --build
./inuz clean --images --dry-run
```


Với `update`, người dùng phải chọn `--images` hoặc `--app`; với `clean`, chọn một phạm vi cụ thể. Không mặc nhiên dọn toàn bộ tài nguyên nếu không chỉ định phạm vi. Không dùng lệnh dọn tài nguyên Docker trên toàn máy chủ.

## 8. Lệnh tiêu hủy

### `destroy` — Xóa dữ liệu hoặc tài nguyên được chọn

Lệnh `destroy` chỉ được phép tác động lên tài nguyên thuộc quyền quản lý của Inuz và phải nêu rõ danh sách đối tượng trước khi xóa.

Sau khi nhận tùy chọn, CLI hiển thị phạm vi, vị trí lưu trữ, số lượng đối tượng có thể xác định và hậu quả của việc xóa. Lệnh chỉ thực hiện sau khi người dùng nhập xác nhận theo quy trình bên dưới. Phải chọn đúng một tùy chọn phạm vi; `--dry-run` cần đi kèm phạm vi nhưng không yêu cầu xác nhận. `--force` không được bỏ qua xác nhận xóa dữ liệu.

**Cú pháp**

```sh
./inuz destroy <option> [--dry-run]
```

**Tùy chọn**

| Tùy chọn | Phạm vi xóa | Những gì không được xóa |
|---|---|---|
| `--db` | Cơ sở dữ liệu và dữ liệu cơ sở dữ liệu thuộc môi trường đang chọn. | Tệp biến môi trường, mã nguồn, tài liệu và kho lưu trữ đối tượng. |
| `--storage` | Dữ liệu tệp hoặc kho lưu trữ đối tượng do Inuz quản lý. | Cơ sở dữ liệu và tệp cấu hình. |
| `--cache` | Dữ liệu bộ nhớ đệm có thể tái tạo. | Cơ sở dữ liệu và dữ liệu lưu trữ bền vững. |
| `--env` | Tệp biến môi trường và thông tin bí mật cục bộ do Inuz quản lý. | Mã nguồn, tài liệu, cơ sở dữ liệu, vùng lưu dữ liệu và bản sao lưu. |
| `--all` | Toàn bộ dữ liệu và tài nguyên phục vụ vận hành do Inuz quản lý, bao gồm tệp môi trường. | Mã nguồn, lịch sử Git, tài liệu dự án, bản sao lưu và tài nguyên dùng chung hoặc do bên ngoài quản lý. |
| `--dry-run` | Chỉ liệt kê phạm vi tiêu hủy, không xóa dữ liệu. | Không áp dụng thay đổi nào. |

**Quy trình xác nhận bắt buộc**

1. Kiểm tra cấu hình môi trường và thư mục dự án hiện tại.
2. Liệt kê tài nguyên nằm trong phạm vi tùy chọn.
3. Kiểm tra tài nguyên có được gắn kết vào container hoặc chia sẻ với hệ thống khác không.
4. Cảnh báo rõ dữ liệu không thể khôi phục nếu không có bản sao lưu.
5. Yêu cầu người dùng nhập chuỗi xác nhận tương ứng với phạm vi đã hiển thị: `DESTROY DB`, `DESTROY STORAGE`, `DESTROY CACHE`, `DESTROY ENV` hoặc `DESTROY ALL`. Không chấp nhận xác nhận không tương tác. Nếu cấu hình hay danh sách tài nguyên thay đổi kể từ lần xác nhận, dừng và yêu cầu kiểm tra lại.
6. Chỉ thực hiện sau khi xác nhận chính xác; ghi nhật ký thao tác nhưng không ghi thông tin bí mật.

**Ví dụ**

```sh
./inuz destroy --db --dry-run
./inuz destroy --db
./inuz destroy --storage
./inuz destroy --cache
./inuz destroy --env
./inuz destroy --all
```

Chỉ xóa cơ sở dữ liệu hoặc dữ liệu lưu trữ cần giữ khi đã có bản sao lưu được kiểm tra và có thể phục hồi. Nếu tài nguyên không thuộc riêng Inuz, vẫn đang được sử dụng, hoặc không xác định được quyền sở hữu, từ chối xóa. Không xóa bản sao lưu bằng lệnh này.


## 9. Profile môi trường

Khi cấu hình có nhiều môi trường, chọn cấu hình môi trường bằng tùy chọn toàn cục `--profile <name>` trước tên lệnh:

```sh
./inuz --profile dev start
./inuz --profile staging status
./inuz --profile prod health
```

| Môi trường | Mục đích |
|---|---|
| `dev` | Phát triển cục bộ. |
| `staging` | Kiểm thử gần với cấu hình môi trường vận hành chính thức. |
| `prod` | Môi trường vận hành chính thức. |

Mỗi cấu hình môi trường (profile của Inuz) xác định tệp Docker Compose, biến môi trường, tên dự án Compose, vùng lưu dữ liệu và chính sách quản lý dữ liệu theo [quy tắc cấu hình](OPERATIONS_AND_TESTING.md#cấu-hình-môi-trường). Profile của Inuz không đồng nghĩa với Compose profiles hoặc Spring profiles; cấu hình có thể lựa chọn các profile của công nghệ đó một cách rõ ràng.

Nếu không có `--profile`, chỉ dùng môi trường đã được xác định trong cấu hình dự án. Không tự chọn môi trường vận hành chính thức. Khi lệnh thay đổi trạng thái hoặc dữ liệu, phải hiển thị môi trường đích; nếu không xác định được duy nhất đích thì từ chối. Không cho phép thao tác xóa dữ liệu trên môi trường vận hành chính thức nếu chưa có biện pháp bảo vệ bổ sung được chủ dự án chấp thuận.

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

### Thay đổi cấu trúc cơ sở dữ liệu

```sh
./inuz backup --db
./inuz db status
./inuz db migrate
./inuz health --db
```

### Gỡ dịch vụ nhưng giữ dữ liệu

```sh
./inuz stop --all
./inuz down --all
```

### Xóa cơ sở dữ liệu có kiểm soát

```sh
./inuz backup --db --output ./backups
./inuz destroy --db --dry-run
./inuz destroy --db
```

Trước khi thực hiện các lệnh, kiểm tra môi trường, phạm vi tài nguyên và điều kiện thực thi. Dừng quy trình nếu một bước trả mã khác 0; kiểm tra bản sao lưu trước khi xác nhận thao tác xóa. Với môi trường có nhiều bộ dịch vụ, truyền `--profile <name>` rõ ràng.

## 11. Yêu cầu triển khai và tiêu chí nghiệm thu

- Mọi lệnh và lệnh con phải có mô tả tiếng Anh trong kết quả `help` và `manual`; phần diễn giải Markdown dùng tiếng Việt.
- Mô tả từng tùy chọn: mục đích, kiểu giá trị, hành vi khi không truyền giá trị, điều kiện sử dụng, tác động và ví dụ.
- Tùy chọn không hợp lệ hoặc kết hợp mâu thuẫn phải trả lỗi rõ ràng, kèm cú pháp gợi ý.
- Lệnh chỉ đọc như `status`, `ps`, `logs`, `health`, `docs`, `validate` không được làm thay đổi trạng thái dịch vụ.
- Các thao tác thay đổi trạng thái phải kiểm tra thành phần phụ thuộc và báo lỗi theo từng bước.
- Các thao tác xóa phải hỗ trợ `--dry-run`, hiển thị phạm vi và yêu cầu xác nhận không thể bị `--force` vô hiệu hóa.
- Thông tin bí mật không được ghi vào nhật ký, kết quả hiển thị hoặc commit.
- Không xóa vùng lưu dữ liệu trong `stop`, `restart`, `down` hoặc `clean`.
- Sao lưu và phục hồi phải có kiểm tra tính toàn vẹn và khả năng tương thích.
- Mã thoát phải phân biệt thành công, lỗi cú pháp, thiếu thành phần phụ thuộc, kiểm tra trạng thái hoạt động thất bại và thao tác bị từ chối vì an toàn.

## Mã thoát và kết quả

| Mã thoát | Ý nghĩa |
|---:|---|
| 0 | Thành công trong phạm vi lệnh được yêu cầu. |
| 1 | Lỗi thực thi chưa phân loại. |
| 2 | Sai cú pháp, tùy chọn hoặc đối số. |
| 3 | Thiếu điều kiện tiên quyết hoặc cấu hình sai. |
| 4 | Dịch vụ hoặc kiểm tra trạng thái hoạt động không đạt. |
| 5 | Người dùng hủy, xác nhận không hợp lệ hoặc thao tác bị từ chối do điều kiện an toàn. |
| 6 | Lỗi thao tác dữ liệu, bản sao lưu hoặc phục hồi. |

Giữ mã thoát khác 0 của lỗi theo hợp đồng. Nội dung hiển thị tiếng Anh, chỉ rõ lệnh, tên dự án và môi trường, phạm vi, trạng thái cuối, lỗi và cách xử lý. Tài liệu tiếng Việt giải thích ví dụ. Giữ ổn định mã thoát và quy tắc lựa chọn cấu hình môi trường; kiểm thử từng trường hợp lỗi.

CLI chỉ báo thành công cho thao tác được hỗ trợ và thực hiện đúng hợp đồng. Xác định thư mục gốc của dự án an toàn, chuyển đối số nguyên vẹn và không sử dụng `eval`. `bootstrap` giữ nguyên thông tin bí mật đã có. Chỉ `destroy` được xóa dữ liệu trong phạm vi đã xác nhận; `--force` không bỏ qua bước xác nhận đó. Kiểm thử thao tác dữ liệu trong dự án biệt lập.

[Điều hướng tài liệu](../NAVIGATION.md)
