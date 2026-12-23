[Điều hướng tài liệu](../NAVIGATION.md)

# Quy tắc phiên bản

Phiên bản của Inuz sử dụng bốn thành phần số nguyên không âm, phân cách bằng dấu chấm, theo thứ tự:

```text
<major rework / announcement release>.<major release / major update / new feature>.<QoL / regular update>.<minor fix / hot fix>
```

Dạng giá trị là `A.B.C.D`. Mỗi nhóm thuật ngữ trong cấu trúc trên tương ứng với một thành phần số; dấu gạch chéo phân cách các loại thay đổi thuộc cùng một cấp, không phải điều kiện yêu cầu thực hiện đồng thời các loại thay đổi. Quy tắc này áp dụng cho phiên bản phần mềm Inuz và các chuỗi phiên bản [Hồ sơ diễn tiến](RECORDS_GUIDE.md). Phiên bản phần mềm và phiên bản từng chuỗi hồ sơ được quản lý độc lập. Phiên bản công nghệ bên ngoài, dependency, schema dữ liệu và migration tuân theo quy ước của thành phần sở hữu phiên bản.

## Ý nghĩa của từng thành phần

### A — major rework / announcement release

- **Major rework:** Tái thiết kế hoặc làm lại trên quy mô lớn, thay đổi nền tảng của hệ thống hoặc của phạm vi đang được quản lý phiên bản. Thay đổi có thể ảnh hưởng đến kiến trúc, tổ chức thành phần, mô hình hoạt động, phương thức sử dụng hoặc hướng phát triển tổng thể; cần đánh giá phạm vi và tác động trước khi xác định cấp này.
- **Announcement release:** Bản phát hành được xác định là mốc công bố quan trọng của sản phẩm hoặc dự án. Mốc công bố có thể được xác lập theo ý nghĩa của lần phát hành, không bắt buộc phải đi kèm một major rework. Việc dự kiến công bố, lập kế hoạch hoặc thông báo một bản phát hành tương lai không phải là một bản phát hành đã thực hiện; căn cứ phát hành được ghi theo [quy tắc hồ sơ phát hành](RECORDS_GUIDE.md#nội-dung-theo-loại).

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

Chọn thành phần theo bản chất, phạm vi và tác động của thay đổi, không dựa vào số commit, số tệp, số dòng mã hoặc mức độ khó khi thực hiện. Nếu một bản cập nhật chứa các thay đổi thuộc nhiều cấp, chọn cấp cao nhất trong các cấp áp dụng. Tăng thành phần đó một đơn vị, giữ nguyên các thành phần đứng trước và đặt tất cả thành phần đứng sau về 0.

| Phiên bản trước | Loại thay đổi | Phiên bản sau |
|---|---|---|
| `1.2.3.4` | Major rework hoặc announcement release | `2.0.0.0` |
| `1.2.3.4` | Major release, major update hoặc new feature | `1.3.0.0` |
| `1.2.3.4` | QoL hoặc regular update | `1.2.4.0` |
| `1.2.3.4` | Minor fix hoặc hot fix | `1.2.3.5` |
| `1.2.3.9` | Minor fix hoặc hot fix | `1.2.3.10` |
| `1.2.3.14` | QoL hoặc regular update | `1.2.4.0` |

Mỗi thành phần là một số nguyên, không giới hạn từ 0 đến 9. Việc một thành phần đạt hoặc vượt 9 không làm tăng thành phần đứng trước. So sánh phiên bản theo giá trị số của từng thành phần từ trái sang phải, không so sánh cả phiên bản như một chuỗi ký tự.

Việc chọn cấp phiên bản không thay thế đánh giá tương thích API, dữ liệu, cấu hình, quy trình nâng cấp hoặc rủi ro vận hành. Phiên bản không tự chứng minh rằng phần mềm đã hoàn thành, kiểm chứng hoặc phát hành. Chỉ công bố bản phát hành khi đáp ứng điều kiện ghi nhận trong [quy tắc hồ sơ phát hành](RECORDS_GUIDE.md#nội-dung-theo-loại).

## Áp dụng và bảo toàn lịch sử

Mỗi chuỗi phiên bản phần mềm hoặc Hồ sơ diễn tiến tiến triển độc lập theo quy tắc trên. Ghi phiên bản đã xác định nhất quán trong tên tệp và metadata hồ sơ, hoặc trong cấu hình nguồn và thông tin phát hành đối với phần mềm. Không suy ra phiên bản phần mềm từ phiên bản tài liệu hoặc ngược lại.

Giữ nguyên tên, phiên bản, tag, nội dung và dấu vân tay của hồ sơ hoặc bản phát hành đã công bố. Áp dụng quy tắc hiện hành khi xác định phiên bản tiếp theo; ghi nhận đính chính theo [quy tắc tính bất biến](RECORDS_GUIDE.md#tính-bất-biến-và-đính-chính) thay vì đổi số phiên bản lịch sử.

[Điều hướng tài liệu](../NAVIGATION.md)
