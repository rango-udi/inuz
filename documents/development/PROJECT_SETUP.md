[Điều hướng tài liệu](../INDEX.md)

# Khởi tạo và chạy khung dự án

Khung hiện tại gồm ứng dụng Spring Boot mẫu, bộ đọc tệp cấu hình, CLI và cách chạy ứng dụng trực tiếp bằng Java trên máy với PostgreSQL bên ngoài. Đây là bước xây dựng nền tảng, chưa hoàn thành luồng xác thực, phân quyền và cô lập dữ liệu giữa các tổ chức sử dụng hệ thống (tenant) của [MVP](../design/FOUNDATION_MVP.md). Mọi yêu cầu bên ngoài tới GraphQL đang bị từ chối; chỉ các địa chỉ kiểm tra khả năng phục vụ được mở. Dự án vẫn [chưa hỗ trợ bảo mật hoặc tiếp nhận báo cáo lỗ hổng](../../SECURITY.md).

## Công cụ và cấu trúc

Cần Bash trên Linux và bộ JDK 21, bao gồm chương trình chạy Java và trình biên dịch. Đặt `JAVA_HOME` tới thư mục của bộ JDK này để `java` và `javac` sử dụng cùng một bản cài đặt. Sử dụng [Gradle Wrapper](../../gradlew) của dự án để biên dịch, kiểm thử và đóng gói. Lần chạy đầu cần kết nối mạng để tải Gradle và các thư viện chưa có trên máy. Kotlin chỉ dùng để khai báo cấu hình Gradle; mã ứng dụng và các công cụ vận hành dùng Java.

| Vị trí | Trách nhiệm hiện có |
|---|---|
| `build-logic/` | Plugin chứa quy ước chung về Java 21, kiểm thử JUnit, JaCoCo, tên tệp phân phối, bộ ràng buộc phiên bản thư viện (BOM) và khóa phiên bản phụ thuộc. |
| `gradle/` | Danh mục phiên bản thư viện, Wrapper có mã kiểm tra và tệp kiểm tra SHA-256 của thư viện cùng thông tin mô tả. |
| `platform/core/` | Giao diện mã lỗi và ngoại lệ đi qua ranh giới module bằng mã ổn định. |
| `platform/graphql/` | Cấu hình scalar DateTime/BigDecimal và giới hạn độ sâu/độ phức tạp truy vấn. |
| `app/sample/` | Ứng dụng ghép module, chuyển giá trị cấu hình sang Spring, kết nối JDBC/JPA, kiểm tra khả năng phục vụ và kiểm soát truy cập để giữ API đóng. |
| `tools/runtime/` | Bộ đọc cấu hình dùng chung, CLI, danh mục dịch vụ, quản lý tiến trình Java chạy trực tiếp và bộ thu, ghi nhật ký cục bộ. |
| `tools/launcher/` | Chương trình khởi chạy dùng JDK để CLI hoạt động trước khi có JAR; kết quả biên dịch được giữ trong bộ nhớ, kể cả khi xem trước thao tác. |
| `feature/` | Hướng dẫn thêm chức năng; chưa khai báo dự án nghiệp vụ trống. |
| `tools/testing/native_smoke.py` | Tập lệnh cấp PostgreSQL thử nghiệm qua Docker để kiểm tra ứng dụng chạy trực tiếp; CLI không cần Python hoặc Docker để hoạt động. |

Mỗi dự án Gradle được khai báo phải có tệp cấu hình xây dựng. Ứng dụng chỉ đưa những gói đã có mã vào danh sách nhận diện của Modulith; bổ sung `els.inuz.feature` khi có module chức năng. Giữ phép kiểm tra các module được khai báo phải có lớp để phát hiện cấu hình nhận diện không khớp mã nguồn.

## Tạo cấu hình, biên dịch và đóng gói

Từ thư mục gốc của bản mã nguồn:

```sh
./inuz help
./inuz version
./inuz bootstrap --env --dry-run
./inuz bootstrap --env
./inuz config validate
./gradlew test :app:sample:bootJar
```

