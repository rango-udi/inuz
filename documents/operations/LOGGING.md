[Điều hướng tài liệu](../INDEX.md)

# Nhật ký dạng file, phân loại và lưu trữ có giới hạn

Backend, CLI, Gradle, bước giải quyết dependency và bộ điều khiển Docker ghi sự kiện theo một hợp đồng chung. File là nơi lưu nhật ký vận hành; console có thể bật thêm bằng `INUZ_LOG_CONSOLE_ENABLED`. Nhật ký kiểm toán nghiệp vụ trong cơ sở dữ liệu vẫn tuân thủ [hợp đồng bảo mật](../design/IDENTITY_AND_SECURITY.md), không bị thay bằng log vận hành hoặc bị xóa theo dung lượng log.

Phạm vi đã triển khai và cách chạy khung hiện tại được ghi tại [hướng dẫn khởi tạo](../development/PROJECT_SETUP.md). Các phần chưa có mã trong hướng dẫn đó vẫn là yêu cầu của hợp đồng, chưa phải chức năng đã hoàn tất.

## Công nghệ và trách nhiệm

Dùng SLF4J 2.0.20 và Logback 1.6.8 do BOM Boot 4.2.1 quản lý cho JVM, cùng `java.time`, `ZoneId`, `ZoneOffset` và TZDB của JDK cho thời gian. Không thêm Log4j2 hoặc thư viện chuyển tiếp tạo vòng lặp. Bộ ghi file dùng chung nhận sự kiện đã chuẩn hóa; adapter của CLI/Gradle/Docker chuyển đầu ra và trạng thái về hợp đồng này, không tự đặt cách xoay/xóa file trong từng gói.

Logback cung cấp appender, bộ mã hóa và các thành phần rolling, nhưng cấu hình rolling có sẵn không tự đáp ứng trọn vẹn khoảng 4–20 giờ tính từ lần chạy, hạn mức toàn cục, ngưỡng tối đa 95% và quy tắc lịch theo múi giờ của Inuz. Phần triển khai cần một chính sách xoay/lưu trữ giới hạn trong bộ ghi chung, có kiểm thử thời gian và dung lượng. Không mô tả các yêu cầu này như tính năng đã có chỉ nhờ thêm Logback hoặc đặt `logging.file.name`.

Mỗi file có một tiến trình ghi. Các tiến trình khác dùng run ID và file riêng hoặc gửi sự kiện tới tiến trình sở hữu file, không cùng nối dữ liệu vào một file đang xoay. Khi nhiều tiến trình cùng dùng log root, khóa hệ điều hành bảo vệ bước đặt chỗ dung lượng, cập nhật metadata và thu hồi segment; không khóa chỉ trong bộ nhớ JVM. Ghi nhận chủ sở hữu bằng run ID, PID và thời điểm bắt đầu để không nhầm PID tái sử dụng. Không xóa segment của tiến trình còn hoạt động.

Để hỗ trợ một file dùng chung khi backend và công cụ chạy đồng thời, runtime cung cấp một bộ thu cục bộ dùng chung, không phải dịch vụ mạng bên ngoài. Chọn Unix-domain socket của JDK (`UnixDomainSocketAddress`) trong thư mục runtime được bảo vệ; producer gửi sự kiện có kích thước giới hạn và nhận xác nhận sau khi bộ ghi đã nối/flush. `INUZ_LOG_WRITE_TIMEOUT_MILLIS` giới hạn kết nối và chờ xác nhận. Không có xác nhận thì không được báo sự kiện đã được lưu; không tự mở writer thứ hai cho cùng file.

Socket và metadata thuộc môi trường, chỉ cho danh tính được cấp quyền truy cập; kiểm tra nguồn producer trước khi tin `package` hoặc nhãn. Docker mount đường dẫn socket/log theo descriptor và kiểm tra UID/quyền tương ứng; không mở cổng TCP chỉ để thu log. CLI chuẩn bị/dừng bộ thu qua cùng danh mục runtime, giữ nó hoạt động cho tới khi các producer hoàn tất và hàng đợi đã flush. Khi chưa có Java/collector hoặc cấu hình chưa hợp lệ, chỉ báo lỗi preflight qua stderr. Mất xác nhận có thể dẫn đến thử lại cùng `eventId`; bộ thu phải chống ghi lặp trong cửa sổ retry, không coi kết nối lại là sự kiện mới.

