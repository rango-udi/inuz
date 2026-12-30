[Điều hướng tài liệu](../INDEX.md)

# Nhật ký dạng tệp, phân loại và lưu trữ có giới hạn

Backend, CLI, Gradle, quá trình xác định thư viện phụ thuộc và bộ điều khiển Docker ghi sự kiện theo một hợp đồng chung. Nhật ký vận hành được lưu trong tệp; có thể bật thêm đầu ra trên màn hình bằng `INUZ_LOG_CONSOLE_ENABLED`. Nhật ký kiểm toán nghiệp vụ trong cơ sở dữ liệu vẫn tuân thủ [hợp đồng bảo mật](../design/IDENTITY_AND_SECURITY.md), không bị thay bằng nhật ký vận hành hoặc bị xóa theo hạn mức dung lượng nhật ký.

Phạm vi đã triển khai và cách chạy khung hiện tại được ghi tại [hướng dẫn khởi tạo](../development/PROJECT_SETUP.md). Các phần chưa có mã trong hướng dẫn đó vẫn là yêu cầu của hợp đồng, chưa phải chức năng đã hoàn tất.

## Công nghệ và trách nhiệm

Dùng SLF4J 2.0.20 và Logback 1.6.8 do bộ ràng buộc phiên bản thư viện (BOM) của Boot 4.2.1 quản lý cho JVM. Các lớp `java.time`, `ZoneId`, `ZoneOffset` và dữ liệu múi giờ TZDB của JDK xử lý thời gian. Không thêm Log4j2 hoặc thư viện chuyển tiếp tạo vòng lặp. Bộ ghi tệp dùng chung nhận sự kiện đã chuẩn hóa; các thành phần tích hợp CLI, Gradle và Docker chuyển đầu ra cùng trạng thái về hợp đồng này, thay vì mỗi gói tự quy định việc tách và xóa nhật ký.

Logback cung cấp thành phần nhận sự kiện để ghi ra đích (appender), bộ mã hóa và cơ chế chuyển sang tệp mới. Cấu hình có sẵn chưa đáp ứng toàn bộ khoảng 4–20 giờ tính từ lần chạy, hạn mức toàn cục, ngưỡng tối đa 95% và lịch theo múi giờ của Inuz. Bộ ghi chung cần chính sách tách tệp và giới hạn lưu trữ, được kiểm thử về thời gian và dung lượng. Việc thêm Logback hoặc đặt `logging.file.name` không chứng minh đã đáp ứng các yêu cầu đó.

Mỗi tệp chỉ có một tiến trình ghi. Các tiến trình khác dùng định danh lần chạy và tệp riêng, hoặc gửi sự kiện tới tiến trình sở hữu tệp; không cùng nối dữ liệu vào một tệp đang được chuyển sang kỳ mới. Khi nhiều tiến trình cùng sử dụng thư mục nhật ký gốc, khóa của hệ điều hành phải bảo vệ việc dành trước dung lượng, cập nhật thông tin quản lý và xóa tệp cũ. Khóa chỉ trong bộ nhớ JVM không bảo vệ được giữa các tiến trình. Thông tin chủ sở hữu gồm định danh lần chạy, PID và thời điểm bắt đầu để phát hiện PID đã được cấp lại; không xóa tệp của tiến trình còn hoạt động.

Khi backend và công cụ cùng ghi một tệp, các thành phần vận hành cung cấp một bộ thu cục bộ dùng chung. Bộ thu sử dụng Unix-domain socket của JDK (`UnixDomainSocketAddress`) trong thư mục trạng thái vận hành được bảo vệ, không cần dịch vụ thu qua mạng bên ngoài. Thành phần gửi chỉ được gửi sự kiện trong giới hạn kích thước; bộ thu xác nhận sau khi bộ ghi nối đầy đủ sự kiện và đẩy dữ liệu khỏi bộ đệm. `INUZ_LOG_WRITE_TIMEOUT_MILLIS` giới hạn thời gian kết nối và chờ xác nhận. Khi chưa nhận xác nhận, không được báo sự kiện đã được lưu hoặc mở bộ ghi thứ hai cho cùng tệp.