`bootstrap --env` và `env generate` tạo `inuz.settings` từ [tệp mẫu](../../inuz.settings.template) nếu chưa có; tệp mới có quyền `0600` và thao tác lặp giữ nguyên nội dung. CLI dùng JDK để đọc cấu hình như dữ liệu, không thực thi bằng `source` hoặc `eval`. Chương trình khởi chạy biên dịch mã của bộ điều khiển trong bộ nhớ ở mỗi lần gọi, nên lệnh cần thực hiện thêm bước biên dịch này. Với `--dry-run`, CLI chỉ trình bày kế hoạch, không tạo tệp cấu hình, thư mục trạng thái vận hành hoặc nhật ký.

Quá trình đóng gói tạo `app/sample/build/libs/inuz-app-sample.jar`. Có thể dùng `./inuz bootstrap --build` hoặc `./inuz rebuild --app` để gọi Wrapper và kiểm tra tệp đầu ra. Các lệnh này không cần mật khẩu cơ sở dữ liệu và không khởi chạy dịch vụ. `version.properties` quản lý phiên bản mã phát triển `0.1.0.0`; đây chưa phải bản phát hành. Phiên bản bản ghi cập nhật được quản lý riêng.

Một lần thực thi chỉ chọn một tệp cấu hình. Ví dụ `./inuz --settings /path/to/inuz.settings --profile dev config validate` đọc tệp đó và kiểm tra môi trường khớp `dev`. Đường dẫn tương đối, kể cả đường dẫn JAR, được tính từ thư mục chứa tệp cấu hình. Nếu đặt tệp này ngoài bản mã nguồn, chỉnh `INUZ_APP_JAR` tới tệp JAR thực tế; không tính đường dẫn đó từ gốc mã nguồn.

## Chuẩn bị PostgreSQL và chạy ứng dụng trực tiếp

Chuẩn bị PostgreSQL theo bộ phiên bản đã chọn và cấu hình cổng tiếp nhận kết nối trong `inuz.settings`. CLI hiện sử dụng cơ sở dữ liệu bên ngoài với `INUZ_DB_MANAGED=false`, không tạo, dừng hoặc xóa cơ sở dữ liệu đó. Tài khoản ứng dụng phải được cấp riêng, không có quyền `SUPERUSER` hoặc `BYPASSRLS`, không sở hữu bảng dữ liệu ứng dụng và không là thành viên của tài khoản dùng để thay đổi cấu trúc cơ sở dữ liệu. Tài khoản thực hiện thay đổi cấu trúc phải tồn tại riêng, kể cả khi chưa cho phép đăng nhập hoặc chưa có thay đổi cần áp dụng.

Cấp mật khẩu qua một nguồn: `INUZ_DB_PASSWORD` trong tệp cấu hình được bảo vệ hoặc `INUZ_DB_PASSWORD_FILE` trỏ tới tệp riêng chỉ chủ sở hữu được đọc và ghi. Kiểm tra TLS theo `INUZ_DB_SSL_MODE` và chứng thư nếu dùng `verify-full`. Chỉ chọn `disable` cho cơ sở dữ liệu phát triển hoặc kiểm thử biệt lập. Tệp mẫu không chứa mật khẩu dùng được và không sinh khóa JWT.

Giữ `INUZ_DB_MIGRATE_ON_START=false`. Khung đã khai báo Flyway và module PostgreSQL nhưng chưa hỗ trợ điều phối thay đổi cấu trúc cơ sở dữ liệu; bật cờ hiện khiến thao tác khởi động bị từ chối. Hibernate đặt `ddl-auto=none`, không tự tạo schema hoặc bảng. API nghiệp vụ tiếp tục đóng vì chưa có xác thực, cấp token và cô lập tenant; các tùy chọn JWT, mật khẩu người dùng và tenant chưa kích hoạt những chức năng này.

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

`validate --env` kiểm tra định dạng và giá trị cấu hình; `validate --all` kiểm tra thêm JDK, JAR, bí mật, chứng thư được khai báo và cổng tiếp nhận kết nối. Kết quả đó chưa xác nhận cơ sở dữ liệu sẵn sàng. `start --wait` chỉ đạt khi đúng tiến trình trả kết quả kiểm tra khả năng phục vụ hợp lệ, truy vấn PostgreSQL và phép ghi nhật ký đạt. `start` không có `--wait` chỉ xác nhận đã tạo tiến trình, không phải đã sẵn sàng phục vụ. `status` phân biệt `STOPPED`, `RUNNING_NOT_READY` và `READY`.

