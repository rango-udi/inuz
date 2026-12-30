[Điều hướng tài liệu](../INDEX.md)

# Bộ công nghệ cho nền tảng MVP

Tài liệu xác định bộ công nghệ để xây khung ứng dụng và lõi nền tảng trong [kế hoạch xây dựng](../records/plans/INDEX.md). Phạm vi gồm một ứng dụng, một chức năng mẫu, GraphQL, xác thực, phân quyền và cô lập dữ liệu theo tổ chức sử dụng hệ thống (tenant). Đây là cơ sở chọn thư viện phụ thuộc khi triển khai; danh mục mở rộng trong [công nghệ và thư viện](TECHNOLOGY_STACK.md) không phải danh sách phải cài đặt cho MVP.

Cách chạy và giới hạn phần khung được nêu tại [hướng dẫn khởi tạo](../development/PROJECT_SETUP.md); [hướng dẫn platform](../development/PLATFORM_GUIDE.md) mô tả luồng danh tính, quyền, giao dịch tenant và dữ liệu mẫu. Đối chiếu từng điều kiện dưới đây với bằng chứng trong [bản cập nhật](../records/updates/INDEX.md), không suy từ khởi chạy thành công thành kết luận đã nghiệm thu toàn bộ nền tảng.

## Mục tiêu và điều kiện hoàn thành

MVP nền tảng phải chứng minh một yêu cầu đi từ xác thực người dùng, xác định tenant và kiểm tra quyền đến truy vấn hoặc thay đổi dữ liệu, rồi trả kết quả GraphQL theo ngôn ngữ đã chọn. Cùng luồng đó phải từ chối dữ liệu sai, thiếu tenant, sai quyền và truy cập chéo tenant. Khởi chạy thành công hoặc biên dịch được chưa đáp ứng điều kiện này.

| Mục tiêu | Thành phần lựa chọn | Bằng chứng cần có khi triển khai |
|---|---|---|
| Xây dựng và ghép module có thể lặp lại | Java, Gradle Wrapper, Kotlin DSL, danh mục phiên bản thư viện, Spring Boot và Spring Modulith | Một ứng dụng mẫu nạp đúng module; kiểm tra Modulith và ArchUnit phát hiện trường hợp cố tình vi phạm quy tắc phụ thuộc. |
| API có hợp đồng xác định | Spring MVC, Spring for GraphQL, Bean Validation và extended scalars | Kiểm thử truy vấn, mutation, lỗi đầu vào, lỗi nghiệp vụ, phân trang ổn định và giới hạn truy vấn. |
| Dữ liệu toàn vẹn và cô lập | PostgreSQL, Spring Data JPA, Hibernate, HikariCP và Flyway | Kiểm thử hai tenant với ORM và SQL, khóa ngoại trong cùng tenant, ràng buộc duy nhất, khóa lạc quan, xóa mềm và tái sử dụng kết nối. |
| Danh tính và quyền được kiểm tra ở máy chủ | Spring Security, OAuth2 Resource Server, JOSE, bcrypt, Passay và Bucket4j | Đăng nhập, cấp và xác minh token, thay token làm mới sau mỗi lần dùng, thu hồi, kiểm tra quyền theo tài nguyên và giới hạn tốc độ. |
| Thông báo giữ đúng ngôn ngữ và mã lỗi | Spring MessageSource và tài nguyên properties cục bộ | Nguồn tiếng Anh, bản dịch tiếng Việt, ngôn ngữ không hỗ trợ, tham số và mã lỗi không đổi khi đổi ngôn ngữ. |
| Sự kiện giữa module không mất do lỗi giao dịch | Spring Modulith với nơi lưu trạng thái công bố sự kiện trên JPA | Lưu dữ liệu và trạng thái công bố trong cùng giao dịch; kiểm thử hủy giao dịch, xử lý lại, chống trùng và thiết lập tenant ở thành phần nhận. |
| Có thể vận hành và kiểm chứng | Cấu hình tập trung, Logback, SLF4J, Actuator, bộ điều khiển chạy trực tiếp hoặc Docker và Testcontainers | Cổng được khai báo, trạng thái sẵn sàng được kiểm tra thực tế, tài khoản cơ sở dữ liệu hạn chế quyền và kiểm thử trên PostgreSQL thật. |

