[Điều hướng tài liệu](../../INDEX.md)

# Danh mục lỗi và cảnh báo

Danh mục đăng ký các lỗi/cảnh báo có thể xác định từ hợp đồng nền tảng, cấu hình và công cụ. Mỗi mã có đúng một chủ sở hữu, điều kiện, mức, thông báo nguồn và cách xử lý. Đây là cơ sở ánh xạ khi triển khai; không phải tuyên bố đã bắt được mọi ngoại lệ của các thư viện hay của chức năng chưa được xây dựng.

## Tra cứu theo gói

| Phạm vi | Danh mục |
|---|---|
| `tools.settings` / `SETTINGS` | [tools.settings](CONFIGURATION_AND_LOGGING.md#toolssettings) |
| `tools.logging` / `LOGGING` | [tools.logging](CONFIGURATION_AND_LOGGING.md#toolslogging) |
| `tools.cli` / `CLI` | [tools.cli](TOOLS.md#toolscli) |
| `tools.gradle` / `GRADLE` | [tools.gradle](TOOLS.md#toolsgradle) |
| `tools.dependencies` / `DEPENDENCIES` | [tools.dependencies](TOOLS.md#toolsdependencies) |
| `tools.docker` / `DOCKER` | [tools.docker](TOOLS.md#toolsdocker) |
| `platform.core` / `CORE` | [platform.core](PLATFORM.md#platformcore) |
| `platform.tenancy` / `TENANCY` | [platform.tenancy](PLATFORM.md#platformtenancy) |
| `platform.iam` / `IAM` | [platform.iam](PLATFORM.md#platformiam) |
| `platform.graphql` / `GRAPHQL` | [platform.graphql](PLATFORM.md#platformgraphql) |
| `platform.settings` / `TENANTSETTINGS` | [Cấu hình ứng dụng theo tenant](TENANT_SETTINGS.md) |
| `platform.notification` / `NOTIFICATION` | [Hộp thư thông báo](NOTIFICATION.md) |
| `feature.sample` / `SAMPLE` | [feature.sample](PLATFORM.md#featuresample) |

Các giao diện HTTP và GraphQL đã triển khai được mô tả tại [hướng dẫn platform](../../development/PLATFORM_GUIDE.md). Danh mục còn bao gồm mã cho các thao tác dự kiến; việc mã đã được đăng ký không chứng minh thao tác đã có trong phần mềm.

## Quy ước mã và mức

Mã có dạng `INUZ-<OWNER>-<E|W><NNNN>`, ví dụ `INUZ-SETTINGS-E0003`. `E` là lỗi, mức log `ERROR`; `W` là cảnh báo, mức log `WARN`. Mã không thay đổi theo ngôn ngữ và không được tái sử dụng cho điều kiện khác. Chủ sở hữu là phạm vi của lỗi gốc, không phải mọi lớp đi qua khi truyền lỗi. Gói gọi lại giữ mã gốc và bổ sung bối cảnh an toàn, không đổi tất cả lỗi thành mã chung của CLI hoặc GraphQL.

Các chủ sở hữu có thể đăng ký `E9999` cho lỗi chưa ánh xạ. Module settings và notification dùng mã hệ thống của GraphQL cho lỗi hạ tầng ngoài dự kiến, không khai báo thêm mã dự phòng chưa có thành phần xử lý. Trường hợp dùng mã dự phòng phải giữ nguyên nhân ở phía được phép truy cập và cung cấp traceId hoặc runId cho việc chẩn đoán; thông báo công khai không có chuỗi lời gọi hàm hoặc thông tin xác thực. Ghi nhận tần suất dùng mã dự phòng để bổ sung mã cụ thể khi xác định được nguyên nhân. Không bắt lỗi tổng quát rồi báo thành công hoặc bỏ qua lỗi.

Nhãn nhật ký là danh mục độc lập theo [hợp đồng ghi nhật ký](../../operations/LOGGING.md#dòng-nhật-ký-và-nhãn-phẳng), độc lập với mã gói. Lỗi backend dùng `[ERR]`, nhưng mã có thể thuộc IAM hoặc TENANCY. Lỗi xác định thư viện phụ thuộc dùng `[GRADLE-DEPENDENCIES-ERR]`, không ghi lặp cùng sự kiện dưới `[GRADLE-ERR]`. Việc tên nhãn có tiền tố giống nhau không tạo quan hệ cha-con.

## Truyền thông báo và trạng thái

Kết quả chẩn đoán gồm `code`, `message`, `action`, `package` và `traceId` hoặc `runId` nếu đã có. Trường `details` chỉ chứa dữ kiện được cho phép như tên khóa, dịch vụ hoặc tác vụ; không chứa bí mật hoặc xác nhận sự tồn tại của tài nguyên không được phép xem. Thông báo nguồn, tên trường và nhật ký kỹ thuật giữ tiếng Anh. Lỗi hướng đến người dùng backend được tra cứu bằng khóa và locale theo [quy tắc bản dịch](../../design/LOCALIZATION.md); không dịch mã.

Lỗi nghiệp vụ hợp lệ theo schema nằm trong `userErrors`; lỗi cú pháp, schema, biến sai kiểu và lỗi thực thi ngoài dự kiến nằm trong `errors` theo [hợp đồng GraphQL](../../design/GRAPHQL_CONTRACT.md#quy-ước-api). Lỗi xác thực HTTP, quyền và giới hạn tốc độ phải được xử lý ở lớp phù hợp; không công bố dữ liệu nhạy cảm qua khác biệt giữa thông báo tài nguyên không có và không có quyền.

CLI ánh xạ theo [mã thoát của lệnh](../../operations/CLI_CONTRACT.md#mã-thoát-và-kết-quả), giữ thêm trạng thái thoát hoặc tín hiệu của tiến trình con trong dữ kiện đã làm sạch. Cảnh báo trả 0 chỉ khi toàn bộ kết quả được yêu cầu vẫn hoàn thành. Cảnh báo hủy, thiếu kết quả hoặc mất điều kiện bắt buộc vẫn trả mã khác 0 theo bảng. Lỗi ghi nhật ký khi một lệnh đã thất bại không được ghi đè mã lỗi gốc; báo thêm mã lỗi nhật ký qua stderr. Lỗi cấu hình hoặc bộ ghi lấy mã từ thành phần sở hữu tương ứng trước khi thành phần tích hợp thực hiện thao tác.

## Quản lý và mức bao phủ

Khi thêm gói hoặc một nhánh thất bại có thể dự kiến, đăng ký chủ sở hữu và mã cùng thay đổi chức năng. Mỗi mã cần kiểm thử tái hiện điều kiện và kiểm tra thông báo, mức và trạng thái. Rà các ranh giới đầu vào, cấu hình, mạng, quyền, dữ liệu, giao dịch, hệ thống tệp, tiến trình và công cụ. Trước khi nghiệm thu một gói, đối chiếu các nhánh lỗi đã biết với danh mục; ghi rõ nhánh chưa kiểm chứng và tỷ lệ dùng mã dự phòng, không gọi danh mục hiện tại là bao phủ mọi lỗi tương lai.

Không tạo một lớp ngoại lệ cho mỗi mã nếu một kiểu lỗi kèm dữ liệu xác định đã đủ. Dùng bảng mã hoặc enum cùng thành phần ánh xạ lỗi thuộc phạm vi tương ứng; nguyên nhân gốc và thông tin thử lại có kiểm soát không được mất khi chuyển lớp. Quy tắc tăng phiên bản và bảo toàn lịch sử áp dụng như [hướng dẫn phát triển](../../development/DEVELOPMENT_GUIDE.md).

[Điều hướng tài liệu](../../INDEX.md)
