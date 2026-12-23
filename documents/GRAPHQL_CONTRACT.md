[Điều hướng tài liệu](../NAVIGATION.md)

# Hợp đồng và thiết kế GraphQL

Quy định cách xây dựng schema và hợp đồng API GraphQL, xử lý truy vấn và subscription. Các đoạn schema và Java minh họa quy ước.

## 6. Thiết kế GraphQL

### 6.1. Schema-first và chia tệp theo module

Inuz theo cách tiếp cận schema-first: lập trình viên viết tệp .graphqls trước, rồi viết controller khớp với schema. Mỗi module đặt tệp schema trong src/main/resources/graphql/<module>/, và Spring for GraphQL nạp mọi tệp *.graphqls trên classpath thành một schema chung [3](https://docs.spring.io/spring-graphql/reference/). Các kiểu dùng chung như PageInfo, Money, DateTime nằm trong platform/graphql, còn module khác mở rộng Query và Mutation bằng từ khóa extend. Khi một ứng dụng thêm module, schema của module đó được ghép vào schema chung mà không cần sửa tệp nào của module khác.

**Ví dụ 12.** Schema của module đơn hàng (GraphQL)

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

Các quy ước dưới đây áp dụng cho mọi module, để máy khách học một lần và dùng được với mọi chức năng.

**Bảng 22.** Quy ước thiết kế API GraphQL

| **Chủ đề** | **Quy ước** |
| --- | --- |
| Phân trang | Dùng Relay Cursor Connections với edges, node và pageInfo [15](https://relay.dev/graphql/connections.htm). Spring for GraphQL chuyển kiểu Window của Scroll API trong Spring Data sang cấu trúc connection này. |
| Mutation | Mỗi mutation nhận một tham số input và trả về kiểu Payload gồm dữ liệu kết quả và danh sách userErrors. Lỗi nghiệp vụ mà người dùng sửa được (thiếu trường, hết hàng) đi qua userErrors; lỗi hệ thống đi qua mục errors chuẩn của GraphQL [14](https://spec.graphql.org/). |
| Định danh | Kiểu ID chứa UUID. Cursor là chuỗi base64 của khóa sắp xếp, nên máy khách không phụ thuộc vào cấu trúc bên trong. |
| Thời gian và tiền | DateTime theo ISO-8601 UTC. Tiền dùng Money { amount: Decimal!, currency: String! } để tránh sai số của số thực. |
| Phân quyền trong schema | Directive @auth(permission: "order:read") ghi yêu cầu quyền ngay cạnh trường để người đọc thấy; việc thực thi do Spring Security đảm nhận ở gói application. |
| Thông báo lỗi và locale | Mã lỗi, enum và tên trường giữ nguyên. Thông báo hướng đến người dùng được tra cứu theo locale của request, từ khóa và tham số, theo [quy tắc quốc tế hóa](LOCALIZATION.md#tra-cứu-nội-dung-và-locale). |
| Đặt tên | Truy vấn dùng danh từ (order, myOrders); mutation dùng động từ (placeOrder, cancelOrder); enum viết hoa toàn bộ. |

### 6.3. Vấn đề N+1 và truy vấn quá tải

GraphQL cho máy khách tự chọn trường, nên hai rủi ro cần xử lý từ đầu. Rủi ro thứ nhất là N+1: lấy 50 đơn hàng rồi mỗi đơn gọi một truy vấn riêng để lấy vendor, khiến cơ sở dữ liệu nhận 51 truy vấn thay vì 2. Inuz dùng @BatchMapping, một cơ chế dựa trên DataLoader, để gom các lời gọi trong cùng một request thành một truy vấn IN (...). Controller dưới đây là adapter vào: nó chỉ gọi port vào OrderQueryUseCase của module ordering và port công khai VendorLookup của module vendor.

**Ví dụ 13.** Adapter vào GraphQL dùng @BatchMapping để gom truy vấn vendor (Java)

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

Rủi ro thứ hai là truy vấn quá sâu hoặc quá tốn kém. Inuz cấu hình MaxQueryDepthInstrumentation và MaxQueryComplexityInstrumentation của GraphQL Java, đọc ngưỡng từ hai thuộc tính platform.graphql.max-depth (giá trị minh họa 10) và platform.graphql.max-complexity (giá trị minh họa 200). Theo hướng dẫn OWASP, môi trường sản xuất còn đặt giới hạn thời gian thực thi, giới hạn kích thước truy vấn và tắt introspection với người dùng chưa đăng nhập [16](https://cheatsheetseries.owasp.org/cheatsheets/GraphQL_Cheat_Sheet.html). Với máy khách công khai cần mức bảo vệ cao hơn, Inuz cho phép chỉ chấp nhận truy vấn đã đăng ký trước (persisted queries).

### 6.4. Subscription cho tính năng thời gian thực

Chat, thông báo và cập nhật trạng thái đơn dùng GraphQL subscription qua WebSocket, do module platform/realtime cung cấp. Khi chạy một node, nguồn sự kiện là Sinks.Many của Reactor. Khi chạy nhiều node, nguồn sự kiện chuyển sang Redis Pub/Sub để mọi node nhận cùng một sự kiện. Điểm chuyển nằm sau giao diện RealtimeBus, nên mã nghiệp vụ giữ nguyên.

[Điều hướng tài liệu](../NAVIGATION.md)
