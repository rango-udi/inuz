[Điều hướng tài liệu](../../NAVIGATION.md)

# Ví dụ biên tập ngôn ngữ và lối hành văn

Các ví dụ minh họa [nguyên tắc ngôn ngữ và cách diễn đạt](LANGUAGE_AND_WRITING.md). Mỗi ví dụ gồm đoạn được trích từ tài liệu nguồn theo bản trình bày đã được xác nhận, nội dung biên tập đã được chủ dự án xác nhận phù hợp với cách viết mong muốn và nhận xét giải thích lý do. Chỉ trích đoạn liên quan để minh họa cách viết; khi biên tập toàn bộ tài liệu, phải đối chiếu và giữ đầy đủ các yêu cầu trong phần còn lại của tài liệu nguồn. Các ví dụ không thay thế đặc tả kỹ thuật.

Các liên kết nguồn dẫn đến nội dung tại commit cố định của Inuz, để không thay đổi theo những lần sửa sau. Thông tin về lần đánh giá và nơi lưu kết quả nằm trong [ghi chú rà soát](../records/notes/0.1.0.0_26122026_language-and-writing-review.md).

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

Số thứ tự không cung cấp thêm thông tin nếu không có tài liệu nào dùng nó để tham chiếu; tên bảng phải giúp người đọc nhận biết nội dung. Chỉ loại bỏ số sau khi kiểm tra tham chiếu. Việc đổi tiêu đề không được làm mất nội dung trong bảng, trong đó có các cột trách nhiệm và điểm mở rộng.

[Điều hướng tài liệu](../../NAVIGATION.md)