Xác nhận flush không phải cam kết tồn tại sau mất điện; log vận hành không thay nhật ký kiểm toán trong giao dịch cơ sở dữ liệu. Thao tác đóng/đổi segment và metadata phải có quy tắc phục hồi khi dừng giữa chừng và được kiểm thử riêng.

## Một luồng hoặc phân chia theo gói

`INUZ_LOG_ROUTING=single` gom sự kiện vào một luồng logic. `package` tách theo các mã gói trong `INUZ_LOG_PACKAGES`, ví dụ `platform.iam` ánh xạ tới thư mục `platform/iam`, còn `tools.gradle` tới `tools/gradle`. Bộ ánh xạ dùng mã gói đã đăng ký; tên lớp, tenant hoặc dữ liệu người dùng không trở thành tên thư mục. Từ chối danh sách gói trùng hoặc mã gây trùng token ghi đè; sự kiện từ logger chưa ánh xạ đi vào luồng `unclassified` cố định và sinh cảnh báo có giới hạn tần suất.

Một luồng có thể có nhiều segment do xoay theo thời gian hoặc dung lượng. Đặt `INUZ_LOG_MAX_FILES_PER_STREAM=1` nếu chỉ giữ một file vật lý cho mỗi luồng; khi xoay, thay segment cũ đã đóng bằng file mới. Không ghi chèn vào giữa bản ghi cũ. Với nhiều file, hạn mức bao gồm cả file đang ghi và file đã đóng.

## Dung lượng, ngưỡng và ghi đè

| Tùy chọn | Quy tắc |
|---|---|
| `INUZ_LOG_MAX_FILE_BYTES` | Dung lượng cứng của mỗi file, số nguyên ít nhất 1 MiB. |
| `INUZ_LOG_MAX_TOTAL_BYTES` | Ngân sách byte của một luồng, không nhỏ hơn dung lượng file. |
| `INUZ_LOG_ROOT_MAX_BYTES` | Ngân sách toàn cục của mọi luồng trong log root; ghi đè theo gói không được nâng giới hạn này. |
| `INUZ_LOG_MAX_FILES_PER_STREAM` | Số segment được giữ, số nguyên dương; tính cả file hiện hành. |
| `INUZ_LOG_OVERWRITE_THRESHOLD_PERCENT` | Số nguyên từ 1 đến 95, áp dụng cho dung lượng file, ngân sách luồng và ngân sách root. |
| `INUZ_LOG_RETENTION_MODE` | `overwrite_oldest` thu hồi segment cũ đã đóng; `stop` từ chối ghi khi không còn ngân sách. |
| `INUZ_LOG_MAX_EVENT_BYTES` | Giới hạn byte của một sự kiện đã mã hóa, kể cả xuống dòng. Phải vừa cả ngưỡng ghi và phần dung lượng dự phòng nhỏ nhất. |

Với dung lượng cứng `M` và tỷ lệ `P`, ngưỡng bắt đầu xoay hoặc thu hồi là `floor(M × P / 100)`. Kiểm tra trước khi ghi toàn bộ sự kiện; khi kích thước dự kiến chạm hoặc vượt ngưỡng file, đóng file hiện tại và tạo segment mới. File rỗng được nhận sự kiện vừa ngưỡng để tránh lặp xoay vô hạn. Vẫn kiểm tra giới hạn cứng trước mọi lần ghi.

Khi ngân sách luồng hoặc toàn cục chạm ngưỡng, xóa đủ segment đã đóng theo thời điểm kết thúc tăng dần; nếu bằng nhau, dùng run ID rồi số thứ tự segment để có kết quả xác định. Giới hạn số file cũng thu hồi theo thứ tự này. Chính sách luồng chỉ xóa trong luồng đó; chính sách root có thể thu hồi file cũ của các luồng đã đăng ký. Không xóa file đang mở, tệp lạ, liên kết tượng trưng, bản sao lưu, dữ liệu nghiệp vụ hoặc nhật ký kiểm toán. Chỉ tính và xóa những file có metadata quyền sở hữu hợp lệ; tệp lạ chiếm đĩa được báo riêng.

