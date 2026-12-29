# Nguồn và giấy phép Gradle Wrapper

`gradlew`, `gradlew.bat` và `gradle-wrapper.jar` được sinh bằng tác vụ `wrapper` của bản phân phối Gradle 9.9.4, không phải mã do Inuz tự viết. Các tập lệnh giữ nguyên thông báo nguồn. [LICENSE](LICENSE) và [NOTICE](NOTICE) được giữ nguyên từ bản phân phối đó; chúng áp dụng cho Gradle và các thành phần được nêu, không thay giấy phép của Inuz.

SHA-256 của JAR Wrapper là `621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8`, đã đối chiếu với [mã kiểm tra chính thức](https://services.gradle.org/distributions/gradle-9.9.4-wrapper.jar.sha256). Mã kiểm tra bản phân phối nằm trong `gradle-wrapper.properties`. Khi nâng Gradle, kiểm tra nguồn và mã kiểm tra mới, sinh lại Wrapper và rà thay đổi giấy phép và thông báo tương ứng.

Cách biên dịch, đóng gói và kiểm thử nằm trong [hướng dẫn khởi tạo](../../documents/development/PROJECT_SETUP.md).
