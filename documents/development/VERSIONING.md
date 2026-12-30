[Điều hướng tài liệu](../INDEX.md)

# Quy tắc phiên bản

Phiên bản của Inuz sử dụng bốn thành phần số nguyên không âm, phân cách bằng dấu chấm, theo thứ tự:

```text
<major rework / announcement release>.<major release / major update / new feature>.<QoL / regular update>.<minor fix / hot fix>
```

Dạng giá trị là `A.B.C.D`. Mỗi nhóm thuật ngữ trong cấu trúc trên tương ứng với một thành phần số; dấu gạch chéo phân cách các loại thay đổi thuộc cùng một cấp, không phải điều kiện yêu cầu thực hiện đồng thời các loại thay đổi. Quy tắc này áp dụng cho phiên bản phần mềm Inuz và phần phiên bản của [bản cập nhật](../records/updates/INDEX.md). Tài liệu phiên bản thêm số thứ tự ở đầu thành `no._A.B.C.D` theo phần dưới; phiên bản phần mềm tiếp tục dùng `A.B.C.D` và được quản lý độc lập. Các loại bản ghi khác sử dụng số thứ tự và phiên bản của bản cập nhật liên quan theo [quy tắc quản lý bản ghi](../writing/RECORDS_GUIDE.md#phiên-bản-theo-bản-cập-nhật). Phiên bản công nghệ bên ngoài, thư viện phụ thuộc, schema dữ liệu và tệp thay đổi cấu trúc cơ sở dữ liệu (migration) tuân theo quy ước của thành phần quản lý phiên bản đó.

## Số thứ tự của tài liệu phiên bản

Định danh đầy đủ của một đợt cập nhật dùng cú pháp `[no.]_{version}`, trong đó `no.` là số thứ tự và `version` là giá trị `A.B.C.D`. Dấu ngoặc vuông, ngoặc nhọn và dấu chấm trong ký hiệu `no.` chỉ dùng để giải thích, không ghi vào giá trị thật. Ví dụ, `23_0.3.3.0` gồm số thứ tự `23` và phiên bản bản cập nhật `0.3.3.0`.

Số thứ tự là số nguyên dương, bắt đầu từ giá trị 1. Các số từ 1 đến 9 được ghi bằng hai chữ số `01`–`09`, ví dụ `01_v0.1.0` và `09_0.1.5.0`; từ 10 trở đi ghi `10`, `11`, …, `100` theo giá trị, không giới hạn chuỗi ở 99. Số 0 ở đầu chỉ định dạng cách viết, không đổi giá trị hoặc cấp lại số thứ tự. Mỗi đợt cập nhật có một số duy nhất trong toàn bộ chuỗi tài liệu; [danh mục updates](../records/updates/INDEX.md) là nơi đối chiếu số với phiên bản và các bản ghi liên quan. Đợt mới nhận số lớn nhất đã cấp cộng một. Số đã công bố được giữ nguyên, không tái sử dụng, không đánh lại khi sắp xếp danh mục hoặc đổi cấp phiên bản. Khi A, B, C hoặc D tăng và các thành phần phía sau trở về 0, số thứ tự vẫn tiếp tục tăng.

Kế hoạch, checklist, ghi chú, bản ghi lỗi, báo cáo và bản ghi phát hành thuộc cùng đợt dùng nguyên cặp `no._A.B.C.D` của bản cập nhật trong `updates/`. Không cấp số riêng theo thư mục, từng tài liệu, PR hoặc commit. Bổ sung một tài liệu liên quan không làm tăng số thứ tự của đợt đó. Tên tệp và phần thông tin phiên bản của bản ghi đều ghi cặp đầy đủ theo [quy tắc đặt tên](../writing/RECORDS_GUIDE.md#tên-tệp-thời-điểm-và-phiên-bản).

Ví dụ minh họa một đợt có ba loại bản ghi:

```text
updates/23_0.3.3.0_30122026_version-sequence.md
plans/23_0.3.3.0_30122026_version-sequence-plan.md
notes/23_0.3.3.0_30122026_version-sequence-review.md
```

Đây là ví dụ cách đặt tên; không yêu cầu mỗi đợt phải có đủ ba loại tài liệu. Cả ba cùng ghi `Phiên bản: 23_0.3.3.0`; ngày và chủ đề thuộc nội dung của từng bản ghi. Nếu đợt kế tiếp là bản sửa nhỏ, định danh có thể là `24_0.3.3.1`; không suy ra phần `A.B.C.D` từ số thứ tự.

Số thứ tự phục vụ tra cứu tài liệu, không được thêm vào `inuzVersion`, tọa độ thư viện hoặc tên phiên bản phần mềm trong cấu hình build. Một bản ghi phát hành vẫn có định danh tài liệu theo đợt cập nhật và ghi riêng phiên bản phần mềm được phát hành.

## Ý nghĩa của từng thành phần

### A — major rework / announcement release

- **Major rework:** Tái thiết kế hoặc làm lại trên quy mô lớn, thay đổi nền tảng của hệ thống hoặc của phạm vi đang được quản lý phiên bản. Thay đổi có thể ảnh hưởng đến kiến trúc, tổ chức thành phần, mô hình hoạt động, phương thức sử dụng hoặc hướng phát triển tổng thể; cần đánh giá phạm vi và tác động trước khi xác định cấp này.
- **Announcement release:** Bản phát hành được xác định là mốc công bố quan trọng của sản phẩm hoặc dự án. Mốc công bố có thể được xác lập theo ý nghĩa của lần phát hành, không bắt buộc phải đi kèm một major rework. Việc dự kiến công bố, lập kế hoạch hoặc thông báo một bản phát hành tương lai không phải là một bản phát hành đã thực hiện; căn cứ phát hành được ghi theo [quy tắc bản ghi phát hành](../writing/RECORDS_GUIDE.md#nội-dung-theo-loại).

Thành phần A biểu thị một mốc ngoại lệ, rất hiếm khi xảy ra trong vòng đời dự án và có thể giữ nguyên trong suốt vòng đời đó. Không xem việc tăng A là một bước phải thực hiện định kỳ hoặc một mục tiêu phát triển. Trong các đợt bảo trì, phát triển chức năng và phát hành thông thường, giữ nguyên A và xác định B, C hoặc D theo loại thay đổi.

Chỉ tăng A khi chủ dự án có quyết định rõ ràng xác định mốc cụ thể là **major rework** hoặc **announcement release** và chấp thuận tăng thành phần A. Quyết định phải xác định phạm vi, lý do, loại mốc và phiên bản được chấp thuận; ghi nhận trong [bản ghi cập nhật phiên bản](../writing/RECORDS_GUIDE.md) phù hợp. Quy mô thay đổi, số lượng tính năng, thời gian phát triển, số lượng bản phát hành, việc đạt một ngưỡng số hoặc việc công bố thông tin không phải là căn cứ để tự tăng A. Bản phát hành lớn và chức năng mới thuộc B khi không có quyết định nâng chúng thành mốc A.

Người đóng góp, công cụ xây dựng, script, CI và công cụ phát hành không được tự xác định hoặc tự tăng thành phần A. Nếu thay đổi có dấu hiệu thuộc major rework hoặc announcement release nhưng chưa có quyết định của chủ dự án, giữ nguyên A và trình bày phương án cần xác nhận; không tự gán một cấp thấp hơn cho mốc đó để thay thế quyết định. Các cập nhật độc lập thuộc B, C hoặc D vẫn được quản lý theo loại thay đổi thực tế.

### B — major release / major update / new feature

- **Major release:** Bản phát hành lớn, có phạm vi thay đổi đáng kể đối với sản phẩm hoặc phạm vi quản lý phiên bản, nhưng không được xác định là major rework hay announcement release.
- **Major update:** Đợt cập nhật lớn đối với một hoặc nhiều chức năng, module, hợp đồng kỹ thuật hoặc quy tắc hiện có. Đợt cập nhật có thể thay đổi đáng kể hành vi, cách vận hành hoặc phạm vi sử dụng mà không nhất thiết tạo chức năng mới.
- **New feature:** Bổ sung chức năng hoặc năng lực mới vào sản phẩm hoặc phạm vi đang được quản lý phiên bản. Phân biệt chức năng mới với việc cải thiện trải nghiệm, hiệu suất hoặc cách dùng một chức năng đã tồn tại.

### C — QoL / regular update

- **QoL (Quality of Life):** Cải thiện chất lượng trải nghiệm và thuận tiện khi sử dụng, phát triển hoặc vận hành chức năng hiện có, chẳng hạn giảm thao tác, làm rõ thông tin, cải thiện khả năng tiếp cận hoặc rút ngắn một quy trình. Thay đổi không phải là một chức năng mới hoặc một đợt cập nhật lớn.
- **Regular update:** Đợt cập nhật thông thường nhằm cải thiện, điều chỉnh hoặc bảo trì nội dung và hành vi hiện có. Phạm vi lớn hơn một minor fix, nhưng không đạt mức major update, major release hoặc major rework. Các đợt chuẩn hóa tài liệu hoặc điều chỉnh quy tắc thường xuyên có thể thuộc cấp này theo phạm vi thực tế.

### D — minor fix / hot fix

- **Minor fix:** Sửa lỗi nhỏ hoặc sai sót có phạm vi giới hạn, như sửa giá trị không chính xác, lỗi diễn đạt, điều kiện xử lý sai hoặc lỗi hiển thị, nhằm khôi phục hoặc bảo đảm hành vi đã được quy định mà không bổ sung chức năng mới.
- **Hot fix:** Bản sửa lỗi cần xử lý khẩn cấp, thường nhằm khắc phục lỗi đang ảnh hưởng đến sử dụng, bảo mật, dữ liệu hoặc vận hành. Mức độ nghiêm trọng của sự cố không tự thay đổi vị trí phiên bản: bản sửa khẩn cấp có phạm vi sửa lỗi thuộc D; nếu phương án đồng thời tạo thay đổi thuộc cấp cao hơn thì chọn cấp cao hơn theo bản chất thay đổi. Yêu cầu kiểm chứng và an toàn vẫn áp dụng cho bản sửa khẩn cấp.

## Cách tăng phiên bản

Chọn thành phần theo bản chất, phạm vi và tác động của thay đổi, không dựa vào số commit, số tệp, số dòng mã hoặc mức độ khó khi thực hiện. Nếu một bản cập nhật chứa các thay đổi thuộc nhiều cấp, chọn cấp cao nhất trong các cấp áp dụng; A chỉ được chọn khi đáp ứng [điều kiện đối với major rework và announcement release](#a--major-rework--announcement-release). Tăng thành phần đó một đơn vị, giữ nguyên các thành phần đứng trước và đặt tất cả thành phần đứng sau về 0. Khi không có quyết định tăng A của chủ dự án, các cập nhật thuộc B, C hoặc D giữ nguyên giá trị A.

| Phiên bản trước | Loại thay đổi | Phiên bản sau |
|---|---|---|
| `1.2.3.4` | Major rework hoặc announcement release được chủ dự án chấp thuận tăng A | `2.0.0.0` |
| `1.2.3.4` | Major release, major update hoặc new feature | `1.3.0.0` |
| `1.2.3.4` | QoL hoặc regular update | `1.2.4.0` |
| `1.2.3.4` | Minor fix hoặc hot fix | `1.2.3.5` |
| `1.2.3.9` | Minor fix hoặc hot fix | `1.2.3.10` |
| `1.2.3.14` | QoL hoặc regular update | `1.2.4.0` |
| `1.9.3.4` | Major release, major update hoặc new feature | `1.10.0.0` |
| `1.2.3.4` | Mốc có dấu hiệu thuộc A nhưng chưa được chủ dự án chấp thuận | Giữ nguyên A; chưa xác định phiên bản mới cho mốc đó. |

Mỗi thành phần là một số nguyên, không giới hạn từ 0 đến 9. Việc một thành phần đạt hoặc vượt 9 không làm tăng thành phần đứng trước. So sánh phiên bản theo giá trị số của từng thành phần từ trái sang phải, không so sánh cả phiên bản như một chuỗi ký tự.

Việc chọn cấp phiên bản không thay thế đánh giá tương thích API, dữ liệu, cấu hình, quy trình nâng cấp hoặc rủi ro vận hành. Phiên bản không tự chứng minh rằng phần mềm đã hoàn thành, kiểm chứng hoặc phát hành. Chỉ công bố bản phát hành khi đáp ứng điều kiện ghi nhận trong [quy tắc bản ghi phát hành](../writing/RECORDS_GUIDE.md#nội-dung-theo-loại).

## Áp dụng và bảo toàn lịch sử

Phiên bản phần mềm và chuỗi bản cập nhật trong `updates/` được tăng độc lập theo quy tắc trên. Mỗi bản cập nhật mới có số thứ tự lớn hơn số đã cấp và phần `A.B.C.D` lớn hơn phiên bản bản cập nhật trước. Kế hoạch, danh sách công việc, ghi chú, bản ghi lỗi, báo cáo và bản ghi phát hành dùng cùng cặp số thứ tự và phiên bản của bản cập nhật mà chúng liên quan; không tăng riêng cho từng loại bản ghi. Ghi cặp đầy đủ nhất quán trong tên tệp và phần thông tin của bản ghi; phần mềm tiếp tục ghi `A.B.C.D` trong cấu hình nguồn và thông tin phát hành. [Quy tắc phiên bản theo bản cập nhật](../writing/RECORDS_GUIDE.md#phiên-bản-theo-bản-cập-nhật) mô tả cách xác định và liên kết các bản ghi. Không suy ra phiên bản phần mềm từ phiên bản bản cập nhật hoặc ngược lại.

Giữ nguyên tên, phiên bản, tag, nội dung và dấu vân tay của bản ghi hoặc bản phát hành đã công bố, trừ các ngoại lệ được chủ dự án chấp thuận theo [quy tắc bảo toàn lịch sử](../writing/RECORDS_GUIDE.md#tính-bất-biến-và-đính-chính). Áp dụng quy tắc hiện hành khi xác định phiên bản tiếp theo; ghi nhận đính chính theo [quy tắc tính bất biến](../writing/RECORDS_GUIDE.md#tính-bất-biến-và-đính-chính) thay vì đổi số phiên bản lịch sử.

[Điều hướng tài liệu](../INDEX.md)