Socket và thông tin quản lý thuộc môi trường đã chọn, chỉ cho danh tính được cấp quyền truy cập. Bộ thu phải xác minh nguồn gửi trước khi tin giá trị `package` hoặc nhãn. Thành phần tích hợp Docker gắn đường dẫn socket và nhật ký theo bản mô tả dịch vụ, kiểm tra mã người dùng (UID) cùng quyền truy cập; không mở cổng TCP chỉ để thu nhật ký.

CLI chuẩn bị và dừng bộ thu qua cùng danh mục thành phần vận hành, giữ bộ thu hoạt động đến khi các bên gửi đã hoàn tất và dữ liệu trong hàng đợi đã được ghi. Nếu chưa có Java hoặc bộ thu, hay cấu hình chưa hợp lệ, lỗi kiểm tra điều kiện ban đầu chỉ được báo qua đầu ra lỗi chuẩn (`stderr`). Khi mất xác nhận, bên gửi có thể gửi lại cùng `eventId`; bộ thu phải chống ghi lặp trong khoảng thời gian cho phép thử lại, không coi một lần kết nối lại là sự kiện mới.

Xác nhận đã đẩy dữ liệu khỏi bộ đệm không bảo đảm dữ liệu tồn tại sau mất điện; nhật ký vận hành không thay nhật ký kiểm toán trong giao dịch cơ sở dữ liệu. Việc đóng hoặc đổi tệp và cập nhật thông tin quản lý phải có quy tắc phục hồi khi bị dừng giữa chừng, cùng kiểm thử cho trường hợp đó.

## Một luồng hoặc phân chia theo gói

`INUZ_LOG_ROUTING=single` gom sự kiện vào một luồng logic. Giá trị `package` chia theo mã gói trong `INUZ_LOG_PACKAGES`: `platform.iam` tương ứng thư mục `platform/iam`, còn `tools.gradle` tương ứng `tools/gradle`. Đường dẫn chỉ được tạo từ mã gói đã đăng ký; không lấy tên lớp, tenant hoặc dữ liệu người dùng làm tên thư mục. Từ chối danh sách có gói trùng hoặc mã gói tạo ra cùng tên biến ghi đè. Sự kiện từ bộ ghi chưa được ánh xạ vào gói đã đăng ký đi vào luồng `unclassified` cố định và sinh cảnh báo có giới hạn tần suất.

Một luồng có thể gồm nhiều tệp do chuyển kỳ theo thời gian hoặc dung lượng. Đặt `INUZ_LOG_MAX_FILES_PER_STREAM=1` nếu chỉ giữ một tệp vật lý cho mỗi luồng; khi chuyển tệp, thay tệp cũ đã đóng bằng tệp mới. Không ghi chèn vào giữa bản ghi cũ. Với nhiều tệp, hạn mức tính cả tệp đang ghi và tệp đã đóng.

## Dung lượng, ngưỡng và ghi đè

| Tùy chọn | Quy tắc |
|---|---|
| `INUZ_LOG_MAX_FILE_BYTES` | Dung lượng tối đa của mỗi tệp, số nguyên ít nhất 1 MiB. |
| `INUZ_LOG_MAX_TOTAL_BYTES` | Hạn mức dung lượng của một luồng, tính bằng byte và không nhỏ hơn dung lượng tối đa của một tệp. |
| `INUZ_LOG_ROOT_MAX_BYTES` | Hạn mức toàn cục của mọi luồng trong thư mục nhật ký gốc; giá trị ghi đè theo gói không được nâng giới hạn này. |
| `INUZ_LOG_MAX_FILES_PER_STREAM` | Số tệp được giữ, số nguyên dương; tính cả tệp đang ghi. |
| `INUZ_LOG_OVERWRITE_THRESHOLD_PERCENT` | Số nguyên từ 1 đến 95; áp dụng cho dung lượng một tệp, hạn mức một luồng và hạn mức toàn cục. |
| `INUZ_LOG_RETENTION_MODE` | `overwrite_oldest` xóa tệp cũ đã đóng để giải phóng dung lượng; `stop` từ chối ghi khi không còn dung lượng được phép sử dụng. |
| `INUZ_LOG_MAX_EVENT_BYTES` | Giới hạn byte của một sự kiện đã mã hóa, kể cả xuống dòng; số nguyên từ 1 đến 2147483647. Phải vừa cả ngưỡng ghi và phần dung lượng dự phòng nhỏ nhất. |

