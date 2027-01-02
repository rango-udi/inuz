[Điều hướng tài liệu](../INDEX.md)

# Khởi tạo và chạy khung dự án

Khung kết hợp ứng dụng mẫu, CLI, cấu hình tập trung, nhật ký dạng tệp và phần lõi platform. Luồng kiểm chứng đi từ đăng nhập, xác định tenant và quyền đến dữ liệu mẫu trong PostgreSQL rồi trả kết quả GraphQL. Đối chiếu [phạm vi MVP](../design/FOUNDATION_MVP.md), [cách sử dụng platform](PLATFORM_GUIDE.md) và kết quả theo thời điểm trong [bản cập nhật](../records/updates/INDEX.md). Dự án vẫn [chưa hỗ trợ bảo mật hoặc tiếp nhận báo cáo lỗ hổng](../../SECURITY.md).

## Công cụ và cấu trúc

Cần Bash trên Linux và bộ JDK 21, bao gồm chương trình chạy Java và trình biên dịch. Đặt `JAVA_HOME` tới bộ JDK để `java` và `javac` sử dụng cùng bản cài đặt. Sử dụng [Gradle Wrapper](../../gradlew) để biên dịch, kiểm thử và đóng gói. Lần chạy đầu cần tải Gradle và những thư viện chưa có trên máy. Kotlin dùng cho cấu hình Gradle; mã chương trình dùng Java.

| Vị trí | Trách nhiệm |
|---|---|
| `build-logic/` | Quy ước Java, kiểm thử, JaCoCo, tên tệp phân phối, bộ ràng buộc phiên bản thư viện (BOM) và khóa phiên bản phụ thuộc. |
| `gradle/` | Danh mục phiên bản, Wrapper và mã SHA-256 kiểm tra thư viện cùng thông tin mô tả. |
| `platform/core/` | Mã lỗi, thông báo, dữ liệu nền và giao diện ghi kiểm toán. |
| `platform/tenancy/` | Ngữ cảnh và giao dịch tenant, tích hợp Hibernate và PostgreSQL RLS. |
| `platform/iam/` | Tài khoản, mật khẩu, JWT, thành viên và quyền. |
| `platform/graphql/` | Kiểu dữ liệu, thông báo lỗi và giới hạn GraphQL. |
| `platform/settings/` | Khóa, mặc định và giá trị cấu hình ứng dụng theo tenant; quản trị qua GraphQL. |
| `platform/notification/` | Hộp thư theo tenant và người nhận, giao thông báo một lần theo sự kiện và xác nhận đã đọc; xem [hướng dẫn sử dụng](NOTIFICATION_GUIDE.md). |
| `feature/sample/` | Chức năng mẫu có quyền sở hữu, phân trang, phiên bản, xóa mềm và sự kiện. |
| `app/sample/` | Ghép module, đọc cấu hình từ `inuz.settings`, kiểm tra khả năng phục vụ và tiếp nhận sự kiện. |
| `tools/runtime/`, `tools/launcher/` | CLI, đọc cấu hình, tiến trình chạy trực tiếp và bộ thu, ghi nhật ký dùng chung; khởi chạy CLI bằng JDK trước khi có JAR. |
| `tools/testing/` | Môi trường PostgreSQL thử nghiệm, khóa tạm và các kiểm tra tích hợp. |

Chỉ khai báo dự án Gradle có mã hoặc cấu hình cần xây dựng. Các dự án cùng tên cuối, như `app/sample` và `feature/sample`, có nhóm định danh Gradle riêng và tên JAR chứa cả nhóm lẫn tên module. Không tạo dự án trống để khớp danh mục mở rộng.

## Tạo cấu hình, biên dịch và đóng gói

Từ thư mục gốc của bản mã nguồn:

```sh
./inuz help
./inuz bootstrap --env
./inuz config validate
./gradlew test :app:sample:bootJar
```

`bootstrap --env` và `env generate` chỉ tạo `inuz.settings` từ [tệp mẫu](../../inuz.settings.template) khi chưa có, với quyền `0600`. Thao tác lặp giữ nguyên nội dung. CLI đọc cấu hình như dữ liệu, không thực thi bằng `source` hoặc `eval`. Chương trình khởi chạy biên dịch công cụ trong bộ nhớ; `--dry-run` không tạo cấu hình, trạng thái vận hành hoặc nhật ký.

Đóng gói tạo `app/sample/build/libs/inuz-app-sample.jar`. Có thể dùng `./inuz bootstrap --build` hoặc `./inuz rebuild --app` để gọi Wrapper. Biên dịch không cần cơ sở dữ liệu hay khóa JWT. `version.properties` quản lý phiên bản mã phát triển; phiên bản này chưa là bản phát hành và được quản lý độc lập với bản ghi cập nhật.

