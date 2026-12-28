# Phase 0: hướng dẫn test và bảng kết quả (Android)

**Không gọi 911.** App chỉ mở số người quen. Khi app Phone đã mở, đừng sửa số trong đó: app không kiểm soát được phần này.

## Chuẩn bị

- Một **điện thoại** Android 12 trở lên có SIM gọi được. Máy tính bảng không gọi được thì không dùng để test được.
- Một người quen nghe máy. Báo trước cho họ: đây là test, câu nghe được có chữ "I need help", **không gọi 911 giúp**.
- Chép APK vào điện thoại, mở file, cho phép cài từ nguồn này. Tên app là **HoldSOS Test**.
- Lần đầu mở app, bấm cho phép thông báo.
- Tăng âm lượng **báo thức** lên cao nhất. App đọc qua kênh này khi chọn "Báo thức".
- Bấm **Đọc ngay** khi chưa gọi. Phải nghe thấy câu tiếng Anh. Nếu không, xem dòng `tts:` trong nhật ký và báo lại, chưa cần gọi.

Câu đọc cố định:

> This is only a test. I need help. I am near 123 Main Street, Santa Ana. I repeat. I need help. I am near 123 Main Street, Santa Ana.

## Các bước cho một lượt

1. Nhập số người quen, chọn kênh âm thanh, bấm **GỌI THỬ**.
2. App Phone mở với số đã điền. Bấm nút gọi. Từ đây không quay lại app.
3. Bắt đầu với **loa trong**, tức là không bấm loa ngoài.
4. Khoảng 6 giây sau khi bấm gọi, máy tự đọc lần đầu. Nếu người kia bắt máy chậm thì họ lỡ lần này. Lần sau cách 12 giây im lặng, tối đa 4 lần.
5. Hỏi người nghe họ nghe được số nhà, tên đường và thành phố gì.
6. Bật **loa ngoài** trong app Phone, chờ lượt đọc sau và hỏi lại.
7. Kéo thông báo xuống. Nếu chưa thấy nút, bấm mũi tên ⌄ ở thông báo HoldSOS Test. Bấm **Đọc ngay**. Máy phải đọc lại liền.
8. Cúp máy **trong lúc đang đọc**. Giọng đọc phải tự tắt sau vài giây (máy ảo mất 3 đến 5 giây vì Android báo hết cuộc gọi chậm).
9. Quay lại HoldSOS Test, bấm **Chia sẻ nhật ký** và lưu lại. Nhật ký không chứa số điện thoại.

## Bảng kết quả

Mỗi ô ghi số lượt đạt trên 5, ví dụ `4/5`. Chỉ tính là "hiểu đủ địa chỉ" khi người nghe nói lại đúng cả `123`, `Main Street` và `Santa Ana`.

| Test | iPhone | Android |
|---|---|---|
| Mở được cuộc gọi | làm sau | /5 |
| Tự đọc khi app Phone đang che | làm sau | /5 |
| Người nghe hiểu đủ địa chỉ, loa trong | làm sau | /5 |
| Người nghe hiểu đủ địa chỉ, loa ngoài | làm sau | /5 |
| Nút đọc lại hoạt động | làm sau | /5 |
| Tự dừng khi cúp máy | làm sau | /5 |

Máy test: ____________ Android: ____ Nhà mạng: ____________ Ngày: ____________

## So sánh thêm (mục 7.3 của spec)

Làm sau khi xong bảng trên. Mỗi kênh gọi 1 đến 2 lần, đều bật loa ngoài.

| Kênh âm thanh | Người nghe hiểu đủ địa chỉ? | Ghi chú |
|---|---|---|
| Báo thức (`USAGE_ALARM`) | | |
| Media (`USAGE_MEDIA`) | | |
| Thoại (`USAGE_VOICE_COMMUNICATION`) | | |

| Câu hỏi | Kết quả |
|---|---|
| Bật "Thử tự bật loa ngoài": loa ngoài có tự bật không? (nhật ký ghi `call route=loudspeaker`) | |
| Nhật ký có dòng `mode=IN_CALL` ngay sau khi bấm gọi không? | |
| Bấm **Dừng đọc** trong thông báo: máy có im và không đọc lại không? | |

## Đã thử trên máy ảo (2026-12-28, APK 0.0.1)

Cuộc gọi giả tới 714 555 0100, không ra mạng điện thoại thật. Máy ảo **không** cho biết người nghe có nghe được hay không, nên bảng trên vẫn phải điền bằng máy thật.

| Kiểm tra | Android 12 | Android 16 |
|---|---|---|
| Mở app Phone với số đã điền | Đạt | Đạt |
| Tự đọc sau 6 giây khi app Phone đang che | Đạt | Đạt |
| Lặp lại sau 12 giây im lặng | Đạt, đủ 4 lượt | Đạt, thử 2 lượt |
| Nút Đọc ngay và Dừng đọc trong thông báo | Đạt | Đạt |
| Tự dừng khi cúp máy giữa câu | Đạt | Đạt |
| Từ chối quyền thông báo vẫn tự đọc | Không áp dụng | Đạt |
| Nhập 113 thì nút gọi bị khóa | Đạt | Chưa thử |

- Khi có cuộc gọi, Android thu gọn thông báo của app. Phải bấm mũi tên ⌄ mới thấy hai nút. Cần xử lý ở Phase 3.
- Máy ảo luôn dùng loa ngoài, nên chưa kiểm tra được phần tự bật loa ngoài.