Với dung lượng tối đa `M` và tỷ lệ `P`, ngưỡng bắt đầu tách hoặc xóa tệp cũ là `floor(M × P / 100)`. Bộ ghi kiểm tra trước khi ghi toàn bộ sự kiện. Nếu kích thước dự kiến chạm hoặc vượt ngưỡng của tệp, nó đóng tệp hiện tại và tạo tệp mới. Tệp rỗng được nhận sự kiện có kích thước vừa bằng ngưỡng để tránh liên tục tạo tệp mới mà không ghi được. Giới hạn dung lượng tối đa vẫn phải được kiểm tra trước mọi lần ghi.

Khi hạn mức dung lượng của luồng hoặc toàn cục chạm ngưỡng, xóa đủ tệp đã đóng theo thứ tự thời điểm kết thúc tăng dần. Nếu thời điểm bằng nhau, dùng định danh lần chạy rồi số thứ tự tệp để quyết định nhất quán. Giới hạn số tệp cũng dùng thứ tự xóa này. Chính sách của luồng chỉ xóa trong luồng đó; chính sách toàn cục có thể xóa tệp cũ của các luồng đã đăng ký. Không xóa tệp đang mở, tệp lạ, liên kết tượng trưng, bản sao lưu, dữ liệu nghiệp vụ hoặc nhật ký kiểm toán. Chỉ tính và xóa tệp có thông tin quyền sở hữu hợp lệ; tệp lạ chiếm đĩa phải được báo riêng.

Ngưỡng của thư mục nhật ký gốc luôn lấy từ cấu hình toàn cục. Giá trị ghi đè theo gói chỉ áp dụng cho tệp và hạn mức dung lượng của luồng gói đó. Hạn mức toàn cục phải đủ cho ít nhất một tệp theo giới hạn hiệu lực lớn nhất. Tổng hạn mức tối đa của các luồng có thể lớn hơn hạn mức toàn cục, nhưng mỗi lần ghi vẫn phải tuân thủ giới hạn toàn cục. Vì vậy, khi nhiều gói cùng ghi, mỗi gói không được bảo đảm luôn có đủ toàn bộ dung lượng tối đa được cấu hình riêng.

Khoảng từ ngưỡng bắt đầu chuyển tệp đến dung lượng tối đa dành cho một lần ghi hoặc đổi tệp, không cho phép bên gửi bỏ qua kiểm tra. Từ chối cấu hình nếu kích thước sự kiện lớn nhất vượt ngưỡng hoặc phần dự phòng nhỏ nhất của các hạn mức hiệu lực. Phải tính cả tệp tạm và dung lượng đã dành trước cho việc ghi. Đĩa vẫn có thể hết chỗ dù Inuz chưa sử dụng hết hạn mức riêng.

`overwrite_oldest` bỏ nguyên tệp cũ để ghi nội dung mới, giữ cấu trúc từng dòng hợp lệ. Khi chỉ giữ một tệp, đóng tệp đang ghi trước khi thay; không xóa nội dung của tệp mà thành phần khác vẫn đang ghi. Nếu không thể giải phóng đủ dung lượng vì tệp khác còn hoạt động hoặc vì lỗi quyền truy cập, ổ đĩa, áp dụng `INUZ_LOG_FAILURE_ACTION`: `stop` khiến ứng dụng không được xác nhận sẵn sàng, chặn công việc mới và dừng an toàn; `stderr` thông báo rõ việc không còn lưu được nhật ký ra tệp rồi chuyển sang đầu ra lỗi chuẩn. Không tự chuyển cách xử lý khi cấu hình là `stop`.

## Lịch tách tệp và chuẩn thời gian