Mỗi lần thực thi chọn một tệp cấu hình. `./inuz --settings /path/to/inuz.settings --profile dev config validate` đọc tệp đã chọn và kiểm tra môi trường khớp `dev`. Đường dẫn trong tệp được tính từ thư mục chứa tệp đó; nếu đặt ngoài bản mã nguồn, sửa `INUZ_APP_JAR` tới JAR thực tế.

Tệp mẫu mới không ghi đè cấu hình đã có. Bổ sung các khóa mới còn thiếu vào cấu hình đang dùng, gồm `INUZ_IAM_REGISTRATION_ENABLED=false`; xem chú thích tệp mẫu và [quy tắc cấu hình](../operations/SETTINGS.md).

## Chuẩn bị PostgreSQL, khóa và chủ tenant

Chuẩn bị PostgreSQL theo [bộ phiên bản đã chọn](../design/FOUNDATION_MVP.md) và cổng trong cấu hình. `INUZ_DB_MANAGED=false` dùng cơ sở dữ liệu bên ngoài; CLI không tạo, dừng hoặc xóa dịch vụ đó. Tài khoản ứng dụng không có quyền `SUPERUSER`, `BYPASSRLS`, sở hữu bảng hoặc trở thành tài khoản migration. Tài khoản migration được cấp riêng và có quyền tạo schema `inuz` trong đúng cơ sở dữ liệu.

Mỗi mật khẩu được cấp trực tiếp trong tệp cấu hình bảo vệ hoặc từ tệp bí mật tương ứng, không đồng thời dùng cả hai. Cấu hình TLS bằng `INUZ_DB_SSL_MODE` và chứng thư nếu dùng `verify-full`; chỉ dùng `disable` cho môi trường phát triển hoặc kiểm thử biệt lập. Giữ `INUZ_DB_MIGRATE_ON_START=false`; Hibernate chỉ kiểm tra cấu trúc.

Cấp cặp khóa RSA tối thiểu 2048 bit bằng công cụ quản lý khóa phù hợp. `INUZ_JWT_PRIVATE_KEY_FILE` trỏ tới khóa riêng PKCS8 dạng PEM; `INUZ_JWT_PUBLIC_KEY_FILE` trỏ tới khóa công khai SPKI dạng PEM. Hai tệp chỉ cho chủ sở hữu đọc hoặc ghi, không đi qua liên kết tượng trưng. Máy chủ kiểm tra cặp khóa phù hợp, không tự tạo hoặc thay khóa khi khởi động.

Sau khi đã cấp cấu hình và tệp mật khẩu riêng cho chủ tenant:

```sh
./inuz db migrate --dry-run
./inuz db migrate
./inuz iam bootstrap --tenant local --username local-owner --password-file /private/owner-password
./inuz validate --all
./inuz start --app --wait
./inuz status --app
./inuz health --app
./inuz ps --running
./inuz logs --app --tail 20
./inuz stop --app
```

`db migrate` chỉ hỗ trợ cài đặt đầu hoặc chạy lại khi toàn bộ migration đã được áp dụng. Nếu DB đã có lịch sử áp dụng nhưng còn migration chờ, lệnh từ chối; việc nâng DB đang có dữ liệu cần quy trình sao lưu và cập nhật riêng. `iam bootstrap` tạo chủ tenant trong tiến trình không mở HTTP và dùng tài khoản migration. Cả hai yêu cầu ứng dụng thuộc quyền quản lý đã dừng. Các bước, quyền và giao diện HTTP được giải thích tại [hướng dẫn platform](PLATFORM_GUIDE.md).

`validate --env` kiểm tra cú pháp, kiểu và quan hệ cấu hình. `validate --all` kiểm tra thêm JDK, JAR, tệp khóa, bí mật, chứng thư và cổng; chưa xác nhận cơ sở dữ liệu hoặc chữ ký hoạt động. `start --wait` chỉ đạt khi đúng tiến trình trả kết quả sẵn sàng, phép truy vấn PostgreSQL và ghi tệp đạt. Khởi chạy không có `--wait` chỉ xác nhận đã tạo tiến trình. `status` phân biệt `STOPPED`, `RUNNING_NOT_READY`, `READY`.

CLI lưu PID, thời điểm bắt đầu, dự án, định danh lần chạy và mã kiểm tra JAR. Tiến trình ứng dụng và thao tác cơ sở dữ liệu dùng bản sao JAR được kiểm tra để việc đóng gói lại không thay mã đang chạy. Mã kiểm tra cấu hình được chuyển tới tiến trình con để phát hiện tệp đổi giữa các bước. Thao tác cơ sở dữ liệu cũng lưu định danh tiến trình trong `operation.process`; `ps --all` giúp kiểm tra khi chưa biết thao tác đã kết thúc hay chưa. Không thay vòng đời ứng dụng khi thao tác này còn hoạt động. Dừng hoặc gỡ chỉ tác động tới tiến trình đã xác minh; `down --app` giữ cấu hình, nhật ký, dữ liệu và bản sao lưu.

