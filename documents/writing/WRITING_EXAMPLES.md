[Điều hướng tài liệu](../INDEX.md)

# Ví dụ biên tập ngôn ngữ và lối hành văn

Các ví dụ minh họa [nguyên tắc ngôn ngữ và cách diễn đạt](LANGUAGE_AND_WRITING.md). Mỗi ví dụ gồm đoạn trích từ tài liệu nguồn, nội dung sau khi biên tập và nhận xét giải thích lý do. Nguồn và kết quả của từng đợt rà soát được dẫn tại nhóm ví dụ tương ứng. Chỉ trích đoạn liên quan để minh họa cách viết; khi biên tập toàn bộ tài liệu, phải đối chiếu và giữ đầy đủ các yêu cầu trong phần còn lại của tài liệu nguồn. Các ví dụ không thay thế đặc tả kỹ thuật.

Các liên kết nguồn dẫn đến nội dung tại commit cố định của Inuz, để không thay đổi theo những lần sửa sau. Thông tin về lần đánh giá và nơi lưu kết quả nằm trong [ghi chú rà soát](../records/notes/07_0.1.3.0_26122026_language-and-writing-review.md).

## Ví dụ 1 — Diễn đạt quá cô đọng

Nguồn: [documents/DEVELOPMENT_GUIDE.md — dòng 14](https://github.com/rango-udi/inuz/blob/9bc0e3993239c5d0916dd0e08e655e3e9f4507aa/documents/DEVELOPMENT_GUIDE.md#L14).

**Nội dung trước khi biên tập**

> Chỉ tách abstraction dùng chung khi có nhu cầu thật và ngữ nghĩa chung; giữ khác biệt về quyền, vòng đời, lỗi.

**Nội dung sau khi biên tập**

> Chỉ xây dựng thành phần dùng chung khi nhiều chức năng cần thực hiện cùng một công việc. Trước khi đưa các chức năng vào một thành phần dùng chung, cần đối chiếu cách phân quyền, quá trình xử lý và cách xử lý lỗi của từng chức năng. Nếu các yêu cầu này khác nhau, giữ phần xử lý tương ứng trong từng chức năng.

**Đánh giá**

Những cụm từ như “abstraction”, “nhu cầu thật”, “ngữ nghĩa chung” và “vòng đời” không giải thích đầy đủ điều người phát triển cần thực hiện. Bản biên tập nêu đối tượng cần dùng chung, điều kiện và cách xử lý khi các chức năng có yêu cầu khác nhau. Khi áp dụng vào bảng quy tắc, vẫn giữ tiêu chí kiểm tra ở cột bên cạnh: so sánh ít nhất hai trường hợp sử dụng hoặc xác định lý do cần tách thành phần theo công nghệ.

## Ví dụ 2 — Sử dụng quá nhiều thuật ngữ tiếng Anh trong câu

Nguồn: [documents/CLI_CONTRACT.md — dòng 178](https://github.com/rango-udi/inuz/blob/9bc0e3993239c5d0916dd0e08e655e3e9f4507aa/documents/CLI_CONTRACT.md#L178).

**Nội dung trước khi biên tập**

> Khởi động container theo dependency được khai báo trong Docker Compose. Nếu không chọn phạm vi, lệnh khởi động toàn bộ stack của profile hiện tại. Có thể yêu cầu build image trước và chờ health check hoàn tất.

**Nội dung sau khi biên tập**

> Lệnh `start` khởi động các container theo quan hệ phụ thuộc giữa những dịch vụ được khai báo trong Docker Compose. Khi người dùng không chỉ định dịch vụ cần khởi động, lệnh khởi động tất cả dịch vụ được bật trong cấu hình môi trường đã chọn. Người dùng có thể sử dụng `--build` để tạo lại image trước khi khởi động và `--wait` để chờ các dịch vụ đạt trạng thái sẵn sàng.

**Đánh giá**

Người đọc phải hiểu đồng thời `dependency`, `stack`, `profile`, `build` và `health check` mới có thể hiểu hành vi của lệnh. Bản biên tập diễn giải hành vi bằng tiếng Việt, đồng thời giữ nguyên các định danh kỹ thuật để người đọc có thể sử dụng lệnh chính xác.

## Ví dụ 3 — Dùng từ khóa thay cho mô tả cách thực hiện

Nguồn: [documents/OPERATIONS_AND_TESTING.md — dòng 34](https://github.com/rango-udi/inuz/blob/9bc0e3993239c5d0916dd0e08e655e3e9f4507aa/documents/OPERATIONS_AND_TESTING.md#L34).

**Nội dung trước khi biên tập**

> Cấu hình Compose phải truyền cổng lắng nghe vào ứng dụng và từng dịch vụ, đồng bộ mapping host/container, URL hoặc DSN kết nối, health check, migration, backup, restore, metrics và reverse proxy.

**Nội dung sau khi biên tập**

> Cấu hình Docker Compose phải xác định cổng mà mỗi dịch vụ sử dụng để tiếp nhận kết nối. Nếu dịch vụ cần được truy cập từ bên ngoài container, cấu hình phải xác định thêm cổng công bố trên máy chủ.
>
> Khi thay đổi cổng của dịch vụ, cần cập nhật địa chỉ kết nối được sử dụng bởi ứng dụng, các lệnh kiểm tra trạng thái hoạt động, công cụ thay đổi cấu trúc cơ sở dữ liệu, công cụ sao lưu và phục hồi dữ liệu, hệ thống thu thập chỉ số và máy chủ chuyển tiếp yêu cầu.

**Đánh giá**

Việc liệt kê hàng loạt từ khóa không giúp người đọc hiểu mối quan hệ giữa các thành phần và những thay đổi họ cần thực hiện. Bản biên tập phân biệt cấu hình cổng với những thành phần cần đồng bộ. Các yêu cầu còn lại của đoạn nguồn, gồm cổng bên trong container, không sử dụng cổng mặc định, quyền truy cập và kiểm soát mạng, không bị thay thế hoặc lược bỏ.

## Ví dụ 4 — Giải thích thuật ngữ bằng những thuật ngữ khác

Nguồn: [documents/ARCHITECTURE.md — dòng 129](https://github.com/rango-udi/inuz/blob/9bc0e3993239c5d0916dd0e08e655e3e9f4507aa/documents/ARCHITECTURE.md#L129).

**Nội dung trước khi biên tập**

> Tạo port khi có trách nhiệm và ranh giới cần tách, tránh interface chỉ chuyển tiếp tham số. Port chia thành hai loại. Port vào (inbound port) mô tả những việc mà bên ngoài được yêu cầu phần lõi thực hiện, mỗi port là một use case.

**Nội dung sau khi biên tập**

> Trong kiến trúc Hexagonal, giao diện Java được sử dụng để xác định những thao tác mà một thành phần cho phép thành phần khác thực hiện.
>
> Chẳng hạn, chức năng đặt hàng khai báo giao diện `PlaceOrderUseCase` để tiếp nhận yêu cầu tạo đơn hàng. Thành phần xử lý yêu cầu GraphQL gọi giao diện này mà không cần biết cách chức năng đặt hàng lưu dữ liệu hoặc kiểm tra các quy tắc nghiệp vụ.
>
> Giao diện này được gọi là *inbound port*. Chỉ tạo giao diện khi cần xác định trách nhiệm hoặc tách biệt các thành phần; tránh tạo thêm giao diện chỉ để chuyển tiếp tham số giữa các lớp mà không mang lại lợi ích.

**Đánh giá**

Không nên yêu cầu người đọc hiểu trước khái niệm `port`, `interface`, “ranh giới” và `use case` để có thể đọc phần giới thiệu về kiến trúc. Bản biên tập giải thích qua thao tác tạo đơn hàng rồi mới đưa ra tên chính thức. Đoạn trích kết thúc ở phần giải thích inbound port; bản nguồn tiếp tục sau dấu chấm phẩy. Đây là ví dụ cho giao diện tiếp nhận thao tác; khi biên tập toàn đoạn, cần giải thích cả giao diện mà chức năng sử dụng để gọi thành phần bên ngoài (outbound port), các lớp hiện thực giao diện và quy tắc phụ thuộc.

## Ví dụ 5 — Mô tả ngắn nhưng thiếu rõ ràng

Nguồn: [documents/DEVELOPMENT_GUIDE.md — dòng 20](https://github.com/rango-udi/inuz/blob/9bc0e3993239c5d0916dd0e08e655e3e9f4507aa/documents/DEVELOPMENT_GUIDE.md#L20).

**Nội dung trước khi biên tập**

> Test tái hiện hành vi, có trường hợp sai và ranh giới; ghi đúng scope của kết quả. Không dùng mock, syntax hay build làm căn cứ nghiệm thu tích hợp thật.

**Nội dung sau khi biên tập**

> Kiểm thử cần xác nhận chức năng hoạt động đúng khi nhận dữ liệu hợp lệ, đồng thời kiểm tra cách chức năng xử lý dữ liệu không hợp lệ và những trường hợp nằm tại giới hạn cho phép.
>
> Kết quả kiểm thử phải nêu rõ chức năng và môi trường đã được kiểm tra. Việc biên dịch thành công, kiểm tra cú pháp hoặc sử dụng thành phần mô phỏng không đủ để kết luận ứng dụng có thể hoạt động với cơ sở dữ liệu và các dịch vụ thực tế.

**Đánh giá**

“Trường hợp sai”, “ranh giới”, “scope” và “nghiệm thu tích hợp thật” đều là cách diễn đạt đòi hỏi người đọc tự bổ sung ngữ cảnh. Đoạn trước khi biên tập ghép nội dung hai ô của hàng Bằng chứng trong bảng quy tắc và cách kiểm tra. Bản biên tập chỉ rõ những loại dữ liệu cần kiểm tra và giới hạn của kết quả kiểm thử. Không dùng một kết quả kiểm tra có phạm vi hẹp làm bằng chứng cho phạm vi lớn hơn.

## Ví dụ 6 — Sử dụng thuật ngữ kỹ thuật không cần thiết

Nguồn: [documents/LOCALIZATION.md — dòng 16](https://github.com/rango-udi/inuz/blob/9bc0e3993239c5d0916dd0e08e655e3e9f4507aa/documents/LOCALIZATION.md#L16).

**Nội dung trước khi biên tập**

> Bundle nguồn `messages.properties` chứa nội dung tiếng Anh; bundle `messages_vi.properties` chứa bản tiếng Việt. Cấu hình ứng dụng tập hợp basename của các module được chọn bằng `spring.messages.basename` và tắt fallback theo locale của máy chủ bằng `spring.messages.fallback-to-system-locale=false`.

**Nội dung sau khi biên tập**

> Tệp `messages.properties` chứa nội dung thông báo bằng tiếng Anh. Bản dịch tiếng Việt được lưu trong tệp `messages_vi.properties`.
>
> Ứng dụng sử dụng thuộc tính `spring.messages.basename` để xác định các nhóm tệp thông báo cần nạp từ những module được sử dụng. Thuộc tính `spring.messages.fallback-to-system-locale` được đặt thành `false` để ngôn ngữ của máy chủ không ảnh hưởng đến việc lựa chọn nội dung thông báo.

**Đánh giá**

Các thuật ngữ `bundle`, `basename`, `fallback` không cần xuất hiện trong phần diễn giải này, trong khi tên thuộc tính cấu hình vẫn phải được giữ nguyên. Bản biên tập giúp người đọc hiểu mục đích của các tệp và từng thuộc tính mà không phải tìm hiểu trước cách gọi của thư viện.

## Ví dụ 7 — Tiêu đề chứa thông tin dư thừa

Nguồn: [documents/MODULE_DESIGN.md — dòng 13](https://github.com/rango-udi/inuz/blob/9bc0e3993239c5d0916dd0e08e655e3e9f4507aa/documents/MODULE_DESIGN.md#L13).

**Nội dung trước khi biên tập**

> **Bảng 23.** Module nền tảng, trách nhiệm và điểm mở rộng

**Nội dung sau khi biên tập**

> **Trách nhiệm của các module nền tảng**

**Đánh giá**

Số thứ tự không cung cấp thêm thông tin nếu không có tài liệu nào dùng nó để tham chiếu; tên bảng phải giúp người đọc nhận biết nội dung. Khi loại bỏ số, cập nhật các tham chiếu theo tên chủ đề. Việc đổi tiêu đề không được làm mất nội dung trong bảng, trong đó có các cột trách nhiệm và điểm mở rộng.

## Các ví dụ bổ sung từ đợt chuẩn hóa khung dự án

Ví dụ 8–13 ghi nhận kết quả biên tập trong đợt rà soát [19_0.2.1.0](../records/updates/19_0.2.1.0_29122026_language-standardization.md). Các nhận xét đánh giá khả năng đọc hiểu và việc giữ đủ điều kiện kỹ thuật; không phải kết luận rằng mọi câu chứa thuật ngữ tiếng Anh đều sai. Nguồn được cố định tại commit trước khi biên tập, còn trích đoạn được giữ nguyên để đối chiếu.

## Ví dụ 8 — Giải thích công việc thay vì liệt kê thuật ngữ

Nguồn: [documents/records/updates/0.2.0.0_28122026_project-foundation-native-runtime.md — dòng 13](https://github.com/rango-udi/inuz/blob/75881adb6263027af122149c09c3453327786d1b/documents/records/updates/0.2.0.0_28122026_project-foundation-native-runtime.md#L13).

**Nội dung trước khi biên tập**

> Tạo build Gradle đa project bằng Kotlin DSL, Wrapper 9.9.4, toolchain Java 21, version catalog và convention plugin.

**Nội dung sau khi biên tập**

> Hệ thống xây dựng được tổ chức thành nhiều dự án Gradle và cấu hình bằng Kotlin DSL. Gradle Wrapper sử dụng phiên bản 9.9.4; cấu hình biên dịch yêu cầu JDK 21.
>
> Phiên bản các thư viện được khai báo trong `gradle/libs.versions.toml`. Những thiết lập xây dựng dùng chung được đặt trong plugin tại `build-logic/` để các dự án áp dụng thống nhất.

**Đánh giá**

Câu nguồn yêu cầu người đọc hiểu nhiều khái niệm trước khi biết chúng được dùng để làm gì. Bản biên tập giải thích vai trò và vị trí của từng thành phần, giữ nguyên phiên bản và công nghệ. Đây là ví dụ sửa một câu; các thông tin về BOM, project, kiểm thử và khóa phiên bản ở phần còn lại của đoạn nguồn phải được giữ khi biên tập toàn đoạn.

## Ví dụ 9 — Xác định đúng chủ thể của trạng thái

Nguồn: [documents/records/updates/0.2.0.0_28122026_project-foundation-native-runtime.md — dòng 15](https://github.com/rango-udi/inuz/blob/75881adb6263027af122149c09c3453327786d1b/documents/records/updates/0.2.0.0_28122026_project-foundation-native-runtime.md#L15).

**Nội dung trước khi biên tập**

> Tài khoản ứng dụng bị từ chối trạng thái sẵn sàng nếu là superuser, có BYPASSRLS, sở hữu bảng người dùng hoặc là thành viên role migration.

**Nội dung sau khi biên tập**

> Ứng dụng không được xác nhận đã sẵn sàng phục vụ nếu tài khoản kết nối PostgreSQL có quyền `SUPERUSER` hoặc `BYPASSRLS`, sở hữu bảng dữ liệu ứng dụng, hoặc là thành viên của tài khoản dùng để thực hiện thay đổi cấu trúc cơ sở dữ liệu.

**Đánh giá**

Trạng thái sẵn sàng thuộc về ứng dụng, không phải tài khoản. Cụm “bảng người dùng” có thể bị hiểu thành bảng lưu tài khoản người dùng; cần xác định đây là bảng dữ liệu ứng dụng. Giữ đủ bốn điều kiện từ chối, đồng thời không suy từ phép kiểm tra quyền tài khoản thành kết luận đã hoàn thành cơ chế cô lập dữ liệu.

## Ví dụ 10 — Mô tả thao tác tạo tệp và điều kiện đồng thời

Nguồn: [documents/records/updates/0.2.0.0_28122026_project-foundation-native-runtime.md — dòng 17](https://github.com/rango-udi/inuz/blob/75881adb6263027af122149c09c3453327786d1b/documents/records/updates/0.2.0.0_28122026_project-foundation-native-runtime.md#L17).

**Nội dung trước khi biên tập**

> Khởi tạo công bố tệp hoàn chỉnh bằng thao tác độc quyền và quyền `0600`, giữ nguyên tệp đã có.

**Nội dung sau khi biên tập**

> Bộ khởi tạo ghi đầy đủ nội dung vào tệp tạm trước khi tạo `inuz.settings`. Tệp đích chỉ được tạo nếu chưa tồn tại và có quyền `0600`, nghĩa là chỉ chủ sở hữu được đọc và ghi.
>
> Nếu nhiều tiến trình cùng khởi tạo, chỉ một tiến trình tạo được tệp; các tiến trình còn lại giữ nguyên tệp đó.

**Đánh giá**

“Công bố tệp” và “thao tác độc quyền” không cho biết người sử dụng sẽ quan sát được điều gì. Bản biên tập chỉ rõ trình tự ghi, điều kiện tạo, quyền truy cập và kết quả khi nhiều tiến trình cùng thực hiện. Tên tệp và quyền `0600` vẫn được giữ; không giản lược thành lời hứa chung rằng việc tạo tệp là “an toàn”.

## Ví dụ 11 — Phân biệt hai giới hạn áp dụng đồng thời

Nguồn: [documents/records/updates/0.2.0.0_28122026_project-foundation-native-runtime.md — dòng 21](https://github.com/rango-udi/inuz/blob/75881adb6263027af122149c09c3453327786d1b/documents/records/updates/0.2.0.0_28122026_project-foundation-native-runtime.md#L21).

**Nội dung trước khi biên tập**

> Bộ thu xác nhận sau ghi, kiểm tra chủ sở hữu kết nối và chống ghi lặp trong cửa sổ tối đa 5 phút/4.096 event ID.

**Nội dung sau khi biên tập**

> Bộ thu kiểm tra chủ sở hữu kết nối và chỉ gửi xác nhận sau khi bộ ghi hoàn tất việc ghi sự kiện.
>
> Để phát hiện sự kiện được gửi lại, bộ thu lưu tối đa 4.096 mã `eventId` gần nhất và loại những mã đã được lưu quá 5 phút. Một mã không còn trong bộ nhớ này sẽ không được dùng để phát hiện sự kiện trùng.

**Đánh giá**

Dấu `/` không xác định hai giá trị là lựa chọn, tỷ lệ hay giới hạn đồng thời. Bản biên tập giải thích điều kiện xác nhận, số lượng mã được giữ, thời gian lưu và giới hạn của việc phát hiện trùng. Không đổi hai giới hạn thành bảo đảm rằng mọi sự kiện trong 5 phút đều được nhận diện bất kể số lượng.

## Ví dụ 12 — Tách các việc kiểm tra có mục đích khác nhau

Nguồn: [documents/records/updates/0.1.12.1_28122026_security-support-status.md — dòng 29](https://github.com/rango-udi/inuz/blob/75881adb6263027af122149c09c3453327786d1b/documents/records/updates/0.1.12.1_28122026_security-support-status.md#L29).

**Nội dung trước khi biên tập**

> Rà tương đương hai ngôn ngữ và các lời dẫn đang có hiệu lực để xác nhận không còn hướng dẫn yêu cầu kênh riêng hoặc mô tả quy trình tiếp nhận đang hoạt động.

**Nội dung sau khi biên tập**

> Đối chiếu bản tiếng Việt với bản tiếng Anh để kiểm tra hai bản thể hiện cùng trạng thái chưa hỗ trợ bảo mật và chưa tiếp nhận báo cáo lỗ hổng.
>
> Rà các tài liệu dẫn tới chính sách bảo mật để xác nhận không còn hướng dẫn yêu cầu kênh báo cáo riêng hoặc mô tả một quy trình tiếp nhận đang hoạt động.

**Đánh giá**

“Rà tương đương” rút ngắn tên công việc nhưng bỏ mất đối tượng và tiêu chí kiểm tra. Bản biên tập phân biệt việc đối chiếu bản dịch với việc rà những trang dẫn tới chính sách. Trạng thái chưa hỗ trợ và chưa tiếp nhận phải được giữ ở cả hai ngôn ngữ; biên tập không được tự mở một kênh báo cáo.

## Ví dụ 13 — Hướng dẫn theo công cụ và thao tác cần thực hiện

Nguồn: [documents/development/PROJECT_SETUP.md — dòng 9](https://github.com/rango-udi/inuz/blob/75881adb6263027af122149c09c3453327786d1b/documents/development/PROJECT_SETUP.md#L9).

**Nội dung trước khi biên tập**

> Cần Bash trên Linux, một JDK 21 đầy đủ và kết nối tới nguồn dependency khi tải lần đầu. Chọn JDK bằng `JAVA_HOME`; `java` và `javac` phải thuộc cùng bộ JDK. Chạy build qua [Gradle Wrapper](../../gradlew), không dựa vào Gradle cài toàn máy.

**Nội dung sau khi biên tập**

> Máy phát triển cần có Bash trên Linux và bộ JDK 21, bao gồm cả chương trình chạy Java và trình biên dịch. Đặt `JAVA_HOME` tới thư mục của bộ JDK này để `java` và `javac` sử dụng cùng một bản cài đặt.
>
> Sử dụng Gradle Wrapper của dự án để biên dịch, kiểm thử và đóng gói. Lần chạy đầu cần kết nối mạng để tải Gradle và các thư viện chưa có trên máy.

**Đánh giá**

Bản biên tập giải thích “JDK đầy đủ” bằng những công cụ cần có và nêu việc thiết lập `JAVA_HOME`. Thay “nguồn dependency” và “chạy build” bằng mục đích tải thư viện, biên dịch, kiểm thử và đóng gói. Yêu cầu về Linux, Bash, phiên bản JDK và sử dụng Wrapper không thay đổi. Đoạn trích chỉ gồm ba câu đầu của phần nguồn; quy định Kotlin dùng cho cấu hình Gradle và Java dùng cho mã chương trình vẫn phải được giữ khi sửa toàn đoạn.

## Các ví dụ từ đợt rà soát PR #8–#13

Ví dụ 14–16 được ghi nhận trong đợt [26_0.4.1.0](../records/updates/26_0.4.1.0_01012027_recent-pr-writing-review.md). Các ví dụ áp dụng nguyên tắc về chủ thể, quan hệ giữa điều kiện và phạm vi số liệu; nhận xét cụ thể của từng PR nằm trong các bản cập nhật 20–25 được liên kết tại bản ghi đó.

## Ví dụ 14 — Nêu đúng thành phần thực hiện việc kiểm tra

Nguồn: [documents/development/PLATFORM_GUIDE.md — dòng 56](https://github.com/rango-udi/inuz/blob/2d75fef17897a181e0dac9d0146fb2337781dc34/documents/development/PLATFORM_GUIDE.md#L56).

**Nội dung trước khi biên tập**

> Trạng thái sẵn sàng còn kiểm tra quyền của tài khoản ứng dụng, quyền tạo trong schema, quyền sửa hoặc xóa kiểm toán, quyền xóa toàn bảng và việc bật, bắt buộc RLS cho các bảng dữ liệu tenant.

**Nội dung sau khi biên tập**

> Để xác định ứng dụng có sẵn sàng phục vụ hay không, `DatabaseAccessPolicy` kiểm tra quyền của tài khoản ứng dụng, gồm quyền tạo trong schema, sửa hoặc xóa kiểm toán và xóa toàn bảng; đồng thời kiểm tra các bảng dữ liệu tenant đã bật RLS và bắt buộc áp dụng RLS.

**Đánh giá**

Trạng thái là kết quả đánh giá, không phải thành phần thực hiện kiểm tra. Bản biên tập nêu tên lớp phụ trách và đối tượng được đánh giá, đồng thời giữ các nhóm quyền và hai yêu cầu bật RLS, bắt buộc áp dụng RLS. Đoạn trích chỉ giải thích việc kiểm tra; phần còn lại của hướng dẫn vẫn nêu điều kiện từ chối và giới hạn của phép kiểm tra này.

## Ví dụ 15 — Phân biệt các điều kiện có thể gây cùng một lỗi

Nguồn: [documents/reference/diagnostics/TENANT_SETTINGS.md — dòng 10](https://github.com/rango-udi/inuz/blob/2d75fef17897a181e0dac9d0146fb2337781dc34/documents/reference/diagnostics/TENANT_SETTINGS.md#L10).

**Nội dung trước khi biên tập**

> Giá trị sai kiểu/định dạng, vượt 4096 byte UTF-8, chứa NUL/Unicode lỗi; phiên bản ghi âm hoặc bằng Long.MAX_VALUE; dùng khóa không phải BOOLEAN để kiểm tra cờ

**Nội dung sau khi biên tập**

> Giá trị sai kiểu hoặc định dạng, vượt 4096 byte UTF-8, chứa NUL hoặc Unicode không hợp lệ; phiên bản ghi là số âm hoặc bằng `Long.MAX_VALUE`; hoặc dùng khóa không phải BOOLEAN để kiểm tra cờ

**Đánh giá**

Đoạn trích là ô điều kiện của `INUZ-TENANTSETTINGS-E0002`, không phải toàn bộ dòng chẩn đoán. Dấu gạch chéo và cụm “phiên bản ghi âm” làm người đọc khó nhận ra các trường hợp độc lập. Bản biên tập dùng “hoặc” và “là số âm”, giữ giới hạn 4096 byte UTF-8 cùng giá trị `Long.MAX_VALUE`. Khi sửa cả dòng, vẫn phải giữ mã, mức, thông báo nguồn và cách khôi phục dữ liệu sai kiểu.

## Ví dụ 16 — Nêu rõ đối tượng được tính trong số liệu

Nguồn: [documents/records/updates/22_0.3.2.0_30122026_source-documentation.md — dòng 19](https://github.com/rango-udi/inuz/blob/2d75fef17897a181e0dac9d0146fb2337781dc34/documents/records/updates/22_0.3.2.0_30122026_source-documentation.md#L19).

**Nội dung trước khi biên tập**

> Rà soát 115 tệp Java trong repository. Sau chuẩn hóa, 116 kiểu có tên, 143 trường/hằng số và 391 phương thức/constructor được khai báo có Javadoc; 92 thành phần record có mô tả `@param` tại kiểu sở hữu. Phạm vi gồm platform, tính năng mẫu, ứng dụng mẫu, CLI, launcher, công cụ tạo khóa kiểm thử, plugin build, kiểm thử và dữ liệu cố ý vi phạm kiến trúc. Các lớp cố ý sai nêu rõ mục đích kiểm thử để tránh được dùng như mẫu triển khai.

**Nội dung sau khi biên tập**

> Rà soát 115 tệp Java trong repository. Sau chuẩn hóa, 116 kiểu có tên, 143 khai báo trường dữ liệu và hằng số, cùng 391 khai báo phương thức và constructor có Javadoc; 92 thành phần record có mô tả `@param` tại kiểu sở hữu. Phạm vi gồm platform, tính năng mẫu, ứng dụng mẫu, CLI, launcher, công cụ tạo khóa kiểm thử, plugin build, kiểm thử và dữ liệu cố ý vi phạm kiến trúc. Các lớp cố ý sai nêu rõ mục đích kiểm thử để tránh được dùng như mẫu triển khai.

**Đánh giá**

“143 trường/hằng số” và “391 phương thức/constructor” không nói rõ dấu gạch chéo biểu thị tổng hay lựa chọn. Bản biên tập nêu rõ từng nhóm khai báo được tính chung; không biến tổng 143 thành 143 cho mỗi loại, hoặc tổng 391 thành 391 cho mỗi loại. Giữ cả phạm vi 115 tệp, 116 kiểu, 92 thành phần record và các thành phần kiểm thử được thống kê. Đây là số liệu của đợt gốc, không phải kết quả kiểm kê mới.

[Điều hướng tài liệu](../INDEX.md)