| `INUZ_LOG_ROTATION_MODE` | Khoảng thời gian |
|---|---|
| `elapsed_hours` | `INUZ_LOG_ROTATION_HOURS` nhận 4, 8, 12, 16, 20 hoặc 24 giờ kể từ lúc bộ ghi của lần chạy bắt đầu. |
| `elapsed_days` | `INUZ_LOG_ROTATION_DAYS` nhận 1, 3, 5 hoặc 7 ngày kể từ lần chạy; một ngày ở chế độ này bằng đúng 24 giờ. |
| `daily` | Tách tại đầu ngày tiếp theo theo múi giờ đã chọn. |
| `weekly` | Tách vào thứ Hai lúc đầu ngày theo tuần ISO-8601 và múi giờ đã chọn. |
| `monthly` | Tách tại đầu ngày đầu tiên của tháng tiếp theo theo múi giờ đã chọn. |

Hai chế độ tính khoảng thời gian từ lần chạy (`elapsed_hours`, `elapsed_days`) dùng đồng hồ đơn điệu để đo thời lượng, nên việc chỉnh giờ máy không làm kỳ ngắn hoặc dài hơn. Mốc ban đầu thuộc lần chạy của bộ ghi; khởi động lại tạo định danh lần chạy và mốc thời gian mới. Không mở tệp của lần chạy trước để nối hoặc ghi đè nhầm. Với lịch ngày, tuần hoặc tháng, mốc được tính theo thời gian địa phương: khởi động giữa kỳ thì kỳ đầu chỉ kéo dài tới ranh giới kế tiếp, không chờ đủ 24 giờ, 7 ngày hoặc một tháng kể từ lần chạy.

`INUZ_LOG_TIME_ZONE_STANDARD=IANA` dùng định danh trong dữ liệu múi giờ TZDB như `Asia/Ho_Chi_Minh` hoặc `UTC`; `UTC_OFFSET` dùng `Z` hoặc độ lệch UTC dạng `+HH:MM`, `-HH:MM`, tối đa ±18:00. `INUZ_LOG_TIME_ZONE` phải đúng chuẩn đã chọn, không tự lấy thiết lập ngôn ngữ hoặc múi giờ của máy chủ. Ghi phiên bản TZDB trong thông tin lần chạy. Khi chuyển giờ mùa hè (DST), mốc không tồn tại được chuyển tới thời điểm hợp lệ đầu tiên; mốc xuất hiện hai lần lấy độ lệch tương ứng lần sớm hơn. Không chuyển tệp hai lần cho cùng mốc. Một ngày lịch có thể dài 23 hoặc 25 giờ.

Mỗi sự kiện ghi thời điểm UTC theo ISO-8601 cùng múi giờ và độ lệch UTC dùng để đặt tên tệp. Nếu đồng hồ hệ thống lùi khi dùng lịch địa phương, không mở lại kỳ đã đóng: giữ định danh lần chạy và số thứ tự tệp, báo cảnh báo rồi tính mốc tương lai kế tiếp. Thay đổi múi giờ hoặc lịch có hiệu lực ở lần khởi động tiếp theo, không đổi tên tệp cũ.

Bộ ghi xác định kỳ nhận bản ghi, không dùng thời điểm tùy ý do bên gửi cung cấp để mở lại tệp cũ. Sự kiện đến muộn giữ thời điểm xảy ra trong `timestamp` và thời điểm nhận trong `observedAt`; cùng quy tắc được áp dụng khi thu đầu ra công cụ.

## Thư mục và tên tệp

Đường dẫn có dạng `<log-root>/<stream>/<ngày-bắt-đầu-kỳ>/<tên-file>.log`. `stream` là `single` hoặc đường dẫn gói đã ánh xạ. Tên bắt đầu bằng ngày `yyyy-MM-dd`, tiếp theo là khung giờ nếu dùng chế độ theo giờ, rồi định danh lần chạy ngẫu nhiên và số thứ tự tệp tăng dần. Hai phần cuối ngăn trùng tên giữa các lần chạy, khi tách do dung lượng hoặc khi giờ DST lặp lại.

| Chế độ | Ví dụ tên tệp |
|---|---|
| Khoảng 4 giờ từ lần chạy | `2026-12-28_080000+0700_a1b2c3d4_000001.log` |
| Theo ngày | `2026-12-28_a1b2c3d4_000001.log` |
| Theo tuần | `2026-12-28_week-2026-W53_a1b2c3d4_000001.log` |
| Theo tháng | `2026-12-01_month-2026-12_a1b2c3d4_000001.log` |
| Khoảng 3 ngày từ lần chạy | `2026-12-28_days-3_a1b2c3d4_000001.log` |

