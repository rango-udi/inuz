[Điều hướng tài liệu](../INDEX.md)

# Bộ công nghệ cho nền tảng MVP

Tài liệu xác định bộ công nghệ cần dùng để xây khung ứng dụng và lõi nền tảng trong [kế hoạch xây dựng](../records/plans/INDEX.md). Phạm vi gồm một ứng dụng, một chức năng mẫu, GraphQL, xác thực, phân quyền và dữ liệu được cô lập theo tenant. Đây là cơ sở lựa chọn dependency khi triển khai; danh mục mở rộng trong [công nghệ và thư viện](TECHNOLOGY_STACK.md) không phải danh sách phải cài đặt cho MVP.

Khung mã ban đầu và phạm vi kiểm chứng hiện có được nêu tại [hướng dẫn khởi tạo](../development/PROJECT_SETUP.md); việc dựng được khung không đồng nghĩa đã đạt các điều kiện MVP dưới đây.

## Mục tiêu và điều kiện hoàn thành

MVP nền tảng phải chứng minh một yêu cầu đi từ xác thực người dùng, xác định tenant và kiểm tra quyền đến truy vấn hoặc thay đổi dữ liệu, rồi trả kết quả GraphQL theo ngôn ngữ đã chọn. Cùng luồng đó phải từ chối dữ liệu sai, thiếu tenant, sai quyền và truy cập chéo tenant. Khởi chạy thành công hoặc biên dịch được chưa đáp ứng điều kiện này.

| Mục tiêu | Thành phần lựa chọn | Bằng chứng cần có khi triển khai |
|---|---|---|
| Xây dựng và ghép module có thể lặp lại | Java, Gradle Wrapper, Kotlin DSL, version catalog, Spring Boot và Spring Modulith | Một ứng dụng mẫu nạp đúng module; kiểm tra Modulith và ArchUnit bắt được trường hợp cố tình vi phạm phụ thuộc. |
| API có hợp đồng xác định | Spring MVC, Spring for GraphQL, Bean Validation và extended scalars | Kiểm thử truy vấn, mutation, lỗi đầu vào, lỗi nghiệp vụ, phân trang ổn định và giới hạn truy vấn. |
| Dữ liệu toàn vẹn và cô lập | PostgreSQL, Spring Data JPA, Hibernate, HikariCP và Flyway | Kiểm thử hai tenant với ORM và SQL, khóa ngoại trong cùng tenant, ràng buộc duy nhất, khóa lạc quan, xóa mềm và tái sử dụng kết nối. |
| Danh tính và quyền được kiểm tra ở máy chủ | Spring Security, OAuth2 Resource Server, JOSE, bcrypt, Passay và Bucket4j | Đăng nhập, cấp và xác minh token, thay token làm mới sau mỗi lần dùng, thu hồi, kiểm tra quyền theo tài nguyên và giới hạn tốc độ. |
| Thông báo giữ đúng ngôn ngữ và mã lỗi | Spring MessageSource và tài nguyên properties cục bộ | Nguồn tiếng Anh, bản dịch tiếng Việt, ngôn ngữ không hỗ trợ, tham số và mã lỗi không đổi khi đổi ngôn ngữ. |
| Sự kiện giữa module không mất do lỗi giao dịch | Spring Modulith với event publication registry trên JPA | Lưu dữ liệu và trạng thái công bố trong cùng giao dịch; kiểm thử hủy giao dịch, xử lý lại, chống trùng và thiết lập tenant ở thành phần nhận. |
| Có thể vận hành và kiểm chứng | Settings tập trung, Logback/SLF4J, Actuator, bộ điều khiển native/Docker và Testcontainers | Cổng được khai báo, trạng thái sẵn sàng thực tế, tài khoản cơ sở dữ liệu hạn chế và kiểm thử trên PostgreSQL thật. |

Phạm vi này tương ứng khung và lõi nền tảng, chưa phải MVP thương mại điện tử hay nhà hàng. Việc chọn sản phẩm đầu tiên, nghiệp vụ thanh toán, email, kho tệp và giao diện người dùng thuộc quyết định sản phẩm tiếp theo. Không bổ sung dịch vụ chỉ để khớp danh mục module.

## Nền tảng và phiên bản lựa chọn