Threshold của root luôn lấy giá trị toàn cục; override theo gói chỉ áp dụng cho file và ngân sách luồng của gói đó. Root budget phải đủ cho ít nhất một file theo giới hạn hiệu lực lớn nhất. Tổng ngân sách tối đa của các luồng có thể lớn hơn root budget, nhưng mọi lần ghi vẫn bị giới hạn bởi root; không cam kết mỗi gói luôn nhận được toàn bộ ngân sách riêng khi các gói cùng ghi.

Khoảng từ ngưỡng đến dung lượng cứng là dự phòng cho một lần ghi hoặc đổi file, không phải phần dành cho producer bỏ qua kiểm tra. Từ chối cấu hình nếu kích thước sự kiện lớn nhất vượt ngưỡng hoặc phần dự phòng nhỏ nhất của các ngân sách hiệu lực. Tính cả file tạm và phần ghi đã đặt chỗ. Lỗi ổ đĩa thật vẫn có thể xảy ra dù ngân sách riêng của Inuz còn trống.

`overwrite_oldest` là cách ghi đè nội dung cũ bằng việc bỏ nguyên segment cũ, giữ cấu trúc từng dòng hợp lệ. Khi chỉ giữ một segment, đóng segment đang ghi trước khi thay; không xóa nội dung của file vẫn còn producer ghi. Nếu không thể thu hồi đủ vì file khác còn hoạt động, hoặc quyền/đĩa không cho phép ghi, áp dụng `INUZ_LOG_FAILURE_ACTION`: `stop` chặn sẵn sàng/công việc mới và dừng an toàn, `stderr` thông báo rõ mất khả năng lưu file rồi chuyển sang stderr. Không tự chuyển fallback khi cấu hình là `stop`.

## Lịch tách file và chuẩn thời gian

| `INUZ_LOG_ROTATION_MODE` | Khoảng thời gian |
|---|---|
| `elapsed_hours` | `INUZ_LOG_ROTATION_HOURS` nhận 4, 8, 12, 16, 20 hoặc 24 giờ kể từ lúc bộ ghi của lần chạy bắt đầu. |
| `elapsed_days` | `INUZ_LOG_ROTATION_DAYS` nhận 1, 3, 5 hoặc 7 ngày kể từ lần chạy; một ngày ở chế độ này bằng đúng 24 giờ. |
| `daily` | Tách tại đầu ngày tiếp theo theo múi giờ đã chọn. |
| `weekly` | Tách vào thứ Hai lúc đầu ngày theo tuần ISO-8601 và múi giờ đã chọn. |
| `monthly` | Tách tại đầu ngày đầu tiên của tháng tiếp theo theo múi giờ đã chọn. |

Hai chế độ elapsed dùng đồng hồ đơn điệu để đo thời lượng, không bị đổi giờ máy làm rút ngắn/kéo dài kỳ. Mốc ban đầu thuộc lần chạy của bộ ghi; khởi động lại tạo run ID mới và mốc elapsed mới. Không mở lại file của lần chạy trước để nối hoặc ghi đè nhầm. Chế độ lịch tính mốc bằng thời gian địa phương: khi khởi động giữa ngày/tuần/tháng, kỳ đầu ngắn tới ranh giới kế tiếp, không chờ trọn 24 giờ/7 ngày/tháng kể từ lần chạy.

`INUZ_LOG_TIME_ZONE_STANDARD=IANA` dùng định danh TZDB như `Asia/Ho_Chi_Minh` hoặc `UTC`; `UTC_OFFSET` dùng `Z` hoặc `+HH:MM`/`-HH:MM`, tối đa ±18:00. `INUZ_LOG_TIME_ZONE` phải hợp chuẩn đã chọn; không lấy locale hoặc múi giờ máy chủ làm giá trị ngầm. Ghi phiên bản TZDB trong thông tin lần chạy. Khi gặp DST, mốc lịch không tồn tại chuyển tới thời điểm hợp lệ đầu tiên, mốc xuất hiện hai lần chọn offset sớm hơn; không xoay hai lần cho cùng một mốc. Ngày lịch có thể dài 23 hoặc 25 giờ.

Mỗi sự kiện ghi thời điểm UTC theo ISO-8601 cùng zone/offset dùng cho việc đặt tên file. Nếu đồng hồ hệ thống lùi trong chế độ lịch, không mở lại kỳ đã đóng; giữ run ID và số segment, báo cảnh báo và tính mốc tương lai kế tiếp. Đổi timezone hoặc lịch có hiệu lực ở lần khởi động tiếp theo, không đổi tên các file cũ.