Phạm vi này tương ứng khung và lõi nền tảng, chưa phải MVP thương mại điện tử hay nhà hàng. Việc chọn sản phẩm đầu tiên, nghiệp vụ thanh toán, email, kho tệp và giao diện người dùng thuộc quyết định sản phẩm tiếp theo. Không bổ sung dịch vụ chỉ để khớp danh mục module.

## Nền tảng và phiên bản lựa chọn

| Thành phần | Lựa chọn | Căn cứ và cách quản lý |
|---|---|---|
| Ngôn ngữ ứng dụng | Java 21 LTS | Cấu hình Gradle chọn bộ công cụ Java 21 để biên dịch; cập nhật bản vá JDK từ nhà phân phối đang sử dụng trước khi triển khai. Kotlin chỉ dùng cho cấu hình Gradle. |
| Công cụ xây dựng | Gradle 9.9.4 | Dùng Wrapper và kiểm tra SHA-256 của bản phân phối theo [mã kiểm tra phát hành Gradle](https://services.gradle.org/distributions/gradle-9.9.4-bin.zip.sha256). Không phụ thuộc Gradle cài sẵn trên máy. |
| Khung ứng dụng | Spring Boot 4.2.1 | Plugin và BOM cùng phiên bản. [Yêu cầu hệ thống tại tag 4.2.1](https://github.com/spring-projects/spring-boot/blob/v4.2.1/documentation/spring-boot-docs/src/docs/antora/modules/ROOT/pages/system-requirements.adoc) chấp nhận Java 21 và Gradle 9.x. |
| Quản lý module | Spring Modulith 2.2.0 | Nhập `spring-modulith-bom`; [POM của core 2.2.0](https://repo.maven.apache.org/maven2/org/springframework/modulith/spring-modulith-core/2.2.0/spring-modulith-core-2.2.0.pom) sử dụng dòng Boot 4.2 và Framework 7.1. |
| Cơ sở dữ liệu | PostgreSQL 18.7 | Một cơ sở dữ liệu cho dữ liệu nghiệp vụ và trạng thái sự kiện. Image lựa chọn là `postgres:18.7-bookworm`; khóa mã digest khi khai báo môi trường và kiểm thử. Không dùng H2 để nghiệm thu RLS. |
| Điều khiển dịch vụ | Chạy JAR trực tiếp bằng Java trước; dùng bộ điều khiển Docker Engine và Compose v2 khi bật | Chọn bằng `INUZ_DOCKER_ENABLED` trong [cấu hình](../operations/SETTINGS.md). Giai đoạn đầu chạy trực tiếp không cần Docker; dùng [một điểm tích hợp dịch vụ](../operations/RUNTIME_MODES.md), chưa cần Kubernetes. |
| Giao diện dòng lệnh | Bash trên Linux/POSIX, một điểm gọi `./inuz` | Triển khai theo từng đợt của [hợp đồng CLI](../operations/CLI_CONTRACT.md); không đồng thời tạo bản PowerShell hoặc thêm một bộ khung CLI khác. |

Chọn các phiên bản trên làm một bộ thống nhất. Không trộn starter Boot 3 với Boot 4, Spring Framework 6 với 7 hoặc tùy ý nâng riêng Hibernate và Jackson ngoài BOM. Các phiên bản là lựa chọn triển khai; kết quả kiểm chứng theo thời điểm được lưu tại [bản cập nhật lựa chọn công nghệ](../records/updates/13_0.1.9.0_28122026_foundation-mvp-stack.md).

## Thư viện và nơi sử dụng

Thư viện không ghi phiên bản trong bảng lấy phiên bản từ bộ ràng buộc phiên bản (BOM) của [Spring Boot 4.2.1](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/4.2.1/spring-boot-dependencies-4.2.1.pom) hoặc [Spring Modulith 2.2.0](https://repo.maven.apache.org/maven2/org/springframework/modulith/spring-modulith-bom/2.2.0/spring-modulith-bom-2.2.0.pom). Khai báo tại module sử dụng, không đưa toàn bộ thư viện vào `platform/core`.

| Nhóm | Tọa độ thư viện hoặc API | Phạm vi sử dụng |
|---|---|---|
| Tiếp nhận yêu cầu | `org.springframework.boot:spring-boot-starter-webmvc`, `spring-boot-starter-graphql`, `spring-boot-starter-validation` | Ứng dụng và thành phần tiếp nhận GraphQL dùng Spring MVC với JDBC đồng bộ; không dựng thêm WebFlux hoặc R2DBC. Các starter cùng nhóm `org.springframework.boot`. |
| Dữ liệu | `org.springframework.boot:spring-boot-starter-data-jpa`, `org.postgresql:postgresql` | Thành phần lưu trữ; Hibernate và HikariCP do starter cùng BOM quản lý. `@TenantId` không thay PostgreSQL RLS hoặc kiểm tra quyền nghiệp vụ. |
| Migration | `org.springframework.boot:spring-boot-starter-flyway`, `org.flywaydb:flyway-database-postgresql` | Khai báo đủ module hỗ trợ PostgreSQL; tài khoản áp dụng thay đổi cấu trúc cơ sở dữ liệu tách khỏi tài khoản xử lý yêu cầu. |
| Module và sự kiện | `org.springframework.modulith:spring-modulith-starter-core`, `spring-modulith-starter-jpa` | Kiểm tra ranh giới và lưu trạng thái công bố sự kiện. Hai starter cùng nhóm `org.springframework.modulith`; chỉ thêm starter JPA khi luồng sử dụng sự kiện cần lưu bền vững. |
| Xác thực | `org.springframework.boot:spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server` | `platform/iam` dùng JOSE của Spring Security để ký và xác minh JWT; không thêm JJWT cho cùng công việc. Hai starter cùng nhóm `org.springframework.boot`. |
| Mật khẩu và giới hạn tốc độ | `org.passay:passay:2.0.0`, `com.bucket4j:bucket4j_jdk17-core:8.24.0`, `BCryptPasswordEncoder` | Kiểm tra chính sách mật khẩu, giới hạn số lần đăng nhập và yêu cầu tại một máy. Khi dùng nhiều máy, phải xác định nơi lưu hạn mức dùng chung. |
| JSON và scalar | `tools.jackson.databind.json.JsonMapper`, `com.graphql-java:graphql-java-extended-scalars:24.1` | JSON ứng dụng dùng Jackson 3; DateTime và Decimal theo hợp đồng. Kiểm tra scalar với phiên bản GraphQL Java do Boot quản lý, không suy ra từ số phiên bản extended scalars. |
| Ánh xạ dữ liệu | `org.mapstruct:mapstruct:1.7.0`, `org.mapstruct:mapstruct-processor:1.7.0` | Thành phần chuyển đổi dữ liệu đầu vào và kiểu dữ liệu; bộ xử lý sinh mã chỉ chạy lúc biên dịch. |
| Giảm mã lặp | `org.projectlombok:lombok`, `org.projectlombok:lombok-mapstruct-binding:0.2.0` | Lombok thuộc cấu hình `compileOnly` và bộ xử lý chú thích khi biên dịch; thành phần binding dùng khi kết hợp MapStruct. Không đóng gói bộ xử lý sinh mã vào ứng dụng. |
| Bản dịch | `MessageSource`, `messages.properties`, `messages_vi.properties` | Dùng tài nguyên cục bộ theo [quy tắc quốc tế hóa](LOCALIZATION.md); không cần khóa hoặc kết nối tới nhà cung cấp dịch thuật để chạy ứng dụng. |
| Trạng thái và nhật ký | `org.springframework.boot:spring-boot-starter-actuator`, Micrometer và nhật ký có cấu trúc của Boot | Kiểm tra sẵn sàng, thời gian xử lý và lỗi; giới hạn truy cập quản trị. Chỉ thêm thành phần xuất dữ liệu Prometheus khi có nơi thu chỉ số. |

Passay 2 sử dụng `DefaultPasswordValidator` và các quy tắc trong gói `org.passay.rule`; không áp dụng nguyên trạng ví dụ API 1.x. Với Testcontainers 2, dùng các thư viện có tên bắt đầu bằng `testcontainers-` trong bảng kiểm thử. Kiểm tra API của phiên bản thực tế trước khi viết thành phần tích hợp.

MVP chọn Inuz tự cấp JWT để luồng nền tảng chạy với một ứng dụng và PostgreSQL. Resource Server xác minh token, không tự cung cấp đăng nhập, cấp token hoặc quản lý token làm mới. Phần triển khai phải cung cấp các thao tác đó, quản lý khóa ký trong cấu hình bí mật, đặt thời hạn token, thay token làm mới sau mỗi lần dùng và thu hồi theo [hợp đồng danh tính](IDENTITY_AND_SECURITY.md). Chọn OIDC bên ngoài khi có yêu cầu đăng nhập một lần (SSO), xác thực nhiều yếu tố (MFA) hoặc nhà cung cấp đã xác định; giao diện nghiệp vụ tiếp tục dùng `CurrentUser`.

Toàn vẹn dữ liệu cần được thực thi bằng ràng buộc và giao dịch, không chỉ bằng thư viện. Mọi truy cập dữ liệu tenant phải thiết lập mã tenant đã xác thực trên chính kết nối giao dịch, trước truy vấn đầu tiên; tài khoản ứng dụng không có quyền vượt RLS. Khóa ngoại và ràng buộc duy nhất phải giữ đúng phạm vi tenant. Kiểm tra cả SQL viết tay, tác vụ nền và thành phần nhận sự kiện theo [hợp đồng dữ liệu](TENANCY_AND_DATA.md).

## Cấu hình, ghi nhật ký và chẩn đoán dùng chung

[inuz.settings](../operations/SETTINGS.md) dùng định dạng `KEY=VALUE` có giới hạn, được đọc như dữ liệu và kiểm tra theo quy tắc định dạng chung. Bash không dùng `source` hoặc `eval` để thực thi nội dung tệp. JDK phân tích, kiểm tra và chuyển tập giá trị hiệu lực tới Spring hoặc tiến trình con. Không dùng `Properties.load` nguyên trạng nếu cách đọc đó chấp nhận ký tự thoát hoặc nối dòng trái hợp đồng; không thêm thư viện dotenv có quy tắc nội suy khác. Tạo tệp cấu hình còn thiếu không cần chạy backend. Khi chưa có JDK hoặc bộ ghi, lỗi kiểm tra điều kiện ban đầu được báo an toàn qua stderr.

SLF4J 2.0.20, Logback 1.6.8, `java.time`, `java.nio.file` và khóa tệp của JDK là bộ công nghệ cho [nhật ký dạng tệp](../operations/LOGGING.md). Bộ ghi chung áp dụng khoảng giờ tính từ lần chạy, lịch theo múi giờ, ngưỡng tối đa 95%, hạn mức dung lượng và việc thay tệp cũ đã đóng. Những chính sách này cần được triển khai và kiểm thử; cấu hình chuyển tệp có sẵn của Logback không tự đáp ứng toàn bộ yêu cầu. Mỗi tệp chỉ có một bộ ghi; hạn mức dung lượng phải được kiểm soát giữa các tiến trình.

Bộ thu cục bộ dùng Unix-domain socket của JDK để nhận sự kiện từ backend, CLI và các thành phần tích hợp công cụ. Nó phải kiểm tra quyền, giới hạn kích thước sự kiện, thời gian chờ và xác nhận ghi. Việc dùng chung một tệp không cần hệ thống trung chuyển thông điệp hoặc dịch vụ thu nhật ký bên ngoài. Bộ thu và chính sách lưu trữ phải được triển khai, kiểm thử; lựa chọn API chưa chứng minh thành phần đó đã hoạt động.

Gradle sử dụng khả năng báo kết quả tác vụ và xác định thư viện phụ thuộc của phiên bản đã khóa, tích hợp qua thành phần phù hợp hoặc Build Service của Gradle 9. Không suy ra thành công bằng cách tìm chuỗi tùy ý trong đầu ra. CLI và Docker chuyển trạng thái cùng sự kiện đã làm sạch vào hợp đồng ghi nhật ký chung. [Danh mục lỗi và cảnh báo](../reference/diagnostics/INDEX.md) đăng ký mã theo từng thành phần sở hữu; không dùng nhánh bắt lỗi tổng quát để bỏ qua lỗi hoặc đưa ngoại lệ nội bộ ra API.

| Phần cần chuẩn bị | Cơ chế lựa chọn | Điều kiện trước khi nghiệm thu |
|---|---|---|
| Khởi tạo cấu hình | Một tệp mẫu và một tệp cấu hình cục bộ; quy tắc định dạng cùng bộ đọc dùng chung | Kiểu, đơn vị và nguồn được nêu rõ; từ chối khóa trùng, không ghi đè và không thực thi dữ liệu |
| Chạy trực tiếp hoặc qua Docker | Danh mục dịch vụ và bộ điều khiển thực thi của CLI | Cùng phạm vi khởi động, dừng, cổng, quyền sở hữu, kiểm tra khả năng phục vụ và bảo toàn dữ liệu |
| Nhật ký dạng tệp | Logback, SLF4J và chính sách chung về byte, thời gian, phân luồng | Đủ các tổ hợp trong [hợp đồng kiểm chứng](../operations/LOGGING.md#điều-kiện-kiểm-chứng), không chỉ tạo được một tệp |
| Lỗi và cảnh báo | Bảng mã theo gói và thành phần ánh xạ lỗi | Mỗi điều kiện đã biết có kiểm thử, thông báo nguồn có hướng dẫn khắc phục, trạng thái đúng và việc theo dõi mã dự phòng |

## Bộ kiểm thử

| Công việc | Lựa chọn |
|---|---|
| Kiểm thử nghiệp vụ và phần điều phối | JUnit Jupiter và Mockito từ `org.springframework.boot:spring-boot-starter-test`; không nạp Spring khi không cần. |
| Kiểm thử GraphQL | `org.springframework.boot:spring-boot-starter-graphql-test` và `GraphQlTester`; bổ sung kiểm thử tích hợp quyền và dữ liệu bên cạnh kiểm thử thành phần tiếp nhận yêu cầu. |
| Kiểm thử module | `org.springframework.modulith:spring-modulith-starter-test`, `ApplicationModules.verify()` và `com.tngtech.archunit:archunit-junit5:1.5.1`. |
| Kiểm thử PostgreSQL thật | `org.springframework.boot:spring-boot-testcontainers`, `org.testcontainers:testcontainers-postgresql`, `org.testcontainers:testcontainers-junit-jupiter`; dùng tên thư viện theo Testcontainers 2. |
| Theo dõi độ phủ | Plugin JaCoCo khi có mã và kiểm thử; đo phần nghiệp vụ, điều phối thao tác, không đặt tỷ lệ tùy ý thay điều kiện hành vi. |

CLI và bộ điều khiển chạy trực tiếp không bắt buộc có Docker. Kiểm thử tích hợp cơ sở dữ liệu có thể dùng PostgreSQL chạy trực tiếp được cấp riêng hoặc Testcontainers khi có Docker; cả hai phải xác nhận cùng các điều kiện về dữ liệu và quyền. Không thay bằng H2, bỏ qua bộ kiểm tra bắt buộc hoặc báo thành công khi không có kiểm thử nào chạy. Môi trường thử nghiệm không được sử dụng thông tin xác thực hoặc dữ liệu cần giữ của người vận hành.

Khi nghiệm thu nền tảng, kiểm tra xuyên suốt API, Spring Security, ORM, PostgreSQL RLS và bước thay đổi cấu trúc cơ sở dữ liệu. Bổ sung các trường hợp bị từ chối hoặc thất bại về module, quyền, tenant, khóa lạc quan, đầu vào, giới hạn truy vấn và cấu hình cổng. Kiểm tra sao lưu, phục hồi trên dữ liệu thử nghiệm trước khi hỗ trợ lệnh vận hành dữ liệu. Các phép kiểm tra tương thích thư viện riêng lẻ không thay thế những điều kiện này.

## Thành phần chưa đưa vào bộ nền tảng

| Thành phần | Điều kiện bổ sung |
|---|---|
| Redis, Caffeine và bản sao đọc | Có số đo cho thấy cần lưu đệm, chia sẻ trạng thái hoặc tách truy vấn đọc; trước hết dùng PostgreSQL và truy vấn có chỉ mục phù hợp. |
| RabbitMQ, Kafka, JobRunr và ShedLock | Có giao tiếp giữa nhiều dịch vụ hoặc yêu cầu điều phối tác vụ bền vững mà cơ chế trong ứng dụng chưa đáp ứng. |
| jOOQ, Lucene, Meilisearch, Elasticsearch/OpenSearch | Có truy vấn hoặc yêu cầu tìm kiếm cụ thể; bắt đầu bằng JPA và tìm kiếm PostgreSQL khi chức năng đó được chọn. |
| S3/MinIO, Tika, xử lý ảnh/PDF, email và push | Sản phẩm có luồng sử dụng tệp hoặc thông báo cần kiểm chứng; xác định hạn mức, quyền và dịch vụ trước khi thêm thư viện phụ thuộc. |
| Stripe, Moneta, thuộc tính JSONB động và workflow chung | Nghiệp vụ thực tế yêu cầu; không suy ra từ ví dụ đơn hàng hoặc danh mục module. |
| General Translation, Node.js và GraphQL Inspector | Có nhu cầu quy trình dịch hoặc máy khách ngoài cần kiểm soát tương thích schema. |
| Sentry, hệ thống lưu nhật ký và thông tin theo dõi yêu cầu, chương trình biên dịch native image và hạ tầng nhiều máy | Có yêu cầu vận hành, tải hoặc chi phí đã xác định; MVP chưa cần bộ quan sát bên ngoài hay biên dịch thành chương trình máy độc lập. |
| jsoup, Argon2/BouncyCastle và thư viện tiện ích bổ sung | Chỉ thêm khi có HTML người dùng, yêu cầu thuật toán mật khẩu hoặc thao tác mà thư viện/JDK hiện có chưa đáp ứng. |

Các quyết định hoãn không làm giảm yêu cầu bảo vệ dữ liệu. Nếu một chức năng được thêm vào khiến biện pháp bảo vệ trở thành bắt buộc, bổ sung biện pháp đó cùng chức năng và kiểm thử tương ứng.

## Tính toàn vẹn và khả năng tái tạo

Phiên bản Boot và Modulith phải thuộc cùng bộ lựa chọn đã kiểm tra; thư viện ngoài BOM được khóa phiên bản trong danh mục Gradle. Bật cơ chế khóa phiên bản phụ thuộc và lưu mã kiểm tra SHA-256 hoặc chữ ký của các tệp sau khi đối chiếu nguồn tin cậy. Không dùng `latest`, khoảng phiên bản hoặc tắt TLS để tải thư viện. Wrapper kiểm tra mã của bản phân phối Gradle; image dịch vụ được cố định bằng mã digest và có quy trình cập nhật bản vá.

Rà giấy phép, thông báo bắt buộc và lỗ hổng của thư viện trước khi phân phối. Việc dùng BOM hoặc tải thành công không chứng minh thư viện không có lỗ hổng. Inuz sử dụng [GNU AGPL v3.0 duy nhất](../../LICENSE); giấy phép này không thay giấy phép của từng thư viện hoặc tự chứng minh các thành phần có thể được phân phối cùng nhau. Quyền xuất bản dưới tên không gian định danh đã chọn vẫn phải được xác minh trước khi xuất bản. Bộ công nghệ không quyết định sản phẩm đầu tiên.

Giữ kết quả kiểm chứng, môi trường, phiên bản thực tế, nguồn và giới hạn trong [bản ghi cập nhật](../records/updates/INDEX.md). Chỉ ghi một năng lực là đã triển khai khi mã nguồn và kiểm thử trong kho mã đáp ứng điều kiện của năng lực đó.

[Điều hướng tài liệu](../INDEX.md)
