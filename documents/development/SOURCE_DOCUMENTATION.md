[Điều hướng tài liệu](../INDEX.md)

# Chú thích mã nguồn và Javadoc

Chú thích giúp người đọc biết một thành phần dùng để làm gì, gọi trong điều kiện nào và kết quả có ý nghĩa gì. Quy ước áp dụng cho mã do dự án biên soạn, gồm mã chương trình, công cụ xây dựng, tập lệnh và kiểm thử. Cách tổ chức gói và đặt tên theo [quy ước Java](CODE_CONVENTIONS.md); ngôn ngữ theo [nguyên tắc biên soạn](../writing/DOCUMENTATION_GUIDE.md#ngôn-ngữ-và-cách-diễn-đạt): phần giải thích trong Markdown dùng tiếng Việt, còn Javadoc, comment, docstring và ví dụ mã dùng tiếng Anh.

## Nội dung cần giải thích

| Thành phần | Nội dung chú thích |
|---|---|
| Class, interface, enum, record | Trách nhiệm, người gọi, thành phần phối hợp, điều kiện sử dụng và giới hạn. Nêu cách tạo hoặc lấy đối tượng nếu người đọc không thể tự khởi tạo. |
| Trường dữ liệu và hằng số | Ý nghĩa, đơn vị, nguồn giá trị, khả năng chưa có giá trị, thời điểm thay đổi và phạm vi dùng chung giữa các luồng khi có. Không chỉ chép lại tên hoặc kiểu dữ liệu. |
| Thành phần record | Dùng `@param` tại Javadoc của record để mô tả từng thành phần; các phương thức truy xuất được sinh từ record dùng chung mô tả này. Không thêm phương thức truy xuất chỉ để viết chú thích. |
| Constructor | Các phụ thuộc hoặc dữ liệu cần cấp, kiểm tra được thực hiện, tệp hoặc kết nối được mở và tài nguyên người gọi phải đóng. Constructor rỗng phục vụ JPA hoặc ngăn khởi tạo cũng cần nêu lý do. |
| Phương thức và hàm | Công việc, dữ liệu đầu vào, kết quả, `null` hoặc tập rỗng, lỗi, quyền, giao dịch, tác động và cách xử lý khi cần gọi lại. Nêu rõ phần nào là nghĩa vụ của người gọi, phần nào được mã kiểm tra. |
| Getter đơn giản | Có thể dẫn tới trường đã mô tả và bổ sung ý nghĩa của giá trị trả về; không cần một ví dụ cho mỗi getter. |
| Enum và từng giá trị | Điều kiện mà mỗi giá trị biểu thị. Với danh mục lỗi, giải thích tình huống phát sinh; mã định danh vẫn lấy từ khai báo và [danh mục chẩn đoán](../reference/diagnostics/INDEX.md). |
| Lớp và hàm nội bộ | Giải thích điều kiện, thuật toán, quyền sở hữu tài nguyên hoặc lý do tách hàm. Giữ ngắn khi chỉ có một trách nhiệm rõ ràng. |
| Kiểm thử và dữ liệu cố ý sai | Mục đích, điều kiện tạo dữ liệu và kết quả phải đạt hoặc phải bị từ chối. Nêu rõ lớp cố ý vi phạm không phải ví dụ để đưa vào mã chương trình. |

Javadoc phải mô tả đúng mã hiện có. Ví dụ, việc đọc tệp có quyền `0600` không tự chứng minh khóa bên trong hợp lệ; việc nhận xác nhận ghi log không bảo đảm dữ liệu còn sau khi mất điện; ngữ cảnh tenant trong `ThreadLocal` không được truyền sang luồng khác. Khi mã không kiểm tra một điều kiện, viết rõ người gọi phải bảo đảm điều kiện đó thay vì nói hệ thống đã bảo vệ.

## Javadoc và comment trong Java

Dùng Javadoc `/** ... */` cho kiểu và thành phần được khai báo để IDE hoặc công cụ sinh tài liệu có thể hiển thị. Hợp đồng công khai cần mô tả tham số bằng `@param`, kết quả bằng `@return` khi có và các lỗi có ý nghĩa bằng `@throws`. Dùng `{@link ...}` để dẫn tới kiểu hoặc phương thức thật, `{@code ...}` cho định danh và giá trị. Phương thức triển khai có thể dùng `{@inheritDoc}` khi giữ đầy đủ hợp đồng của lớp hoặc giao diện cha; chỉ bổ sung khác biệt có giá trị, không sao chép toàn bộ mô tả sang nhiều nơi.

Comment trong thân hàm giải thích lý do, giả định hoặc giới hạn của một bước. Không chú thích từng phép gán, lặp lại tên hàm hoặc dùng những câu như “process data”, “handle request”, “initialize fields” thay cho nội dung cụ thể. Không ghi lời kể của người sửa, cuộc trao đổi quản lý, kết quả kiểm thử theo đợt hoặc thông tin đã lỗi thời vào Javadoc; kết quả theo thời điểm thuộc [bản ghi cập nhật](../records/updates/INDEX.md).

## Ví dụ sử dụng cụ thể

Ví dụ cần nêu điều kiện chuẩn bị, nguồn đối tượng, đầu vào, thao tác và kết quả. Phân biệt đoạn Java có thể chạy trong ngữ cảnh đã nêu với ví dụ cần ứng dụng Spring, cơ sở dữ liệu hoặc giao dịch. Không dùng `doSomething()`, dấu `...` hoặc biến không giải thích để thay bước mà người đọc cần thực hiện.

Đoạn sau minh họa mô tả kiểu tiền bằng đầu vào và kết quả thật. `Money` không tự đổi đơn vị tiền hoặc làm tròn số; có thể đối chiếu với [mã nguồn](../../platform/core/src/main/java/els/inuz/platform/core/contract/money/Money.java).

```java
Money price = new Money(new BigDecimal("12.50"), "USD");
price.amount().toPlainString(); // "12.50"
price.currency(); // "USD"
```

Đây là các câu lệnh Java sau khi import `java.math.BigDecimal` và `els.inuz.platform.core.contract.money.Money`. Ví dụ không cần Spring hoặc cơ sở dữ liệu. Giá trị tiền viết bằng chuỗi để không đưa sai số số thực vào đầu vào.

Với phạm vi tenant, hướng dẫn phải nói cả nguồn mã tenant và thời điểm giải phóng. Đoạn sau dùng mã giả lập đã được xem là xác minh cho ví dụ; không dùng trực tiếp mã tổ chức do khách hàng tùy ý gửi để thay bước xác thực.

```java
try (var scope = TenantContext.open("tenant-a")) {
    TenantContext.required(); // "tenant-a"
}
TenantContext.current(); // null when there was no outer scope
```

Ví dụ cần import `els.inuz.platform.tenancy.contract.context.TenantContext`. Nó minh họa ngữ cảnh của một luồng, chưa mở giao dịch hoặc đặt RLS. Truy cập dữ liệu thực tế phải dùng `TenantTransactions` theo [hướng dẫn platform](PLATFORM_GUIDE.md#giao-dịch-quyền-sở-hữu-và-graphql).

Khi một API phụ thuộc Spring, ghi cách đối tượng được cung cấp, chẳng hạn Spring truyền `CurrentUserProvider` hoặc `TenantTransactions` qua constructor, và các điều kiện cấu hình theo [hướng dẫn khởi tạo](PROJECT_SETUP.md). Ví dụ ghi kiểm toán phải đặt thao tác trong giao dịch; ví dụ làm mới token phải giữ token mới và không gửi lại token đã dùng. Không dùng mật khẩu, token hoặc khóa thật làm dữ liệu minh họa; không hướng dẫn in toàn bộ đối tượng có chứa thông tin xác thực.

## Tập lệnh và cấu hình xây dựng

Python dùng docstring cho module, lớp và hàm, kể cả hàm hỗ trợ có điều kiện sử dụng cần biết. Tập lệnh Bash giải thích công cụ cần có, đối số và thay đổi trên đĩa. Kotlin DSL giải thích các khối cấu hình, nguồn phiên bản và lý do giới hạn; không cần lặp một comment cho mỗi dòng khai báo thư viện. Ví dụ gọi tập lệnh phải dùng lệnh có thật, nêu nơi chạy và những tài nguyên được tạo hoặc xóa.

Giữ nguyên văn bản bên thứ ba, giấy phép và tập lệnh Gradle Wrapper được phân phối từ nguồn chính thức. Không sửa migration đã áp dụng chỉ để thêm comment: thay đổi chú thích cũng đổi dấu kiểm tra Flyway. Giải thích cấu trúc và quy tắc dữ liệu trong [tài liệu thiết kế](../design/TENANCY_AND_DATA.md), hoặc bổ sung chú thích khi tạo migration mới.

## Rà soát và kiểm chứng

Rà soát theo từng kiểu, trường, constructor và phương thức được khai báo, không chỉ những phần có từ khóa `public`. Với record, đối chiếu đủ thành phần với các `@param`; với phương thức kế thừa, đọc hợp đồng cha trước khi dùng `{@inheritDoc}`. Đối chiếu ví dụ với tên gói, chữ ký và giá trị trả về hiện hành; đọc lại các giới hạn về giao dịch, đồng thời, ghi tệp và thông tin xác thực.

Sinh Javadoc bằng JDK 21 qua Gradle Wrapper:

```sh
./gradlew --no-daemon javadoc :build-logic:javadoc
"$JAVA_HOME/bin/javadoc" -quiet -private -Xdoclint:all,-missing -Werror \
  -d build/docs/jdk-tools tools/launcher/Launch.java tools/testing/TestKeys.java
```

Đặt `JAVA_HOME` trỏ tới JDK 21 trước khi chạy. Tài liệu của mỗi dự án nằm tại `<project>/build/docs/javadoc/index.html`, chẳng hạn `platform/core/build/docs/javadoc/index.html`; hai công cụ Java chạy độc lập có tài liệu tại `build/docs/jdk-tools/index.html`. Tác vụ bao gồm thành phần `private` và coi cảnh báo là lỗi. Doclint kiểm tra cú pháp, cách đánh dấu nội dung, liên kết và các thẻ Javadoc đã viết; tùy chọn `-missing` không kiểm tra thiếu chú thích. Việc này không tự xác nhận nội dung đầy đủ, ví dụ đúng nghiệp vụ hoặc mọi thành phần đều được giải thích. Việc rà soát mã vẫn phải thực hiện theo [nguyên tắc phát triển](DEVELOPMENT_GUIDE.md#kiểm-chứng-tương-ứng-với-loại-thay-đổi).

[Điều hướng tài liệu](../INDEX.md)