CLI lưu PID, thời điểm bắt đầu, dự án, định danh lần chạy và mã kiểm tra SHA-256 của JAR. Ứng dụng chạy từ bản sao JAR trong thư mục trạng thái vận hành được bảo vệ để việc biên dịch lại không thay tệp của tiến trình đang chạy. CLI xác minh danh tính trước khi dừng, không gửi tín hiệu cho PID không khớp và không dừng cưỡng bức khi hết thời gian chờ. `down --app` bỏ thông tin trạng thái cùng bản sao JAR đã dừng, giữ tệp cấu hình, nhật ký, dữ liệu và bản sao lưu.

## Ghi nhật ký và giới hạn triển khai

Một bộ thu cục bộ nhận sự kiện từ CLI và Logback qua Unix-domain socket, kiểm tra chủ sở hữu kết nối và xác nhận sau khi bộ ghi hoàn tất. Bộ ghi giữ khóa độc quyền thư mục nhật ký gốc, ghi JSONL hoặc text, tách tệp theo dung lượng hoặc thời gian và xóa tệp cũ đã đóng theo chính sách. Các gói sử dụng cùng bộ ghi và hạn mức dung lượng toàn cục. Xem [hợp đồng ghi nhật ký](../operations/LOGGING.md) về từng tùy chọn và nhãn.

Để nhận diện sự kiện được gửi lại, bộ thu lưu tối đa 4.096 mã sự kiện gần nhất và loại những mã đã được lưu quá 5 phút. Mã đã bị loại không còn được dùng để phát hiện ghi lặp. Logback không lưu chuỗi lời gọi hàm thô; thông báo được che những bí mật đã cấu hình và thông tin xác thực nhận diện được trước khi ghi. Thành phần ghi vẫn phải loại dữ liệu cá nhân và nội dung yêu cầu nhạy cảm, không dựa vào việc che dữ liệu để ghi toàn bộ yêu cầu. Chỉ dùng tên gói đã đăng ký để tạo đường dẫn. CLI `logs` hiện đọc các tệp nhật ký thuộc quyền quản lý, lọc nhãn hoặc gói và lấy số dòng cuối; chưa có `--follow` hoặc `--since`.

Đợt xây dựng khung đã kiểm tra các khoảng thời gian tính từ lần chạy và lịch theo địa phương, chuyển giờ mùa hè (DST), giữ một tệp, giới hạn byte, từ chối bộ ghi trùng, cắt sự kiện, socket thật và nhiều thành phần gửi sự kiện. Chưa nghiệm thu toàn bộ tổ hợp của hợp đồng ghi nhật ký, nhất là mất điện, phục hồi thông tin quản lý đang ghi, hết đĩa hoặc lỗi quyền truy cập thực tế, mọi trường hợp xóa tệp cũ giữa nhiều luồng và ánh xạ sự kiện nội bộ Gradle cùng quá trình giải quyết thư viện. Biên dịch thành công hoặc tạo được một tệp JSONL chưa chứng minh đã đáp ứng mọi điều kiện đó.

| Chức năng | Trạng thái hiện tại |
|---|---|
| `help`, `manual`, `version`, `docs` | Tra cứu không cần dịch vụ; `docs` in đường dẫn để mở thủ công. |
| `env`, `config`, `validate --env` | Đọc và kiểm tra toàn bộ định dạng cấu hình; một số tùy chọn vẫn chưa có module áp dụng khi chạy. |
| Khởi tạo, xây dựng, điều khiển tiến trình Java trực tiếp, `status`, `health`, `ps` | Có thể chạy ứng dụng mẫu; `ps` hiện in PID, thời điểm và trạng thái. Chưa có lệnh điều phối riêng cho cơ sở dữ liệu. |
| `INUZ_DOCKER_ENABLED=true` hoặc `--docker` ở thao tác vận hành | Báo `INUZ-DOCKER-E0001` vì chưa có bộ điều khiển, image hay cấu hình Compose. Không tự chuyển sang chạy trực tiếp. Việc tạo và kiểm tra cú pháp tệp cấu hình vẫn được phép. |
| JWT, đăng nhập, làm mới token, quyền, tenant, lưu sự kiện nghiệp vụ | Chưa triển khai; API vẫn đóng. Danh mục phiên bản đã ghi thư viện theo bộ nền tảng để module sử dụng khi thực hiện. |
| Giới hạn GraphQL | Có kiểu scalar, giới hạn độ sâu và độ phức tạp; kích thước trang, thời gian chờ và giới hạn byte chưa được nghiệm thu qua HTTP vì API đang đóng. |
| `db`, `backup`, `restore`, `update`, `clean`, `destroy` | Chưa triển khai, trả lỗi không hỗ trợ; không báo thành công hoặc thực hiện tác động dữ liệu. |

