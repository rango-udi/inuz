[Điều hướng tài liệu](../NAVIGATION.md)

# Nguyên tắc biên soạn và bảo trì tài liệu

Tài liệu này dành cho người viết, rà soát và duy trì tài liệu. Các nguyên tắc trong phần dưới có thể áp dụng cho những dự án khác; cách bố trí tệp và ghi lịch sử ở cuối là lựa chọn cho Inuz.

## Ngôn ngữ và cách diễn đạt

Viết tiêu đề, đoạn giải thích, bảng và chú thích Markdown bằng tiếng Việt. Giữ tên công nghệ, API, command, option và định danh theo cách viết chính thức. Tên file, thư mục, nhánh, commit và workflow dùng tiếng Anh. Văn bản giấy phép, dữ liệu người dùng và nội dung nguồn được giữ nguyên. Tên chủ sở hữu viết là `rango-udi`.

Mỗi đoạn phát triển một ý, nêu rõ thành phần nào thực hiện việc gì, trong điều kiện nào và cho kết quả gì. Giải thích thuật ngữ ở lần xuất hiện nếu cần cho người đọc làm việc. Thay từ bao quát bằng thông tin cụ thể: thay “hệ thống tự động xử lý” bằng nguồn đầu vào, bước xử lý và kết quả; thay “giá trị mặc định” bằng giá trị cụ thể và điều kiện áp dụng. Dùng câu ngắn, văn xuôi chuyên nghiệp; hạn chế câu phủ định trừ khi diễn đạt giới hạn hoặc quy tắc an toàn.

Dùng bảng cho ánh xạ trường, quyền, option và so sánh; danh sách đánh số cho quy trình; khối mã có ngôn ngữ cho ví dụ. Chỉ đưa ví dụ có mục đích và phân biệt ví dụ minh họa với câu lệnh đã chạy.

## Phân loại và nguồn căn cứ

| Nhóm | Nội dung và nguồn căn cứ |
|---|---|
| Tổng quan, điều hướng | Mục đích, đối tượng và đường dẫn tra cứu; không lặp nguyên văn tài liệu chi tiết. |
| Nguyên tắc bảo trì | Quy tắc có hiệu lực lâu dài đối với người đóng góp. Chỉnh đúng quy tắc khi có quyết định thay đổi, không tạo bản sao theo từng công cụ. |
| Thiết kế kỹ thuật | Quyết định, lý do, ràng buộc và đề xuất cần xác nhận; không mô tả thiết kế thành hành vi đã chạy. |
| Hợp đồng và hướng dẫn hiện hành | Hành vi đối chiếu với source, schema, migration, build, cấu hình và kiểm thử đúng revision. |
| Nghiệp vụ | Vai trò, tiền điều kiện, thao tác, kết quả và ngoại lệ từ góc nhìn người dùng; liên kết tới hợp đồng kỹ thuật. |
| Kế hoạch, hồ sơ cập nhật | Phạm vi theo thời điểm, tiến độ, lý do, bằng chứng, phần chưa thực hiện; không thay nguồn hợp đồng hiện hành. |

Một chủ đề chỉ có một nơi mô tả chính. Trước khi tạo tài liệu, tìm tệp có cùng mục đích; cập nhật tệp đó hoặc tách nội dung khi người đọc và nhu cầu tra cứu thực sự khác. Với API hay cấu hình, ghi rõ kiểu, bắt buộc/tùy chọn, giá trị áp dụng khi thiếu, giới hạn, nullability, quyền, lỗi, tác động và ví dụ phù hợp. Hướng dẫn lệnh nêu cú pháp, đối số, option, điều kiện, kết quả, lỗi và khả năng phục hồi.

## Quy trình bảo trì

1. Xác định người đọc, phạm vi, nguồn thông tin và thay đổi cần mô tả.
2. Đối chiếu nguồn hiện hành; phân biệt đề xuất, quyết định đã xác nhận, đã triển khai và đã kiểm chứng.
3. Sửa tài liệu nguồn cùng mã, cấu hình, schema hoặc test nếu thay đổi hành vi. Cập nhật liên kết và ví dụ bị ảnh hưởng.
4. Rà chính tả, tiêu đề, thuật ngữ, bảng, khối mã, đường dẫn, quyền và dữ liệu minh họa. Chạy kiểm tra phù hợp với phạm vi; ghi phần không thể chạy.
5. Khi công việc có thay đổi đáng kể, ghi hồ sơ cập nhật. Giữ nguyên lịch sử; đính chính bằng bản ghi mới và dẫn tới bản cũ.

## Cách tổ chức tại Inuz

- Tài liệu ổn định dùng tên `UPPER_SNAKE_CASE.md`, mỗi tệp một H1 tiếng Việt và một chủ đề chính. README chỉ đặt ở gốc nếu chưa có nhu cầu độc lập của thành phần.
- Liên kết `NAVIGATION.md` ở đầu và cuối trang; dùng đường dẫn tương đối đến tệp hiện có. Khi đổi đường dẫn có hồ sơ lịch sử tham chiếu, giữ trang chuyển hướng ngắn nếu cần.
- `documents/` chứa nguyên tắc và tài liệu kỹ thuật; `documents/updates/` giữ lịch sử với INDEX. Kế hoạch được ghi rõ là dự kiến, không phải hướng dẫn vận hành.
- Khi có module nghiệp vụ thực tế, thêm tài liệu chức năng hoặc hợp đồng theo nhu cầu; chưa tạo thư mục trống cho tất cả danh mục dự kiến.
- Hồ sơ cập nhật dùng tên `v<major>.<minor>.<patch> <dd-mm-yyyy> <english-slug>.md`. Metadata phiên bản tài liệu và ngày phải khớp tên. Phiên bản hồ sơ không phải phiên bản phần mềm. Đề xuất bắt đầu ở 0.1.0 cho giai đoạn chuẩn bị; tăng patch khi đính chính nhỏ, minor khi thêm hoặc thay đổi nội dung, major khi đổi quy ước tài liệu lớn. Chỉ xác lập phiên bản phần mềm khi có quy trình phát hành.
- Bốn phần trong hồ sơ: Nội dung cập nhật; Lý do và nguyên nhân; Hướng cập nhật và lý do lựa chọn; Kiểm chứng và giới hạn. Không tạo report, release note hay hệ thống kiểm tra dấu vân tay riêng khi chưa có nhu cầu thực tế. Không sửa hồ sơ đã hợp nhất để thay đổi bằng chứng lịch sử.

## Kiểm tra trước khi bàn giao

- [ ] Tên file, H1, người đọc và chủ đề thống nhất; không trùng nguồn chính.
- [ ] Nội dung dễ đọc, thuật ngữ nhất quán và hành vi có căn cứ.
- [ ] Link nội bộ tồn tại, điều hướng đã cập nhật, khối mã và bảng đúng cấu trúc.
- [ ] Command, cấu hình, quyền và ví dụ khớp source hoặc được ghi là dự kiến.
- [ ] Không chứa secret, dữ liệu cá nhân hoặc tài liệu nguồn chưa được phép công bố.
- [ ] Kết quả kiểm chứng, môi trường và giới hạn được ghi đúng; không tuyên bố đã chạy nếu chỉ đọc tệp.

[Điều hướng tài liệu](../NAVIGATION.md)
