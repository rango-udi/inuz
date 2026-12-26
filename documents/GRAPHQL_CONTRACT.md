[Điều hướng tài liệu](../NAVIGATION.md)

# Hợp đồng và thiết kế GraphQL

Các module cung cấp API GraphQL theo cùng quy ước về cấu trúc truy vấn, kết quả, lỗi, phân quyền và cập nhật dữ liệu theo thời gian thực (subscription).

## 6. Thiết kế GraphQL

### 6.1. Schema-first và chia tệp theo module

Inuz áp dụng schema-first: lập trình viên định nghĩa các kiểu dữ liệu và thao tác mà API cung cấp trong tệp `.graphqls`, sau đó viết lớp tiếp nhận yêu cầu (controller) theo định nghĩa đó. Mỗi module đặt tệp schema trong src/main/resources/graphql/<module>/, và Spring for GraphQL nạp mọi tệp *.graphqls trên classpath thành một schema chung [3](https://docs.spring.io/spring-graphql/reference/). Các kiểu dùng chung như PageInfo, Money, DateTime nằm trong platform/graphql, còn module khác mở rộng Query và Mutation bằng từ khóa extend. Khi một ứng dụng thêm module, schema của module đó được ghép vào schema chung mà không cần sửa tệp nào của module khác.

**Schema của module đơn hàng (GraphQL)**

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
    vendor: Vendor
    createdAt: DateTime!
}
```

### 6.2. Quy ước API

Mọi module áp dụng các quy ước sau để ứng dụng khách có thể xử lý kết quả và lỗi theo cùng một cách.

**Quy ước thiết kế API GraphQL**

| **Chủ đề** | **Quy ước** |
| --- | --- |
| Phân trang | Dùng Relay Cursor Connections với edges, node và pageInfo [15](https://relay.dev/graphql/connections.htm). Spring for GraphQL chuyển kiểu Window của Scroll API trong Spring Data sang cấu trúc connection này. |
| Mutation | Mỗi mutation nhận một tham số input và trả về kiểu Payload gồm dữ liệu kết quả và danh sách userErrors. Khi yêu cầu không đáp ứng quy tắc nghiệp vụ (thiếu trường, hết hàng), trả lỗi trong `userErrors` để người dùng biết cách xử lý. Trả lỗi hệ thống trong mục `errors` theo đặc tả GraphQL [14](https://spec.graphql.org/). |
| Định danh | Kiểu ID chứa UUID. Cursor là chuỗi base64 của khóa sắp xếp, nên máy khách không phụ thuộc vào cấu trúc bên trong. |
| Thời gian và tiền | DateTime theo ISO-8601 UTC. Tiền dùng Money { amount: Decimal!, currency: String! } để tránh sai số của số thực. |
| Phân quyền trong schema | Directive @auth(permission: "order:read") ghi yêu cầu quyền ngay cạnh trường để người đọc thấy; việc thực thi do Spring Security đảm nhận ở gói application. |
| Thông báo lỗi và locale | Mã lỗi, giá trị enum và tên trường không thay đổi theo ngôn ngữ. Tra cứu thông báo hiển thị cho người dùng bằng khóa thông báo, tham số và ngôn ngữ của yêu cầu (locale), theo [quy tắc quốc tế hóa](LOCALIZATION.md#tra-cứu-nội-dung-và-locale). |
| Đặt tên | Truy vấn dùng danh từ (order, myOrders); mutation dùng động từ (placeOrder, cancelOrder); enum viết hoa toàn bộ. |

### 6.3. Vấn đề N+1 và truy vấn quá tải

GraphQL cho phép ứng dụng khách chọn trường dữ liệu cần trả về. Cần tránh vấn đề N+1 ngay khi thiết kế truy vấn. Chẳng hạn, nếu lấy 50 đơn hàng rồi truy vấn riêng nhà bán (vendor) của từng đơn, cơ sở dữ liệu phải thực hiện 51 truy vấn thay vì 2. Inuz dùng @BatchMapping, một cơ chế dựa trên DataLoader, để gom các lời gọi trong cùng một request thành một truy vấn IN (...). Lớp tiếp nhận yêu cầu dưới đây gọi `OrderQueryUseCase` của module `ordering` và giao diện công khai `VendorLookup` của module `vendor`. Lớp này không trực tiếp lấy dữ liệu từ cơ sở dữ liệu.

**Adapter vào GraphQL dùng @BatchMapping để gom truy vấn vendor (Java)**

```java
@Controller
@RequiredArgsConstructor
class OrderGraphQlController {

    private final OrderQueryUseCase orders;
    private final VendorLookup vendors;

    @QueryMapping
    Order order(@Argument UUID id) {
        return orders.getById(id);
    }

    @BatchMapping
    Map<Order, Vendor> vendor(List<Order> orderList) {
        return vendors.findByOrders(orderList);
    }
}
```

Ứng dụng cũng phải giới hạn số tầng dữ liệu lồng nhau và lượng xử lý mà một truy vấn yêu cầu. Inuz cấu hình MaxQueryDepthInstrumentation và MaxQueryComplexityInstrumentation của GraphQL Java, đọc ngưỡng từ hai thuộc tính platform.graphql.max-depth (giá trị minh họa 10) và platform.graphql.max-complexity (giá trị minh họa 200). Theo hướng dẫn OWASP, môi trường sản xuất còn đặt giới hạn thời gian thực thi, giới hạn kích thước truy vấn và tắt introspection với người dùng chưa đăng nhập [16](https://cheatsheetseries.owasp.org/cheatsheets/GraphQL_Cheat_Sheet.html). Với máy khách công khai cần mức bảo vệ cao hơn, Inuz cho phép chỉ chấp nhận truy vấn đã đăng ký trước (persisted queries).

### 6.4. Subscription cho tính năng thời gian thực

Chat, thông báo và cập nhật trạng thái đơn dùng GraphQL subscription qua WebSocket, do module platform/realtime cung cấp. Khi ứng dụng chạy trên một máy, `Sinks.Many` của Reactor cung cấp sự kiện. Khi chạy trên nhiều máy, Redis Pub/Sub phân phối cùng một sự kiện đến các máy. Hai cách truyền sự kiện đều thực hiện giao diện `RealtimeBus`, nên không cần thay đổi mã nghiệp vụ.

[Điều hướng tài liệu](../NAVIGATION.md)
