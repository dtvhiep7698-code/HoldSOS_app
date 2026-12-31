# Nhật ký HoldSOS

Mục mới nhất ở trên. Mỗi pull request có một mục. Không sửa mục cũ; nếu sai thì thêm mục đính chính.

## 2026-12-30: Nhật ký

- **Đã làm:** thêm nhật ký này. Các mục bên dưới được viết lại từ lịch sử git và các pull request.
- **Kiểm tra:** chỉ thêm tài liệu, không đổi code.

## 2026-12-28: CI ([PR 2](https://github.com/dtvhiep7698-code/HoldSOS_app/pull/2))

- **Đã làm:** GitHub chạy kiểm tra kiểu, test TypeScript, test Kotlin và expo-doctor mỗi khi push.
- **Kiểm tra:** cả ba phần đạt. Thử bỏ lớp chặn 911 trong một bản sao thì test báo lỗi đúng như mong muốn.

## 2026-12-28: Phase 0, app thử cuộc gọi và giọng đọc ([PR 1](https://github.com/dtvhiep7698-code/HoldSOS_app/pull/1))

- **Đã làm:** mở app Phone với số người quen, tự đọc câu thử trong cuộc gọi, thông báo có nút đọc ngay và dừng.
- **Quyết định:** chặn 911 và các số khẩn cấp ở cả TypeScript và Kotlin. Không có cài đặt nào tắt được phần chặn này.
- **Kiểm tra:** 39 test TypeScript, 11 test Kotlin, cuộc gọi giả trên máy ảo Android 12 và 16.
- **Tiếp theo:** thử trên điện thoại thật xem người nghe có nghe rõ không, theo [docs/phase-0-test.md](docs/phase-0-test.md). Đạt rồi mới gộp và sang phase sau.

## 2026-12-28: Spec (1cf264e)

- **Đã làm:** thêm spec và ảnh mẫu giao diện.