Kỳ nhận bản ghi được xác định tại bộ ghi, không lấy timestamp tùy ý từ producer để mở lại file cũ. Sự kiện đến muộn giữ thời điểm xảy ra trong `timestamp` và thời điểm nhận trong `observedAt`; cùng quy tắc cho đầu ra công cụ được thu lại.

## Thư mục và tên file

Đường dẫn có dạng `<log-root>/<stream>/<ngày-bắt-đầu-kỳ>/<tên-file>.log`. `stream` là `single` hoặc đường dẫn gói đã ánh xạ. Tên bắt đầu bằng ngày `yyyy-MM-dd`, sau đó mới đến khung giờ nếu dùng chế độ theo giờ; cuối tên là run ID ngẫu nhiên và số segment tăng dần. Run ID và segment ngăn trùng tên giữa các lần chạy, xoay do dung lượng hoặc giờ DST lặp.

| Chế độ | Ví dụ tên file |
|---|---|
| Elapsed 4 giờ | `2026-12-28_080000+0700_a1b2c3d4_000001.log` |
| Daily | `2026-12-28_a1b2c3d4_000001.log` |
| Weekly | `2026-12-28_week-2026-W53_a1b2c3d4_000001.log` |
| Monthly | `2026-12-01_month-2026-12_a1b2c3d4_000001.log` |
| Elapsed 3 ngày | `2026-12-28_days-3_a1b2c3d4_000001.log` |

Ngày ở chế độ lịch là đầu kỳ theo múi giờ, không phải ngày tạo mỗi segment dung lượng. Chế độ elapsed dùng ngày/giờ bắt đầu kỳ thực tế của lần chạy. Ví dụ gói IAM ghi vào `.inuz/logs/platform/iam/2026-12-28/2026-12-28_a1b2c3d4_000001.log`. Không dùng ký tự `:` trong tên file; offset vẫn giữ dấu `+` hoặc `-`.

## Ghi đè tùy chọn theo gói

Các khóa tùy chọn `INUZ_LOG_PACKAGE_<TOKEN>_<SUFFIX>` ghi đè giá trị của luồng gói trong chế độ `package`. `TOKEN` là mã gói viết hoa, đổi dấu chấm thành gạch dưới, ví dụ `platform.iam` thành `PLATFORM_IAM`. Các suffix hợp lệ là `MAX_FILE_BYTES`, `MAX_TOTAL_BYTES`, `MAX_FILES_PER_STREAM`, `OVERWRITE_THRESHOLD_PERCENT`, `ROTATION_MODE`, `ROTATION_HOURS`, `ROTATION_DAYS`, `TIME_ZONE_STANDARD`, `TIME_ZONE`. Khóa bỏ trống không có nghĩa kế thừa: chỉ khóa không khai báo mới kế thừa giá trị toàn cục.

Kiểm tra cấu hình sau khi áp dụng toàn bộ kế thừa. Gói không được đăng ký, token không rõ, threshold vượt 95 hoặc timezone không khớp chuẩn đều là lỗi. Trong chế độ `single`, từ chối các override theo gói thay vì bỏ qua tùy chọn người vận hành đã đặt. Không có override cho root budget, định dạng, mức tối thiểu, kích thước sự kiện hay cách xử lý lỗi; các giá trị đó áp dụng chung.

## Dòng log và nhãn phẳng

Mỗi sự kiện chỉ có một nhãn trong bảng dưới; đối sánh nhãn theo giá trị đầy đủ, không theo tiền tố hoặc quan hệ cha-con. `severity` là trường độc lập có giá trị `INFO`, `WARN`, `ERROR`; `package` là chủ sở hữu sự kiện và dùng cho routing. Nhãn không thay mã lỗi ổn định trong [danh mục chẩn đoán](../reference/diagnostics/INDEX.md).

