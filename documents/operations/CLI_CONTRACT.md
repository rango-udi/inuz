[Điều hướng tài liệu](../INDEX.md)

# Hợp đồng giao diện dòng lệnh Inuz

Inuz CLI quản lý việc chuẩn bị, khởi động, kiểm tra, bảo trì và dừng ứng dụng chạy trực tiếp bằng Java hoặc qua Docker, theo [hợp đồng thực thi](RUNTIME_MODES.md). Hợp đồng quy định cú pháp, tùy chọn, tác động, mã thoát và điều kiện an toàn của từng lệnh. Các ví dụ mô tả cách lệnh phải hoạt động; khi vận hành cần đối chiếu phiên bản phần mềm thực sự hỗ trợ lệnh.

Phạm vi đã triển khai và cách chạy khung hiện tại được ghi tại [hướng dẫn khởi tạo](../development/PROJECT_SETUP.md). Các phần chưa có mã trong hướng dẫn đó vẫn là yêu cầu của hợp đồng, chưa phải chức năng đã hoàn tất.

## Phạm vi và trách nhiệm

Người dùng thực hiện thao tác qua `./inuz`. CLI đọc [inuz.settings](SETTINGS.md), kiểm tra điều kiện và gọi bộ điều khiển được chọn bởi `INUZ_DOCKER_ENABLED`. Lớp điều phối và danh mục dịch vụ quản lý phụ thuộc, phạm vi, thời gian chờ và kết quả chung; adapter Docker dùng Compose khi chế độ này được bật.

CLI đọc tên dịch vụ, cấu hình môi trường, tên và đường dẫn vùng lưu dữ liệu và biến môi trường của bộ dịch vụ được chọn. Redis, MinIO và dịch vụ giám sát chỉ thuộc phạm vi thao tác nếu được khai báo và bật. Docker image là gói chứa chương trình và môi trường cần để tạo container.

## Quy ước cú pháp

