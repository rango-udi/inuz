# Chính sách bảo mật / Security policy

[Tiếng Việt](#tiếng-việt) · [English](#english)

## Tiếng Việt

### Phạm vi và phiên bản được hỗ trợ

Chính sách áp dụng cho vấn đề bảo mật trong mã nguồn, tài liệu, cấu hình và công cụ do Inuz duy trì, gồm backend, CLI, Gradle, cách tích hợp dependency và Docker khi các thành phần đó được triển khai. Người duy trì hiện tại là `rango-udi`. Việc tiếp nhận báo cáo bảo mật vẫn áp dụng khi dự án chưa có kế hoạch nhận đóng góp bên ngoài.

Repository hiện chứa tài liệu thiết kế và hợp đồng cho nền tảng MVP; chưa có bản phát hành phần mềm hoặc dòng phiên bản được cam kết cập nhật bảo mật. Các số `0.1.x.x` trong bản ghi là phiên bản tài liệu cập nhật, không chứng minh một phiên bản phần mềm đang được hỗ trợ. Dùng commit cụ thể để xác định nội dung bị ảnh hưởng; người duy trì đánh giá báo cáo theo nội dung hiện có trên `main`, không cam kết sửa mọi revision cũ. Tra cứu [bộ công nghệ MVP](documents/design/FOUNDATION_MVP.md) để phân biệt lựa chọn thiết kế với phần đã triển khai.

### Kênh báo cáo

Dự án hiện chưa công bố địa chỉ tiếp nhận riêng và tính năng GitHub private vulnerability reporting đang tắt. Khi chưa có kênh riêng, chỉ mở [issue trống](https://github.com/rango-udi/inuz/issues/new) để yêu cầu người duy trì cung cấp cách liên hệ riêng; ví dụ: “Tôi cần kênh riêng để gửi báo cáo bảo mật”. Giữ yêu cầu này ở mức liên hệ, không nêu thành phần bị ảnh hưởng, cách khai thác, bằng chứng hoặc dữ liệu nhạy cảm. Chờ xác nhận kênh trao đổi trước khi gửi chi tiết. Nếu chưa nhận được kênh, giữ chi tiết ở chế độ riêng tư; không chuyển sang issue hoặc PR công khai để gửi báo cáo.

Nếu repository bật private vulnerability reporting trong tương lai, dùng nút **Report a vulnerability** trong trang [Security](https://github.com/rango-udi/inuz/security) để gửi báo cáo riêng. Nút này chỉ là kênh khả dụng khi GitHub thực sự hiển thị và cho phép gửi. Báo cáo công khai không được bảo mật chỉ vì có nhãn security; kênh báo cáo lạm dụng của GitHub trong Code of Conduct cũng không phải hộp thư báo lỗi bảo mật của dự án.

### Nội dung gửi qua kênh riêng đã xác nhận

Gửi đủ thông tin để phân biệt hành vi đã quan sát với nhận định còn cần kiểm tra:

- Commit hoặc phiên bản thực tế, thành phần và môi trường bị ảnh hưởng; ghi phiên bản dependency hoặc mã định danh image nếu có liên quan.
- Điều kiện xuất hiện, bước tái hiện tối thiểu bằng dữ liệu giả, kết quả thực tế và kết quả mong đợi. Nêu rõ bước chưa thực hiện hoặc thông tin chưa xác định.
- Ảnh hưởng bảo mật đã quan sát, quyền cần có và phạm vi có thể bị ảnh hưởng; giữ giả thuyết tách khỏi kết quả đã kiểm chứng.
- Bằng chứng đã loại bí mật và dữ liệu cá nhân, biện pháp giảm ảnh hưởng hoặc đề xuất sửa nếu đã xác định, cùng cách liên hệ tiếp theo và lựa chọn ghi công.

Không gửi mật khẩu, token, khóa riêng, `inuz.settings` thực, bản sao cơ sở dữ liệu hoặc log thô có dữ liệu nhạy cảm. Trích phần tối thiểu đã che dữ liệu và dùng dữ liệu giả để tái hiện. Nếu bí mật đã bị lộ, người quản lý môi trường cần thu hồi hoặc thay bí mật đó qua hệ thống quản lý tương ứng; xóa nội dung công khai không vô hiệu hóa bí mật đã lộ.

### Xác minh và phối hợp công bố

Chỉ tái hiện trên môi trường do bạn quản lý hoặc được phép kiểm tra. Dùng tài khoản và dữ liệu thử nghiệm; không truy cập dữ liệu người khác, làm gián đoạn dịch vụ hoặc tiếp tục mở rộng kiểm tra sau khi đã có đủ bằng chứng tối thiểu. Vấn đề của dependency được phối hợp với đơn vị duy trì thành phần đó khi cần; báo cáo vẫn phải nêu ảnh hưởng cụ thể tới cách Inuz sử dụng thành phần.

`rango-udi` xác nhận thông tin qua kênh đã thống nhất, đánh giá điều kiện và ảnh hưởng, yêu cầu dữ kiện còn thiếu, rồi quyết định sửa, giảm ảnh hưởng hoặc giải thích lý do chưa xử lý. Khi có bản sửa, kiểm chứng đúng tình huống được báo cáo và thống nhất nội dung, thời điểm công bố để tránh làm lộ chi tiết trước khi có cách giảm ảnh hưởng. Việc ghi công theo lựa chọn và sự đồng ý của người báo cáo; không công khai danh tính hoặc chứng cứ riêng tư mặc định. Dự án chưa cam kết thời hạn phản hồi, sửa lỗi hoặc hỗ trợ bảo mật cho từng phiên bản.

## English

### Scope and supported versions

This policy covers security problems in source code, documentation, configuration, and tools maintained by Inuz, including the backend, CLI, Gradle, dependency integration, and Docker as those components are implemented. The current maintainer is `rango-udi`. Security reporting remains applicable while the project has no plan to accept external contributions.

The repository currently contains design documentation and contracts for the foundation MVP; it has no software release or version line with a security maintenance commitment. The `0.1.x.x` numbers in update records identify documentation updates and do not establish a supported software version. Identify affected content by a specific commit. The maintainer evaluates reports against current content on `main`, without promising fixes for every older revision. Consult the [MVP technology baseline](documents/design/FOUNDATION_MVP.md) to distinguish design decisions from implemented functionality.

### Reporting channels

The project has not published a private contact address, and GitHub private vulnerability reporting is currently disabled. Until a private channel is available, open only a [blank issue](https://github.com/rango-udi/inuz/issues/new) requesting a private contact method; for example: “I need a private channel to submit a security report.” Limit that request to arranging contact. Do not identify the affected component or include exploitation details, evidence, or sensitive data. Wait for confirmation of a private channel before sending details. If no channel has been provided, keep the details private rather than submitting them through a public issue or pull request.

If the repository enables private vulnerability reporting in the future, use **Report a vulnerability** on the [Security page](https://github.com/rango-udi/inuz/security) to submit a private report. This channel is available only when GitHub actually displays the button and permits submission. A security label does not make a public report confidential. GitHub's abuse reporting channel referenced in the Code of Conduct is not the project's vulnerability reporting inbox.

### Information to send through a confirmed private channel

Provide enough information to distinguish observed behavior from conclusions that still require verification:

- The actual commit or version, affected component, and environment; include the dependency version or image identifier when relevant.
- Preconditions, minimal reproduction steps using synthetic data, actual results, and expected results. Identify steps not performed and information still unknown.
- Observed security impact, required privileges, and potentially affected scope, keeping hypotheses separate from verified results.
- Evidence with secrets and personal data removed, any identified mitigation or proposed fix, a follow-up contact method, and your attribution preference.

Do not send passwords, tokens, private keys, a real `inuz.settings` file, database copies, or raw logs containing sensitive data. Share only the minimum redacted excerpt and reproduce with synthetic data. If a secret has been exposed, the environment owner should revoke or rotate it through the relevant management system; deleting public content does not invalidate an exposed secret.

### Verification and coordinated disclosure

Reproduce problems only in environments you control or are authorized to test. Use test accounts and data. Do not access other people's data, disrupt services, or expand testing after obtaining sufficient minimal evidence. Dependency problems may require coordination with the upstream maintainer; reports should still identify the specific impact on how Inuz uses that component.

`rango-udi` acknowledges information through the agreed channel, assesses preconditions and impact, requests missing evidence, and decides on a fix, mitigation, or explanation for deferring action. When a fix is available, verify the reported scenario and agree on disclosure content and timing to avoid exposing details before mitigation is available. Attribution follows the reporter's preference and consent; private identities and evidence are not published by default. The project does not currently promise response times, remediation deadlines, or security maintenance for individual versions.
