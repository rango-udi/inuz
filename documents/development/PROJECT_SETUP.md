[Điều hướng tài liệu](../INDEX.md)

# Khởi tạo và chạy khung dự án

Khung hiện tại gồm ứng dụng Spring Boot mẫu, bộ đọc settings, CLI và đường chạy native với PostgreSQL bên ngoài. Đây là bước xây dựng nền tảng, chưa hoàn thành luồng xác thực, phân quyền và cô lập tenant của [MVP](../design/FOUNDATION_MVP.md). Mọi yêu cầu bên ngoài tới GraphQL đang bị từ chối; chỉ các địa chỉ kiểm tra sức khỏe được mở. Dự án vẫn [chưa hỗ trợ bảo mật hoặc tiếp nhận báo cáo lỗ hổng](../../SECURITY.md).

## Công cụ và cấu trúc

Cần Bash trên Linux, một JDK 21 đầy đủ và kết nối tới nguồn dependency khi tải lần đầu. Chọn JDK bằng `JAVA_HOME`; `java` và `javac` phải thuộc cùng bộ JDK. Chạy build qua [Gradle Wrapper](../../gradlew), không dựa vào Gradle cài toàn máy. Kotlin chỉ dùng để khai báo build; mã ứng dụng và runtime dùng Java.

| Vị trí | Trách nhiệm hiện có |
|---|---|
| `build-logic/` | Convention plugin cho Java 21, kiểm thử JUnit, JaCoCo, tên artifact, BOM và dependency locking. |
| `gradle/` | Version catalog, Wrapper có checksum và metadata kiểm tra SHA-256 của dependency. |
| `platform/core/` | Giao diện mã lỗi và ngoại lệ đi qua ranh giới module bằng mã ổn định. |
| `platform/graphql/` | Cấu hình scalar DateTime/BigDecimal và giới hạn độ sâu/độ phức tạp truy vấn. |
| `app/sample/` | Ứng dụng ghép module, ánh xạ settings vào Spring, kết nối JDBC/JPA, health và lớp bảo vệ đóng API. |
| `tools/runtime/` | Bộ đọc settings dùng chung, CLI, danh mục dịch vụ, tiến trình native và bộ thu/ghi log cục bộ. |
| `tools/launcher/` | Cầu nối JDK để CLI hoạt động trước khi có JAR và không ghi kết quả biên dịch khi xem trước. |
| `feature/` | Hướng dẫn thêm chức năng; chưa khai báo project nghiệp vụ trống. |
| `tools/testing/native_smoke.py` | Kiểm tra native trên một PostgreSQL thử nghiệm được cấp riêng bằng Docker; không phải dependency để chạy CLI. |

Mỗi project Gradle được khai báo phải có tệp build. Ứng dụng chỉ khai báo gói nền tảng thực sự đã có khi nhận diện Modulith; bổ sung `els.inuz.feature` khi có module chức năng. Không đưa gói chưa có lớp vào danh sách nhận diện để rồi tắt điều kiện kiểm tra module rỗng.

## Tạo cấu hình và build

Từ gốc checkout:

```sh
./inuz help
./inuz version
./inuz bootstrap --env --dry-run
./inuz bootstrap --env
./inuz config validate
./gradlew test :app:sample:bootJar
```

`bootstrap --env` và `env generate` tạo `inuz.settings` từ [template](../../inuz.settings.template) khi chưa có. Tệp mới có quyền `0600`; thao tác lặp giữ nguyên nội dung. CLI dùng JDK để đọc dữ liệu, không `source` hoặc `eval`. `--dry-run` biên dịch bộ điều khiển trong bộ nhớ và không tạo settings, runtime hoặc log. CLI có thể chậm hơn bản đã đóng gói vì cầu nối nguồn biên dịch runtime ở mỗi lần gọi.

Build sinh `app/sample/build/libs/inuz-app-sample.jar`. Có thể dùng `./inuz bootstrap --build` hoặc `./inuz rebuild --app` để gọi Wrapper và kiểm tra đầu ra. Các lệnh build không cần mật khẩu DB và không khởi chạy dịch vụ. `version.properties` quản lý phiên bản mã phát triển `0.1.0.0`; đây chưa phải bản phát hành. Phiên bản bản ghi cập nhật được quản lý riêng.

Một lần chạy chỉ chọn một settings. Ví dụ `./inuz --settings /path/to/inuz.settings --profile dev config validate` đọc tệp đó và kiểm tra môi trường khớp `dev`. Đường dẫn tương đối, kể cả JAR, được tính từ thư mục chứa settings. Nếu đặt settings ngoài checkout, chỉnh `INUZ_APP_JAR` tới artifact thực tế; không giả định nó vẫn tương đối với gốc mã nguồn.

