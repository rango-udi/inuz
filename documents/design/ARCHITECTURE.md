[Điều hướng tài liệu](../INDEX.md)

# Kiến trúc Inuz

Inuz là nền tảng xây dựng phần máy chủ (backend) sử dụng GraphQL cho nhiều loại sản phẩm. Kiến trúc xác định công việc của từng module, cách các module giao tiếp và những thành phần mà chúng được phép phụ thuộc vào.

## Giới thiệu

### Bối cảnh và mục tiêu

Phần lớn ứng dụng backend, dù phục vụ bán hàng, đặt bàn, tin tức hay quản lý công việc, đều lặp lại cùng một nền: có người dùng, có tổ chức, có phân quyền, có dữ liệu cần tạo, sửa, xóa và tìm kiếm, có thông báo, có tệp đính kèm và có nhật ký hoạt động. Mỗi lần dựng một sản phẩm mới, đội phát triển thường phải viết lại nền này, và phần việc đó tiêu tốn thời gian mà không tạo ra khác biệt cho sản phẩm. Inuz tổ chức các công việc dùng chung thành những module có thể kết hợp, để khi xây dựng sản phẩm, lập trình viên tập trung vào nghiệp vụ thay vì viết lại toàn bộ phần nền tảng.

Các sản phẩm có thể sử dụng kiến trúc này gồm sàn thương mại điện tử có nhiều nhà bán, phần mềm phục vụ nhiều tổ chức (SaaS), ứng dụng nhà hàng, đặt chỗ, đặt hàng, tin tức, tìm kiếm, ghi chú, danh sách việc cần làm, quản lý công việc, trò chuyện, mạng xã hội và thư viện ảnh. Chọn module theo chức năng của từng sản phẩm; không cần xây dựng tất cả các sản phẩm này. Chỉ bổ sung nghiệp vụ của lĩnh vực khác khi cần cho sản phẩm cụ thể; giữ nguyên phần lõi nếu các giao diện đang có đã đáp ứng nhu cầu. [Kế hoạch xây dựng](../records/plans/INDEX.md) xác định thứ tự và điều kiện triển khai, không phải danh sách chức năng đã hoạt động.

### Bốn nguyên tắc thiết kế

Bốn nguyên tắc dưới đây áp dụng theo thứ tự ưu tiên khi lựa chọn giải pháp; an toàn dữ liệu và quyền truy cập là điều kiện bắt buộc. [Bộ công nghệ và thư viện](TECHNOLOGY_STACK.md) xác định vai trò và điều kiện lựa chọn.

| **Nguyên tắc** | **Ý nghĩa cụ thể** | **Hệ quả khi thiết kế** |
| --- | --- | --- |
| Giảm độ khó khi tiếp cận | Mục tiêu là để lập trình viên đã biết Spring Boot có thể đọc hiểu và bổ sung chức năng trong vài ngày. | Chọn cấu trúc đơn giản, quy ước thống nhất, hạn chế khái niệm do dự án tự đặt ra. |
| Giảm công sức phát triển | Với chức năng phổ biến, ưu tiên thư viện ổn định trên Maven Central nếu đáp ứng yêu cầu. | Viết mã cho nghiệp vụ và phần kết nối cần thiết; không viết lại chức năng thư viện đã cung cấp. |
| Tăng khả năng mở rộng | Thiết kế hệ thống chạy trên một máy và có thể chuyển sang nhiều máy mà không cần viết lại nghiệp vụ. | Ứng dụng không lưu phiên làm việc trong bộ nhớ của một máy; chỉ tách giao diện thay công nghệ khi chức năng tương ứng cần đến. |
| Giảm công sức vận hành | Cài đặt và theo dõi ít thành phần hạ tầng nhất có thể. | Khởi đầu với PostgreSQL. Chỉ thêm Redis, công cụ tìm kiếm hoặc hệ thống trung chuyển thông điệp (message broker) khi kết quả đo cho thấy hệ thống cần chúng. |

Các ứng dụng tuân theo [quy tắc quốc tế hóa và bản địa hóa](LOCALIZATION.md) để tách nội dung hiển thị khỏi logic nghiệp vụ, và [quy tắc phân bổ cổng](../operations/OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ) để cấu hình tường minh các dịch vụ do Inuz quản lý.

## Kiến trúc tổng thể

### Modular Monolith làm điểm xuất phát

