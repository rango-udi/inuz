[Điều hướng tài liệu](../INDEX.md)

# Ngôn ngữ và cách diễn đạt

Áp dụng các nguyên tắc này khi biên soạn tài liệu Inuz, cùng [nguyên tắc biên soạn và bảo trì tài liệu](DOCUMENTATION_GUIDE.md). Phần diễn giải phải giúp người chưa quen với hệ thống hiểu được nội dung theo trình tự hợp lý, thay vì chỉ có ích cho người đã biết cách hệ thống hoạt động.

## Viết câu và đoạn văn

Sử dụng câu văn đầy đủ để giải thích đối tượng, hành động, điều kiện và kết quả. Nêu rõ thành phần thực hiện công việc, công việc được thực hiện trong điều kiện nào, ảnh hưởng đến dữ liệu hoặc thành phần nào và người đọc có thể nhận biết kết quả bằng cách nào. Với quy tắc hoặc yêu cầu, diễn đạt trực tiếp điều cần thực hiện và lý do hoặc hậu quả khi cần thiết để hiểu quy tắc.

Hạn chế sử dụng từ khóa, chữ viết tắt và cách diễn đạt quá cô đọng thay cho lời giải thích. Không ghép nhiều thuật ngữ thành một câu nếu người đọc phải tự suy luận quan hệ giữa chúng. Khi các câu cùng giải thích một hành vi, tổ chức thành đoạn văn; chỉ sử dụng danh sách khi mỗi mục có ý nghĩa độc lập hoặc mô tả một bước có thứ tự.

Ưu tiên sự rõ ràng hơn việc rút ngắn câu. Đơn giản hóa cách diễn đạt không có nghĩa là lược bỏ điều kiện, yêu cầu bảo mật, trường hợp ngoại lệ, kết quả, dữ liệu hoặc nội dung kỹ thuật. Không đánh đổi tính đầy đủ và chính xác của tài liệu chỉ để giảm số lượng từ.

## Sử dụng thuật ngữ

Không sử dụng một thuật ngữ chưa được giải thích để định nghĩa thuật ngữ khác. Khi giới thiệu khái niệm kiến trúc hoặc cơ chế kỹ thuật phức tạp, giải thích mục đích và hành vi bằng ngôn ngữ người đọc có thể hiểu, minh họa bằng một trường hợp cụ thể, sau đó giới thiệu tên chính thức nếu cần đối chiếu với công nghệ hoặc mã nguồn.

Giữ nguyên tên công nghệ, định danh mã nguồn, lệnh, thuộc tính cấu hình, tên giao thức và các thuật ngữ kỹ thuật thực sự cần thiết. Ví dụ, giữ `PlaceOrderUseCase`, `spring.messages.basename`, `--wait` và Docker Compose; phần diễn giải cần nói rõ chúng làm gì. Không thay định danh tiếng Anh bằng một tên tiếng Việt không tồn tại trong mã nguồn.

Không sử dụng tiếng Anh xen giữa câu chỉ để rút ngắn phần diễn giải. Chẳng hạn, thay cách viết “sync mapping host/container, health check và migration” bằng mô tả các địa chỉ kết nối, cổng công bố, lệnh kiểm tra trạng thái và công cụ thay đổi cấu trúc cơ sở dữ liệu cần cập nhật. Khi một thuật ngữ tiếng Anh thực sự cần thiết, giải thích bằng tiếng Việt ở lần dùng đầu tiên và sử dụng nhất quán trong tài liệu. Không thay một từ kỹ thuật bằng một từ tiếng Việt khó hiểu hơn. Rà lại cụm từ lặp và cách dịch máy móc, chẳng hạn “vùng lưu dữ liệu dữ liệu”, “cấu hình môi trường (cấu hình môi trường)” hoặc “kiểm tra trạng thái kiểm tra trạng thái hoạt động”. Giữ những thuật ngữ có tên chính thức trong hợp đồng; phần giải thích nêu hành vi cụ thể thay vì ghép cả từ tiếng Việt và tiếng Anh có cùng nghĩa.

Không tạo thuật ngữ hoặc lớp khái niệm mới nếu có thể mô tả trực tiếp đối tượng và công việc thực tế. Các từ chỉ mang nghĩa bao quát, chẳng hạn “riêng”, “tự động”, “mặc định”, “tương ứng”, “liên quan” và “hỗ trợ”, chỉ giữ khi bổ sung thông tin có ích. Khi mô tả cơ chế, xác định nguồn dữ liệu, điều kiện xử lý, hành động và kết quả thay cho những từ có nghĩa chung.

## Xác định hành vi và giới hạn khi biên tập

Trạng thái phải gắn với đúng đối tượng. Ví dụ, ứng dụng được xác nhận sẵn sàng phục vụ sau khi kiểm tra tài khoản kết nối; tài khoản không phải đối tượng “đạt trạng thái sẵn sàng”. Khi một cụm từ có nhiều cách hiểu, nêu loại đối tượng trong ngữ cảnh: tệp JAR, thông tin quyền sở hữu tiến trình hoặc tệp mã kiểm tra thư viện, thay vì dùng chung từ “artifact” hay “metadata”.

