[Điều hướng tài liệu](../INDEX.md)

# Hợp đồng và thiết kế GraphQL

Các module cung cấp API GraphQL theo cùng quy ước về cấu trúc truy vấn, kết quả, lỗi, phân quyền và cập nhật dữ liệu theo thời gian thực (subscription).

## Schema-first và chia tệp theo module

Inuz áp dụng schema-first: lập trình viên định nghĩa các kiểu dữ liệu và thao tác mà API cung cấp trong tệp `.graphqls`, sau đó viết lớp tiếp nhận yêu cầu (controller) theo định nghĩa đó. Mỗi module đặt tệp schema trong `src/main/resources/graphql/<module>/`. Cấu hình ứng dụng đặt `spring.graphql.schema.locations=classpath*:graphql/**/` để Spring Boot tìm schema trong các module được chọn, kể cả thư viện trên classpath. Tham khảo [cấu hình schema của Spring Boot](https://docs.spring.io/spring-boot/reference/web/spring-graphql.html) và Spring for GraphQL [3](https://docs.spring.io/spring-graphql/reference/). Module `platform/graphql` định nghĩa kiểu dùng chung như `PageInfo`, `Money` và `DateTime`. Ứng dụng ghép module khai báo kiểu gốc `Query` và `Mutation` cho tập thao tác đã chọn; phần lõi không thêm trường trống hoặc thao tác không có tác dụng chỉ để giữ kiểu gốc. Module chức năng dùng từ khóa `extend` để bổ sung trường. Kiểm tra scalar, kiểu và trường không bị khai báo trùng; nếu một kiểu nằm ở module tùy chọn, không tham chiếu nó từ schema bắt buộc. Khi một ứng dụng thêm module, schema của module đó được ghép vào schema chung mà không cần sửa tệp nào của module khác.

**Schema minh họa của module đơn hàng (GraphQL)**

Kiểu `OrderItem` trong API biểu diễn dữ liệu của dòng hàng; mô hình nghiệp vụ sử dụng `OrderLine`. Các kiểu input, payload và scalar được định nghĩa theo thao tác và quy tắc tương ứng. Đoạn dưới đây chỉ mô tả phần liên quan, không phải schema hoàn chỉnh độc lập.

```graphql
extend type Query {
    order(id: ID!): Order
    myOrders(first: Int = 20, after: String): OrderConnection!
}

extend type Mutation {
    placeOrder(input: PlaceOrderInput!): PlaceOrderPayload!
    cancelOrder(input: CancelOrderInput!): CancelOrderPayload!
}

type Order {
    id: ID!
    status: OrderStatus!
    total: Money!
    items: [OrderItem!]!
    createdAt: DateTime!
}
```

## Quy ước API

Mọi module áp dụng các quy ước sau để ứng dụng khách có thể xử lý kết quả và lỗi theo cùng một cách.

| **Chủ đề** | **Quy ước** |
| --- | --- |
| Phân trang | Dùng Relay Cursor Connections với edges, node và pageInfo [15](https://relay.dev/graphql/connections.htm). Có thể chuyển kiểu `Window` của Scroll API trong Spring Data sang cấu trúc connection. Kiểm tra `first` không âm và không vượt giới hạn số bản ghi đã cấu hình; định nghĩa thứ tự sắp xếp ổn định và hành vi khi cursor không hợp lệ. |
| Mutation | Mỗi mutation nhận một tham số `input` và trả về kiểu `Payload` gồm dữ liệu kết quả và danh sách `userErrors`. Khi yêu cầu đã hợp lệ theo schema nhưng không thỏa mãn quy tắc nghiệp vụ (ví dụ hết hàng), trả lỗi trong `userErrors`. Lỗi cú pháp, kiểm tra schema, biến đầu vào không đúng kiểu hoặc thiếu trường bắt buộc thuộc `errors` của GraphQL và không chạy mutation. Lỗi thực thi ngoài dự kiến cũng thuộc `errors` [14](https://spec.graphql.org/). |
| Định danh | Kiểu ID chứa UUID. Con trỏ phân trang (cursor) là chuỗi base64 biểu diễn vị trí theo thứ tự sắp xếp ổn định, có khóa phụ để phân biệt kết quả trùng giá trị. Máy khách chỉ chuyển lại cursor, không phân tích nội dung. Base64 không phải mã hóa bảo mật; máy chủ kiểm tra cursor thuộc phạm vi truy vấn và quyền hiện tại. |
| Thời gian và tiền | DateTime theo ISO-8601 UTC. Tiền dùng Money { amount: Decimal!, currency: String! } để tránh sai số của số thực. |
| Phân quyền trong schema | Directive `@auth(permission: "order:read")` mô tả quyền cần thiết khi schema có định nghĩa directive này. Lớp điều phối ứng dụng kiểm tra quyền bằng Spring Security, kể cả khi trường được truy cập gián tiếp qua truy vấn lồng nhau; directive mô tả không thay thế kiểm tra thực tế. |
| Thông báo lỗi và locale | Mã lỗi, giá trị enum và tên trường không thay đổi theo ngôn ngữ. Tra cứu thông báo hiển thị cho người dùng bằng khóa thông báo, tham số và ngôn ngữ của yêu cầu (locale), theo [quy tắc quốc tế hóa](LOCALIZATION.md#tra-cứu-nội-dung-và-locale). |
| Đặt tên | Truy vấn dùng danh từ (order, myOrders); mutation dùng động từ (placeOrder, cancelOrder); enum viết hoa toàn bộ. |

Trả mã lỗi ổn định và thông báo an toàn theo [quy tắc quốc tế hóa](LOCALIZATION.md). Trường kết quả của mutation có thể rỗng khi lỗi nghiệp vụ xảy ra; không trả dữ liệu như thể thao tác đã thành công. Với quyền bị từ chối, trả lỗi theo quy tắc bảo mật mà không tiết lộ tài nguyên của người khác. Giữ chi tiết lỗi hệ thống và chuỗi lời gọi hàm ở phía máy chủ; không ghi dữ liệu nhạy cảm vào nhật ký.

Mã thuộc [danh mục chẩn đoán theo gói](../reference/diagnostics/INDEX.md), không chỉ riêng GraphQL. Khi chuyển lỗi từ IAM, tenancy hoặc nghiệp vụ, giữ mã gốc và chỉ chuyển hình thức kết quả theo hợp đồng; không đổi tất cả lỗi thành một mã thực thi chung. Mỗi mã hướng đến người dùng có khóa thông báo và tham số được kiểm tra trong tài nguyên của module sở hữu.

## Vấn đề N+1 và truy vấn quá tải

GraphQL cho phép ứng dụng khách chọn trường dữ liệu cần trả về. Cần tránh vấn đề N+1 ngay khi thiết kế truy vấn. Chẳng hạn, nếu lấy 50 đơn hàng rồi truy vấn riêng nhà bán (vendor) của từng đơn, cơ sở dữ liệu phải thực hiện 51 truy vấn thay vì 2. Dùng `@BatchMapping` và DataLoader để gom yêu cầu lấy dữ liệu cùng loại trong phạm vi một yêu cầu GraphQL. Chỉ dùng khi có trường cần truy vấn thêm, không tạo lớp nạp dữ liệu dư thừa cho dữ liệu đã có.

Ví dụ dưới đây thuộc ứng dụng sàn thương mại điện tử sử dụng cả module ordering và vendor. Ứng dụng bổ sung schema `extend type Order { vendor: Vendor }` khi có kiểu `Vendor`. Module ordering không bắt buộc phụ thuộc vendor, nên nhà hàng không sử dụng vendor vẫn nạp được schema đơn hàng. Giao diện công khai cung cấp kiểu dữ liệu đọc `OrderView` và `VendorSummary`, không chuyển entity JPA giữa các module. `VendorLookup.findByIds` nhận mã nhà bán và kiểm tra quyền theo tenant, không nhận đối tượng Order của module khác. Khi không có quyền hoặc nhà bán không tồn tại, xử lý trường có thể rỗng theo hợp đồng.

**Lớp gom truy vấn nhà bán bằng `@BatchMapping` (Java)**

Đoạn lớp minh họa dưới đây không bao gồm import hay khai báo kiểu dữ liệu công khai.

```java
@Controller
@RequiredArgsConstructor
class OrderVendorGraphQlController {

    private final VendorLookup vendors;

    @BatchMapping(typeName = "Order", field = "vendor")
    Map<OrderView, VendorSummary> vendor(List<OrderView> orders) {
        Set<UUID> vendorIds = orders.stream()
            .map(OrderView::getVendorId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<UUID, VendorSummary> summaries = vendors.findByIds(vendorIds);
        Map<OrderView, VendorSummary> result = new HashMap<>();
        for (OrderView order : orders) {
            UUID vendorId = order.getVendorId();
            if (vendorId != null && summaries.containsKey(vendorId)) {
                result.put(order, summaries.get(vendorId));
            }
        }
        return result;
    }
}
```

Các giao diện và lớp dữ liệu của ví dụ là phần hợp đồng cần thiết khi sản phẩm có trường nhà bán, không phải yêu cầu tạo một cơ chế DataLoader tổng quát. Kiểm tra truy vấn theo lô vẫn áp dụng quyền của từng đối tượng và không chia sẻ bộ nhớ đệm giữa các tenant hoặc yêu cầu của người dùng khác nhau.

Ứng dụng cũng phải giới hạn số tầng dữ liệu lồng nhau và lượng xử lý mà một truy vấn yêu cầu. Inuz cấu hình MaxQueryDepthInstrumentation và MaxQueryComplexityInstrumentation của GraphQL Java, đọc ngưỡng từ hai thuộc tính platform.graphql.max-depth (giá trị minh họa 10) và platform.graphql.max-complexity (giá trị minh họa 200). Các giá trị này là ví dụ thiết kế, ứng dụng phải xác định ngưỡng theo tải và kiểm tra truy vấn thực tế; giới hạn số kết quả phân trang và chi phí truy vấn phải được áp dụng cùng nhau. Theo hướng dẫn OWASP, môi trường sản xuất còn đặt giới hạn thời gian thực thi, giới hạn kích thước truy vấn và tắt introspection với người dùng chưa đăng nhập [16](https://cheatsheetseries.owasp.org/cheatsheets/GraphQL_Cheat_Sheet.html). Với máy khách công khai cần mức bảo vệ cao hơn, Inuz cho phép chỉ chấp nhận truy vấn đã đăng ký trước (persisted queries).

## Subscription cho tính năng thời gian thực

Chat, thông báo và cập nhật trạng thái đơn dùng GraphQL subscription qua WebSocket, do module platform/realtime cung cấp. Khi ứng dụng chạy trên một máy, `Sinks.Many` của Reactor cung cấp sự kiện. Khi chạy trên nhiều máy, Redis Pub/Sub phân phối cùng một sự kiện đến các máy. Hai cách truyền sự kiện đều thực hiện giao diện `RealtimeBus`, nên không cần thay đổi mã nghiệp vụ. Chỉ cho phép người dùng đăng ký và nhận dữ liệu thuộc tenant và tài nguyên họ có quyền truy cập; kiểm tra cả lúc đăng ký và lúc chuyển sự kiện. Khi kết nối bị gián đoạn hoặc quyền thay đổi, máy khách phải đọc lại trạng thái qua truy vấn được phép; không coi WebSocket hay Redis Pub/Sub là nơi lưu lịch sử sự kiện.

[Điều hướng tài liệu](../INDEX.md)
