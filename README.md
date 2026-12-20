# NekoRecord

Ứng dụng Android theo dõi một tài khoản TikTok. Khi tài khoản đó lên live, app tự
mở phiên live, tự bật quay màn hình hoặc phát lên RTMP/YouTube, và khi live kết
thúc thì dừng và (tuỳ chọn) khởi động lại điện thoại.

APK được GitHub Actions tự tạo. Không cần cài Android SDK trên máy.

## 1. Build APK bằng GitHub

1. Tạo repo mới trên GitHub, đẩy toàn bộ thư mục này lên nhánh `main`.
2. Mở tab **Actions** → workflow **Build APK** tự chạy.
3. Vào lần chạy mới nhất → mục **Artifacts** → tải `NekoRecord-debug` (file APK).
4. Cài APK lên điện thoại (bật "Cài từ nguồn không rõ").

Build trên máy, nếu có Android Studio: mở thư mục này và bấm Run.

## 2. Quyền cần cấp trong app

| Quyền | Ở đâu | Để làm gì |
|---|---|---|
| Quay màn hình | Nút trong tab **Theo dõi** | Lấy hình để quay/phát |
| Hiển thị trên ứng dụng khác | Nút trong tab **Theo dõi** | Cho phép app tự mở TikTok khi đang chạy nền |
| Bỏ tối ưu pin | Nút trong tab **Theo dõi** | Để service không bị hệ thống dừng |
| Thông báo | Hộp thoại khi bấm Bắt đầu | Hiện thông báo service |
| Micro (nếu chọn) | Hộp thoại khi bấm Bắt đầu | Thu tiếng |

Android chỉ cho **một phiên quay màn hình cho mỗi lần cấp quyền**. Sau khi một
live kết thúc, mở app và bấm **Bắt đầu** lại để cấp quyền cho live sau.
Đây là giới hạn của Android 14+, app không vượt được.

**Thấy app đang quay ở đâu?** Khi đang chạy, app có thông báo thường trực
"NekoRecord" trong thanh thông báo. Máy cũng hiện biểu tượng đang chia sẻ màn hình
ở thanh trạng thái, nhưng chỉ trong lúc quay thật (khi live bắt đầu).

Muốn kiểm tra quyền quay trước khi chờ live: bấm **Kiểm tra quay màn hình (4 giây)**.
App mở phiên quay 4 giây rồi đóng, trong 4 giây đó máy hiện thông báo đang chia sẻ
màn hình. Tab **Log** ghi `Screen capture test OK` nếu thành công.

Nếu không thấy thông báo nào: bấm **Bật thông báo cho NekoRecord** và bật lại
thông báo. Khi quyền thông báo bị tắt, Android ẩn thông báo chạy nền của app.

## 3. Cách hoạt động

**Nhận biết live:** app gọi API công khai của TikTok
(`www.tiktok.com/api-live/user/room`, sau đó `webcast/room/check_alive`, sau đó
đọc trang live). Chu kỳ kiểm tra chỉnh trong tab **Theo dõi**. Tài khoản không
cần đăng nhập. TikTok hay đổi API; nếu một cách hỏng, app thử cách tiếp theo.

**Chế độ phát (tab Phát):**
- `Quay màn hình`: ghi file MP4 vào `Android/data/tcuongdz.neko.record/files/Movies/NekoRecord`.
  Android không cho app gọi bộ quay màn hình có sẵn của hãng, nên app tự quay
  bằng MediaProjection và lưu MP4.
- `RTMP riêng`: bạn điền URL và stream key. Chỉnh được độ phân giải, FPS,
  bitrate, keyframe (giây), nguồn âm thanh, và auto bitrate.
- `YouTube`: xem mục 4.

**Auto bitrate:** app so bitrate thật (RootEncoder báo) với bitrate đặt. Nếu
bitrate thật thấp hơn 70% trong 3 lần đo, app giảm 20%. Nếu bitrate thật đầy và
đường mạng còn chỗ trống, app tăng 10%. Đây là cách đo gián tiếp, không phải đo
tốc độ gói tin thật.

**Nhận biết hết live (tab Kết thúc):**
- `Hỏi TikTok`: sau `N` lần liên tiếp (mặc định 5) TikTok báo offline thì app dừng.
- `Đọc chữ trên màn hình`: app đọc chữ của khung hình đang phát bằng ML Kit
  (nhận dạng chữ offline của Google). Bạn nhập các cụm chữ báo hết live, mỗi
  dòng một cụm. Sau `N` lần thấy liên tiếp thì dừng.

