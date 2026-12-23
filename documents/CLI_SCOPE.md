[Điều hướng tài liệu](../NAVIGATION.md)

# Phạm vi thiết kế script vận hành

Tài liệu dành cho người xây Inuz CLI. Đây là phạm vi triển khai theo đợt dựa trên đặc tả CLI được cung cấp qua kho tham chiếu; không thay thế đặc tả chi tiết command và không khẳng định `./inuz` đã tồn tại.

## Trách nhiệm và nguồn thông tin

CLI cung cấp một điểm vào thống nhất, dự kiến `./inuz <command> [subcommand] [options] [arguments]`. Docker Compose chịu trách nhiệm khai báo service, profile, network, volume và dependency; CLI xác thực đầu vào, chọn đúng cấu hình, gọi công cụ và trả kết quả. Không xây bộ điều phối container khác hoặc duy trì danh sách service trùng với Compose.

Hợp đồng command chi tiết cần được đối chiếu với đặc tả đã có trước mỗi đợt. Kết quả triển khai và tài liệu công khai phải khớp script thật; không sao chép nội dung kho riêng tư vào repository công khai nếu chưa xác nhận quyền công bố.

## Triển khai theo mức độ

| Đợt | Command dự kiến | Giới hạn |
|---|---|---|
| 0 | `help`, `manual`, `version`, `validate` | Read-only, chỉ quảng bá option đã hỗ trợ; manual chỉ trỏ tài liệu hiện có, version không bịa. Validate dựa trên công cụ/cấu hình thật. |
| 1 | `status`, `ps`, `logs`, `health`, `config`, `env check` | Sau khi có Compose, app/DB và health check thật. Chỉ scope project/profile hiện tại; che secret kể cả config/logs. |
| 2 | `bootstrap`, `start`, `stop`, `restart`, `down` | Bootstrap lặp lại giữ secret/dữ liệu; lifecycle giữ volume, xác nhận dependency, tách chuẩn bị khỏi chạy. |
| 3 | `db status`, `db migrate`, `backup`, `restore`, `update`, `rebuild`, `clean` | Khi có migration, backup và kiểm chứng phục hồi. Clean chỉ tài nguyên tạm định danh. |
| 4 | `destroy` | Sau khi có đặc tả an toàn, kiểm tra identity, dry-run và test trong môi trường disposable; chủ dự án xác nhận phạm vi được phép. |

Không hỗ trợ command chỉ bằng placeholder trả exit 0. Trường hợp chưa triển khai phải được nhận diện là chưa hỗ trợ. Đề xuất sử dụng một runtime script đủ đơn giản, ưu tiên thư viện chuẩn hoặc Bash nếu chỉ hỗ trợ môi trường POSIX; chưa tạo hai implementation Bash/PowerShell hay CLI framework riêng khi chưa có yêu cầu nền tảng.

## Quy ước an toàn

- Parse option theo danh mục rõ ràng, từ chối option lạ, xung đột, thiếu giá trị; truyền argv nguyên vẹn, không eval. Xác định project root an toàn, xử lý đường dẫn có khoảng trắng.
- `--all` có phạm vi của command hiện tại. `--app`, `--db`, `--infra` chỉ chọn service đã khai báo và được bật. Không giả định Redis/MinIO đã có.
- `--dry-run` chỉ in kế hoạch, không tạo file, secret, container hay volume. `--force` và xác nhận thông thường không vô hiệu hóa chốt an toàn dữ liệu.
- Stop giữ container/dữ liệu; down giữ volume; destroy chỉ xóa tài nguyên được chọn và đã xác nhận đúng identity. Không global prune hoặc xóa source, template, backup cần phục hồi. Nếu teardown lỗi, bảo toàn cấu hình cần thiết để chẩn đoán.
- Bootstrap chỉ bổ sung giá trị thiếu, không đổi secret đã có, không thực thi env như shell. Không in password, token, private key hay giá trị secret.
- Trước migration/restore phải biết source/target, backup hợp lệ, phiên bản, quyền và phương án recovery. Không hứa rollback nếu migration không đảo ngược hoặc chưa test phục hồi.

## Hợp đồng kết quả đề xuất

| Exit code | Ý nghĩa |
|---:|---|
| 0 | Thành công trong phạm vi command. |
| 1 | Lỗi thực thi chưa phân loại. |
| 2 | Sai cú pháp, option hoặc đối số. |
| 3 | Thiếu điều kiện tiên quyết hoặc cấu hình sai. |
| 4 | Service hoặc health check không đạt. |
| 5 | Hủy/xác nhận không hợp lệ. |
| 6 | Lỗi thao tác dữ liệu, backup hoặc restore. |

Giữ mã thoát khác 0 của lỗi theo hợp đồng. Output tiếng Anh, chỉ rõ command, project/profile, phạm vi, trạng thái cuối, lỗi và bước xử lý. Tài liệu tiếng Việt giải thích ví dụ. Mã thoát và lựa chọn profile phải được chốt theo đặc tả, sau đó test và duy trì ổn định.

## Việc cần đối chiếu trước khi viết script

Đặc tả CLI hiện có một bản chi tiết và một bản thiết kế cũ với liên kết tham chiếu chưa đầy đủ; cần chọn bản chi tiết làm căn cứ làm việc và xác nhận khác biệt trước khi hiện thực. Các điểm cần quyết định: vị trí option profile, option `--yes`/`--force`, điều kiện `--dry-run`, phạm vi `destroy --all` và tên service thực trong Compose. Không tạo ngay những tệp hướng dẫn tham chiếu đang thiếu nếu nội dung đã nằm trong bản chi tiết. Chuyển hợp đồng công khai đã thống nhất sang Inuz cùng script tương ứng hoặc dẫn tới tài liệu được phép công bố.

## Điều kiện nghiệm thu

Test cú pháp/help, option không hợp lệ, đường dẫn có dấu cách, exit code lỗi, che secret, Compose không sẵn sàng. Đối với lệnh thay đổi trạng thái, test dry-run không có side effect, chạy lặp lại, scope project và trường hợp lỗi giữa chừng. Với lệnh dữ liệu, test backup/restore có dữ liệu thử và kiểm chứng khôi phục; destroy chỉ test trên project cô lập được phép xóa. Stub Compose không chứng minh container hoặc DB thật đã vận hành. Không chạy lệnh có tác động trên stack của người dùng khi chỉ được giao soạn tài liệu.

[Điều hướng tài liệu](../NAVIGATION.md)