| Thành phần | Lựa chọn | Căn cứ và cách quản lý |
|---|---|---|
| Ngôn ngữ ứng dụng | Java 21 LTS | Khóa mức ngôn ngữ bằng toolchain 21; cập nhật bản vá JDK từ nhà phân phối đang được sử dụng trước khi triển khai. Kotlin chỉ dùng cho cấu hình Gradle. |
| Công cụ xây dựng | Gradle 9.9.4 | Dùng Wrapper và kiểm tra SHA-256 của bản phân phối theo [checksum phát hành Gradle](https://services.gradle.org/distributions/gradle-9.9.4-bin.zip.sha256). Không phụ thuộc Gradle được cài sẵn trên máy. |
| Khung ứng dụng | Spring Boot 4.2.1 | Plugin và BOM cùng phiên bản. [Yêu cầu hệ thống tại tag 4.2.1](https://github.com/spring-projects/spring-boot/blob/v4.2.1/documentation/spring-boot-docs/src/docs/antora/modules/ROOT/pages/system-requirements.adoc) chấp nhận Java 21 và Gradle 9.x. |
| Quản lý module | Spring Modulith 2.2.0 | Nhập `spring-modulith-bom`; [POM của core 2.2.0](https://repo.maven.apache.org/maven2/org/springframework/modulith/spring-modulith-core/2.2.0/spring-modulith-core-2.2.0.pom) sử dụng dòng Boot 4.2 và Framework 7.1. |
| Cơ sở dữ liệu | PostgreSQL 18.7 | Một cơ sở dữ liệu cho dữ liệu nghiệp vụ và trạng thái sự kiện. Image lựa chọn là `postgres:18.7-bookworm`; khóa digest khi khai báo môi trường và kiểm thử. Không dùng H2 để nghiệm thu RLS. |
| Điều khiển dịch vụ | Native trước, adapter Docker Engine/Compose v2 dùng chung khi bật | Chọn bằng `INUZ_DOCKER_ENABLED` trong [settings](../operations/SETTINGS.md); giai đoạn đầu không cần Docker để chạy native. Dùng [một điểm tích hợp dịch vụ](../operations/RUNTIME_MODES.md), chưa cần Kubernetes. |
| Giao diện dòng lệnh | Bash trên Linux/POSIX, một điểm gọi `./inuz` | Triển khai theo từng đợt của [hợp đồng CLI](../operations/CLI_CONTRACT.md); không tạo đồng thời bản PowerShell hoặc framework CLI riêng. |

Chọn các phiên bản trên làm một bộ thống nhất. Không trộn starter Boot 3 với Boot 4, Spring Framework 6 với 7 hoặc tùy ý nâng riêng Hibernate và Jackson ngoài BOM. Các phiên bản là lựa chọn triển khai; kết quả kiểm chứng theo thời điểm được lưu tại [bản cập nhật lựa chọn công nghệ](../records/updates/0.1.9.0_28122026_foundation-mvp-stack.md).

## Thư viện và nơi sử dụng

Các artifact không ghi phiên bản trong bảng lấy phiên bản từ [BOM Spring Boot 4.2.1](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/4.2.1/spring-boot-dependencies-4.2.1.pom) hoặc [BOM Spring Modulith 2.2.0](https://repo.maven.apache.org/maven2/org/springframework/modulith/spring-modulith-bom/2.2.0/spring-modulith-bom-2.2.0.pom). Khai báo tại module sử dụng, không đưa toàn bộ thư viện vào `platform/core`.

| Nhóm | Artifact hoặc API | Phạm vi sử dụng |
|---|---|---|
| Tiếp nhận yêu cầu | `org.springframework.boot:spring-boot-starter-webmvc`, `spring-boot-starter-graphql`, `spring-boot-starter-validation` | Ứng dụng và adapter GraphQL; chọn Spring MVC với JDBC đồng bộ, không dựng thêm WebFlux/R2DBC. Các starter cùng group `org.springframework.boot`. |
| Dữ liệu | `org.springframework.boot:spring-boot-starter-data-jpa`, `org.postgresql:postgresql` | Adapter lưu trữ; Hibernate và HikariCP do starter/BOM quản lý. `@TenantId` không thay PostgreSQL RLS hoặc kiểm tra quyền nghiệp vụ. |
| Migration | `org.springframework.boot:spring-boot-starter-flyway`, `org.flywaydb:flyway-database-postgresql` | Khai báo đủ module hỗ trợ PostgreSQL; tài khoản áp dụng migration tách khỏi tài khoản xử lý yêu cầu. |
| Module và sự kiện | `org.springframework.modulith:spring-modulith-starter-core`, `spring-modulith-starter-jpa` | Kiểm tra ranh giới và lưu trạng thái công bố sự kiện. Hai starter cùng group `org.springframework.modulith`; chỉ cần starter JPA khi luồng đã dùng sự kiện cần lưu. |
| Xác thực | `org.springframework.boot:spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server` | `platform/iam` dùng khả năng JOSE của Spring Security để ký và xác minh JWT; không thêm JJWT cho cùng công việc. Hai starter cùng group `org.springframework.boot`. |
| Mật khẩu và giới hạn tốc độ | `org.passay:passay:2.0.0`, `com.bucket4j:bucket4j_jdk17-core:8.24.0`, `BCryptPasswordEncoder` | Kiểm tra chính sách mật khẩu và giới hạn đăng nhập/yêu cầu tại một máy. Đổi sang nhiều máy phải xác định nơi lưu hạn mức dùng chung. |
| JSON và scalar | `tools.jackson.databind.json.JsonMapper`, `com.graphql-java:graphql-java-extended-scalars:24.1` | JSON ứng dụng dùng Jackson 3; DateTime và Decimal theo hợp đồng. Kiểm tra scalar với phiên bản GraphQL Java do Boot quản lý, không suy ra từ số phiên bản extended scalars. |
| Ánh xạ dữ liệu | `org.mapstruct:mapstruct:1.7.0`, `org.mapstruct:mapstruct-processor:1.7.0` | Adapter chuyển input/kiểu dữ liệu; processor chỉ chạy lúc biên dịch. |
| Giảm mã lặp | `org.projectlombok:lombok`, `org.projectlombok:lombok-mapstruct-binding:0.2.0` | Lombok là `compileOnly` và annotation processor; binding dùng khi cùng MapStruct. Không đóng gói processor vào ứng dụng. |
| Bản dịch | `MessageSource`, `messages.properties`, `messages_vi.properties` | Dùng tài nguyên cục bộ theo [quy tắc quốc tế hóa](LOCALIZATION.md); không cần khóa hoặc kết nối tới nhà cung cấp dịch thuật để chạy ứng dụng. |
| Trạng thái và nhật ký | `org.springframework.boot:spring-boot-starter-actuator`, Micrometer và nhật ký có cấu trúc của Boot | Kiểm tra trạng thái sẵn sàng, thời gian xử lý và lỗi; giới hạn truy cập quản trị. Chỉ thêm registry Prometheus khi có nơi thu chỉ số. |

Passay 2 sử dụng `DefaultPasswordValidator` và các quy tắc trong gói `org.passay.rule`; không áp dụng nguyên trạng ví dụ API 1.x. Với Testcontainers 2, dùng các artifact có tiền tố `testcontainers-` trong bảng kiểm thử. Kiểm tra API theo phiên bản thực tế trước khi viết adapter.

Hướng xác thực của MVP là Inuz tự cấp JWT, để luồng nền tảng chạy với một ứng dụng và PostgreSQL. Resource Server xác minh token; nó không tự cung cấp đăng nhập, cấp token hoặc quản lý token làm mới. Phần triển khai phải cung cấp các thao tác đó, khóa ký được quản lý trong cấu hình bí mật, thời hạn token, thay token làm mới sau mỗi lần dùng và thu hồi theo [hợp đồng danh tính](IDENTITY_AND_SECURITY.md). Chọn OIDC bên ngoài khi có yêu cầu SSO/MFA hoặc nhà cung cấp được xác định; giao diện nghiệp vụ tiếp tục dùng `CurrentUser`.

Toàn vẹn dữ liệu cần được thực thi bằng ràng buộc và giao dịch, không chỉ bằng thư viện. Mọi truy cập dữ liệu tenant phải thiết lập mã tenant đã xác thực trên chính kết nối giao dịch, trước truy vấn đầu tiên; tài khoản ứng dụng không có quyền vượt RLS. Khóa ngoại và ràng buộc duy nhất phải giữ đúng phạm vi tenant. Kiểm tra cả SQL viết tay, tác vụ nền và thành phần nhận sự kiện theo [hợp đồng dữ liệu](TENANCY_AND_DATA.md).

## Cấu hình, logging và chẩn đoán dùng chung

[inuz.settings](../operations/SETTINGS.md) dùng định dạng KEY=VALUE có giới hạn, đọc như dữ liệu và kiểm tra qua một schema; Bash không source hoặc eval. Dùng JDK để phân tích/kiểm tra và truyền map hiệu lực tới Spring hoặc tiến trình con. Không dùng `Properties.load` nguyên trạng nếu nó chấp nhận escape/nối dòng trái hợp đồng, và không thêm một thư viện dotenv với quy tắc nội suy khác. Bước tạo settings còn thiếu không cần chạy backend; nếu chưa có JDK/bộ ghi, lỗi preflight được báo an toàn qua stderr.

SLF4J 2.0.20, Logback 1.6.8, `java.time`, `java.nio.file` và khóa file của JDK là bộ lựa chọn cho [logging dạng file](../operations/LOGGING.md). Bộ ghi chung thực hiện chính sách riêng về các khoảng giờ tính từ lần chạy, lịch theo timezone, ngưỡng tối đa 95%, quota và ghi đè segment cũ; đây là phần cần triển khai/kiểm thử, không phải tính năng tự có chỉ bằng cấu hình rolling tiêu chuẩn. Chỉ dùng một writer cho mỗi file và đồng bộ ngân sách giữa các tiến trình.

Bộ thu cục bộ dùng Unix-domain socket của JDK để nhận log từ backend, CLI và adapter công cụ, với quyền truy cập, giới hạn sự kiện, thời gian chờ và xác nhận ghi. Không cần broker hoặc dịch vụ thu log bên ngoài cho việc dùng chung một file. Đây là thành phần runtime phải được triển khai cùng chính sách lưu trữ, không phải tính năng đã tồn tại trong repository chỉ nhờ lựa chọn API.

Gradle dùng khả năng báo tác vụ và dependency của phiên bản được khóa, tích hợp qua adapter/Build Service phù hợp với Gradle 9; không quét chuỗi tùy ý để suy ra thành công. CLI và Docker chuyển trạng thái và sự kiện đã làm sạch vào cùng hợp đồng log. [Danh mục lỗi/cảnh báo](../reference/diagnostics/INDEX.md) đăng ký mã cho từng chủ sở hữu; không dùng catch tổng quát để nuốt lỗi hoặc đưa exception nội bộ ra API.

| Phần cần chuẩn bị | Cơ chế lựa chọn | Điều kiện trước khi nghiệm thu |
|---|---|---|
| Khởi tạo cấu hình | Một template, một settings cục bộ; schema và bộ đọc dùng chung | Kiểu/đơn vị/nguồn rõ ràng, khóa trùng bị từ chối, không ghi đè và không thực thi dữ liệu |
| Chạy có/không Docker | Danh mục dịch vụ và adapter native/Docker của CLI | Cùng phạm vi lifecycle, cổng, quyền sở hữu, health và bảo toàn dữ liệu |
| File logging | Logback/SLF4J với chính sách byte, thời gian và routing chung | Đủ các tổ hợp trong [hợp đồng kiểm chứng](../operations/LOGGING.md#điều-kiện-kiểm-chứng), không chỉ tạo được một file |
| Lỗi/cảnh báo | Bảng mã theo gói và adapter ánh xạ | Mỗi điều kiện đã biết có kiểm thử, thông báo nguồn dễ sửa và trạng thái đúng; theo dõi mã dự phòng |

## Bộ kiểm thử

| Công việc | Lựa chọn |
|---|---|
| Kiểm thử domain và application | JUnit Jupiter và Mockito từ `org.springframework.boot:spring-boot-starter-test`; không nạp Spring khi không cần. |
| Kiểm thử GraphQL | `org.springframework.boot:spring-boot-starter-graphql-test` và `GraphQlTester`; kiểm thử tích hợp quyền/dữ liệu bổ sung cho kiểm thử adapter. |
| Kiểm thử module | `org.springframework.modulith:spring-modulith-starter-test`, `ApplicationModules.verify()` và `com.tngtech.archunit:archunit-junit5:1.5.1`. |
| Kiểm thử PostgreSQL thật | `org.springframework.boot:spring-boot-testcontainers`, `org.testcontainers:testcontainers-postgresql`, `org.testcontainers:testcontainers-junit-jupiter`; tên artifact theo Testcontainers 2. |
| Theo dõi độ phủ | Plugin JaCoCo khi có mã và kiểm thử; đo phần domain/application, không đặt tỷ lệ tùy ý thay cho điều kiện hành vi. |

Không bắt native phải có Docker chỉ để chạy CLI hoặc kiểm tra bộ điều khiển. Với kiểm thử tích hợp DB, có thể chọn fixture PostgreSQL native được cấp riêng hoặc Testcontainers khi môi trường có Docker; cả hai phải chạy cùng các assertion về dữ liệu/quyền. Không thay bằng H2, bỏ qua bộ kiểm tra bắt buộc hoặc trả thành công cho một lần chạy không có test. Fixture không được dùng thông tin xác thực hoặc dữ liệu cần giữ của môi trường người vận hành.

Khi nghiệm thu nền tảng, chạy xuyên suốt API, Spring Security, ORM, PostgreSQL RLS và migration. Bổ sung các trường hợp thất bại về module, quyền, tenant, khóa lạc quan, đầu vào, giới hạn truy vấn và cấu hình cổng. Kiểm tra sao lưu/phục hồi trên dữ liệu thử nghiệm trước khi hỗ trợ lệnh vận hành dữ liệu. Các phép kiểm tra tương thích thư viện riêng lẻ không thay những điều kiện này.

## Thành phần chưa đưa vào bộ nền tảng

| Thành phần | Điều kiện bổ sung |
|---|---|
| Redis, Caffeine và bản sao đọc | Có số đo cho thấy cần lưu đệm, chia sẻ trạng thái hoặc tách truy vấn đọc; trước hết dùng PostgreSQL và truy vấn có chỉ mục phù hợp. |
| RabbitMQ, Kafka, JobRunr và ShedLock | Có giao tiếp giữa nhiều dịch vụ hoặc yêu cầu điều phối tác vụ bền vững mà cơ chế trong ứng dụng chưa đáp ứng. |
| jOOQ, Lucene, Meilisearch, Elasticsearch/OpenSearch | Có truy vấn hoặc yêu cầu tìm kiếm cụ thể; bắt đầu bằng JPA và tìm kiếm PostgreSQL khi chức năng đó được chọn. |
| S3/MinIO, Tika, xử lý ảnh/PDF, email và push | Sản phẩm có luồng sử dụng tệp hoặc thông báo cần kiểm chứng; xác định hạn mức, quyền và dịch vụ trước khi thêm dependency. |
| Stripe, Moneta, thuộc tính JSONB động và workflow chung | Nghiệp vụ thực tế yêu cầu; không suy ra từ ví dụ đơn hàng hoặc danh mục module. |
| General Translation, Node.js và GraphQL Inspector | Có nhu cầu quy trình dịch hoặc máy khách ngoài cần kiểm soát tương thích schema. |
| Sentry, hệ thống lưu log/trace, native image và hạ tầng nhiều máy | Có yêu cầu vận hành, tải hoặc chi phí đã xác định; MVP chưa cần bộ quan sát bên ngoài hay biên dịch native. |
| jsoup, Argon2/BouncyCastle và thư viện tiện ích bổ sung | Chỉ thêm khi có HTML người dùng, yêu cầu thuật toán mật khẩu hoặc thao tác mà thư viện/JDK hiện có chưa đáp ứng. |

Các quyết định hoãn không làm giảm yêu cầu bảo vệ dữ liệu. Nếu một chức năng được thêm vào khiến biện pháp bảo vệ trở thành bắt buộc, bổ sung biện pháp đó cùng chức năng và kiểm thử tương ứng.

## Tính toàn vẹn và khả năng tái tạo

Phiên bản Boot và Modulith phải xuất phát từ cùng lựa chọn đã kiểm tra; các thư viện ngoài BOM được khóa phiên bản trong version catalog. Khi có cấu hình Gradle thực tế, bật dependency locking và lưu metadata kiểm tra SHA-256 hoặc chữ ký của artifact sau khi đối chiếu nguồn tin cậy. Không dùng `latest`, khoảng phiên bản hoặc tắt TLS để hoàn tất tải dependency. Wrapper kiểm tra checksum bản Gradle; image dịch vụ khóa digest và có quy trình cập nhật bản vá.

Rà giấy phép, thông báo bắt buộc và lỗ hổng của dependency trước khi phân phối. BOM hoặc tải thành công không chứng minh dependency không có lỗ hổng. Inuz sử dụng [GNU AGPL v3.0 duy nhất](../../LICENSE); giấy phép này không thay giấy phép của dependency hoặc tự chứng minh chúng có thể được phân phối cùng nhau. Quyền xuất bản namespace vẫn phải được xác minh trước bước xuất bản tương ứng. Việc chọn bộ công nghệ cũng không quyết định sản phẩm đầu tiên.

Giữ kết quả kiểm chứng, môi trường, phiên bản thực tế, nguồn và giới hạn trong [bản ghi cập nhật](../records/updates/INDEX.md). Chỉ ghi một năng lực là đã triển khai sau khi mã và kiểm thử trong repository đáp ứng điều kiện của năng lực đó.

[Điều hướng tài liệu](../INDEX.md)
