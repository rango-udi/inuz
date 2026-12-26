[Điều hướng tài liệu](../NAVIGATION.md)

# Công nghệ và thư viện

Bộ công nghệ được lựa chọn theo [bốn nguyên tắc thiết kế](ARCHITECTURE.md#12-bốn-nguyên-tắc-thiết-kế). Chỉ thêm thư viện khi ứng dụng cần chức năng mà thư viện đó cung cấp. Các bảng giải thích công dụng và điều kiện lựa chọn từng thư viện, không yêu cầu cài đặt tất cả thư viện cùng lúc.

## 3. Bộ công nghệ và thư viện

### 3.1. Cách đánh giá

Mỗi thư viện được đối chiếu với bốn nguyên tắc ở [mục 1.2](ARCHITECTURE.md#12-bốn-nguyên-tắc-thiết-kế) và nhận một trong bốn quyết định ghi ở cột Quyết định của các bảng trong phần này.

**Bốn quyết định đối với một thư viện**

| **Quyết định** | **Ý nghĩa** | **Cách áp dụng** |
| --- | --- | --- |
| Ưu tiên | Lựa chọn ưu tiên cho năng lực tương ứng; chỉ khai báo khi module sử dụng năng lực đó. | Dùng khi giá trị cao và chi phí học thấp. |
| Dùng khi cần | Thư viện chỉ được khai báo tại module có nhu cầu và đáp ứng điều kiện lựa chọn. | Thêm vào khi điều kiện kích hoạt ở cột cuối xảy ra. |
| Chọn một | Nhiều thư viện có chức năng trùng nhau. | Dự án chọn một thư viện để tránh nhân đôi khái niệm. |
| Không chọn | Thư viện không thuộc tập lựa chọn ưu tiên. | Lý do được ghi ở cột cuối. |

Quản lý phiên bản thư viện tại `gradle/libs.versions.toml`. Khi xuất bản nhiều gói thư viện nội bộ, BOM xác định các phiên bản được sử dụng cùng nhau. Mỗi lần thêm một thư viện, đội phát triển tra bản mới nhất tại Maven Central [19](https://central.sonatype.com/) và kiểm tra tính tương thích trước khi đưa vào.

### 3.2. Nền tảng ứng dụng và công cụ build

Spring Boot 4 là thế hệ dựa trên Spring Framework 7, được chia thành các module nhỏ hơn với tên starter mới (ví dụ spring-boot-starter-webmvc thay cho spring-boot-starter-web), và dùng Jackson 3 làm thư viện JSON [1](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Release-Notes)[2](https://www.infoq.com/news/2025/11/spring-news-roundup-nov17-2025). Vì vậy mỗi thư viện bên thứ ba cần chạy được với Spring Framework 7 và Jackson 3 trước khi vào version catalog. Nhóm dưới đây gồm khung ứng dụng, công cụ build và các thư viện nền mà mọi module dùng chung.

**Thư viện nền tảng ứng dụng và build**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Spring Boot [1](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Release-Notes) | Khung ứng dụng, cấu hình, starter, Actuator. | Ưu tiên | Nền của toàn bộ dự án; thế hệ 4 đã chia nhỏ module nên ứng dụng nạp ít thành phần hơn. |
| Gradle Kotlin DSL và version catalog [18](https://docs.gradle.org/current/userguide/version_catalogs.html) | Build đa module, khóa phiên bản thư viện tại libs.versions.toml. | Ưu tiên | Convention plugin trong build-logic/ gom cấu hình lặp lại để mỗi module chỉ khai báo khác biệt của mình. |
| Spring Modulith [4](https://docs.spring.io/spring-modulith/reference/) | Kiểm tra ranh giới module, sự kiện giữa module, tài liệu sơ đồ module. | Ưu tiên | Biến ranh giới module thành quy tắc kiểm tra được trong CI, đúng với nguyên tắc ít phức tạp nhất. |
| MapStruct [10](https://mapstruct.org/) | Sinh mã ánh xạ giữa đối tượng khi biên dịch. | Ưu tiên | Dùng trong adapter vào để chuyển input GraphQL thành command của use case, và trong adapter ra khi module tách mô hình lưu trữ khỏi domain ([mục 2.4](ARCHITECTURE.md#24-kiến-trúc-bên-trong-module-hexagonal-kết-hợp-phân-lớp)). |
| Lombok [24](https://projectlombok.org/) | Sinh getter, constructor, builder tại thời điểm biên dịch (@Getter, @RequiredArgsConstructor, @Builder, @Value). | Ưu tiên | Giảm mã lặp ở entity, payload và event. Quy ước: dùng @Value cho kiểu bất biến, @Getter cho entity JPA, tránh @Data trên entity. |
| HikariCP [25](https://github.com/brettwooldridge/HikariCP) | Connection pool JDBC. | Ưu tiên | Đã đi kèm Spring Boot. Tinh chỉnh maximum-pool-size theo số node và giới hạn kết nối của PostgreSQL; bật metric của pool qua Micrometer. |
| Flyway [20](https://documentation.red-gate.com/flyway) | Migration lược đồ cơ sở dữ liệu. | Ưu tiên | Cấu hình đơn giản, mỗi module có thư mục migration riêng ([mục 9.1](TENANCY_AND_DATA.md#91-quy-ước-cơ-sở-dữ-liệu)). |
| Jackson [50](https://github.com/FasterXML/jackson) | Đọc và ghi JSON, đặc biệt cho scalar JSON và cột JSONB. | Ưu tiên | Spring Boot 4 dùng Jackson 3 với tên gói mới; chỉ dùng cấu hình JSON qua JsonMapper của Spring Boot để mọi module cùng một cách tuần tự hóa. |

### 3.3. GraphQL và truy cập dữ liệu

Spring for GraphQL cung cấp máy chủ GraphQL, còn Spring Data JPA đảm nhận thao tác ghi và truy vấn thông thường. Có thể sử dụng jOOQ cho các truy vấn đọc phức tạp.

**Thư viện cho GraphQL và dữ liệu**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Spring for GraphQL [3](https://docs.spring.io/spring-graphql/reference/) | Máy chủ GraphQL, controller dạng chú thích, WebSocket subscription. | Ưu tiên | Thư viện chính thức của hệ sinh thái Spring, tích hợp Spring Security và DataLoader. |
| DataLoader (qua @BatchMapping) | Gom nhiều lời gọi lấy dữ liệu con thành một truy vấn IN (...), tránh vấn đề N+1. | Ưu tiên | Có sẵn trong Spring for GraphQL; mọi quan hệ một-nhiều và nhiều-một trong schema dùng cơ chế này. |
| graphql-java-extended-scalars | Scalar bổ sung: Long, JSON, Url, Date. | Ưu tiên | Tránh tự viết scalar cho các kiểu phổ biến. |
| Spring Data JPA và Hibernate [12](https://hibernate.org/orm/documentation/) | Ánh xạ entity, repository, @TenantId, kiểu sinh UUID. | Ưu tiên | Phù hợp thao tác ghi và truy vấn đơn giản; Specification của Spring Data cho truy vấn động. |
| jOOQ [26](https://www.jooq.org/) | Viết truy vấn SQL kiểu tĩnh cho báo cáo, thống kê, truy vấn nhiều bảng phức tạp. | Dùng khi cần | Kích hoạt khi một truy vấn đọc cần cửa sổ SQL, CTE hoặc tổng hợp nhiều bảng mà JPA biểu diễn khó. Thêm một thư viện nghĩa là thêm đường cong học, nên chỉ đưa vào module có nhu cầu. |
| PostgreSQL driver và JSONB | Lưu thuộc tính linh hoạt ([mục 7.2](MODULE_DESIGN.md#72-dữ-liệu-thuộc-tính-linh-hoạt)). | Ưu tiên | Một cơ sở dữ liệu cho dữ liệu quan hệ, JSON và tìm kiếm toàn văn trong mô hình cơ bản. |
| Caffeine [54](https://github.com/ben-manes/caffeine) | Cache cục bộ trong bộ nhớ qua Spring Cache. | Ưu tiên | Không cần hạ tầng; đủ cho một node. Khi chạy nhiều node, chuyển cache dùng chung sang Redis. |
| GraphQL Inspector [66](https://the-guild.dev/graphql/inspector) | So sánh hai phiên bản schema trong CI để phát hiện thay đổi phá vỡ tương thích. | Dùng khi cần | Là công cụ Node.js chứ không nằm trên Maven Central; chạy như một bước CI khi đã có máy khách bên ngoài phụ thuộc vào schema. |

### 3.4. Bảo mật và xác thực

Spring Security đảm nhận xác thực và phân quyền. Các thư viện bổ sung xử lý chính sách mật khẩu, giới hạn tốc độ và làm sạch nội dung do người dùng nhập.

**Thư viện cho bảo mật**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Spring Security [11](https://docs.spring.io/spring-security/reference/) | Xác thực, phân quyền, OAuth2 Resource Server (JWT). | Ưu tiên | Chuẩn công nghiệp; có thể thay nguồn cấp token mà không đổi mã nghiệp vụ ([mục 5](IDENTITY_AND_SECURITY.md#5-xác-thực-phân-quyền-và-quản-lý-người-dùng)). |
| Passay [27](https://www.passay.org/) | Kiểm tra chính sách mật khẩu: độ dài, ký tự, từ điển, lịch sử mật khẩu. | Ưu tiên | Khi Inuz tự phát hành token. Nếu dùng nhà cung cấp OIDC bên ngoài thì chính sách mật khẩu nằm ở đó và không cần Passay. |
| Bucket4j [28](https://bucket4j.com/) | Giới hạn tốc độ theo người dùng, tenant và địa chỉ IP. | Ưu tiên | Chạy được trong bộ nhớ ở một node; khi chạy nhiều node thì lưu bucket vào Redis mà không đổi API sử dụng. |
| jsoup [46](https://jsoup.org/) | Làm sạch HTML do người dùng nhập (bài viết, bình luận) bằng danh sách thẻ cho phép. | Ưu tiên | Cần thiết cho mọi sản phẩm cho phép nhập văn bản giàu định dạng, để chặn tấn công XSS. |
| BouncyCastle (cho Argon2) | Cung cấp thuật toán Argon2 cho Argon2PasswordEncoder. | Dùng khi cần | bcrypt của Spring Security đủ dùng trong mô hình cơ bản. Chuyển sang Argon2id khi theo hướng dẫn OWASP về lưu mật khẩu [17](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html). |

### 3.5. Tìm kiếm

Công cụ tìm kiếm làm tăng công sức vận hành, nên Inuz ưu tiên phương án đơn giản nhất trong bốn mức sau. Chỉ chuyển sang mức tiếp theo khi kết quả đo, chẳng hạn thời gian trả kết quả hoặc chất lượng sắp xếp kết quả, cho thấy phương án hiện tại không đáp ứng yêu cầu. Các phương án thực hiện cùng giao diện `SearchEngine` trong module `platform/search`, giúp thay công cụ tìm kiếm mà không phải sửa mã nghiệp vụ.

**Bốn bậc của tìm kiếm**

| **Bậc** | **Công nghệ** | **Quyết định** | **Điều kiện chuyển sang bậc này** |
| --- | --- | --- | --- |
| 1 | PostgreSQL full-text search | Ưu tiên | Không thêm hạ tầng; đủ cho tìm theo từ khóa và bộ lọc ở quy mô nhỏ đến vừa. |
| 2 | Apache Lucene [29](https://lucene.apache.org/) nhúng | Dùng khi cần | Khi cần xếp hạng và phân tích văn bản tốt hơn nhưng chưa muốn chạy cụm máy chủ riêng. Phù hợp ứng dụng một node vì chỉ mục nằm cục bộ. |
| 3 | Meilisearch [31](https://www.meilisearch.com/docs) | Dùng khi cần | Khi cần tìm kiếm tức thì có chấp nhận lỗi gõ cho giao diện người dùng với chi phí vận hành thấp. |
| 4 | Elasticsearch hoặc OpenSearch [30](https://opensearch.org/docs/) | Chọn một | Khi dữ liệu lớn, cần tổng hợp (aggregation) phức tạp hoặc chạy cụm nhiều node. Chọn OpenSearch hoặc Elasticsearch một lần cho cả dự án. |

### 3.6. Sự kiện, hàng đợi và tác vụ nền

Các module trong cùng một ứng dụng giao tiếp bằng sự kiện trong bộ nhớ. Khi tách một module thành dịch vụ độc lập, dùng hệ thống trung chuyển thông điệp (message broker) để truyền sự kiện giữa các dịch vụ. Tác vụ chạy nền và chạy theo lịch do JobRunr hoặc ShedLock đảm nhận.

**Thư viện cho sự kiện và tác vụ nền**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Spring Modulith Events [4](https://docs.spring.io/spring-modulith/reference/) | Sự kiện giữa module trong cùng một ứng dụng, lưu vào event publication registry. | Ưu tiên | Không cần broker; sự kiện chưa xử lý được gửi lại sau khi khởi động. |
| RabbitMQ [32](https://www.rabbitmq.com/docs) | Message broker dạng hàng đợi, định tuyến linh hoạt. | Chọn một | Khi tách module thành service và cần hàng đợi tác vụ với định tuyến theo chủ đề. |
| Apache Kafka [33](https://kafka.apache.org/documentation/) | Nhật ký sự kiện phân tán, thông lượng lớn, phát lại được. | Chọn một | Khi cần luồng sự kiện khối lượng lớn hoặc cần phát lại lịch sử sự kiện. |
| Apache Pulsar [34](https://pulsar.apache.org/docs/) | Nền tảng messaging đa tenant, hợp với mô hình nhiều tenant ở tầng broker. | Không chọn | Trùng chức năng với RabbitMQ và Kafka; Spring Boot 4 không còn tích hợp Pulsar reactive nên phạm vi tích hợp hẹp hơn. Chỉ xem xét nếu hạ tầng của tổ chức đã có Pulsar. |
| JobRunr [35](https://www.jobrunr.io/) | Tác vụ nền có lưu trạng thái, thử lại, bảng điều khiển. | Ưu tiên | Cung cấp bảng điều khiển và thử lại cho platform/jobs với một cơ sở dữ liệu quen thuộc. |
| ShedLock [36](https://github.com/lukas-krecan/ShedLock) | Khóa để chỉ một node chạy tác vụ @Scheduled. | Dùng khi cần | Khi chạy nhiều node và có tác vụ định kỳ đơn giản không cần đến JobRunr. |

### 3.7. Tệp, ảnh, tài liệu và mã vạch

Ứng dụng cần kiểm tra loại tệp do người dùng tải lên, thay đổi kích thước ảnh khi cần và lưu tệp vào kho lưu trữ đối tượng. Các thư viện dưới đây phục vụ những bước đó, cùng việc sinh PDF và mã vạch.

**Thư viện xử lý tệp và nội dung số**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| AWS SDK for Java (S3) | Lưu tệp qua giao thức S3 với S3, MinIO hoặc Cloudflare R2. | Ưu tiên | Một giao thức cho cả môi trường phát triển và sản xuất. |
| Apache Tika [37](https://tika.apache.org/) | Nhận diện loại tệp theo nội dung thực chứ không theo phần mở rộng, trích văn bản từ tài liệu. | Ưu tiên | Dùng để kiểm tra tệp tải lên và để đưa nội dung tài liệu vào chỉ mục tìm kiếm. |
| Thumbnailator [38](https://github.com/coobird/thumbnailator) và imgscalr [39](https://github.com/rkalla/imgscalr) | Tạo ảnh thu nhỏ, đổi kích thước. | Chọn một | Hai thư viện có chức năng trùng nhau. Inuz chọn Thumbnailator vì API gọn và vẫn đang được duy trì; imgscalr chỉ giữ như phương án thay thế. |
| TwelveMonkeys ImageIO [40](https://github.com/haraldk/TwelveMonkeys) | Bổ sung định dạng ảnh cho ImageIO (WebP, TIFF, v.v.). | Dùng khi cần | Khi người dùng tải lên định dạng mà JDK không đọc được. |
| ZXing [41](https://github.com/zxing/zxing) và ZXing Java SE | Sinh và đọc mã QR, mã vạch; phần Java SE chuyển mã sang BufferedImage. | Dùng khi cần | Cho vé đặt chỗ, thực đơn QR, thanh toán QR. Hai artifact thường đi cùng nhau: core chứa thuật toán, javase chuyển ra ảnh. |
| OpenPDF (com.github.librepdf:openpdf) [42](https://github.com/LibrePDF/OpenPDF) | Tạo PDF: hóa đơn, phiếu đặt chỗ, báo cáo. | Dùng khi cần | Khi sản phẩm cần xuất PDF từ dữ liệu. Kiểm tra phông chữ có dấu tiếng Việt khi nhúng vào PDF. |

### 3.8. Thanh toán, địa phương hóa và nội dung

Sản phẩm có thanh toán, nhiều loại tiền, số điện thoại hoặc nội dung văn bản cần thêm các thư viện sau.

**Thư viện cho thương mại và nội dung**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| [Spring Boot MessageSource](https://docs.spring.io/spring-boot/reference/features/internationalization.html) | Tra cứu chuỗi theo locale từ tài nguyên của module. | Ưu tiên | Dùng khả năng có sẵn của Spring; [quy tắc quốc tế hóa](LOCALIZATION.md) xác định khóa, locale, fallback và kiểm thử. |
| [General Translation](https://generaltranslation.com/en-GB/docs/overview/get-started) | Công cụ tạo và bảo trì bản dịch. | Dùng khi cần | Đánh giá định dạng bundle và quy trình duyệt bản dịch; không là phụ thuộc runtime Java. |
| Stripe Java [43](https://github.com/stripe/stripe-java) | Cổng thanh toán Stripe. | Dùng khi cần | Hiện thực một giao diện PaymentGateway của feature/payment; cổng khác (ví dụ cổng nội địa) cũng hiện thực cùng giao diện. |
| Moneta [44](https://github.com/JavaMoney/jsr354-ri) | Hiện thực tham chiếu của JSR 354 cho tiền tệ và quy đổi. | Dùng khi cần | Khi sản phẩm cần nhiều loại tiền hoặc quy đổi tỷ giá. Sản phẩm một loại tiền chỉ cần kiểu Money của Inuz với BigDecimal và mã tiền tệ. |
| libphonenumber [45](https://github.com/google/libphonenumber) | Phân tích, kiểm tra và chuẩn hóa số điện thoại. | Ưu tiên | Số điện thoại là định danh phổ biến; chuẩn hóa về dạng E.164 trước khi lưu. |
| CommonMark [47](https://github.com/commonmark/commonmark-java) và Flexmark [48](https://github.com/vsch/flexmark-java) | Chuyển Markdown thành HTML cho bài viết, ghi chú, bình luận. | Chọn một | Inuz chọn CommonMark vì nhẹ và đúng đặc tả. Flexmark chỉ cần khi sản phẩm đòi các phần mở rộng như bảng hay chú thích cuối trang. |
| ROME [49](https://github.com/rometools/rome) | Đọc và sinh nguồn cấp RSS và Atom. | Dùng khi cần | Cho sản phẩm tin tức muốn xuất bản hoặc thu nạp nguồn cấp. |

### 3.9. Tiện ích ngôn ngữ và sinh định danh

Nhóm này gồm thư viện hàm dùng chung, thư viện sinh định danh và thư viện sinh dữ liệu giả cho kiểm thử.

**Thư viện tiện ích**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Apache Commons Lang và Collections [51](https://commons.apache.org/) | Hàm tiện ích cho chuỗi, đối tượng và tập hợp. | Ưu tiên | Commons Lang đủ cho đa số nhu cầu. Commons Collections chỉ thêm khi cần cấu trúc dữ liệu mà JDK không có. |
| Guava [52](https://github.com/google/guava) | Tiện ích tập hợp, cache, băm. | Chọn một | Chức năng chồng lấn với Commons và JDK hiện đại. Inuz không thêm Guava vào phần lõi; module nào cần thì tự khai báo và giải thích lý do. |
| Vavr [53](https://vavr.io/) | Kiểu dữ liệu hàm (Option, Either, Try), tập hợp bất biến. | Không chọn | Đưa vào một phong cách lập trình mới nên đi ngược nguyên tắc giảm đường cong học. Stream và Optional của JDK đã đủ cho phần lõi. |
| UUID Creator [57](https://github.com/f4b6a3/uuid-creator) | Sinh UUID v7 xếp theo thời gian ngoài Hibernate. | Dùng khi cần | Hibernate sinh được UUID v7 cho khóa chính ([mục 9.1](TENANCY_AND_DATA.md#91-quy-ước-cơ-sở-dữ-liệu)); UUID Creator dùng cho định danh của thông điệp hoặc mã tham chiếu tạo trong ứng dụng. |
| ULID Creator [56](https://github.com/f4b6a3/ulid-creator) | Sinh định danh ULID: xếp theo thời gian, chuỗi 26 ký tự dễ đọc. | Dùng khi cần | Khi cần mã ngắn, đọc được, xếp theo thời gian dùng cho URL hoặc mã đơn. |
| Datafaker [55](https://www.datafaker.net/) | Sinh dữ liệu giả cho kiểm thử và dữ liệu mẫu. | Ưu tiên | Dùng trong phạm vi test và seed dữ liệu. Datafaker là thư viện kế thừa của Java Faker, nên được ưu tiên nếu dự án bắt đầu mới. |

### 3.10. Quan sát hệ thống và vận hành

Quan sát hệ thống (observability) gồm ba loại tín hiệu: chỉ số đo lường (metric), nhật ký (log) và thông tin theo dõi một yêu cầu qua các thành phần (trace). Inuz thu cả ba theo chuẩn mở để có thể thay công cụ lưu trữ và hiển thị mà không đổi mã ứng dụng. Spring Boot Actuator mở các endpoint sức khỏe và chỉ số. Micrometer là lớp trung gian ghi chỉ số và vết, còn OpenTelemetry là chuẩn mở để xuất dữ liệu ra ngoài [22](https://docs.micrometer.io/)[23](https://opentelemetry.io/docs/).

**Thư viện và công cụ quan sát**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Spring Boot Actuator | Endpoint sức khỏe, chỉ số, thông tin ứng dụng. | Ưu tiên | Có sẵn trong Spring Boot; bảo vệ endpoint bằng quyền quản trị. |
| Micrometer Prometheus | Xuất chỉ số theo định dạng Prometheus. | Ưu tiên | Cung cấp số liệu cho Grafana; gồm chỉ số của HikariCP, JVM, HTTP và các chỉ số GraphQL. |
| Micrometer Tracing và OpenTelemetry | Tạo vết cho request và truyền traceId qua các lời gọi. | Ưu tiên | Ghi traceId và tenantId vào mọi dòng log để lần theo một request. |
| Logstash Logback Encoder [58](https://github.com/logfellow/logstash-logback-encoder) | Ghi log dạng JSON. | Dùng khi cần | Spring Boot đã có sẵn định dạng log có cấu trúc cho Logback; chỉ thêm thư viện này khi cần trường tùy biến mà định dạng có sẵn không cung cấp. |
| Sentry [59](https://docs.sentry.io/platforms/java/guides/spring-boot/) | Thu thập và gom nhóm lỗi, cảnh báo. | Dùng khi cần | Khi cần theo dõi lỗi sản xuất với cảnh báo và bối cảnh; có thể dùng dịch vụ đám mây hoặc tự chạy. |
| Grafana, Loki, Tempo hoặc Jaeger, ELK [61](https://grafana.com/docs/)[60](https://www.jaegertracing.io/docs/) | Hiển thị chỉ số, lưu log, lưu vết. | Chọn một | Chọn một bộ cho từng tín hiệu: Prometheus với Grafana cho chỉ số; Loki hoặc ELK cho log; Tempo hoặc Jaeger cho vết. Bộ Grafana (Loki, Tempo) dùng chung giao diện nên ít thành phần học hơn. |
| WatchDog [67](https://github.com/IzyPro/WatchDog) | Trình xem log request và ngoại lệ theo thời gian thực. | Không chọn | WatchDog được dẫn chiếu là thư viện ASP.NET Core, không phải cho Spring Boot. Chức năng tương đương trong Inuz do Actuator, Micrometer, Sentry và Grafana đảm nhiệm. Khi đánh giá một thư viện Java cùng tên, xác định chính xác artifact và khả năng tương thích. |

### 3.11. Kiểm thử và chất lượng mã

Kiểm thử gồm bốn tầng, trình bày ở [mục 11.3](OPERATIONS_AND_TESTING.md#113-chiến-lược-kiểm-thử). Các thư viện dưới đây phục vụ từng tầng và đo chất lượng mã.

**Thư viện kiểm thử và chất lượng**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| JUnit 5 và Mockito [63](https://site.mockito.org/) | Kiểm thử đơn vị và giả lập phụ thuộc. | Ưu tiên | Đi kèm Spring Boot Test; tầng domain kiểm thử không cần Spring. |
| Testcontainers [21](https://testcontainers.com/) | Chạy PostgreSQL, Redis, MinIO thật trong container cho kiểm thử. | Ưu tiên | Kiểm thử RLS và migration trên cơ sở dữ liệu thật. |
| Spring GraphQL Test (GraphQlTester, @GraphQlTest) | Gửi truy vấn GraphQL trong kiểm thử adapter vào và so sánh kết quả. | Ưu tiên | Mỗi truy vấn và mutation có ít nhất một kiểm thử API; use case được thay bằng bản giả để kiểm thử riêng adapter. |
| Spring Modulith Test | Kiểm thử từng module với @ApplicationModuleTest. | Ưu tiên | Nạp chỉ module đang kiểm thử nên chạy nhanh. |
| ArchUnit [62](https://www.archunit.org/) | Quy tắc kiến trúc dưới dạng kiểm thử. | Ưu tiên | Kiểm tra cấu trúc gói và chiều phụ thuộc bên trong module ([mục 2.7](ARCHITECTURE.md#27-cấu-trúc-gói-và-quy-tắc-phụ-thuộc)). |
| JaCoCo [64](https://www.jacoco.org/jacoco/) | Đo độ phủ kiểm thử. | Ưu tiên | Đặt ngưỡng tối thiểu cho tầng domain và application. |
| PIT [65](https://pitest.org/) | Kiểm thử đột biến: sửa mã nhỏ để xem kiểm thử có bắt được không. | Dùng khi cần | Chạy theo lịch hằng đêm trên tầng domain của các module có quy tắc nghiệp vụ phức tạp; chạy toàn bộ mỗi lần commit thì quá chậm. |

Mỗi thư viện được thêm theo điều kiện lựa chọn, kiểm tra tương thích với phiên bản nền tảng và ghi lý do khi thay đổi quyết định kiến trúc. Không đưa thư viện của module vào phần lõi nếu module đó không sử dụng.

[Điều hướng tài liệu](../NAVIGATION.md)