## Kiểm thử và cập nhật thư viện phụ thuộc

`./gradlew test :app:sample:bootJar` chạy kiểm thử JUnit, xác minh ranh giới Modulith và ArchUnit, rồi đóng gói JAR có thể khởi chạy. Các tệp khóa phiên bản ghi tập thư viện và quan hệ phụ thuộc đã được Gradle xác định. `gradle/verification-metadata.xml` ghi SHA-256 của các tệp thư viện cùng thông tin mô tả tải từ nguồn đã chọn. Wrapper khóa mã kiểm tra bản phân phối; không tắt kiểm tra hoặc đổi mã chỉ để bỏ qua lỗi.

Khi chủ động thay thư viện phụ thuộc, rà danh mục phiên bản, BOM và quan hệ giữa các thư viện rồi chạy:

```sh
./gradlew resolveAllDependencies --write-locks --write-verification-metadata sha256
./gradlew test :app:sample:bootJar
```

Đọc phần thay đổi của tệp khóa phiên bản và mã kiểm tra trước khi commit. Khi tạo thông tin kiểm tra ban đầu hoặc kiểm tra độ đầy đủ, dùng `GRADLE_USER_HOME` trỏ tới bộ nhớ đệm riêng có dữ liệu phân giải mới và cùng cấu hình nguồn tải, TLS được tin cậy. Bộ nhớ đệm cũ có thể bỏ qua việc tải một số tệp BOM cha hoặc `.module`, khiến thông tin kiểm tra chưa đủ cho bản sao mã nguồn khác. Không xóa bộ nhớ đệm của môi trường đang sử dụng hoặc tự chấp nhận mã mới khi chưa đối chiếu nguồn.

Thông tin kiểm tra ban đầu xác nhận tính nhất quán với các tệp đã tải từ Maven Central qua TLS; nó không chứng minh toàn bộ thư viện không có lỗ hổng, đã được kiểm toán giấy phép hoặc có nhà cung cấp ký xác nhận. GitHub Actions thực hiện biên dịch và kiểm thử bằng JDK 21; từng action được cố định bằng mã commit. Tra tình trạng lần chạy trên PR.

Để chạy môi trường thử nghiệm tích hợp, cần Python 3 tiêu chuẩn và Docker tại socket cục bộ, ngoài JDK 21 và JAR đã đóng gói:

```sh
python3 tools/testing/native_smoke.py
python3 tools/testing/native_smoke.py --separate-management
```

Tập lệnh tạo PostgreSQL biệt lập theo image và mã digest đã khóa, tài khoản hạn chế quyền, cổng tạm và tệp cấu hình riêng; không dùng cấu hình hoặc dữ liệu thực tế của bản mã nguồn. Ứng dụng chạy trực tiếp trên máy, còn Docker bị loại khỏi `PATH` của CLI. Các bước kiểm tra gồm xác nhận sẵn sàng, API đóng, khởi động lặp, giữ cấu hình, nhật ký dùng chung, mất kết nối cơ sở dữ liệu và dừng đúng tiến trình. Docker chỉ cấp môi trường kiểm thử, không phải bộ điều khiển của Inuz. Tập lệnh dọn môi trường thử nghiệm khi kết thúc; nếu không xác minh được việc dừng tiến trình, nó giữ thông tin trạng thái để xử lý thay vì xóa mất căn cứ quyền sở hữu.

[Điều hướng tài liệu](../INDEX.md)