| Nhãn INFO / WARN / ERROR | Danh mục độc quyền |
|---|---|
| `[INFO]` / `[WARN]` / `[ERR]` | Sự kiện backend và gói nền tảng/nghiệp vụ, không dùng cho công cụ vận hành. |
| `[CLI]` / `[CLI-WARN]` / `[CLI-ERR]` | Phân tích lệnh và điều phối thao tác CLI, không dùng cho kết quả nội bộ Docker/Gradle. |
| `[DOCKER]` / `[DOCKER-WARN]` / `[DOCKER-ERR]` | Thao tác adapter Docker và kết quả container/Compose. |
| `[GRADLE]` / `[GRADLE-WARN]` / `[GRADLE-ERR]` | Tác vụ build/test/đóng gói, loại trừ sự kiện giải quyết dependency. |
| `[GRADLE-DEPENDENCIES]` / `[GRADLE-DEPENDENCIES-WARN]` / `[GRADLE-DEPENDENCIES-ERR]` | Giải quyết, khóa và kiểm tra tính toàn vẹn dependency; không lặp cùng sự kiện dưới nhãn Gradle chung. |
| `[SETTINGS]` / `[SETTINGS-WARN]` / `[SETTINGS-ERR]` | Đọc, kiểm tra và xác định nguồn cấu hình, bất kể được gọi từ backend hay CLI. |
| `[LOGGING]` / `[LOGGING-WARN]` / `[LOGGING-ERR]` | Xoay, thu hồi và lỗi bộ ghi; lỗi không ghi được phải đi qua stderr có giới hạn để tránh tự gọi lặp. |

Ví dụ dòng JSONL có nhãn hiển thị rõ ràng; đây là dữ liệu minh họa, không phải nhật ký của một lần chạy đã thực hiện:

```json
{"timestamp":"2026-12-28T01:00:00Z","tag":"[CLI-ERR]","severity":"ERROR","package":"tools.cli","code":"INUZ-CLI-E0001","eventId":"example-event","runId":"a1b2c3d4","message":"Unknown command.","action":"Run help to list supported commands."}
```

Layout `text` giữ cùng các trường, bắt đầu bằng timestamp rồi nhãn trong ngoặc vuông; message/action được escape, không tạo dòng giả. Mã, tên trường và thông báo nguồn dùng tiếng Anh. Khi có `traceId`, tenant đã xác thực, tên thao tác hoặc thời gian xử lý, ghi trường tương ứng; không ghi mật khẩu, token, khóa, toàn bộ settings, truy vấn chứa dữ liệu nhạy cảm hoặc tham số kết nối có xác thực. Stack trace nằm trong trường đã escape và chịu cùng giới hạn sự kiện; giữ header/mã và đánh dấu `truncated=true` nếu cắt phần message/stack.

CLI ghi sự kiện điều phối, còn adapter ghi kết quả công cụ; không nhân đôi một sự kiện bằng cách vừa bắt stdout đã chuẩn hóa vừa ghi lại chính nó. Đầu ra chưa được chuẩn hóa của công cụ không được tin là chứa nhãn/mã hợp lệ; bộ thu gắn nguồn xác thực và làm sạch dữ liệu trước khi ghi. Không đổi lỗi thành thành công chỉ vì đã ghi được một dòng log.

## Điều kiện kiểm chứng

Kiểm thử với đồng hồ điều khiển được, các trường hợp DST/múi giờ, khởi động lại và đổi ngày/tháng/năm. Bao phủ đủ sáu khoảng giờ, bốn khoảng ngày, lịch ngày/tuần/tháng, rollover do dung lượng trước kỳ, threshold 95 và từ chối 96, một/nhiều file, kế thừa theo gói, root quota, sự kiện quá lớn, ghi đồng thời, file đang mở, liên kết tượng trưng, hết đĩa và thiếu quyền. Kiểm tra dòng JSONL/text, redaction và từng nhãn không bị chồng lấn. Các kiểm tra này là yêu cầu triển khai bộ ghi, không được thay bằng việc kiểm tra template hợp lệ.

Trước khi bộ ghi khởi tạo được, lỗi preflight chỉ có thể báo ra stderr theo cùng mã và nhãn. Khi file logging là điều kiện bắt buộc, không báo ứng dụng đã sẵn sàng trong trạng thái đó. Đối chiếu lỗi với [danh mục cấu hình và logging](../reference/diagnostics/CONFIGURATION_AND_LOGGING.md).

`--dry-run` giữ hợp đồng không thay đổi filesystem: chỉ hiển thị kế hoạch và chẩn đoán qua console, không tạo/ghi file log hay thu hồi segment. Các lệnh chỉ đọc khác có thể ghi metadata vận hành mà không đổi cấu hình, dữ liệu hoặc trạng thái dịch vụ; không ghi lại nội dung được đọc bởi `logs`, tránh vòng lặp khi theo dõi chính file đó.

[Điều hướng tài liệu](../INDEX.md)