```sh
./inuz [--settings <path>] [--profile <name>] <command> [subcommand] [options] [arguments]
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

Tùy chọn toàn cục `--settings` nhận đường dẫn tới một tệp cấu hình; mặc định là `inuz.settings` ở gốc dự án. `--profile` chỉ kiểm tra `INUZ_ENVIRONMENT` của tệp đó. Các lệnh tra cứu không cần dịch vụ đang chạy; lệnh cần cấu hình phải từ chối tệp thiếu hoặc sai theo [danh mục chẩn đoán](../reference/diagnostics/INDEX.md).

## Danh mục lệnh

| Nhóm | Lệnh | Mục đích |
|---|---|---|
| Cốt lõi | `help`, `manual`, `version` | Tra cứu cách dùng và phiên bản CLI. |
| Vòng đời | `bootstrap`, `start`, `stop`, `restart`, `down` | Khởi tạo và điều khiển dịch vụ. |
| Giám sát | `status`, `ps`, `logs`, `health` | Quan sát tiến trình/container và tình trạng ứng dụng. |
| Tài liệu | `docs` | Mở tài liệu dự án tương ứng. |
| Cấu hình | `env`, `config`, `validate` | Quản lý và kiểm tra cấu hình. |
| Dữ liệu | `db`, `backup`, `restore` | Quản lý cơ sở dữ liệu và bản sao lưu. |
| Bảo trì | `update`, `rebuild`, `clean` | Cập nhật và dọn tài nguyên. |
| Tiêu hủy | `destroy` | Xóa dữ liệu hoặc tài nguyên được chỉ định. |


## Lệnh cốt lõi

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

Hiển thị phiên bản Inuz CLI, định dạng cấu hình, bộ điều khiển và phiên bản công cụ phát hiện được. Với chế độ chạy trực tiếp, Docker và Compose được ghi là không bắt buộc; không yêu cầu Docker chỉ để xem phiên bản CLI. Thành phần không xác định được phải hiển thị là chưa có dữ liệu, không tự suy đoán.

**Cú pháp**

```sh
./inuz version
```


## Lệnh quản lý vòng đời

### `bootstrap` — Khởi tạo môi trường

Lệnh `bootstrap` kiểm tra công cụ của bộ điều khiển đã chọn, tạo thư mục vận hành và tạo `inuz.settings` từ tệp mẫu khi chưa có. Giữ nguyên tệp đã tồn tại, báo những giá trị hoặc bí mật cần bổ sung. Bước xây dựng tạo JAR cho chế độ chạy trực tiếp hoặc image cho Docker; chỉ chuẩn bị tài nguyên Docker khi chế độ hay bước đã chọn yêu cầu.

Đối chiếu [quy tắc phân bổ cổng](OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ) của cấu hình môi trường trước khi chuẩn bị tài nguyên; chỉ khởi tạo từ giá trị phân bổ hợp lệ, giữ cấu hình đã có và báo lỗi nếu cổng thiếu, dùng giá trị mặc định của công nghệ hoặc xung đột.

Bootstrap không được tự xóa dữ liệu, ghi đè thông tin bí mật đã tồn tại hoặc khởi động dịch vụ ngoài phạm vi tùy chọn được chọn.

**Cú pháp**

```sh
./inuz bootstrap [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--env` | Tạo `inuz.settings` từ tệp mẫu nếu chưa có; với tệp đã có, chỉ báo khóa còn thiếu và giữ nguyên nội dung. |
| `--docker` | Kiểm tra Docker Engine, Docker Compose và chuẩn bị mạng Docker hoặc vùng lưu dữ liệu cần thiết theo cấu hình. |
| `--build` | Tạo JAR hoặc image theo bộ điều khiển đã chọn, sau khi kiểm tra điều kiện xây dựng. |
| `--all` | Thực hiện toàn bộ các bước bootstrap được hỗ trợ. Khi không chỉ định bước, thực hiện toàn bộ bước khởi tạo được hỗ trợ. |
| `--force` | Cho phép tạo lại các thành phần có thể tái tạo an toàn. Không được ghi đè thông tin bí mật hoặc xóa vùng lưu dữ liệu hiện hữu. |
| `--dry-run` | In kế hoạch khởi tạo, không tạo hoặc sửa tài nguyên. |

**Điều kiện và kết quả**

Thứ tự thực hiện là kiểm tra điều kiện tạo hoặc đọc tệp, tạo tệp cấu hình nếu còn thiếu, đọc và kiểm tra giá trị, xác định bộ điều khiển rồi kiểm tra công cụ và chuẩn bị hoặc xây dựng tài nguyên của bước đã chọn. Chế độ chạy trực tiếp không yêu cầu Docker cho `--build`; `--docker` yêu cầu kiểm tra, chuẩn bị Docker rõ ràng và không đổi cờ trong tệp cấu hình. `--all` chỉ gồm các bước của bộ điều khiển đã chọn, không tự thêm Docker khi đang chọn chạy trực tiếp. Không ghi đè cấu hình hoặc sinh bí mật vào tệp mẫu; giá trị bí mật còn thiếu phải chặn thao tác cần nó. Mọi bước báo kết quả và mã lỗi theo [danh mục chẩn đoán](../reference/diagnostics/INDEX.md).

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

Lệnh `start` khởi động các dịch vụ được bật trong danh mục theo quan hệ phụ thuộc, bằng bộ điều khiển chạy trực tiếp hoặc Docker đã chọn trong tệp cấu hình. Dịch vụ bên ngoài chỉ được kiểm tra, không bị khởi động thay. `--build` tạo lại tệp phân phối theo chế độ trước khi chạy; `--wait` chờ các phép kiểm tra sẵn sàng đạt trong thời hạn hữu hạn.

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
| `--build` | Tạo JAR hoặc image theo bộ điều khiển trước khi khởi động. |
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

Dừng tiến trình hoặc container thuộc quyền quản lý theo thứ tự phụ thuộc. Lệnh giữ dữ liệu, cơ sở dữ liệu, cấu hình và các tài nguyên có thể dùng lại; không dừng dịch vụ bên ngoài. Khoảng thời gian chờ trước khi dừng phải cho phép ứng dụng hoàn tất công việc đang xử lý và đóng kết nối. `--timeout <seconds>` nhận số nguyên dương; nếu không truyền, dùng thời gian chờ được khai báo trong cấu hình. Không báo dừng an toàn nếu phải dừng cưỡng bức hoặc không xác định được kết quả.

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
| `--timeout <seconds>` | Thời gian chờ tối đa để dịch vụ dừng trước khi báo không hoàn tất quá trình dừng an toàn. |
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
| `--build` | Tạo tệp phân phối của bộ điều khiển đã chọn trước khi khởi động lại. |
| `--wait` | Chờ dịch vụ trở lại trạng thái sẵn sàng (`healthy`). |
| `--timeout <seconds>` | Thời gian chờ dừng dịch vụ. |
| `--dry-run` | Hiển thị kế hoạch khởi động lại mà không thực thi. |

**Ví dụ**

```sh
./inuz restart
./inuz restart --app --wait
./inuz restart --all --build --wait
```

### `down` — Gỡ trạng thái chạy và tài nguyên tạm

Chế độ chạy trực tiếp dừng dịch vụ thuộc quyền quản lý và gỡ thông tin trạng thái có thể tạo lại. Docker gỡ container và mạng trong phạm vi đã chọn. Cả hai chế độ giữ vùng dữ liệu, tệp cấu hình, nhật ký theo chính sách lưu và bản sao lưu. `stop` chỉ dừng dịch vụ; `down` gỡ thêm tài nguyên chạy để lần `start` sau tạo lại.

**Cú pháp**

```sh
./inuz down [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--all` | Gỡ trạng thái chạy/tài nguyên tạm của các dịch vụ được quản lý trong môi trường. |
| `--app` | Gỡ tài nguyên chạy của ứng dụng máy chủ API. |
| `--db` | Gỡ tài nguyên chạy của DB được quản lý, giữ toàn bộ dữ liệu; từ chối với DB bên ngoài. |
| `--infra` | Gỡ tài nguyên chạy của hạ tầng thuộc quyền quản lý. |
| `--dry-run` | Hiển thị tài nguyên sẽ bị gỡ. |

Trong Docker, nếu chỉ gỡ một nhóm dịch vụ, giữ mạng mà dịch vụ khác còn sử dụng và không gỡ container ngoài phạm vi. Cả hai chế độ từ chối gỡ tài nguyên mà dịch vụ còn chạy cần tới. Không cung cấp tùy chọn xóa dữ liệu trong `down`; việc xóa phải đi qua `destroy` với xác nhận riêng.

**Ví dụ**

```sh
./inuz down
./inuz down --all
./inuz down --app
```


## Lệnh giám sát

### `status` — Xem tổng quan hệ thống

Hiển thị bộ điều khiển, trạng thái dịch vụ/tiến trình/container, phép kiểm tra sẵn sàng, cổng và tệp settings đang sử dụng.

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

### `ps` — Liệt kê tiến trình hoặc container

Hiển thị tiến trình Java chạy trực tiếp hoặc container Docker thuộc môi trường, gồm định danh, tệp phân phối, trạng thái, cổng và thời gian bắt đầu. Xác minh PID cùng thời điểm bắt đầu hoặc nhãn container; không liệt kê tài nguyên ngoài quyền quản lý.

**Cú pháp**

```sh
./inuz ps [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--all` | Hiển thị cả bản ghi tiến trình/container đã dừng. |
| `--running` | Chỉ hiển thị tiến trình/container đang chạy. |
| `--stopped` | Chỉ hiển thị tiến trình/container đã dừng hoặc thoát. |

Khi không chỉ định cách lọc hoặc khi dùng `--all`, hiển thị các bản ghi tài nguyên chạy thuộc phạm vi, kể cả đã dừng. Các tùy chọn lọc loại trừ nhau.

**Ví dụ**

```sh
./inuz ps
./inuz ps --all
./inuz ps --running
./inuz ps --stopped
```

### `logs` — Xem nhật ký dịch vụ

Đọc tệp nhật ký thuộc môi trường theo [hợp đồng ghi nhật ký](LOGGING.md), với cùng cách lọc cho chế độ chạy trực tiếp và Docker. Không dùng stdout của container làm nguồn lưu duy nhất. CLI không được in bí mật, token, biến chứa thông tin xác thực hoặc dữ liệu nhạy cảm trong nhật ký. Che dữ liệu trước khi in, kể cả khi theo dõi liên tục bằng `--follow`; nếu không bảo đảm đầu ra an toàn, từ chối hiển thị phần đó. Ứng dụng vẫn phải tránh ghi dữ liệu nhạy cảm ngay từ đầu.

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
| `--package <id>` | Lọc đúng một mã gói đã đăng ký, kể cả khi file được gom trong chế độ single. |
| `--label <tag>` | Lọc đúng một nhãn phẳng đã đăng ký, không bao gồm các nhãn có tiền tố giống nhau. |

**Ví dụ**

```sh
./inuz logs
./inuz logs --app
./inuz logs --all --tail 100
./inuz logs --app --follow
./inuz logs --db --since 30m
```

Các bộ lọc gói và nhãn có thể kết hợp với một phạm vi dịch vụ và thời gian; giá trị chưa đăng ký là lỗi cú pháp. Nội dung đọc được không được ghi ngược vào chính luồng nhật ký, kể cả `--follow`. Chỉ ghi thông tin bắt đầu, kết thúc lệnh; không ghi lại từng dòng đã đọc.

Với dịch vụ bên ngoài, chỉ đọc nhật ký nếu có nguồn đã đăng ký và quyền truy cập được cấp. Khi không có nguồn nhật ký, báo thao tác không được hỗ trợ trong phạm vi đó; không suy đoán đường dẫn hệ thống hoặc trả kết quả thành công với danh sách rỗng khi chưa có dữ liệu để đọc.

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


## Lệnh tài liệu

### `docs` — Mở tài liệu dự án

Mở tài liệu Markdown tương ứng bằng ứng dụng mặc định của hệ điều hành. Nếu môi trường không có giao diện đồ họa hoặc không tìm thấy ứng dụng mở tệp, CLI in đường dẫn tuyệt đối và hướng dẫn mở thủ công. Lệnh không sửa nội dung tài liệu.

**Cú pháp**

```sh
./inuz docs [option]
```

**Tùy chọn**

| Tùy chọn | Tài liệu | Mô tả |
|---|---|---|
| Không có tùy chọn | Trang điều hướng | Mở [trang điều hướng](../INDEX.md). |
| `--architecture` | [Kiến trúc](../design/ARCHITECTURE.md) | Mô tả thành phần, module và luồng giao tiếp. |
| `--deployment` | [Vận hành](OPERATIONS_AND_TESTING.md) | Hướng dẫn triển khai ứng dụng máy chủ và các dịch vụ. |
| `--docker` | [Đóng gói và triển khai](OPERATIONS_AND_TESTING.md#đóng-gói-và-triển-khai) | Quy tắc Docker Compose, cấu hình dịch vụ và phân bổ cổng. |
| `--environment` | [Cấu hình môi trường](OPERATIONS_AND_TESTING.md#cấu-hình-môi-trường) | Cách khai báo cấu hình và phân tách thông tin bí mật. |
| `--database` | [Cơ sở dữ liệu](../design/TENANCY_AND_DATA.md) | Cấu trúc bảng, dữ liệu, kiểm soát truy cập và thay đổi cấu trúc. |
| `--security` | [Bảo mật](../design/IDENTITY_AND_SECURITY.md) | Quy tắc thông tin bí mật, quyền truy cập và dữ liệu nhạy cảm. |
| `--commands` | [CLI](CLI_CONTRACT.md) | Cú pháp và hành vi của từng lệnh. |
| `--troubleshooting` | [Xử lý sự cố](OPERATIONS_AND_TESTING.md#xử-lý-sự-cố) | Các lỗi thường gặp, nguyên nhân và cách khắc phục. |
| `--settings` | [Cấu hình tập trung](SETTINGS.md) | Định dạng, nguồn hiệu lực và khởi tạo `inuz.settings`; tùy chọn không nhận đường dẫn ở vị trí sau `docs`. |
| `--logging` | [Nhật ký dạng tệp](LOGGING.md) | Hạn mức, lịch tách tệp, múi giờ, nhãn và giá trị ghi đè theo gói. |
| `--diagnostics` | [Danh mục lỗi và cảnh báo](../reference/diagnostics/INDEX.md) | Mã của backend, CLI, quá trình xây dựng, thư viện phụ thuộc và Docker. |
| `--runtime` | [Hai chế độ thực thi](RUNTIME_MODES.md) | Chạy trực tiếp, Docker và điểm tích hợp dịch vụ chung. |

Mỗi lần chỉ chọn một tùy chọn tài liệu. Các liên kết trong bảng xác định tệp hoặc phần tài liệu cần mở; nếu chương trình đọc Markdown không hỗ trợ mở đến một mục cụ thể, hiển thị tên mục cùng đường dẫn tệp. Nếu tệp chưa tồn tại, CLI báo chính xác tài liệu bị thiếu thay vì mở một tệp khác.

**Ví dụ**

```sh
./inuz docs
./inuz docs --architecture
./inuz docs --database
./inuz docs --troubleshooting
```


## Lệnh cấu hình

### `env` — Quản lý biến môi trường

Tra cứu và kiểm tra các khóa cấu hình của một tệp `inuz.settings` theo [hợp đồng settings](SETTINGS.md). Lệnh phân biệt tên biến, giá trị mặc định, trạng thái bắt buộc và giá trị bí mật. Không in giá trị thông tin bí mật ra màn hình.

**Cú pháp**

```sh
./inuz env <subcommand> [options]
```

**Lệnh con**

| Lệnh con | Mô tả |
|---|---|
| `list` | Liệt kê tên biến, nhóm cấu hình, trạng thái bắt buộc và trạng thái đã khai báo. |
| `check` | Kiểm tra biến bắt buộc còn thiếu hoặc có định dạng không hợp lệ. |
| `generate` | Tạo `inuz.settings` từ `inuz.settings.template` nếu chưa có, giữ nguyên tệp đã tồn tại. |
| `show` | Hiển thị tên biến và trạng thái. Giá trị thông tin bí mật được che hoặc ẩn. |

**Tùy chọn áp dụng**

| Tùy chọn | Mô tả |
|---|---|
| `--db` | Giới hạn thao tác ở nhóm biến cơ sở dữ liệu. |
| `--app` | Giới hạn thao tác ở nhóm biến ứng dụng máy chủ API. |

Không hỗ trợ `--reveal`. `list`, `show` và `check` có thể lọc nhóm khóa; `generate` luôn tạo một tệp hoàn chỉnh và từ chối tùy chọn lọc nhóm. `generate` và `bootstrap --env` không thay giá trị của tệp đã có; chỉ báo khóa thiếu. Không sinh nhiều tệp biến môi trường theo gói.

**Ví dụ**

```sh
./inuz env list
./inuz env check
./inuz env generate
./inuz env show --db
```

### `config` — Xem và kiểm tra cấu hình

Kiểm tra cấu hình hiệu lực sau khi đọc settings và áp dụng chính sách biến môi trường. Chỉ phân tích Compose khi Docker được chọn. Kết quả chỉ rõ nguồn của khóa và che bí mật trước khi in; không thực thi biểu thức trong giá trị.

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
| `--env` | Kiểm tra cú pháp/schema của settings và giá trị bắt buộc trong phạm vi được chọn. |
| `--docker` | Kiểm tra Docker Engine, Compose và quyền truy cập. |
| `--all` | Chạy toàn bộ các kiểm tra được hỗ trợ. Khi không truyền tùy chọn, áp dụng cùng phạm vi. |

`--all` chọn các kiểm tra cần cho bộ điều khiển và dịch vụ được bật, không yêu cầu Docker khi `INUZ_DOCKER_ENABLED=false`. `--docker` là kiểm tra Docker rõ ràng dù cờ đang tắt; kết quả đó không đổi chế độ chạy. `--env` kiểm tra settings, không sinh tệp `.env`.

**Ví dụ**

```sh
./inuz validate
./inuz validate --env
./inuz validate --docker
./inuz validate --all
```


## Lệnh cơ sở dữ liệu và lưu trữ

### `db` — Quản lý cơ sở dữ liệu

Lệnh cung cấp các thao tác kiểm tra và quản lý thay đổi cấu trúc hoặc dữ liệu cơ sở dữ liệu (migration). Khi sử dụng Flyway, `migrate` áp dụng các thay đổi mới theo lịch sử đã ghi nhận; kiểm tra môi trường đích, phiên bản và điều kiện sao lưu theo [quy tắc vận hành dữ liệu](OPERATIONS_AND_TESTING.md#sao-lưu-và-phục-hồi). `rollback` chỉ được thực hiện nếu dự án có bản chuyển đổi bù hoặc quy trình phục hồi được kiểm soát; không giả định mọi thay đổi đều có thể đảo ngược.

Phần triển khai nền tảng nhận `status`, `info`, `migrate` và `--dry-run`. `status` và `info` báo số bản đã áp dụng và đang chờ; không in thông tin xác thực. `migrate` chỉ cho phép cài đặt đầu hoặc bộ migration đã áp dụng đầy đủ, yêu cầu ứng dụng thuộc quyền quản lý đã dừng và dùng tài khoản migration riêng. Khi lịch sử đã có bản áp dụng nhưng còn bản chờ, lệnh từ chối cho tới khi có quy trình nâng cấp và sao lưu. `rollback` chưa được hỗ trợ.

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

### `iam` — Khởi tạo chủ tenant

Lệnh cung cấp bước cấp danh tính đầu tiên cho một tenant chưa có, sau khi đã áp dụng migration. Ứng dụng thuộc quyền quản lý phải dừng. Lệnh dùng JAR trong tiến trình không mở HTTP và tài khoản migration của tệp cấu hình đã chọn; không tự tạo hoặc đổi tài khoản PostgreSQL.

```sh
./inuz iam bootstrap --tenant <id> --username <name> --password-file <path> [--dry-run]
```

`--tenant` là mã tổ chức; chế độ một tenant yêu cầu khớp `INUZ_FIXED_TENANT_ID`. `--username` dùng từ 3 đến 128 ký tự chữ cái, số, dấu chấm, gạch dưới, `@` hoặc gạch ngang và bắt đầu bằng chữ cái hoặc số. `--password-file` trỏ tới tệp một dòng chỉ chủ sở hữu được đọc và ghi. Không truyền mật khẩu trực tiếp. `--dry-run` chỉ trình bày kế hoạch, không tạo dữ liệu hoặc trạng thái vận hành.

Thao tác tạo tài khoản, tenant, vai trò và quyền trong cùng giao dịch; từ chối tenant hoặc tên tài khoản đã có. Không ghi đè mật khẩu, sửa thành viên cũ hay tự tăng quyền. Quyền của các vai trò và bước quản lý thành viên sau đó được nêu tại [hướng dẫn platform](../development/PLATFORM_GUIDE.md). Đây không phải lệnh đăng ký tài khoản không cần quyền vận hành.

## Lệnh bảo trì

### `update` — Cập nhật tệp phân phối và thành phần

Chế độ chạy trực tiếp lấy JAR từ `INUZ_APP_UPDATE_SOURCE` và xác minh bằng `INUZ_APP_UPDATE_SHA256`; Docker lấy image theo mã digest đã cấu hình. Thiếu nguồn hoặc mã kiểm tra khiến thao tác thất bại trước khi tải hay thay tệp. Không chọn `latest`, bỏ kiểm tra toàn vẹn hoặc tự áp dụng thay đổi cấu trúc cơ sở dữ liệu. `--images` chỉ dùng khi bật Docker; chế độ chạy trực tiếp từ chối tùy chọn này. Tải được tệp chưa chứng minh dịch vụ đã đổi phiên bản hoặc sẵn sàng; phải báo trạng thái đang chạy và bước còn thiếu.

**Cú pháp**

```sh
./inuz update [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--images` | Tải các image Docker theo phiên bản được khai báo. |
| `--app` | Cập nhật JAR hoặc image ứng dụng theo bộ điều khiển và nguồn/phiên bản đã khai báo. |
| `--dry-run` | Hiển thị phiên bản hiện tại và phiên bản dự kiến mà không tải hoặc thay đổi image. |

**Ví dụ**

```sh
./inuz update --images
./inuz update --app
./inuz update --images --dry-run
```

### `rebuild` — Tạo lại tệp phân phối ứng dụng

Tạo lại JAR có thể khởi chạy bằng Gradle Wrapper khi chạy trực tiếp, hoặc tạo image bằng thành phần tích hợp Docker và Buildpacks. Kiểm tra tệp đầu ra tại đường dẫn đã khai báo; không báo thành công nếu tác vụ kết thúc mà thiếu tệp đó.

**Cú pháp**

```sh
./inuz rebuild [options]
```

**Tùy chọn**

| Tùy chọn | Mô tả |
|---|---|
| `--app` | Chỉ tạo tệp phân phối ứng dụng máy chủ API của bộ điều khiển đã chọn. |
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

## Lệnh tiêu hủy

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
| `--db` | Cơ sở dữ liệu và dữ liệu cơ sở dữ liệu thuộc môi trường đang chọn. | `inuz.settings`, mã nguồn, tài liệu và kho lưu trữ đối tượng. |
| `--storage` | Dữ liệu tệp hoặc kho lưu trữ đối tượng do Inuz quản lý. | Cơ sở dữ liệu và tệp cấu hình. |
| `--cache` | Dữ liệu bộ nhớ đệm có thể tái tạo. | Cơ sở dữ liệu và dữ liệu lưu trữ bền vững. |
| `--env` | `inuz.settings` và bí mật cục bộ được xác định rõ thuộc quyền quản lý; không xóa tệp bí mật bên ngoài chỉ vì có đường dẫn tham chiếu. | Mã nguồn, tài liệu, cơ sở dữ liệu, vùng lưu dữ liệu và bản sao lưu. |
| `--all` | Toàn bộ dữ liệu và tài nguyên phục vụ vận hành do Inuz quản lý, bao gồm tệp settings cục bộ. | Mã nguồn, lịch sử Git, tài liệu dự án, bản sao lưu và tài nguyên dùng chung hoặc do bên ngoài quản lý. |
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


## Profile môi trường

Một lần chạy đọc một [tệp settings](SETTINGS.md). `INUZ_ENVIRONMENT` ghi môi trường đang chọn; `--profile <name>` kiểm tra tên này trước thao tác. Tùy chọn không đổi sang một tệp `.env`, không bật Docker và không tự chọn prod. Dùng `--settings <path>` khi cần tệp của một môi trường độc lập.

```sh
./inuz --profile dev start
./inuz --settings /srv/inuz/staging/inuz.settings --profile staging status
./inuz --settings /srv/inuz/prod/inuz.settings --profile prod health
```

Các tên `dev`, `staging`, `prod` lần lượt chỉ phát triển, kiểm thử gần cấu hình vận hành và vận hành chính thức. Tên dự án, đường dẫn dữ liệu và thông tin xác thực phải tách biệt giữa các môi trường. Khi tên profile không khớp tệp, từ chối trước khi thay đổi trạng thái. Profile của Inuz không đồng nghĩa với Compose profiles hoặc Spring profiles.

Lệnh thay đổi trạng thái luôn hiển thị môi trường và tệp settings được chọn. Môi trường không xác định duy nhất hoặc cấu hình thay đổi trong lúc xác nhận làm thao tác bị hủy. Thao tác xóa trên prod vẫn cần biện pháp bảo vệ bổ sung được chấp thuận theo hợp đồng dữ liệu.

## Quy trình vận hành tham khảo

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

Trước khi thực hiện các lệnh, kiểm tra môi trường, phạm vi tài nguyên và điều kiện thực thi. Dừng quy trình nếu một bước trả mã khác 0; kiểm tra bản sao lưu trước khi xác nhận thao tác xóa. Với môi trường độc lập, chọn đúng `--settings <path>` và dùng `--profile <name>` để kiểm tra đích.

## Yêu cầu triển khai và tiêu chí nghiệm thu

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

[Điều hướng tài liệu](../INDEX.md)