Ngày trong chế độ lịch là ngày đầu kỳ theo múi giờ, không phải ngày tạo mỗi tệp khi tách do dung lượng. Chế độ tính khoảng từ lần chạy sử dụng ngày và giờ bắt đầu kỳ thực tế. Ví dụ gói IAM ghi vào `.inuz/logs/platform/iam/2026-12-28/2026-12-28_a1b2c3d4_000001.log`. Không dùng ký tự `:` trong tên tệp; độ lệch UTC vẫn giữ dấu `+` hoặc `-`.

## Ghi đè tùy chọn theo gói

Các khóa tùy chọn `INUZ_LOG_PACKAGE_<TOKEN>_<SUFFIX>` ghi đè giá trị của luồng gói trong chế độ `package`. `TOKEN` là mã gói viết hoa và đổi dấu chấm thành gạch dưới, ví dụ `platform.iam` thành `PLATFORM_IAM`. Các hậu tố hợp lệ là `MAX_FILE_BYTES`, `MAX_TOTAL_BYTES`, `MAX_FILES_PER_STREAM`, `OVERWRITE_THRESHOLD_PERCENT`, `ROTATION_MODE`, `ROTATION_HOURS`, `ROTATION_DAYS`, `TIME_ZONE_STANDARD`, `TIME_ZONE`. Chỉ khóa không khai báo mới kế thừa giá trị toàn cục; khai báo khóa với giá trị rỗng không có nghĩa là kế thừa.

Kiểm tra cấu hình sau khi áp dụng toàn bộ giá trị kế thừa. Gói chưa đăng ký, tên biến ghi đè không xác định, ngưỡng vượt 95 hoặc múi giờ không khớp chuẩn đều là lỗi. Chế độ `single` phải từ chối giá trị ghi đè theo gói, không bỏ qua tùy chọn đã đặt. Hạn mức toàn cục, định dạng, mức tối thiểu, kích thước sự kiện và cách xử lý lỗi dùng giá trị chung, không có ghi đè theo gói.

## Dòng nhật ký và nhãn phẳng

Mỗi sự kiện chỉ có một nhãn trong bảng dưới. Đối sánh giá trị đầy đủ của nhãn, không dùng tiền tố hoặc quan hệ cha-con. `severity` là trường độc lập nhận `INFO`, `WARN`, `ERROR`; `package` xác định gói sở hữu sự kiện và luồng nhật ký nhận sự kiện. Nhãn không thay mã lỗi ổn định trong [danh mục chẩn đoán](../reference/diagnostics/INDEX.md).

| Nhãn INFO / WARN / ERROR | Danh mục độc quyền |
|---|---|
| `[INFO]` / `[WARN]` / `[ERR]` | Sự kiện backend, module nền tảng và nghiệp vụ; không dùng cho công cụ vận hành. |
| `[CLI]` / `[CLI-WARN]` / `[CLI-ERR]` | Phân tích lệnh và điều phối CLI; không dùng cho kết quả nội bộ Docker hoặc Gradle. |
| `[DOCKER]` / `[DOCKER-WARN]` / `[DOCKER-ERR]` | Thao tác bộ điều khiển Docker và kết quả container, Compose. |
| `[GRADLE]` / `[GRADLE-WARN]` / `[GRADLE-ERR]` | Tác vụ biên dịch, kiểm thử và đóng gói; không gồm sự kiện xác định thư viện phụ thuộc. |
| `[GRADLE-DEPENDENCIES]` / `[GRADLE-DEPENDENCIES-WARN]` / `[GRADLE-DEPENDENCIES-ERR]` | Xác định, khóa phiên bản và kiểm tra toàn vẹn thư viện phụ thuộc; không ghi cùng sự kiện lần nữa dưới nhãn Gradle chung. |
| `[SETTINGS]` / `[SETTINGS-WARN]` / `[SETTINGS-ERR]` | Đọc, kiểm tra và xác định nguồn cấu hình, bất kể được gọi từ backend hay CLI. |
| `[LOGGING]` / `[LOGGING-WARN]` / `[LOGGING-ERR]` | Chuyển tệp, xóa tệp cũ và lỗi bộ ghi; lỗi không ghi được phải báo qua stderr với giới hạn tần suất để tránh tự gọi lặp. |