## Nhật ký và phạm vi vận hành

CLI và backend dùng một bộ thu cục bộ qua Unix-domain socket, một bộ ghi và hạn mức chung. Bộ thu kiểm tra chủ sở hữu, xác nhận sau ghi và nhận diện sự kiện gửi lại bằng tối đa 4.096 mã gần nhất, loại mã quá 5 phút. Mã đã bị loại không còn được dùng để phát hiện ghi lặp. Cấu hình byte, lịch tách tệp, múi giờ và nhãn theo [hợp đồng ghi nhật ký](../operations/LOGGING.md).

Ứng dụng kiểm tra khả năng lưu tệp trước khi nhận công việc. Chính sách `stop` từ chối công việc mới và dừng an toàn khi không ghi được; `stderr` cho phép chuyển sang ghi ở đầu ra lỗi chuẩn theo lựa chọn của người vận hành. Không ghi toàn bộ yêu cầu, mật khẩu, token hoặc chuỗi lời gọi hàm thô. Nhật ký kiểm toán trong cơ sở dữ liệu có quy tắc riêng, không bị xóa theo hạn mức tệp.

| Phạm vi | Cách xử lý |
|---|---|
| Cấu hình, xây dựng, vòng đời chạy trực tiếp, quan sát, IAM và dữ liệu mẫu | Có thao tác và kiểm thử tương ứng; không suy rộng sang chức năng sản phẩm chưa được chọn. |
| Docker hoặc `INUZ_DB_MANAGED=true` | Từ chối khi chưa có bộ điều khiển; không tự chọn chế độ khác. |
| Migration nâng cấp, sao lưu, phục hồi, xóa tài nguyên, cập nhật tệp phân phối | Chưa cung cấp quy trình vận hành; thao tác chưa hỗ trợ trả lỗi. |
| Theo dõi nhật ký bằng `--follow` hoặc lọc bằng `--since` | Chưa triển khai. |
| Tích hợp sự kiện nội bộ Gradle và quá trình chọn thư viện vào bộ thu | Chưa hoàn tất; mã thoát của tác vụ vẫn được kiểm tra. |
| Mất điện khi đang ghi thông tin quản lý nhật ký, mọi tổ hợp hạn mức hoặc lỗi đĩa thực tế | Tiếp tục cần nghiệm thu theo hợp đồng; các phép thử hiện có không thay toàn bộ ma trận này. |
| Nhiều máy, OIDC bên ngoài, lưu tệp, email hoặc nghiệp vụ sản phẩm | Bổ sung theo nhu cầu và điều kiện trong tài liệu thiết kế. |

## Kiểm thử và cập nhật thư viện

`./gradlew test :app:sample:bootJar` chạy kiểm thử, kiểm tra Modulith và ArchUnit rồi đóng gói. Các phép thử cố ý vi phạm xác nhận công cụ phát hiện sai ranh giới. Tệp khóa phiên bản giữ tập phụ thuộc; `gradle/verification-metadata.xml` giữ mã SHA-256 của thư viện và thông tin mô tả. Không đổi mã kỳ vọng để bỏ qua lỗi.

Khi thay thư viện có chủ đích:

```sh
./gradlew resolveAllDependencies --write-locks --write-verification-metadata sha256
./gradlew test :app:sample:bootJar
```

Rà danh mục, BOM, quan hệ phụ thuộc, phần thay đổi của tệp khóa và mã kiểm tra. Dùng bộ nhớ đệm riêng có dữ liệu phân giải mới khi kiểm tra độ đầy đủ; bộ nhớ đệm cũ có thể bỏ qua một số BOM cha hoặc tệp `.module`. Không xóa bộ nhớ đệm đang được môi trường khác dùng. Mã kiểm tra xác nhận tính nhất quán với nguồn tải qua TLS, không thay kiểm toán giấy phép hoặc lỗ hổng.

Kiểm thử tích hợp cần Python 3, Docker tại socket cục bộ, JDK 21 và JAR đã đóng gói:

```sh
python3 tools/testing/native_smoke.py
python3 tools/testing/native_smoke.py --separate-management --single-tenant
```

Tập lệnh tạo PostgreSQL biệt lập theo image và mã digest đã khóa, tài khoản hạn chế, khóa tạm và cấu hình riêng; Docker bị loại khỏi `PATH` của CLI. Kiểm tra gồm migration, IAM, quyền, ORM và RLS, giao dịch, sự kiện, cấu hình tenant, hộp thư thông báo, giới hạn, nhật ký và vòng đời. Môi trường thử không dùng cấu hình hoặc dữ liệu thực của bản mã nguồn. Chỉ dọn trạng thái sau khi xác minh tiến trình đã dừng; `--keep-failed` giữ tệp thử nghiệm riêng khi cần chẩn đoán. Các khóa do `TestKeys.java` tạo chỉ dùng cho môi trường thử.

[Điều hướng tài liệu](../INDEX.md)
