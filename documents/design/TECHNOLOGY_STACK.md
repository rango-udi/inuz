[Điều hướng tài liệu](../INDEX.md)

# Công nghệ và thư viện

Bộ công nghệ được lựa chọn theo [bốn nguyên tắc thiết kế](ARCHITECTURE.md#bốn-nguyên-tắc-thiết-kế). Chỉ thêm thư viện khi ứng dụng cần chức năng mà thư viện đó cung cấp. Các bảng giải thích công dụng và điều kiện lựa chọn từng thư viện, không yêu cầu cài đặt tất cả thư viện cùng lúc.

[Bộ công nghệ cho nền tảng MVP](FOUNDATION_MVP.md) xác định phạm vi khung và lõi, phiên bản được lựa chọn, nơi sử dụng thư viện phụ thuộc và điều kiện nghiệm thu. Khi bắt đầu triển khai, dùng bộ lựa chọn này; các bảng dưới đây tiếp tục là danh mục đánh giá cho những nhu cầu mở rộng.

## Cách đánh giá

Đối chiếu từng thư viện với [bốn nguyên tắc thiết kế](ARCHITECTURE.md#bốn-nguyên-tắc-thiết-kế) để lựa chọn theo bốn nhóm sau. Đây là quy tắc lựa chọn, không phải yêu cầu thêm cả nhóm vào mỗi module.

**Bốn quyết định đối với một thư viện**

| **Quyết định** | **Ý nghĩa** | **Cách áp dụng** |
| --- | --- | --- |
| Ưu tiên | Lựa chọn đầu tiên khi module cần chức năng mà thư viện cung cấp. | Kiểm tra khả năng tương thích và chỉ thêm khi chức năng được sử dụng. |
| Dùng khi cần | Thư viện chỉ được khai báo tại module có nhu cầu và đáp ứng điều kiện lựa chọn. | Chỉ thêm khi nhu cầu ở cột điều kiện lựa chọn thực sự phát sinh. |
| Chọn một | Nhiều thư viện có chức năng trùng nhau. | Dự án chọn một thư viện để tránh nhân đôi khái niệm. |
| Không chọn | Thư viện không thuộc tập lựa chọn ưu tiên. | Lý do được ghi ở cột cuối. |

Quản lý phiên bản thư viện tại `gradle/libs.versions.toml`. Khi xuất bản nhiều gói thư viện nội bộ, BOM xác định các phiên bản được sử dụng cùng nhau. Mỗi lần thêm thư viện, tra phiên bản thực tế tại Maven Central [19](https://central.sonatype.com/) hoặc nguồn phân phối chính thức; chọn phiên bản ổn định, còn được bảo trì, tương thích với nền tảng và có điều kiện sử dụng phù hợp. Không nâng phiên bản chỉ vì có bản mới hơn. Danh mục Gradle quản lý tên tham chiếu và phiên bản khai báo của thư viện. Kết hợp cơ chế quản lý phiên bản của Spring Boot hoặc BOM phù hợp với việc khóa các phiên bản phụ thuộc để tái tạo kết quả xây dựng.

## Nền tảng ứng dụng và công cụ xây dựng

Spring Boot 4 là thế hệ dựa trên Spring Framework 7, được chia thành các module nhỏ hơn với tên starter mới (ví dụ spring-boot-starter-webmvc thay cho spring-boot-starter-web), và dùng Jackson 3 làm thư viện JSON [1](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Release-Notes)[2](https://www.infoq.com/news/2025/11/spring-news-roundup-nov17-2025). Vì vậy mỗi thư viện bên thứ ba cần chạy được với Spring Framework 7 và Jackson 3 trước khi thêm vào danh mục phiên bản. Nhóm dưới đây gồm khung ứng dụng, công cụ xây dựng và thư viện nền được chọn theo nhu cầu của module. Phiên bản JDK, Gradle, Spring Boot, Modulith và plugin phải được kiểm chứng cùng nhau trước khi khóa trong cấu hình.

**Thư viện nền tảng ứng dụng và xây dựng**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Spring Boot [1](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Release-Notes) | Khung ứng dụng, cấu hình, starter, Actuator. | Ưu tiên | Nền của toàn bộ dự án; thế hệ 4 đã chia nhỏ module nên ứng dụng nạp ít thành phần hơn. |
| Gradle Kotlin DSL và version catalog [18](https://docs.gradle.org/current/userguide/version_catalogs.html) | Xây dựng nhiều module; khai báo phiên bản thư viện tại `libs.versions.toml`. | Ưu tiên | Dùng plugin Gradle tại `build-logic/` cho phần cấu hình lặp lại khi có nhiều module thực sự cần; mỗi module khai báo phần khác biệt. |
| Spring Modulith [4](https://docs.spring.io/spring-modulith/reference/) | Kiểm tra ranh giới module, sự kiện giữa module, tài liệu sơ đồ module. | Ưu tiên | Biến ranh giới module thành quy tắc kiểm tra được trong CI, đúng với nguyên tắc ít phức tạp nhất. |
| MapStruct [10](https://mapstruct.org/) | Sinh mã ánh xạ giữa đối tượng khi biên dịch. | Ưu tiên | Dùng ở thành phần tiếp nhận để chuyển dữ liệu GraphQL thành yêu cầu thực hiện nghiệp vụ; dùng ở thành phần lưu trữ khi module tách mô hình cơ sở dữ liệu khỏi mô hình nghiệp vụ ([Kiến trúc bên trong module: Hexagonal kết hợp phân lớp](ARCHITECTURE.md#kiến-trúc-bên-trong-module-hexagonal-kết-hợp-phân-lớp)). |
| Lombok [24](https://projectlombok.org/) | Sinh getter, constructor, builder tại thời điểm biên dịch (@Getter, @RequiredArgsConstructor, @Builder, @Value). | Ưu tiên | Giảm mã lặp ở entity, payload và event. Quy ước: dùng @Value cho kiểu bất biến, @Getter cho entity JPA, tránh @Data trên entity. |
| HikariCP [25](https://github.com/brettwooldridge/HikariCP) | Quản lý nhóm kết nối JDBC được dùng lại. | Ưu tiên | Đã đi kèm Spring Boot. Điều chỉnh maximum-pool-size theo số máy chạy ứng dụng và giới hạn kết nối của PostgreSQL; bật chỉ số đo nhóm kết nối qua Micrometer. |
| Flyway [20](https://documentation.red-gate.com/flyway) | Áp dụng thay đổi cấu trúc cơ sở dữ liệu theo phiên bản. | Ưu tiên | Cấu hình đơn giản, mỗi module có thư mục chứa thay đổi cấu trúc cơ sở dữ liệu theo phiên bản ([Quy ước cơ sở dữ liệu](TENANCY_AND_DATA.md#quy-ước-cơ-sở-dữ-liệu)). |
| Jackson [50](https://github.com/FasterXML/jackson) | Đọc và ghi JSON, đặc biệt cho scalar JSON và cột JSONB. | Ưu tiên | Spring Boot 4 dùng Jackson 3 với tên gói mới; chỉ dùng cấu hình JSON qua JsonMapper của Spring Boot để mọi module cùng một cách tuần tự hóa. |

## GraphQL và truy cập dữ liệu

Spring for GraphQL cung cấp máy chủ GraphQL, còn Spring Data JPA đảm nhận thao tác ghi và truy vấn thông thường. Có thể sử dụng jOOQ cho các truy vấn đọc phức tạp.

**Thư viện cho GraphQL và dữ liệu**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Spring for GraphQL [3](https://docs.spring.io/spring-graphql/reference/) | Máy chủ GraphQL, lớp tiếp nhận dùng chú thích và đăng ký nhận sự kiện qua WebSocket. | Ưu tiên | Thư viện chính thức của hệ sinh thái Spring, tích hợp Spring Security và DataLoader. |
| DataLoader (qua @BatchMapping) | Gom yêu cầu lấy dữ liệu cùng loại thành các lượt truy vấn theo lô để tránh N+1. | Ưu tiên | Có sẵn trong Spring for GraphQL; chỉ dùng tại trường có nguy cơ phát sinh truy vấn lặp; kiểm tra quyền và phạm vi tenant khi truy vấn theo lô. |
| graphql-java-extended-scalars | Scalar bổ sung: Long, JSON, Url, Date. | Ưu tiên | Tránh tự viết scalar cho các kiểu phổ biến. |
| Spring Data JPA và Hibernate [12](https://hibernate.org/orm/documentation/) | Ánh xạ entity, repository, @TenantId, kiểu sinh UUID. | Ưu tiên | Phù hợp thao tác ghi và truy vấn đơn giản; Specification của Spring Data cho truy vấn động. |
| jOOQ [26](https://www.jooq.org/) | Viết truy vấn SQL kiểu tĩnh cho báo cáo, thống kê, truy vấn nhiều bảng phức tạp. | Dùng khi cần | Kích hoạt khi một truy vấn đọc cần cửa sổ SQL, CTE hoặc tổng hợp nhiều bảng mà JPA biểu diễn khó. Chỉ đưa vào module có truy vấn khó biểu diễn bằng JPA; không yêu cầu mọi module học cách viết truy vấn bằng jOOQ. |
| PostgreSQL driver và JSONB | Lưu thuộc tính linh hoạt ([Dữ liệu thuộc tính linh hoạt](MODULE_DESIGN.md#dữ-liệu-thuộc-tính-linh-hoạt)). | Ưu tiên | Một cơ sở dữ liệu cho dữ liệu quan hệ, JSON và tìm kiếm toàn văn trong mô hình cơ bản. |
| Caffeine [54](https://github.com/ben-manes/caffeine) | Lưu dữ liệu tạm trong bộ nhớ ứng dụng qua Spring Cache. | Ưu tiên | Không cần dịch vụ riêng; phù hợp khi dữ liệu lưu đệm cục bộ đáp ứng yêu cầu. Chỉ dùng Redis khi cần chia sẻ dữ liệu đệm giữa nhiều máy. |
| GraphQL Inspector [66](https://the-guild.dev/graphql/inspector) | So sánh hai phiên bản schema trong CI để phát hiện thay đổi phá vỡ tương thích. | Dùng khi cần | Là công cụ Node.js chứ không nằm trên Maven Central; chạy như một bước CI khi đã có máy khách bên ngoài phụ thuộc vào schema. |

## Bảo mật và xác thực

Spring Security đảm nhận xác thực và phân quyền. Các thư viện bổ sung xử lý chính sách mật khẩu, giới hạn tốc độ và làm sạch nội dung do người dùng nhập.

**Thư viện cho bảo mật**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Spring Security [11](https://docs.spring.io/spring-security/reference/) | Xác thực, phân quyền, OAuth2 Resource Server (JWT). | Ưu tiên | Chuẩn công nghiệp; có thể thay nguồn cấp token mà không đổi mã nghiệp vụ ([Xác thực, phân quyền và quản lý người dùng](IDENTITY_AND_SECURITY.md#xác-thực-phân-quyền-và-quản-lý-người-dùng)). |
| Passay [27](https://www.passay.org/) | Kiểm tra chính sách mật khẩu: độ dài, ký tự, từ điển, lịch sử mật khẩu. | Ưu tiên | Khi Inuz tự phát hành token. Nếu dùng nhà cung cấp OIDC bên ngoài thì chính sách mật khẩu nằm ở đó và không cần Passay. |
| Bucket4j [28](https://bucket4j.com/) | Giới hạn tốc độ theo người dùng, tenant và địa chỉ IP. | Ưu tiên | Lưu hạn mức trong bộ nhớ khi chạy trên một máy; khi chạy nhiều máy, lưu dữ liệu hạn mức vào Redis mà giữ cùng API sử dụng. |
| jsoup [46](https://jsoup.org/) | Làm sạch HTML do người dùng nhập (bài viết, bình luận) bằng danh sách thẻ cho phép. | Ưu tiên | Cần thiết cho mọi sản phẩm cho phép nhập văn bản giàu định dạng, để chặn tấn công XSS. |
| BouncyCastle (cho Argon2) | Cung cấp thuật toán Argon2 cho Argon2PasswordEncoder. | Dùng khi cần | bcrypt của Spring Security đủ dùng trong mô hình cơ bản. Chuyển sang Argon2id khi theo hướng dẫn OWASP về lưu mật khẩu [17](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html). |

## Tìm kiếm

Công cụ tìm kiếm làm tăng công sức vận hành, nên Inuz ưu tiên phương án đơn giản nhất trong bốn mức sau. Chỉ chuyển sang mức tiếp theo khi kết quả đo, chẳng hạn thời gian trả kết quả hoặc chất lượng sắp xếp kết quả, cho thấy phương án hiện tại không đáp ứng yêu cầu. Các phương án thực hiện cùng giao diện `SearchEngine` trong module `platform/search`, giúp thay công cụ tìm kiếm mà không phải sửa mã nghiệp vụ.

**Bốn bậc của tìm kiếm**

| **Bậc** | **Công nghệ** | **Quyết định** | **Điều kiện chuyển sang bậc này** |
| --- | --- | --- | --- |
| 1 | PostgreSQL full-text search | Ưu tiên | Không thêm hạ tầng; đủ cho tìm theo từ khóa và bộ lọc ở quy mô nhỏ đến vừa. |
| 2 | Apache Lucene [29](https://lucene.apache.org/) nhúng | Dùng khi cần | Khi cần xếp hạng và phân tích văn bản tốt hơn nhưng chưa muốn chạy cụm máy chủ riêng. Phù hợp ứng dụng chạy trên một máy vì chỉ mục nằm cục bộ. |
| 3 | Meilisearch [31](https://www.meilisearch.com/docs) | Dùng khi cần | Khi cần tìm kiếm tức thì có chấp nhận lỗi gõ cho giao diện người dùng với chi phí vận hành thấp. |
| 4 | Elasticsearch hoặc OpenSearch [30](https://opensearch.org/docs/) | Chọn một | Khi dữ liệu lớn, cần tổng hợp (aggregation) phức tạp hoặc chạy cụm nhiều máy. Chọn OpenSearch hoặc Elasticsearch một lần cho cả dự án. |

## Sự kiện, hàng đợi và tác vụ nền

Các module trong cùng một ứng dụng giao tiếp bằng sự kiện trong bộ nhớ. Khi tách một module thành dịch vụ độc lập, dùng hệ thống trung chuyển thông điệp (message broker) để truyền sự kiện giữa các dịch vụ. Khi cần tác vụ nền có lưu trạng thái, thử lại hoặc lịch chạy trên nhiều máy, cân nhắc JobRunr hoặc ShedLock theo công việc cần thực hiện; không thêm cả hai nếu cùng giải quyết một nhiệm vụ.

**Thư viện cho sự kiện và tác vụ nền**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Spring Modulith Events [4](https://docs.spring.io/spring-modulith/reference/) | Sự kiện giữa module trong cùng một ứng dụng, lưu tại nơi quản lý trạng thái công bố sự kiện. | Ưu tiên | Không cần hệ thống trung chuyển riêng. Việc lưu và gửi lại sự kiện phải cấu hình theo [quy tắc sự kiện](ARCHITECTURE.md#event-driven-architecture-giữa-các-module). |
| RabbitMQ [32](https://www.rabbitmq.com/docs) | Hệ thống trung chuyển thông điệp dạng hàng đợi, có định tuyến linh hoạt. | Chọn một | Khi tách module thành dịch vụ và cần hàng đợi tác vụ với định tuyến theo chủ đề. |
| Apache Kafka [33](https://kafka.apache.org/documentation/) | Nhật ký sự kiện phân tán, thông lượng lớn, phát lại được. | Chọn một | Khi cần luồng sự kiện khối lượng lớn hoặc cần phát lại lịch sử sự kiện. |
| Apache Pulsar [34](https://pulsar.apache.org/docs/) | Nền tảng truyền thông điệp có thể phục vụ nhiều tenant ở tầng trung chuyển. | Không chọn | Trùng chức năng với RabbitMQ và Kafka; Spring Boot 4 không còn tích hợp Pulsar reactive nên phạm vi tích hợp hẹp hơn. Chỉ xem xét nếu hạ tầng của tổ chức đã có Pulsar. |
| JobRunr [35](https://www.jobrunr.io/) | Tác vụ nền có lưu trạng thái, thử lại, bảng điều khiển. | Dùng khi cần | Cung cấp bảng điều khiển và thử lại cho platform/jobs với một cơ sở dữ liệu quen thuộc. |
| ShedLock [36](https://github.com/lukas-krecan/ShedLock) | Khóa để chỉ một máy chạy tác vụ @Scheduled. | Dùng khi cần | Khi chạy nhiều máy và có tác vụ định kỳ đơn giản không cần đến JobRunr. |

## Tệp, ảnh, tài liệu và mã vạch

Ứng dụng cần kiểm tra loại tệp do người dùng tải lên, thay đổi kích thước ảnh khi cần và lưu tệp vào kho lưu trữ đối tượng. Các thư viện dưới đây phục vụ những bước đó, cùng việc sinh PDF và mã vạch.

**Thư viện xử lý tệp và nội dung số**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| AWS SDK for Java (S3) | Lưu tệp qua giao thức S3 với S3, MinIO hoặc Cloudflare R2. | Ưu tiên | Một giao thức cho cả môi trường phát triển và sản xuất. |
| Apache Tika [37](https://tika.apache.org/) | Nhận diện loại tệp theo nội dung thực chứ không theo phần mở rộng, trích văn bản từ tài liệu. | Ưu tiên | Dùng để kiểm tra tệp tải lên và để đưa nội dung tài liệu vào chỉ mục tìm kiếm. |
| Thumbnailator [38](https://github.com/coobird/thumbnailator) và imgscalr [39](https://github.com/rkalla/imgscalr) | Tạo ảnh thu nhỏ, đổi kích thước. | Chọn một | Hai thư viện có chức năng trùng nhau. Inuz chọn Thumbnailator vì API gọn và vẫn đang được duy trì; imgscalr chỉ giữ như phương án thay thế. |
| TwelveMonkeys ImageIO [40](https://github.com/haraldk/TwelveMonkeys) | Bổ sung định dạng ảnh cho ImageIO (WebP, TIFF, v.v.). | Dùng khi cần | Khi người dùng tải lên định dạng mà JDK không đọc được. |
| ZXing [41](https://github.com/zxing/zxing) và ZXing Java SE | Sinh và đọc mã QR, mã vạch; phần Java SE chuyển mã sang BufferedImage. | Dùng khi cần | Cho vé đặt chỗ, thực đơn QR, thanh toán QR. Hai gói thư viện thường đi cùng nhau: core chứa thuật toán, javase chuyển kết quả ra ảnh. |
| OpenPDF (com.github.librepdf:openpdf) [42](https://github.com/LibrePDF/OpenPDF) | Tạo PDF: hóa đơn, phiếu đặt chỗ, báo cáo. | Dùng khi cần | Khi sản phẩm cần xuất PDF từ dữ liệu. Kiểm tra phông chữ có dấu tiếng Việt khi nhúng vào PDF. |

## Thanh toán, địa phương hóa và nội dung

Sản phẩm có thanh toán, nhiều loại tiền, số điện thoại hoặc nội dung văn bản cần thêm các thư viện sau.

**Thư viện cho thương mại và nội dung**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| [Spring Boot MessageSource](https://docs.spring.io/spring-boot/reference/features/internationalization.html) | Tra cứu chuỗi theo ngôn ngữ và vùng được chọn từ tài nguyên của module. | Ưu tiên | Dùng khả năng có sẵn của Spring; [quy tắc quốc tế hóa](LOCALIZATION.md) xác định khóa, cách chọn ngôn ngữ, cách xử lý khi thiếu bản dịch và yêu cầu kiểm thử. |
| [General Translation](https://generaltranslation.com/en-GB/docs/overview/get-started) | Công cụ tạo và bảo trì bản dịch. | Dùng khi cần | Đánh giá định dạng tệp thông báo và quy trình kiểm tra bản dịch theo [quy tắc quốc tế hóa](LOCALIZATION.md). Không thêm phụ thuộc dịch vào lúc ứng dụng Java đang xử lý yêu cầu. |
| Stripe Java [43](https://github.com/stripe/stripe-java) | Cổng thanh toán Stripe. | Dùng khi cần | Hiện thực một giao diện PaymentGateway của feature/payment; cổng khác (ví dụ cổng nội địa) cũng hiện thực cùng giao diện. |
| Moneta [44](https://github.com/JavaMoney/jsr354-ri) | Hiện thực JSR 354 để biểu diễn tiền tệ và xử lý phép tính tiền. | Dùng khi cần | Khi sản phẩm cần nhiều loại tiền hoặc quy đổi tỷ giá. Sản phẩm có yêu cầu đơn giản chỉ cần kiểu `Money` với `BigDecimal` và mã tiền tệ. Xác định nguồn tỷ giá và quy tắc làm tròn từ nghiệp vụ, không coi thư viện là nguồn tỷ giá. |
| libphonenumber [45](https://github.com/google/libphonenumber) | Phân tích, kiểm tra và chuẩn hóa số điện thoại. | Ưu tiên | Dùng khi sản phẩm thu thập số điện thoại; chuẩn hóa về dạng E.164 trước khi lưu, không coi số điện thoại hợp lệ về định dạng là đã xác minh quyền sở hữu. |
| CommonMark [47](https://github.com/commonmark/commonmark-java) và Flexmark [48](https://github.com/vsch/flexmark-java) | Chuyển Markdown thành HTML cho bài viết, ghi chú, bình luận. | Chọn một | Inuz chọn CommonMark vì nhẹ và đúng đặc tả. Flexmark chỉ cần khi sản phẩm đòi các phần mở rộng như bảng hay chú thích cuối trang. |
| ROME [49](https://github.com/rometools/rome) | Đọc và sinh nguồn cấp RSS và Atom. | Dùng khi cần | Cho sản phẩm tin tức muốn xuất bản hoặc thu nạp nguồn cấp. |

## Tiện ích ngôn ngữ và sinh định danh

Nhóm này gồm thư viện hàm dùng chung, thư viện sinh định danh và thư viện sinh dữ liệu giả cho kiểm thử.

**Thư viện tiện ích**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Apache Commons Lang và Collections [51](https://commons.apache.org/) | Hàm tiện ích cho chuỗi, đối tượng và tập hợp. | Ưu tiên | Commons Lang đủ cho đa số nhu cầu. Commons Collections chỉ thêm khi cần cấu trúc dữ liệu mà JDK không có. |
| Guava [52](https://github.com/google/guava) | Tiện ích tập hợp, cache, băm. | Chọn một | Chức năng chồng lấn với Commons và JDK hiện đại. Inuz không thêm Guava vào phần lõi; module nào cần thì tự khai báo và giải thích lý do. |
| Vavr [53](https://vavr.io/) | Kiểu dữ liệu hàm (Option, Either, Try), tập hợp bất biến. | Không chọn | Đưa vào một phong cách lập trình mới, làm tăng số khái niệm cần học. Stream và Optional của JDK đã đủ cho phần lõi. |
| UUID Creator [57](https://github.com/f4b6a3/uuid-creator) | Sinh UUID v7 xếp theo thời gian ngoài Hibernate. | Dùng khi cần | Hibernate sinh được UUID v7 cho khóa chính ([Quy ước cơ sở dữ liệu](TENANCY_AND_DATA.md#quy-ước-cơ-sở-dữ-liệu)); UUID Creator dùng cho định danh của thông điệp hoặc mã tham chiếu tạo trong ứng dụng. |
| ULID Creator [56](https://github.com/f4b6a3/ulid-creator) | Sinh định danh ULID: xếp theo thời gian, chuỗi 26 ký tự dễ đọc. | Dùng khi cần | Khi cần mã ngắn, đọc được, xếp theo thời gian dùng cho URL hoặc mã đơn. |
| Datafaker [55](https://www.datafaker.net/) | Sinh dữ liệu giả cho kiểm thử và dữ liệu mẫu. | Ưu tiên | Dùng trong phạm vi kiểm thử và tạo dữ liệu mẫu, không tạo dữ liệu thật của người dùng. Datafaker là thư viện kế thừa của Java Faker, nên được ưu tiên nếu dự án bắt đầu mới. |

## Quan sát hệ thống và vận hành

Quan sát hệ thống (observability) gồm ba loại tín hiệu: chỉ số đo lường (metric), nhật ký (log) và thông tin theo dõi một yêu cầu qua các thành phần (trace). Inuz thu cả ba theo chuẩn mở để có thể thay công cụ lưu trữ và hiển thị mà không đổi mã ứng dụng. Spring Boot Actuator cung cấp điểm truy cập trạng thái và chỉ số khi được cấu hình. Micrometer thu chỉ số và thông tin theo dõi yêu cầu, còn OpenTelemetry hỗ trợ chuẩn trao đổi dữ liệu quan sát giữa các công cụ [22](https://docs.micrometer.io/)[23](https://opentelemetry.io/docs/).

**Thư viện và công cụ quan sát**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| Spring Boot Actuator | Điểm truy cập trạng thái sẵn sàng, chỉ số và thông tin ứng dụng. | Ưu tiên | Thêm starter Actuator khi ứng dụng cần kiểm tra trạng thái; giới hạn điểm truy cập quản trị và dữ liệu có thể trả về. |
| Micrometer Prometheus | Xuất chỉ số theo định dạng Prometheus. | Ưu tiên | Cung cấp số liệu cho Grafana; gồm chỉ số của HikariCP, JVM, HTTP và các chỉ số GraphQL. |
| Micrometer Tracing và OpenTelemetry | Theo dõi một yêu cầu qua các thành phần và truyền traceId trong các lời gọi. | Ưu tiên | Ghi `traceId` và `tenantId` khi có ngữ cảnh phù hợp để lần theo yêu cầu, theo [quy tắc nhật ký](../operations/OPERATIONS_AND_TESTING.md#quan-sát-hệ-thống). |
| Logstash Logback Encoder [58](https://github.com/logfellow/logstash-logback-encoder) | Ghi nhật ký dạng JSON. | Dùng khi cần | Spring Boot đã có sẵn định dạng nhật ký có cấu trúc cho Logback; chỉ thêm thư viện này khi cần trường tùy biến mà định dạng có sẵn không cung cấp. |
| Sentry [59](https://docs.sentry.io/platforms/java/guides/spring-boot/) | Thu thập và gom nhóm lỗi, cảnh báo. | Dùng khi cần | Khi cần theo dõi lỗi sản xuất với cảnh báo và bối cảnh; có thể dùng dịch vụ đám mây hoặc tự chạy. |
| Grafana, Loki, Tempo hoặc Jaeger, ELK [61](https://grafana.com/docs/)[60](https://www.jaegertracing.io/docs/) | Hiển thị chỉ số, lưu nhật ký và thông tin theo dõi yêu cầu. | Chọn một | Chọn một bộ cho từng tín hiệu: Prometheus với Grafana cho chỉ số; Loki hoặc ELK cho nhật ký; Tempo hoặc Jaeger cho vết. Bộ Grafana (Loki, Tempo) dùng chung giao diện nên ít thành phần học hơn. |
| WatchDog [67](https://github.com/IzyPro/WatchDog) | Trình xem nhật ký yêu cầu và ngoại lệ theo thời gian thực. | Không chọn | WatchDog được dẫn chiếu là thư viện ASP.NET Core, không phải cho Spring Boot. Các nhu cầu quan sát hệ thống có thể đáp ứng bằng Actuator, Micrometer, Sentry và Grafana theo điều kiện sử dụng của từng công cụ; không cần cài tất cả. Khi đánh giá một thư viện Java cùng tên, xác định chính xác tọa độ thư viện và khả năng tương thích. |

## Cấu hình tập trung và nhật ký dạng tệp

MVP dùng [inuz.settings](../operations/SETTINGS.md) làm nguồn cấu hình, [hợp đồng chạy trực tiếp và qua Docker](../operations/RUNTIME_MODES.md) để điều khiển dịch vụ, và [nhật ký dạng tệp](../operations/LOGGING.md) cho các thành phần gửi sự kiện. Bộ công nghệ gồm SLF4J 2.0.20 và Logback 1.6.8 do BOM Boot 4.2.1 quản lý, cùng API thời gian, hệ thống tệp và khóa tệp của JDK. Không thêm bộ đọc dotenv, một thư viện ghi nhật ký khác hoặc công cụ tách tệp có quy tắc trái hợp đồng chỉ để phục vụ một gói.

Việc tách tệp theo khoảng tính từ lần chạy, ngưỡng tối đa 95%, hạn mức chung và từng gói, cùng các nhãn phân loại độc lập cần chính sách ghi dùng chung đã được kiểm thử. Cơ chế chuyển tệp có sẵn của Logback không tự chứng minh đáp ứng toàn bộ quy tắc đó. Danh mục [lỗi và cảnh báo](../reference/diagnostics/INDEX.md) là hợp đồng cho backend và công cụ, không chỉ cho GraphQL.

## Kiểm thử và chất lượng mã

Kiểm thử gồm bốn tầng, trình bày ở [Chiến lược kiểm thử](../operations/OPERATIONS_AND_TESTING.md#chiến-lược-kiểm-thử). Các thư viện dưới đây phục vụ từng tầng và đo chất lượng mã.

**Thư viện kiểm thử và chất lượng**

| **Thư viện** | **Vai trò trong Inuz** | **Quyết định** | **Lý do và điều kiện kích hoạt** |
| --- | --- | --- | --- |
| JUnit Jupiter và Mockito [63](https://site.mockito.org/) | Kiểm thử đơn vị và giả lập phụ thuộc. | Ưu tiên | Đi kèm Spring Boot Test; tầng domain kiểm thử không cần Spring. |
| Testcontainers [21](https://testcontainers.com/) | Chạy PostgreSQL, Redis, MinIO thật trong container cho kiểm thử. | Ưu tiên | Kiểm thử RLS và thay đổi cấu trúc cơ sở dữ liệu trên PostgreSQL thật. |
| Spring GraphQL Test (GraphQlTester, @GraphQlTest) | Gửi truy vấn GraphQL trong kiểm thử adapter vào và so sánh kết quả. | Ưu tiên | Mỗi truy vấn và mutation cần kiểm tra hành vi API; có thể thay lớp nghiệp vụ bằng thành phần mô phỏng để kiểm tra riêng adapter, nhưng cần kiểm thử tích hợp thật cho hành vi phân quyền và dữ liệu. |
| Spring Modulith Test | Kiểm thử từng module với @ApplicationModuleTest. | Ưu tiên | Chọn phạm vi nạp module và những thành phần phụ thuộc cần thiết; kiểm thử nhiều module khi công việc đi qua ranh giới module. |
| ArchUnit [62](https://www.archunit.org/) | Quy tắc kiến trúc dưới dạng kiểm thử. | Ưu tiên | Kiểm tra cấu trúc gói và chiều phụ thuộc bên trong module ([Cấu trúc gói và quy tắc phụ thuộc](ARCHITECTURE.md#cấu-trúc-gói-và-quy-tắc-phụ-thuộc)). |
| JaCoCo [64](https://www.jacoco.org/jacoco/) | Đo độ phủ kiểm thử. | Ưu tiên | Xác định ngưỡng phù hợp khi có mã và kiểm thử thực tế; không làm thay đổi kiểm thử chỉ để đạt tỷ lệ. |
| PIT [65](https://pitest.org/) | Kiểm thử đột biến: sửa mã nhỏ để xem kiểm thử có bắt được không. | Dùng khi cần | Khi kiểm thử đột biến có ích cho quy tắc nghiệp vụ phức tạp, chọn phạm vi và lịch chạy phù hợp với thời gian thực thi; không bắt buộc chạy toàn dự án sau mỗi commit. |

Mỗi thư viện được thêm theo điều kiện lựa chọn, kiểm tra tương thích với phiên bản nền tảng và ghi lý do khi thay đổi quyết định kiến trúc. Không đưa thư viện của module vào phần lõi nếu module đó không sử dụng.

[Điều hướng tài liệu](../INDEX.md)