## Chuẩn bị PostgreSQL và khởi chạy native

Cấp một PostgreSQL theo bộ phiên bản đã chọn, lắng nghe trên cổng được khai báo trong settings. CLI hiện sử dụng DB bên ngoài với `INUZ_DB_MANAGED=false`; không tạo, dừng hoặc xóa DB đó. Tài khoản ứng dụng phải là role riêng, không phải superuser, không có `BYPASSRLS`, không sở hữu bảng người dùng và không là thành viên role migration. Role migration được khai báo phải tồn tại riêng, kể cả khi chưa cho phép đăng nhập hoặc chưa có migration.

Cấp mật khẩu qua một nguồn: `INUZ_DB_PASSWORD` trong settings được bảo vệ hoặc `INUZ_DB_PASSWORD_FILE` trỏ tới tệp riêng chỉ chủ sở hữu được đọc/ghi. Kiểm tra TLS theo `INUZ_DB_SSL_MODE` và chứng thư nếu dùng `verify-full`. Chỉ chọn `disable` cho DB dev/kiểm thử biệt lập. Template không chứa mật khẩu dùng được và không sinh khóa JWT.

Giữ `INUZ_DB_MIGRATE_ON_START=false`. Khung đã khai báo Flyway và module PostgreSQL nhưng chưa hỗ trợ điều phối migration; bật cờ hiện làm startup bị từ chối. Hibernate đặt `ddl-auto=none`, không tự tạo schema hoặc bảng. Việc chưa có xác thực/token và tenant đồng nghĩa chưa được mở API nghiệp vụ; các tùy chọn JWT, mật khẩu người dùng và tenant chưa kích hoạt những chức năng này.

Sau khi cấp cấu hình:

```sh
./inuz validate --env
./inuz validate --all
./inuz start --app --wait
./inuz status --app
./inuz health --app
./inuz ps --running
./inuz logs --label '[CLI]' --tail 20
./inuz stop --app
```

`validate --env` kiểm tra schema và giá trị; `validate --all` kiểm tra thêm JDK, artifact, bí mật, chứng thư được khai báo và cổng listener. Kết quả này chưa xác nhận DB sẵn sàng. `start --wait` chỉ đạt khi tiến trình đúng danh tính trả health hợp lệ, phép truy vấn PostgreSQL và phép ghi log đạt. `start` không có `--wait` chỉ xác nhận đã tạo tiến trình, không phải đã sẵn sàng phục vụ. `status` phân biệt `STOPPED`, `RUNNING_NOT_READY` và `READY`.

CLI lưu PID, thời điểm bắt đầu, project, định danh lần chạy và SHA-256 của JAR. Ứng dụng chạy từ bản sao artifact trong thư mục runtime được bảo vệ để build lại không thay JAR của tiến trình đang chạy. CLI xác minh danh tính trước khi dừng, không gửi tín hiệu cho PID không khớp và không dừng cưỡng bức khi hết thời gian chờ. `down --app` bỏ trạng thái và bản sao JAR đã dừng, giữ settings, log, dữ liệu và backup.

## Logging và giới hạn triển khai

Một collector cục bộ nhận sự kiện từ CLI và Logback qua Unix-domain socket, kiểm tra chủ sở hữu kết nối và xác nhận sau khi bộ ghi hoàn tất. Writer giữ khóa độc quyền log root, ghi JSONL hoặc text, xoay theo byte/thời gian và thu hồi segment cũ đã đóng theo chính sách. Các gói dùng chung writer và ngân sách root; không tạo logger riêng cho mỗi công cụ. Xem [hợp đồng logging](../operations/LOGGING.md) về từng tùy chọn và nhãn.

Bộ thu chống ghi lặp trong tối đa 5 phút và tối đa 4.096 event ID gần nhất; sự kiện cũ hơn giới hạn đó không còn thuộc cửa sổ thử lại. Logback không lưu stack trace thô; nội dung thông báo được che bí mật đã cấu hình và mẫu thông tin xác thực trước khi ghi. Không xem việc che dữ liệu là cho phép ghi toàn bộ request hoặc dữ liệu cá nhân. Chỉ dùng tên gói đã đăng ký để tạo đường dẫn. CLI `logs` hiện đọc các segment thuộc quyền quản lý, lọc nhãn/gói và lấy số dòng cuối; chưa có `--follow` hoặc `--since`.