Ví dụ dòng JSONL có nhãn hiển thị rõ ràng; đây là dữ liệu minh họa, không phải nhật ký của một lần chạy đã thực hiện:

```json
{"timestamp":"2026-12-28T01:00:00Z","tag":"[CLI-ERR]","severity":"ERROR","package":"tools.cli","code":"INUZ-CLI-E0001","eventId":"example-event","runId":"a1b2c3d4","message":"Unknown command.","action":"Run help to list supported commands."}
```

Định dạng `text` giữ cùng các trường, bắt đầu bằng thời điểm rồi nhãn trong ngoặc vuông. Nội dung message và action được mã hóa ký tự đặc biệt để không tạo dòng giả. Mã, tên trường và thông báo nguồn dùng tiếng Anh. Khi có `traceId`, tenant đã xác thực, tên thao tác hoặc thời gian xử lý, ghi trường tương ứng. Không ghi mật khẩu, token, khóa, toàn bộ cấu hình, truy vấn chứa dữ liệu nhạy cảm hoặc tham số kết nối có xác thực. Chuỗi lời gọi hàm được ghi trong một trường đã mã hóa ký tự đặc biệt và chịu cùng giới hạn sự kiện; giữ các trường nhận diện cùng mã lỗi, đánh dấu `truncated=true` nếu cắt thông báo hoặc chuỗi lời gọi.

CLI ghi sự kiện điều phối, còn thành phần tích hợp ghi kết quả công cụ. Không nhân đôi một sự kiện bằng cách vừa thu đầu ra chuẩn (`stdout`) đã chuẩn hóa vừa ghi lại chính nó. Đầu ra chưa được chuẩn hóa không phải nguồn nhãn hoặc mã lỗi đáng tin cậy; bộ thu phải gắn nguồn đã xác thực và làm sạch dữ liệu trước khi ghi. Việc ghi được một dòng nhật ký không thay đổi kết quả thất bại của thao tác.

## Điều kiện kiểm chứng

Kiểm thử bằng đồng hồ có thể điều khiển để xác nhận thời gian, múi giờ, DST, khởi động lại và chuyển ngày, tháng, năm. Cần kiểm tra:

- Đủ sáu khoảng giờ, bốn khoảng ngày và lịch ngày, tuần, tháng; tách do dung lượng trước khi hết kỳ.
- Ngưỡng 95 và từ chối 96; giữ một hoặc nhiều tệp, kế thừa theo gói và hạn mức dung lượng toàn cục.
- Sự kiện quá lớn, ghi đồng thời, tệp đang mở, liên kết tượng trưng, hết đĩa và thiếu quyền.
- Định dạng JSONL và text, che dữ liệu nhạy cảm và phân loại không chồng lấn giữa các nhãn.

Đây là điều kiện kiểm chứng bộ ghi đã triển khai; việc tệp mẫu hợp lệ không thay thế các phép kiểm tra này.

Trước khi khởi tạo được bộ ghi, lỗi kiểm tra điều kiện ban đầu chỉ có thể báo qua stderr với cùng mã và nhãn. Nếu lưu nhật ký ra tệp là điều kiện bắt buộc, ứng dụng không được báo sẵn sàng khi bộ ghi chưa hoạt động. Đối chiếu lỗi với [danh mục cấu hình và ghi nhật ký](../reference/diagnostics/CONFIGURATION_AND_LOGGING.md).

`--dry-run` không thay đổi hệ thống tệp: chỉ trình bày kế hoạch và chẩn đoán trên màn hình, không tạo hoặc ghi nhật ký hay xóa tệp cũ. Các lệnh chỉ đọc khác có thể ghi thông tin vận hành mà không đổi cấu hình, dữ liệu hoặc trạng thái dịch vụ. Không ghi lại nội dung được đọc bởi `logs` để tránh vòng lặp khi theo dõi chính tệp đó.

[Điều hướng tài liệu](../INDEX.md)