Dấu `/` không thay quan hệ giữa các yêu cầu trong văn xuôi. Nếu các giới hạn áp dụng đồng thời, nêu từng giới hạn và hành vi khi chạm giới hạn. Nếu là lựa chọn, nói rõ điều kiện chọn. Giữ nguyên dấu trong đường dẫn, cú pháp, công thức và những định danh cần đối chiếu. Các [ví dụ 8–13](WRITING_EXAMPLES.md#các-ví-dụ-bổ-sung-từ-đợt-chuẩn-hóa-khung-dự-án) minh họa cách xử lý.

Kiểm tra ngôn ngữ và kiểm tra bằng chứng là hai việc khác nhau. Một câu dễ đọc vẫn có thể mô tả sai mã nguồn hoặc mở rộng kết quả kiểm thử. Khi biên tập, giữ rõ các phần: yêu cầu phải đáp ứng, chức năng đã triển khai, kết quả đã kiểm chứng và giới hạn chưa đạt. Không đổi số liệu, thời điểm hoặc mức độ hoàn thành chỉ để câu văn thuận hơn. Mã SHA-256 dùng kiểm tra tệp và mã Git blob SHA dùng đối chiếu bản ghi phải được gọi theo đúng mục đích.

## Loại bỏ nội dung dư thừa

Chỉ giữ câu, đoạn, bảng, tiêu đề, ví dụ và liên kết khi chúng cung cấp thông tin mới, giúp người đọc tra cứu hoặc hướng dẫn hành động. Một câu chỉ nhắc lại mục đích đã rõ từ tiêu đề hoặc nội dung ngay sau nó có thể bỏ. Trang điều hướng không cần liên kết dẫn về chính nó.

Duy trì một tài liệu chính cho mỗi quy tắc hoặc hợp đồng. Tài liệu khác liên kết đến nội dung chính và chỉ giải thích cách áp dụng trong phạm vi của mình. Ví dụ, quy tắc phân bổ cổng thuộc [tài liệu vận hành](../operations/OPERATIONS_AND_TESTING.md#phân-bổ-cổng-dịch-vụ); [hợp đồng CLI](../operations/CLI_CONTRACT.md) mô tả cách lệnh kiểm tra và phản hồi khi cấu hình không đạt. [Quy tắc phiên bản](../development/VERSIONING.md) định nghĩa đầy đủ bốn thành phần số; tài liệu liên quan chỉ dẫn đến quy tắc và giải thích cách áp dụng.

Mỗi trang sử dụng tiêu đề mô tả nội dung và thứ bậc của chính trang đó. Không giữ số chương, số mục, số bảng hoặc số ví dụ được mang sang từ bản toàn văn. Khi tách nội dung, bỏ bản toàn văn trùng lặp và cập nhật toàn bộ đường dẫn, neo cùng lời dẫn theo tên chủ đề; liên kết cũ không phải lý do để giữ cách đánh số sai. Số thứ tự của bước thao tác hoặc tập ví dụ trong cùng một trang chỉ dùng khi giúp đọc và đối chiếu. Không xóa nội dung hữu ích, bằng chứng lịch sử, định danh kỹ thuật hay liên kết cần thiết vì muốn giảm độ dài. Khi một ví dụ được rút gọn để giải thích một ý, ghi rõ phần minh họa và phần cần thiết để chạy thực tế; đối chiếu với ví dụ liên quan để không tạo ra tên, kiểu dữ liệu hoặc yêu cầu trái nhau.

## Kiểm tra trước khi hoàn tất

- Người chưa biết Inuz có thể hiểu mục đích, cách thực hiện và kết quả không?
- Một câu có đòi hỏi người đọc tự hiểu nhiều từ khóa hoặc mối quan hệ chưa được giải thích không?
- Mỗi thuật ngữ được giữ lại có cần thiết để đối chiếu với mã nguồn, công nghệ hoặc một khái niệm kỹ thuật không?
- Các điều kiện, yêu cầu, quyền, trường hợp ngoại lệ và thông tin kỹ thuật còn đầy đủ không? Người đọc có biết khi nào một việc được thực hiện, từ chối hoặc chưa thể xác định kết quả không?
- Đoạn, bảng và tiêu đề có bổ sung thông tin hay chỉ nhắc lại phần khác?
- Khi lược bỏ hoặc di chuyển nội dung, người đọc vẫn tìm được tài liệu chính và các bản ghi lịch sử vẫn tra cứu được không?

Đối chiếu [các ví dụ biên tập](WRITING_EXAMPLES.md) để xem cách chuyển từ lời diễn giải cô đọng sang câu văn cụ thể. Cách đánh giá các ví dụ và nguồn gốc của chúng được ghi trong [ghi chú rà soát](../records/notes/07_0.1.3.0_26122026_language-and-writing-review.md).

[Điều hướng tài liệu](../INDEX.md)