**Sau khi dừng:** app dừng stream và file ghi (tab Phát), rồi nếu bật
"Khởi động lại điện thoại" thì restart máy sau số giây đã đặt.

## 4. YouTube Live

1. Vào [Google Cloud Console](https://console.cloud.google.com/) → tạo project →
   bật **YouTube Data API v3**.
2. **APIs & Services → OAuth consent screen**: tạo consent screen (External),
   thêm tài khoản Google của bạn vào **Test users**.
3. **Credentials → Create credentials → OAuth client ID** → loại **Android**
   (package `tcuongdz.neko.record` + SHA-1 của keystore đang dùng) **hoặc** loại
   **Desktop app** (dễ hơn: loại này có Client Secret và cho phép redirect tuỳ
   chỉnh).
4. Nếu chọn loại Desktop: thêm redirect URI `tcuongdz.neko.record:/oauth2redirect`.
5. Dán Client ID và Client Secret vào tab **YouTube**, bấm **KẾT NỐI GOOGLE**.

Khi có live, app sẽ:
- tìm stream có tên trong "Tên stream key", nếu không có thì tạo mới,
- tạo broadcast với tiêu đề, mô tả, chế độ riêng tư, auto-start, auto-stop,
- gắn stream vào broadcast,
- phát vào địa chỉ RTMP mà YouTube trả về,
- chuyển broadcast sang `live` nếu tắt auto-start, và sang `complete` khi kết thúc.

## 5. Khởi động lại điện thoại

Chọn trong tab **Kết thúc**:
- **Root**: cần `su` (Magisk). Lệnh: `su -c reboot`.
- **Shizuku**: mở app Shizuku, bật service, cấp quyền cho NekoRecord (nút trong
  tab Theo dõi). App chạy `reboot` qua Shizuku.
- **Device Owner**: chỉ cần khi không có root/Shizuku. Cài bằng ADB (máy phải
  chưa có tài khoản Google nào, hoặc đã factory reset):
  ```
  adb shell dpm set-device-owner tcuongdz.neko.record/.admin.NekoRecordAdmin
  ```

**Wireless ADB:** Android không cho app tự bật ADB không dây. Bật thủ công:
Tùy chọn nhà phát triển → Gỡ lỗi không dây → Ghép nối. Sau đó Shizuku dùng được
qua ADB không dây.

## 6. Giới hạn cần biết

- TikTok không có API chính thức cho việc này. API được dùng là API web công
  khai, có thể đổi bất cứ lúc nào.
- TikTok có thể chặn hoặc trả về trang xác thực khi gọi nhiều lần. Chu kỳ 30–60
  giây an toàn hơn chu kỳ ngắn.
- Mỗi lần cấp quyền quay màn hình chỉ dùng được một lần.
- "Quay màn hình" ở đây là ghi MP4, không phải bộ quay có sẵn của hãng.
- Ghi âm trong máy (internal audio) chỉ có từ Android 10.
- Auto bitrate là ước lượng, không phải đo chính xác.

## 7. Cấu trúc code

```
app/src/main/java/com/nekorecord/app/
  App.kt                     Application, notification channel
  data/Settings.kt           Toàn bộ cài đặt
  data/SettingsRepository.kt Lưu cài đặt (JSON trong SharedPreferences)
  tiktok/TikTokLiveChecker.kt Kiểm tra live
  tiktok/TikTokLauncher.kt   Mở TikTok
  capture/CaptureEngine.kt   RootEncoder: quay + RTMP
  capture/AdaptiveBitrate.kt Auto bitrate
  capture/ScreenTextDetector.kt Đọc chữ trên khung hình (ML Kit)
  youtube/YouTubeApi.kt      YouTube Data API v3
  youtube/YouTubeLiveSession.kt Tạo broadcast + stream
  oauth/GoogleOAuth.kt       OAuth 2.0 + PKCE
  power/RebootController.kt  Root / Shizuku / Device Owner
  service/MonitorService.kt  Vòng lặp chính
  service/MonitorBus.kt      Trạng thái chia sẻ với UI
  ui/MainActivity.kt         Màn hình chính
  ui/Screens.kt              Các tab
  ui/WakeActivity.kt         Bật màn hình + mở TikTok
```
