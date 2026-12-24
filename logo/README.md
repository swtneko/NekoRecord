# Logo NekoRecord

Đây là chỗ để bạn tự thay logo cho app.

## Cách thay logo

1. Mở GitHub, vào thư mục `logo` trong repo.
2. Bấm **Add file** → **Upload files**.
3. Chọn ảnh logo của bạn, đặt tên đúng là `logo.png` (PNG, vuông, ví dụ 1024 x 1024).
4. Bấm **Commit changes** vào nhánh `main`.

GitHub Actions sẽ tự build lại APK và dùng `logo/logo.png` làm biểu tượng app.
Không cần sửa code.

Nếu không có `logo/logo.png`, app dùng logo mặc định đang có trong repo.

## Logo chèn vào video (watermark)

Khi đang quay/live, app vẽ logo thẳng vào khung hình nên video thành phẩm có sẵn logo: logo nằm ở một góc,
nhảy tức thì qua 4 góc (trái dưới, phải dưới, phải trên, trái trên) và ẩn/hiện.

Để thay logo này, upload ảnh tên đúng là `watermark.png` vào thư mục `logo`
(PNG nền trong suốt, nên rộng hơn cao). GitHub Actions sẽ tự dùng file đó.
Có thể tắt tính năng trong tab Cài đặt: "Chèn logo NekoRecord vào video".