Inuz chọn kiến trúc Modular Monolith: toàn bộ hệ thống được đóng gói và triển khai thành một ứng dụng Spring Boot, còn mã nguồn được chia thành các module có ranh giới rõ, mỗi module sở hữu dữ liệu và quy tắc nghiệp vụ của chính nó. Lý do chọn hướng này thay cho microservices là chi phí vận hành. Microservices đòi hỏi cơ chế tìm địa chỉ dịch vụ (service discovery), theo dõi yêu cầu qua nhiều dịch vụ (distributed tracing), quản lý phiên bản giao diện giữa các dịch vụ và nhiều quy trình triển khai. Inuz tránh chi phí này khi một ứng dụng vẫn đáp ứng yêu cầu. Modular Monolith vẫn giữ lợi ích quan trọng nhất của microservices là ranh giới module. Khi một module như chat hoặc search chịu tải lớn, việc tách cần chuyển module thành ứng dụng độc lập, thay giao tiếp trong bộ nhớ bằng giao tiếp qua mạng hoặc message broker, đồng thời xác định dữ liệu, giao dịch, tương thích và phục hồi.

Để kiểm tra các module có tuân thủ quy tắc phụ thuộc hay không, Inuz dùng Spring Modulith [4](https://docs.spring.io/spring-modulith/reference/). Thư viện này kiểm tra trong lúc chạy kiểm thử rằng module A không truy cập các lớp nội bộ của module B, sinh sơ đồ module từ mã nguồn, và cung cấp cơ chế sự kiện giữa các module kèm event publication registry, tức nơi lưu trạng thái chuyển giao sự kiện đến từng thành phần nhận. Việc lưu và gửi lại sự kiện cần cấu hình và kiểm thử theo [quy tắc xử lý sự kiện](#event-driven-architecture-giữa-các-module). Spring Modulith phải tương thích với Spring Boot 4 và Spring Framework 7 [2](https://www.infoq.com/news/2025/11/spring-news-roundup-nov17-2025).

### Ba nhóm module: platform, feature và app

Mã nguồn của Inuz thuộc về một trong ba nhóm, và chiều phụ thuộc giữa các nhóm đi theo một hướng: app phụ thuộc vào feature và platform, feature phụ thuộc vào platform, còn platform chỉ phụ thuộc vào thư viện bên ngoài và các module platform cần thiết; `platform/core` không phụ thuộc vào module platform khác. Mọi quan hệ phụ thuộc phải không tạo vòng. Khi một feature cần dữ liệu của feature khác, nó gọi qua giao diện công khai hoặc lắng nghe domain event của feature đó.

| **Nhóm** | **Nội dung** | **Được phụ thuộc vào** |
| --- | --- | --- |
| platform | Các module nền tảng dùng chung theo nhu cầu: danh tính, tenant, GraphQL, lưu tệp, thông báo, tìm kiếm. | Thư viện bên ngoài và giao diện công khai của module platform cần thiết; core không phụ thuộc module platform khác. |
| feature | Các khối nghiệp vụ bật hoặc tắt theo từng sản phẩm: danh mục, đơn hàng, đặt chỗ, nội dung. | platform, và gói contract của feature khác |
| app | Ứng dụng khởi chạy, khai báo các module platform và feature cần dùng cùng cấu hình của sản phẩm. | platform và feature |

### Thư mục và namespace

Quy ước đường dẫn dự án Gradle phân chia module thành ba nhóm `platform/`, `feature/` và `app/`; mỗi module nằm trong thư mục nhóm của nó với tên ngắn gọn, ví dụ platform/iam/ hay feature/ordering/. Cách này giữ quan hệ cha con rõ ràng: tên nhóm là thư mục cha, tên module là thư mục con, và tên nhóm và module không bị gộp thành một tên thư mục. Tên nhóm xuất hiện nhất quán ở ba nơi: đường dẫn thư mục, đường dẫn dự án Gradle và tên gói Java.

**Cách đặt tên của module và gói thư viện khi xuất bản**

| **Module** | **Đường dẫn Gradle** | **Gói Java gốc** | **Artifact khi xuất bản** |
| --- | --- | --- | --- |
| Danh tính (platform) | :platform:iam | els.inuz.platform.iam | els.inuz:inuz-platform-iam |
| Đơn hàng (feature) | :feature:ordering | els.inuz.feature.ordering | els.inuz:inuz-feature-ordering |
| Ứng dụng thương mại điện tử (app) | :app:ecommerce | els.inuz.app.ecommerce | els.inuz:inuz-app-ecommerce |

**Quy ước tổ chức thư mục và trách nhiệm**

| **Thư mục** | **Vai trò** |
| --- | --- |
| build-logic/ | Các plugin Gradle chứa cấu hình xây dựng dùng chung cho mọi module. |
| bom/ | Inuz BOM xác định phiên bản thống nhất của các gói thư viện nội bộ khi cần xuất bản nhiều gói. |
| gradle/libs.versions.toml | Danh mục phiên bản thư viện bên ngoài. |
| settings.gradle.kts | Khai báo module theo nhóm (mã nguồn bên dưới). |
| platform/ | Nhóm module nền tảng: core, tenancy, iam, graphql, storage, notification, search, jobs, settings, realtime. Chức năng từng module ở [Danh mục module nền tảng](MODULE_DESIGN.md#danh-mục-module-nền-tảng). |
| feature/ | Nhóm module chức năng: catalog, ordering, payment, booking, vendor, content, social, tasks, gallery. Chức năng từng module ở [Module chức năng và cách ghép thành sản phẩm](MODULE_DESIGN.md#module-chức-năng-và-cách-ghép-thành-sản-phẩm). |
| app/ | Nhóm ứng dụng khởi chạy: ecommerce, restaurant, community. |

Tệp `settings.gradle.kts` khai báo các module theo nhóm. Danh mục trong ví dụ minh họa các nhóm có thể phát triển; không tạo dự án Gradle trống hoặc module chưa cần chỉ để khớp danh mục. Chỉ liệt kê những dự án thực sự có tệp xây dựng; nếu một dự án đã khai báo bị thiếu, quá trình cấu hình phải thất bại thay vì bỏ qua. Gradle tạo dự án trung gian :platform, :feature, :app cho mỗi thư mục nhóm, nhờ đó đường dẫn dự án phản ánh đúng quan hệ cha con. Plugin chứa quy ước xây dựng dùng chung đặt tên tệp phân phối theo mẫu `inuz-<group>-<module>` nên hai module cùng tên ở hai nhóm khác nhau không trùng tên tệp phân phối [18](https://docs.gradle.org/current/userguide/version_catalogs.html).

**settings.gradle.kts: khai báo module theo nhóm (Kotlin)**

```kotlin
rootProject.name = "inuz"

val moduleGroups = mapOf(
    "platform" to listOf("core", "tenancy", "iam", "graphql"),
    "feature" to listOf("catalog", "ordering"),
    "app" to listOf("ecommerce"),
)

moduleGroups.forEach { (group, modules) ->
    modules.forEach { module ->
        check(file("$group/$module/build.gradle.kts").isFile) {
            "Missing build file for $group/$module"
        }
        include(":$group:$module")
    }
}
```

Định danh thành phần trong Gradle gồm nhóm và tên dự án, độc lập với tên tệp JAR. Mã xây dựng dùng nhóm `els.inuz.platform`, `els.inuz.feature`, `els.inuz.app` hoặc `els.inuz.tools` theo vị trí dự án. Nhờ đó, `app/sample` và `feature/sample` không bị nhận là cùng một thành phần. Quy ước tọa độ xuất bản trong bảng là đích của quy trình phát hành sau này; khi có quy trình đó, cấu hình rõ nhóm `els.inuz` và tên gói có cả nhóm lẫn tên module, không suy ra từ tên dự án cuối cùng.

Spring Modulith nhận diện module từ các gói con trực tiếp của gói chứa lớp `@SpringBootApplication`. Việc nhận diện này dùng cho mô hình module và kiểm tra phụ thuộc, không thay thế việc Spring đăng ký bean, entity, repository hoặc tài nguyên GraphQL và Flyway. Vì module của Inuz nằm dưới els.inuz.platform và els.inuz.feature, lớp khởi chạy của mỗi ứng dụng khai báo thêm hai gói gốc này bằng thuộc tính additionalPackages của @Modulithic, và bật useFullyQualifiedModuleNames để hai module cùng tên ở hai nhóm khác nhau không trùng định danh [5](https://docs.spring.io/spring-modulith/docs/2.0.10/api/org/springframework/modulith/Modulithic.html).

Các module được ứng dụng chọn thông qua cấu hình build và đăng ký thành phần theo [cách ghép module](MODULE_DESIGN.md#ghép-module-thành-một-ứng-dụng). Kiểm tra cả mô hình module và việc khởi chạy ứng dụng thực tế.

**Lớp khởi chạy của ứng dụng thương mại điện tử (Java)**

```java
package els.inuz.app.ecommerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;

@SpringBootApplication
@Modulithic(
    systemName = "Inuz E-Commerce",
    additionalPackages = {"els.inuz.platform", "els.inuz.feature"},
    useFullyQualifiedModuleNames = true
)
public class EcommerceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EcommerceApplication.class, args);
    }
}
```

### Kiến trúc bên trong module: Hexagonal kết hợp phân lớp

Mỗi module của Inuz theo Hexagonal Architecture, còn gọi là Ports and Adapters [6](https://alistair.cockburn.us/hexagonal-architecture/). Ý tưởng cốt lõi là đặt logic nghiệp vụ ở trung tâm và cách ly nó khỏi công nghệ bên ngoài như GraphQL, cơ sở dữ liệu, message broker hay cổng thanh toán. Phần lõi giao tiếp với bên ngoài qua các port, tức các giao diện Java do chính phần lõi định nghĩa. Mỗi công nghệ cụ thể được gắn vào một port qua adapter, tức lớp hiện thực port đó bằng công nghệ ấy. Cách làm này đảo chiều phụ thuộc của kiến trúc phân lớp truyền thống [8](https://martinfowler.com/bliki/PresentationDomainDataLayering.html): thay vì tầng nghiệp vụ gọi xuống tầng dữ liệu, tầng nghiệp vụ khai báo thứ nó cần dưới dạng port, và adapter của cơ sở dữ liệu phụ thuộc ngược vào port đó.

Trong kiến trúc Hexagonal, giao diện Java được sử dụng để xác định những thao tác mà một thành phần cho phép thành phần khác thực hiện.

Chẳng hạn, chức năng đặt hàng khai báo giao diện `PlaceOrderUseCase` để tiếp nhận yêu cầu tạo đơn hàng. Thành phần xử lý yêu cầu GraphQL gọi giao diện này mà không cần biết cách chức năng đặt hàng lưu dữ liệu hoặc kiểm tra các quy tắc nghiệp vụ.

Giao diện này được gọi là *inbound port*. Chỉ tạo giao diện khi cần xác định trách nhiệm hoặc tách biệt các thành phần; tránh tạo thêm giao diện chỉ để chuyển tiếp tham số giữa các lớp mà không mang lại lợi ích.

Mỗi inbound port mô tả một thao tác nghiệp vụ (use case). Thành phần tiếp nhận yêu cầu từ GraphQL, sự kiện hoặc tác vụ theo lịch (inbound adapter) gọi giao diện đó. Giao diện ra (outbound port) mô tả công việc mà phần nghiệp vụ cần thành phần bên ngoài thực hiện, như lưu một aggregate hoặc gửi email. Lớp thực hiện công việc bằng công nghệ cụ thể (outbound adapter) có thể sử dụng JPA để lưu đơn hàng, Stripe trong module payment hoặc S3 trong module storage.

**Các thành phần Hexagonal trong một module của Inuz**

| **Thành phần** | **Vai trò** | **Ví dụ trong module `ordering`** |
| --- | --- | --- |
| Domain | Đối tượng biểu diễn đơn hàng, dòng hàng, số tiền và quy tắc thay đổi dữ liệu. | Order, OrderLine, Money |
| Port vào | Giao diện cho phép yêu cầu thực hiện thao tác nghiệp vụ. | PlaceOrderUseCase, MarkOrderPaidUseCase |
| Service ứng dụng | Thực hiện thao tác, điều phối quy tắc nghiệp vụ, gọi giao diện cần thiết và quản lý giao dịch. | OrderCommandService |
| Port ra | Giao diện mà phần nghiệp vụ dùng để yêu cầu bên ngoài lấy và lưu đơn. | OrderRepository |
| Adapter vào | Chuyển yêu cầu từ GraphQL, sự kiện hoặc tác vụ thành lời gọi port vào. | OrderGraphQlController, PaymentEventHandler |
| Adapter ra | Thực hiện giao diện lưu đơn bằng một công nghệ cụ thể. | JpaOrderRepositoryAdapter |

Quy tắc phụ thuộc đi theo một chiều: adapter phụ thuộc vào application, application phụ thuộc vào domain, và domain chỉ sử dụng kiểu dữ liệu và sự kiện công khai cần thiết, cùng các lớp nền dùng chung được quy định rõ ở phần dưới; không phụ thuộc application hoặc adapter. Nhờ quy tắc này, đội phát triển đổi công nghệ kết nối với phần nghiệp vụ, ví dụ thay Stripe bằng cổng thanh toán nội địa hoặc thay JPA bằng jOOQ cho một truy vấn, bằng cách viết adapter mới trong khi domain và use case giữ nguyên. Quy tắc này cũng cho phép kiểm thử domain và use case mà không cần Spring hay cơ sở dữ liệu ([Chiến lược kiểm thử](../operations/OPERATIONS_AND_TESTING.md#chiến-lược-kiểm-thử)).

Về ánh xạ cơ sở dữ liệu, Inuz chọn cách thực dụng: entity trong gói domain có thể mang annotation `jakarta.persistence` và annotation Hibernate cần cho ánh xạ dữ liệu như `@TenantId`, thay vì tách thành mô hình domain và mô hình lưu trữ với một lớp ánh xạ ở giữa. Lựa chọn này giảm mã phải viết và số khái niệm phải học, phù hợp với [hai nguyên tắc giảm độ phức tạp và công sức](#bốn-nguyên-tắc-thiết-kế). Đổi lại, domain phụ thuộc vào đặc tả JPA và phần ánh xạ Hibernate được sử dụng. Quy tắc ArchUnit cho phép các annotation ánh xạ cần thiết và chặn phụ thuộc Spring (`org.springframework`), lớp truy cập cơ sở dữ liệu hoặc phiên Hibernate trong domain. Module nào cần cô lập hoàn toàn domain khỏi JPA thì tách mô hình lưu trữ và ánh xạ bằng MapStruct trong adapter ra. Port ra giữ nguyên, nên các lớp còn lại không bị ảnh hưởng.

Các lớp cơ sở dùng chung, như `TenantScopedEntity` và `AggregateRoot`, có thể nằm trong giao diện công khai của `platform/core` để các module sử dụng; chúng không truy cập `platform/tenancy`. Module tenancy cung cấp cơ chế xác định tenant và thiết lập quyền truy cập cơ sở dữ liệu theo [quy tắc cô lập tenant](TENANCY_AND_DATA.md#lựa-chọn-của-inuz-shared-schema-với-hai-lớp-bảo-vệ). Chỉ sử dụng lớp cơ sở có các trường và hành vi phù hợp với bảng dữ liệu.

### Domain-Driven Design cho mô hình nghiệp vụ

Inuz dùng Domain-Driven Design (DDD) để tổ chức mô hình nghiệp vụ trong phần lõi [7](https://www.domainlanguage.com/ddd/reference/). DDD có hai nhóm kỹ thuật. Nhóm chiến lược (strategic) trả lời câu hỏi chia hệ thống thành những phần nào. Nhóm chiến thuật (tactical) trả lời câu hỏi viết mô hình bên trong từng phần ra sao.

Mỗi module nghiệp vụ giữ mô hình và ý nghĩa của các thuật ngữ thuộc phạm vi của mình (bounded context). Các module hỗ trợ kỹ thuật không cần tự tạo mô hình nghiệp vụ theo DDD. Ví dụ, "sản phẩm" trong feature/catalog mang giá, mô tả và biến thể, còn "sản phẩm" trong feature/ordering chỉ là một dòng hàng gồm tên, đơn giá và số lượng tại thời điểm đặt. Hai module vì vậy giữ hai mô hình khác nhau thay vì dùng chung một lớp Product, và dữ liệu đi qua ranh giới qua gói contract hoặc qua domain event. Khi tích hợp với hệ thống bên ngoài, adapter ra đóng vai anti-corruption layer: nó dịch mô hình của bên ngoài (ví dụ đối tượng PaymentIntent của Stripe) sang ngôn ngữ của domain, để thuật ngữ bên ngoài không lan vào phần lõi.

**Khái niệm DDD chiến thuật và cách Inuz áp dụng**

| **Khái niệm** | **Cách Inuz áp dụng** | **Ví dụ** |
| --- | --- | --- |
| Entity | Đối tượng có định danh và vòng đời; định danh là UUID. | Order |
| Value object | Đối tượng bất biến, xác định bởi giá trị và không có định danh. | Money, Address |
| Aggregate và aggregate root | Nhóm đối tượng cùng thay đổi trong một transaction; bên ngoài chỉ truy cập qua root. | Order là root của các OrderLine |
| Repository | Port ra cho từng aggregate root, chỉ có thao tác theo root. | OrderRepository |
| Domain service | Quy tắc nghiệp vụ không thuộc về một entity cụ thể. | PricingPolicy |
| Domain event | Sự kiện đã xảy ra trong nghiệp vụ, do aggregate root phát ra. | OrderStatusChanged |

Ba quy tắc về aggregate giữ cho mô hình dễ mở rộng. Thứ nhất, với nghiệp vụ sử dụng aggregate, ưu tiên một giao dịch chỉ thay đổi một aggregate root và các đối tượng mà nó quản lý. Nếu một quy tắc bắt buộc dữ liệu phải nhất quán ngay khi giao dịch kết thúc, xác định lại ranh giới và ghi rõ cách bảo đảm quy tắc đó; không tách giao dịch chỉ để tuân theo mẫu kiến trúc. Thứ hai, aggregate tham chiếu đến aggregate khác, kể cả của module khác, bằng định danh UUID thay vì giữ đối tượng, nên không có quan hệ JPA đi xuyên module. Thứ ba, khi nghiệp vụ cho phép các phần dữ liệu nhất quán sau một khoảng thời gian, aggregate đầu tiên ghi nhận domain event; thành phần nhận xử lý và cập nhật aggregate khác trong giao dịch của nó. Đây là nhất quán sau cùng (eventual consistency). Trong thời gian chờ, ứng dụng phải phản ánh đúng trạng thái; không báo dữ liệu đã cập nhật ở module khác nếu chưa có kết quả.

Mức áp dụng DDD thay đổi theo độ phức tạp của module. Các module có nhiều quy tắc nghiệp vụ như ordering, booking và payment áp dụng aggregate, value object và domain event khi các khái niệm này làm rõ quy tắc cần bảo đảm. Các module chủ yếu lưu và đọc dữ liệu như settings hay gallery dùng mô hình đơn giản gồm entity và repository, nhưng giữ cùng cấu trúc gói để người đọc chuyển giữa các module mà không phải làm quen lại.

**Lớp cơ sở ghi nhận sự kiện nghiệp vụ trong `platform/core` (Java)**

```java
@MappedSuperclass
public abstract class AggregateRoot extends TenantScopedEntity {

    @Transient
    private final List<Object> domainEvents = new ArrayList<>();

    protected void registerEvent(Object event) {
        domainEvents.add(event);
    }

    public Collection<Object> domainEvents() {
        return List.copyOf(domainEvents);
    }


    public void clearDomainEvents() {
        domainEvents.clear();
    }
}
```

**Aggregate root Order của module ordering: quy tắc chuyển trạng thái nằm trong domain (Java)**

```java
@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends AggregateRoot {

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private UUID customerId;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "order_id")
    private List<OrderLine> lines = new ArrayList<>();

    public void markPaid() {
        if (status == OrderStatus.PAID) {
            return; // Idempotent transition
        }
        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessException(OrderError.INVALID_STATE);
        }
        status = OrderStatus.PAID;
        registerEvent(new OrderStatusChanged(getTenantId(), getId(), status.name()));
    }
}
```

Domain ghi nhận sự kiện dưới dạng đối tượng Java. Application hoặc adapter công bố chúng khi giao dịch ghi dữ liệu còn hiệu lực, để việc lưu sự kiện và dữ liệu nghiệp vụ có thể cùng hoàn tất hoặc cùng bị hủy. Chỉ xóa danh sách sự kiện trong đối tượng sau khi bàn giao thành công cho cơ chế công bố; nếu giao dịch bị hủy thì không dùng lại đối tượng đã thay đổi như dữ liệu đã lưu. Nếu dùng `@DomainEvents` và `@AfterDomainEventPublication` của Spring Data, đặt phần tích hợp tại adapter thay vì đưa annotation Spring vào domain. Ví dụ trên chỉ minh họa ghi nhận sự kiện, không tự công bố sự kiện.

### Event-Driven Architecture giữa các module

Khi một hành động ở module này kích hoạt phản ứng ở module khác, Inuz phối hợp bằng sự kiện thay vì gọi trực tiếp [9](https://martinfowler.com/articles/201701-event-driven.html). Event-Driven Architecture trong Inuz có bốn dạng, khác nhau về phạm vi và cơ chế vận chuyển.

**Các dạng sự kiện trong Inuz**

| **Dạng** | **Phạm vi** | **Cơ chế** | **Bảo đảm** |
| --- | --- | --- | --- |
| Domain event nội bộ | Trong một module | Aggregate root gọi `registerEvent`; application hoặc adapter công bố trong giao dịch ghi dữ liệu. | Thành phần nhận đồng bộ có thể chạy trong cùng giao dịch; chỉ công bố tác động bên ngoài sau khi dữ liệu được lưu thành công. |
| Sự kiện giữa module | Giữa các module trong một ứng dụng | @ApplicationModuleListener của Spring Modulith, ghi vào event publication registry. | Thành phần nhận chạy sau khi giao dịch ghi dữ liệu hoàn tất. Cần lưu trạng thái và hỗ trợ gửi lại; sự kiện có thể được nhận nhiều lần. |
| Sự kiện tích hợp | Giữa các service sau khi tách module | Spring Modulith đưa sự kiện ra RabbitMQ hoặc Kafka. | Đặt điều kiện gửi lại, chống xử lý trùng và thứ tự theo cấu hình của hệ thống truyền thông điệp; kiểm chứng với hệ thống thực tế. |
| Sự kiện tới máy khách | Từ backend đến ứng dụng người dùng | GraphQL subscription qua WebSocket. | Thông báo trong lúc máy khách đang kết nối; không thay thế việc đọc trạng thái từ cơ sở dữ liệu. |

Cấu hình lưu sự kiện của Spring Modulith phải tham gia giao dịch ghi dữ liệu. Với một máy chủ ứng dụng, có thể bật `spring.modulith.events.republish-outstanding-events-on-restart=true` nếu đã kiểm thử việc gửi lại khi khởi động. Không bật cơ chế này đồng loạt cho nhiều máy chủ; phải xác định cách gửi lại mà không gây tranh chấp. Tham khảo [cấu hình sự kiện](https://docs.spring.io/spring-modulith/reference/appendix.html) và [cách làm việc với sự kiện](https://docs.spring.io/spring-modulith/reference/events.html).

Một sự kiện có thể tới thành phần xử lý nhiều lần, nên thao tác phải tránh tạo thêm tác động khi nhận lại (idempotent). Ví dụ, markPaid kiểm tra trạng thái hiện tại và thoát ngay khi đơn đã ở trạng thái PAID. Tên sự kiện đặt ở thì quá khứ, như OrderPlaced. Nội dung sự kiện không thay đổi sau khi tạo và chỉ chứa định danh cùng dữ kiện thành phần nhận cần. Sự kiện liên quan tenant mang mã tenant và định danh nghiệp vụ ổn định; thành phần nhận xác lập phạm vi tenant từ nguồn nội bộ đáng tin cậy trước khi truy cập dữ liệu. Không chuyển thông tin bí mật hoặc phụ thuộc vào ngữ cảnh HTTP còn tồn tại. Nếu tác động ra bên ngoài, như gửi thư hoặc gọi cổng thanh toán, dùng khóa nhận diện thao tác hay cơ chế sẵn có để tránh gửi lặp và xác định kết quả khi có lỗi. Khi cần thêm thông tin vào sự kiện, thêm trường mới và giữ nguyên trường cũ để các handler hiện có tiếp tục chạy.
Ở mức use case, Inuz tách lệnh và truy vấn. Port vào thay đổi trạng thái đặt tên theo hành động, như PlaceOrderUseCase; port vào chỉ đọc có hậu tố QueryUseCase. Truy vấn đọc phức tạp có thể dùng adapter ra với jOOQ để đọc bảng do module sở hữu mà không nạp aggregate. Vẫn phải kiểm tra quyền, phạm vi tenant và quy tắc xóa mềm; không truy vấn bảng nội bộ của module khác.

### Cấu trúc gói và quy tắc phụ thuộc

Cấu trúc gói của mỗi module phản ánh các [thành phần Hexagonal](#kiến-trúc-bên-trong-module-hexagonal-kết-hợp-phân-lớp). Gói `contract` chứa các giao diện, sự kiện và kiểu dữ liệu mà module cho phép module khác sử dụng. Lớp cơ sở nền tảng chỉ được công bố khi thực sự cần dùng chung theo [quy tắc bên trong module](#kiến-trúc-bên-trong-module-hexagonal-kết-hợp-phân-lớp). Gói này được mở ra bên ngoài bằng @NamedInterface, còn các gói còn lại là nội bộ và bị Spring Modulith chặn khi module khác truy cập [4](https://docs.spring.io/spring-modulith/reference/).

Phân nhóm bên trong từng lớp kiến trúc theo [quy ước trách nhiệm](../development/CODE_CONVENTIONS.md#phân-gói-theo-trách-nhiệm). Chẳng hạn, `contract.error` chứa danh mục mã lỗi của module; `contract.identity` chứa các giao diện và kiểu danh tính. Khi tách gói công khai, mỗi gói con khai báo cùng `@NamedInterface("contract")`; Modulith hợp nhất chúng thành giao diện logic `contract`. Annotation ở `contract` không tự công bố các lớp trong gói con. Việc phân gói không mở thêm quyền truy cập lớp nội bộ hoặc thay chiều phụ thuộc giữa các module.

**Các gói của một module và quan hệ phụ thuộc**

| **Gói** | **Nội dung** | **Được phụ thuộc vào** |
| --- | --- | --- |
| contract | Giao diện tiếp nhận thao tác công khai, sự kiện công khai và kiểu dữ liệu đi kèm; lớp cơ sở nền tảng được quy định rõ. | Không phụ thuộc gói nội bộ của module |
| domain | Các đối tượng nghiệp vụ, quy tắc nghiệp vụ và sự kiện nội bộ. | contract của module và kiểu dữ liệu/lớp cơ sở công khai cần thiết từ platform; không phụ thuộc domain của module khác |
| application | Lớp thực hiện giao diện tiếp nhận thao tác, điều phối nghiệp vụ và giao dịch. | domain, application.port, contract của module và contract của module khác được phép |
| application.port.inbound | Port vào dùng nội bộ trong module, như PlaceOrderUseCase. | domain |
| application.port.outbound | Port ra mà phần lõi cần, như OrderRepository. | domain |
| adapter.inbound.graphql<br>adapter.inbound.event<br>adapter.inbound.job | Lớp nhận yêu cầu GraphQL, nhận sự kiện hoặc chạy tác vụ theo lịch. | application.port.inbound, contract của module và contract của module khác được phép |
| adapter.outbound.persistence<br>adapter.outbound.gateway | Adapter JPA, client dịch vụ ngoài như Stripe, S3, email. | application.port.outbound, domain |
| config | Auto-configuration và ràng buộc thuộc tính cấu hình của module. | Mọi gói trong module |

Một port vào nằm ở contract khi module khác hoặc lớp phối hợp của ứng dụng cần gọi nó, và nằm ở application.port.inbound khi chỉ adapter vào của chính module dùng. Cả hai loại đều do lớp điều phối ứng dụng thực hiện. Giao diện công khai và kiểu dữ liệu của nó không trả về entity, aggregate, repository hoặc lớp bên trong module. Nếu một ứng dụng cần kết hợp dữ liệu của hai module, chỉ dùng các giao diện công khai; không đưa quan hệ JPA xuyên module.

**Giao diện và các lớp thực hiện thao tác đánh dấu đơn đã thanh toán (Java)**

Ví dụ gồm các đoạn lớp tách riêng, lược bỏ import và cấu hình tích hợp. Giao diện ở contract khi ứng dụng cần gọi từ thành phần phối hợp thanh toán và đơn hàng. Chỉ gọi thao tác sau khi xác minh kết quả thanh toán, quyền và phạm vi tenant; ví dụ không phải toàn bộ quy trình thanh toán.

```java
// els.inuz.feature.ordering.contract
public interface MarkOrderPaidUseCase {
    void markPaid(UUID orderId);
}
```

```java
// els.inuz.feature.ordering.application.port.outbound
public interface OrderRepository {
    Optional<Order> findById(UUID id);
    Order save(Order order);
}
```

```java
// els.inuz.feature.ordering.application
@Service
@RequiredArgsConstructor
class OrderCommandService implements MarkOrderPaidUseCase {

    private final OrderRepository orders;

    @Override
    @Transactional
    public void markPaid(UUID orderId) {
        Order order = orders.findById(orderId)
            .orElseThrow(() -> new BusinessException(OrderError.NOT_FOUND));
        order.markPaid();
        orders.save(order);
    }
}
```

```java
// els.inuz.feature.ordering.adapter.outbound.persistence
interface SpringDataOrderRepository extends JpaRepository<Order, UUID> { }

@Repository
@RequiredArgsConstructor
class JpaOrderRepositoryAdapter implements OrderRepository {

    private final SpringDataOrderRepository jpa;

    @Override
    public Optional<Order> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Order save(Order order) {
        return jpa.save(order);
    }
}
```

**package-info.java của gói contract: mở gói ra cho module khác (Java)**

```java
@org.springframework.modulith.NamedInterface("contract")
package els.inuz.feature.ordering.contract;
```

**package-info.java của module: khai báo phụ thuộc được phép (Java)**

```java
@org.springframework.modulith.ApplicationModule(
    displayName = "Ordering",
    allowedDependencies = {
        "els.inuz.feature.catalog :: contract",
        "els.inuz.platform.core :: contract",
        "els.inuz.platform.tenancy :: contract",
        "els.inuz.platform.iam :: contract"
    }
)
package els.inuz.feature.ordering;
```

Đặt các kiểu công khai vào gói được đánh dấu `@NamedInterface`. Không đặt lớp nội bộ ở gói gốc module chỉ để vượt qua kiểm tra mặc định của Spring Modulith. Khi payment là phần bắt buộc của một module chức năng, khai báo phụ thuộc vào `els.inuz.feature.payment :: contract`. Nếu payment là module tùy chọn theo sản phẩm, để lớp phối hợp trong ứng dụng sử dụng cả hai giao diện công khai (xem [ví dụ phối hợp](MODULE_DESIGN.md#phối-hợp-giữa-module-bằng-sự-kiện)). Không khai báo phụ thuộc vào module không có trong ứng dụng hoặc dựa vào cờ bật/tắt để bỏ phụ thuộc lúc biên dịch.

Hai kiểm tra chạy trong quy trình tích hợp liên tục (CI) để giữ cấu trúc này. Kiểm tra thứ nhất là ApplicationModules.of(...).verify() của Spring Modulith, xác minh chiều phụ thuộc giữa các module và chặn truy cập vào gói nội bộ. Kiểm tra thứ hai là các quy tắc ArchUnit [62](https://www.archunit.org/) cho cấu trúc Hexagonal bên trong từng module.

**Quy tắc ArchUnit cho cấu trúc Hexagonal của module ordering (Java)**

```java
@AnalyzeClasses(packages = "els.inuz.feature.ordering")
class OrderingArchitectureTest {

    @ArchTest
    static final ArchRule domainIsIndependent =
        noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("..application..", "..adapter..", "org.springframework..");

    @ArchTest
    static final ArchRule applicationDoesNotUseAdapters =
        noClasses().that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAPackage("..adapter..");
}
```

[Điều hướng tài liệu](../INDEX.md)