Đợt này đã có kiểm tra lịch elapsed/lịch địa phương, DST, một file, giới hạn byte, writer trùng, cắt sự kiện, socket thật và nhiều producer. Chưa nghiệm thu toàn bộ tổ hợp của hợp đồng logging, nhất là mất điện, phục hồi metadata đang ghi, hết đĩa/quyền thực tế, toàn bộ trường hợp thu hồi giữa các luồng và ánh xạ sự kiện nội bộ Gradle/dependency. Không coi build hoặc một file JSONL là bằng chứng hoàn thành mọi điều kiện đó.

| Chức năng | Trạng thái hiện tại |
|---|---|
| `help`, `manual`, `version`, `docs` | Tra cứu không cần dịch vụ; `docs` in đường dẫn để mở thủ công. |
| `env`, `config`, `validate --env` | Đọc và kiểm tra toàn bộ schema; không đồng nghĩa mọi tùy chọn đã có module tiêu thụ. |
| Bootstrap/build, vòng đời native, `status`, `health`, `ps` | Có đường chạy ứng dụng mẫu; `ps` hiện in PID, thời điểm và trạng thái. Phạm vi DB riêng chưa có lệnh điều phối. |
| `INUZ_DOCKER_ENABLED=true` hoặc `--docker` ở thao tác vận hành | Báo `INUZ-DOCKER-E0001`; chưa có adapter, image hay Compose. Không tự chuyển về native. Tạo/kiểm tra cú pháp settings vẫn được phép. |
| JWT, đăng nhập, làm mới token, quyền, tenant, lưu sự kiện nghiệp vụ | Chưa triển khai; API vẫn đóng. Catalog đã ghi thư viện theo bộ nền tảng để module sử dụng khi thực hiện. |
| Giới hạn GraphQL | Có scalar, độ sâu và độ phức tạp; page size, timeout và giới hạn byte chưa được nghiệm thu trong HTTP vì API đang đóng. |
| `db`, `backup`, `restore`, `update`, `clean`, `destroy` | Chưa triển khai, trả lỗi không hỗ trợ; không báo thành công hoặc thực hiện tác động dữ liệu. |

## Kiểm thử và cập nhật dependency

`./gradlew test :app:sample:bootJar` chạy kiểm thử JUnit, xác minh ranh giới Modulith/ArchUnit và đóng gói executable JAR. Các lockfile ghi graph đã giải quyết; `gradle/verification-metadata.xml` ghi SHA-256 artifact/metadata tải từ nguồn đã chọn. Wrapper khóa checksum bản phân phối; không tắt kiểm tra hoặc đổi checksum chỉ để bỏ qua lỗi.

Khi chủ động thay dependency, rà version catalog/BOM và graph rồi chạy:

```sh
./gradlew resolveAllDependencies --write-locks --write-verification-metadata sha256
./gradlew test :app:sample:bootJar
```

Đọc phần thay đổi của lockfile và checksum trước khi commit. Khi tạo metadata ban đầu hoặc kiểm tra độ đầy đủ, dùng `GRADLE_USER_HOME` trỏ tới cache riêng có metadata phân giải mới và cùng cấu hình registry/TLS được tin cậy; cache cũ có thể bỏ qua việc tải một số tệp BOM cha hoặc `.module`, làm metadata chưa đủ cho checkout khác. Không xóa cache của môi trường đang sử dụng hoặc tự chấp nhận checksum mới khi chưa đối chiếu nguồn. Metadata khởi tạo xác nhận tính nhất quán với artifact đã tải từ Maven Central qua TLS; nó không chứng minh mọi dependency không có lỗ hổng, đã được kiểm toán giấy phép hoặc có nhà cung cấp ký xác nhận. GitHub Actions chạy build/test với JDK 21, action được khóa commit; tình trạng lần chạy phải xem trên PR.

Để chạy fixture tích hợp riêng, cần Python 3 tiêu chuẩn và Docker tại socket cục bộ, ngoài JDK 21 và JAR đã build:

```sh
python3 tools/testing/native_smoke.py
python3 tools/testing/native_smoke.py --separate-management
```

Script tạo PostgreSQL biệt lập theo image/digest đã khóa, role hạn chế, cổng tạm và settings riêng; không dùng settings hoặc dữ liệu thật của checkout. Nó chạy ứng dụng trực tiếp trên máy với Docker bị loại khỏi `PATH` của CLI, kiểm tra sẵn sàng, API đóng, khởi động lặp, giữ settings, log dùng chung, mất DB và dừng đúng tiến trình. Docker chỉ cấp fixture kiểm thử, không phải adapter của Inuz. Script dọn fixture sau kiểm tra; nếu không xác minh được dừng tiến trình, giữ trạng thái riêng để xử lý thay vì xóa mất căn cứ quyền sở hữu.

[Điều hướng tài liệu](../INDEX.md)
