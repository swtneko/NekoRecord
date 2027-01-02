# NekoRecord

Một repo cho cả ba nền tảng:

| Thư mục | Nền tảng | Phát hành |
|---|---|---|
| `app/` (gốc repo) | Android | Tag `v020209.N`, file `NekoRecord.apk` |
| `pc/` | Windows và Linux (VPS) | Đính kèm cùng release `v020209.N` với APK: bộ cài `NekoRecord-Setup.exe` / `NekoRecord-win7-Setup.exe`, `NekoRecord-full-win64.zip`, `NekoRecord.exe`, `NekoRecord-win7.exe`, `NekoRecord-linux-x86_64.tar.gz` |

Hướng dẫn bản PC: [pc/README.md](pc/README.md), bản Linux: [pc/docs/LINUX.md](pc/docs/LINUX.md).
Ứng dụng Android kiểm tra cập nhật ngay trong repo này.

Ứng dụng Android theo dõi một tài khoản TikTok. Khi tài khoản đó lên live, app tự
bật màn hình, tự mở phiên live, tự bật quay màn hình hoặc phát lên RTMP/YouTube,
và khi live kết thúc thì dừng và (tuỳ chọn) khởi động lại điện thoại.

Chạy nền bằng foreground service. UI chỉ để cài đặt và xem log.

**Phiên bản:** `1.<số build>` (ví dụ `1.42`). Số build tăng mỗi lần CI build trên
nhánh `main`, nên mỗi bản mới đều lớn hơn bản cũ (cần cho cập nhật trong app).

APK được GitHub Actions tự tạo. Không cần cài Android SDK trên máy.

---

## 1. Build APK bằng GitHub

1. Tạo repo mới trên GitHub, đẩy toàn bộ thư mục này lên nhánh `main`.
2. Mở tab **Actions** → workflow **Build APK** tự chạy.
3. Vào lần chạy mới nhất → mục **Artifacts** → tải `NekoRecord-debug` hoặc
   `NekoRecord-release` (file APK).
4. Cài APK lên điện thoại (bật "Cài từ nguồn không rõ").

Build trên máy, nếu có Android Studio: mở thư mục này và bấm Run.

---

## 2. Quyền cần cấp trong app

| Quyền | Ở đâu | Để làm gì |
|---|---|---|
| Quay màn hình | Nút trong tab **Theo dõi** | Lấy hình để quay/phát |
| Hiển thị trên ứng dụng khác | Nút trong tab **Theo dõi** | Cho phép app tự mở TikTok khi đang chạy nền |
| Bỏ tối ưu pin | Nút trong tab **Theo dõi** | Để service không bị hệ thống dừng |
| Thông báo | Hộp thoại khi bấm Bắt đầu | Hiện thông báo service |
| Micro (nếu chọn) | Hộp thoại khi bấm Bắt đầu | Thu tiếng |
| Truy cập tất cả file (tuỳ chọn) | Cài đặt hệ thống | Lưu video thẳng vào `/storage/emulated/0/Movies/NekoRecord` |

**Cơ chế giữ quyền quay:** khi bạn bấm **Bắt đầu**, app mở phiên quay màn hình
ngay và giữ nó sống trong lúc chờ live. Vì vậy một lần cấp quyền dùng được cho
cả phiên theo dõi và nhiều live liên tiếp, miễn là màn hình còn sáng và không có
app khác bắt đầu quay/chia sẻ màn hình.

Android chỉ cho token quay màn hình dùng trong khoảng **5 phút** sau khi cấp. App
mở phiên quay ngay nên không bị hết hạn trong lúc chờ live dài.

Nếu hệ thống dừng phiên quay (khóa màn hình, app khác bắt đầu quay, hoặc bạn bấm
nút dừng trên thanh trạng thái), app dừng theo và bạn phải bấm **Bắt đầu** lại.
App không thể tự cấp lại quyền này.

**Thấy app đang quay ở đâu?** Khi đang chạy, app có thông báo thường trực
"NekoRecord" trong thanh thông báo. Máy cũng hiện biểu tượng đang chia sẻ màn hình
ở thanh trạng thái, nhưng chỉ trong lúc quay thật (khi live bắt đầu).

Muốn kiểm tra quyền quay trước khi chờ live: bấm **Kiểm tra quay màn hình (4 giây)**.
App mở phiên quay 4 giây rồi đóng, trong 4 giây đó máy hiện thông báo đang chia sẻ
màn hình. Tab **Log** ghi `Screen capture test OK` nếu thành công.

Nếu không thấy thông báo nào: bấm **Bật thông báo cho NekoRecord** và bật lại
thông báo. Khi quyền thông báo bị tắt, Android ẩn thông báo chạy nền của app.

---

## 3. Cách hoạt động

**Nhận biết live:** app gọi API công khai của TikTok
(`www.tiktok.com/api-live/user/room`, sau đó `webcast/room/check_alive`, sau đó
đọc trang live). Chu kỳ kiểm tra chỉnh trong tab **Theo dõi**. Tài khoản không
cần đăng nhập. TikTok hay đổi API; nếu một cách hỏng, app thử cách tiếp theo.

**Chế độ phát (tab Phát):**
- `Quay màn hình`: ghi file MP4. Nếu có quyền truy cập tất cả file thì ghi thẳng
  vào `/storage/emulated/0/Movies/NekoRecord`; nếu không thì ghi tạm trong app rồi
  tự copy sang thư mục đó.
- `RTMP riêng`: bạn điền URL và stream key. Chỉnh được độ phân giải, FPS,
  bitrate, keyframe (giây), nguồn âm thanh, và auto bitrate. Mặc định mới cài:
  mức 1080p theo tỉ lệ màn hình máy (cạnh ngắn 1080 px), 30 fps, 10000 kbps,
  âm thanh hệ thống (cho cả quay và live).
- Các mức 360p–2160p giữ cạnh ngắn của mức đó và kéo cạnh dài theo tỉ lệ màn
  hình máy, nên khung luôn vừa màn hình. Không còn khung cố định 9:16.
- `YouTube`: xem mục 5.

**Auto bitrate:** app so bitrate thật (RootEncoder báo) với bitrate đặt. Nếu
bitrate thật thấp hơn 70% trong 3 lần đo, app giảm 20%. Nếu bitrate thật đầy và
đường mạng còn chỗ trống, app tăng 10%. Đây là cách đo gián tiếp, không phải đo
tốc độ gói tin thật.

**Nhận biết hết live (tab Kết thúc):**
- `Hỏi TikTok`: sau `N` lần liên tiếp (mặc định 3) TikTok báo offline thì app dừng.
- `Đọc chữ trên màn hình`: app đọc chữ của khung hình đang phát bằng ML Kit
  (nhận dạng chữ offline của Google). Bạn nhập các cụm chữ báo hết live, mỗi
  dòng một cụm. Sau `N` lần thấy liên tiếp thì dừng.

**Sau khi dừng:** app dừng stream và file ghi (tab Phát), rồi nếu bật
"Khởi động lại điện thoại" thì restart máy sau số giây đã đặt.

**Giữ màn hình sáng:** từ lúc bấm **Bắt đầu**, app giữ wake lock (màn hình sáng)
cho đến khi bấm **Dừng**, để tránh hệ thống dừng phiên quay màn hình
(MediaProjection) khi màn hình tắt. Nếu hệ thống vẫn dừng phiên quay, app phát
hiện và kết thúc live sạch (dừng stream, đóng broadcast YouTube, lưu file), sau
đó báo bạn bấm Dừng rồi Bắt đầu lại.

---

## 4. Cài đặt (tab Cài đặt)

Cài đặt được lưu ngay khi bạn gõ/sửa, và lưu chắc chắn khi thoát màn hình, nên
vào lại vẫn giữ giá trị mới. Các ô số cho phép nhập tự do (có thể để trống khi
gõ, chuẩn hoá khi mất focus).

Cài đặt chia thành các nhóm (bấm vào từng nhóm để mở):

- **Ghi hình / chất lượng**: độ phân giải, FPS, bitrate, keyframe, nguồn âm thanh,
  auto bitrate, thư mục lưu video (chọn qua SAF), bật ghi MP4.
- **Phát trực tiếp**: chế độ phát (Quay màn hình / RTMP / YouTube), URL và key
  RTMP.
- **YouTube**: Client ID, kết nối Google, tiêu đề, mô tả, tên stream key, chế độ
  riêng tư, auto-start/stop. Độ phân giải và FPS chỉ hiển thị, lấy từ Cài đặt
  livestream.
- **Cập nhật ứng dụng**: tự kiểm tra bản mới, kiểm tra ngay, tải và cài đặt.
- **Giao diện nổi (Floating ball)**: bật/tắt bóng nổi trên màn hình.

---

## 5. YouTube Live

App dùng OAuth 2.0 + PKCE với **Android client** (custom URI scheme
`tcuongdz.neko.record://oauth2redirect`). Không cần `client_secret`.

1. Vào [Google Cloud Console](https://console.cloud.google.com/) → tạo project →
   bật **YouTube Data API v3**.
2. **APIs & Services → OAuth consent screen**: tạo consent screen (External), thêm
   tài khoản Google của bạn vào **Test users**.
3. **Credentials → Create credentials → OAuth client ID** → loại **Android**
   (package `tcuongdz.neko.record` + SHA-1 của keystore đang dùng).
4. Bật Custom URI scheme cho client Android (redirect
   `tcuongdz.neko.record://oauth2redirect`).
5. Dán **Client ID** vào tab **YouTube**, bấm **KẾT NỐI GOOGLE**. App tự mở
   trình duyệt để đăng nhập.

Khi có live, app sẽ:
- tìm stream có tên trong "Tên stream key", nếu không có thì tạo mới,
- tái sử dụng broadcast còn dùng được (chưa kết thúc/bị thu hồi); nếu broadcast
  đã kết thúc hoặc bị thu hồi thì tạo broadcast mới,
- tạo broadcast với tiêu đề, mô tả, chế độ riêng tư, auto-start, auto-stop,
- gắn stream vào broadcast,
- phát vào địa chỉ RTMP mà YouTube trả về,
- độ phân giải và FPS của stream YouTube lấy từ cài đặt chất lượng livestream
  (>=2160 → 2160p, >=1440 → 1440p, >=1080 → 1080p, >=720 → 720p, >=480 → 480p,
  còn lại 240p; >=60 → 60fps, còn lại 30fps),
- chuyển broadcast sang `live` nếu tắt auto-start, và sang `complete` khi kết thúc.

---

## 6. Lưu video

- Mặc định lưu vào `/storage/emulated/0/Movies/NekoRecord`.
- Nếu cấp quyền truy cập tất cả file (`MANAGE_EXTERNAL_STORAGE`), app ghi thẳng
  vào thư mục đó.
- Nếu không cấp, app ghi tạm vào thư mục riêng của app rồi tự copy sang thư mục
  người dùng thấy được.
- Có thể chọn thư mục khác qua SAF (nút chọn thư mục trong cài đặt). Nếu không
  chọn, dùng mặc định trên.

---

## 7. Cập nhật trong app

- App tự kiểm tra bản mới trên GitHub (có thể tắt trong cài đặt).
- Khi có bản mới, tải APK với thanh tiến trình theo byte đã tải, và báo phần trăm.
- Sau khi tải xong, bấm **Cài đặt** để cài. File APK đã tải được giữ lại; xoá
  sau khi cài xong.
- Nếu GitHub trả 403/rate limit, app fallback sang trang release.

---

## 8. Khởi động lại điện thoại

Chọn trong tab **Kết thúc**:
- **Root**: cần `su` (Magisk). Lệnh: `su -c reboot`.
- **ADB**: NekoRecord tự kết nối tới adb của chính máy, không cần cài Shizuku.
  Xem mục kết nối ADB ngay dưới đây.
- **Device Owner**: chỉ cần khi không có root/ADB. Cài bằng ADB (máy phải
  chưa có tài khoản Google nào, hoặc đã factory reset):
  ```
  adb shell dpm set-device-owner tcuongdz.neko.record/.admin.NekoRecordAdmin
  ```

**Kết nối ADB (Cài đặt → Nâng cao):**
- **Wireless debugging (khuyên dùng)**: bấm **Ghép đôi tự động** trong
  NekoRecord, rồi mở Tùy chọn nhà phát triển → Gỡ lỗi qua mạng không dây →
  Ghép đôi thiết bị bằng mã ghép đôi. App tự tìm cổng ghép đôi qua mDNS và
  hiện thông báo có nút Trả lời; nhập mã 6 số đang hiện trên màn hình. Không
  phải nhập cổng. Chỉ cần làm một lần; sau đó app tự tìm lại kết nối mỗi khi
  cần, miễn là Gỡ lỗi không dây vẫn bật.
- **ADB cổ điển**: nối cáp với máy tính, bật USB debugging, chạy
  `adb tcpip 5555` trên máy tính một lần, rồi rút cáp. Nhập host (mặc định
  `127.0.0.1`) và port vào NekoRecord rồi bấm Kết nối. Điện thoại sẽ hỏi "Allow
  USB debugging?" một lần, giống như khi nối với máy tính.

---

## 9. Giới hạn cần biết

- TikTok không có API chính thức cho việc này. API được dùng là API web công
  khai, có thể đổi bất cứ lúc nào.
- TikTok có thể chặn hoặc trả về trang xác thực khi gọi nhiều lần. Chu kỳ 30–60
  giây an toàn hơn chu kỳ ngắn.
- Mỗi lần cấp quyền quay màn hình chỉ dùng được một lần.
- "Quay màn hình" ở đây là ghi MP4, không phải bộ quay có sẵn của hãng.
- Ghi âm trong máy (internal audio) chỉ có từ Android 10.
- Auto bitrate là ước lượng, không phải đo chính xác.
- MediaProjection vẫn có thể bị hệ thống thu hồi (khóa màn hình, chip trạng
  thái, OEM kill); app không thể tự cấp lại quyền.

---

## 10. Cấu trúc code

```
app/src/main/java/tcuongdz/neko/record/
  App.kt                     Application, notification channel
  data/Settings.kt           Toàn bộ cài đặt
  data/SettingsRepository.kt Lưu cài đặt (JSON trong SharedPreferences)
  tiktok/TikTokLiveChecker.kt Kiểm tra live
  tiktok/TikTokLauncher.kt   Mở TikTok
  capture/CaptureEngine.kt   RootEncoder: quay + RTMP + chụp khung hình
  capture/AdaptiveBitrate.kt Auto bitrate
  capture/ScreenTextDetector.kt Đọc chữ trên khung hình (ML Kit)
  youtube/YouTubeApi.kt      YouTube Data API v3
  youtube/YouTubeLiveSession.kt Tạo stream + broadcast + bind + transition
  oauth/GoogleOAuth.kt       OAuth 2.0 + PKCE
  oauth/OAuthRedirect.kt     Nhận redirect custom scheme
  power/RebootController.kt  Root / ADB / Device Owner
  power/ScreenOffController.kt Tắt/bật màn hình qua ADB
  power/NekoAdb.kt           Kết nối ADB trực tiếp (Wireless debugging + adb tcpip)
  admin/NekoRecordAdmin.kt    DeviceAdminReceiver
  service/MonitorService.kt  Vòng lặp chính
  service/MonitorBus.kt      Trạng thái chia sẻ với UI
  service/FloatingBallService.kt Bóng nổi overlay
  ui/MainActivity.kt         Quyền, OAuth redirect, host Compose
  ui/Screens.kt              Các tab
  ui/Theme.kt                Theme Material 3
  ui/WakeActivity.kt         Bật màn hình + mở TikTok
  update/AppUpdater.kt       Kiểm tra và tải cập nhật
```

---

## 11. Build / phát hành

- CI: `.github/workflows/build.yml` chạy khi push lên `main` hoặc bấm tay.
  Cài JDK 17, Android platform 35, build-tools 35.0.0, Gradle 8.13, chạy
  `gradle assembleDebug` và `assembleRelease`, đưa APK lên Artifacts và tạo
  GitHub release.
- Release ký bằng keystore `keystore/neko-release.p12` (cùng key cho mọi build,
  để cập nhật trong app thay thế được app cũ).
- OAuth của Google cần SHA-1 của keystore đang dùng (hoặc dùng OAuth client loại
  Desktop + redirect `tcuongdz.neko.record:/oauth2redirect`).
- Website đi kèm nằm ở repo riêng `swtneko/NekoRecordWeb`. Source web không còn
  trong repo app này.

---

## 12. Website

Website giới thiệu, điều khoản và bảo mật nằm ở repo `swtneko/NekoRecordWeb`.
Hỗ trợ: `meotong.015@gmail.com`.

---

## 13. Ghi chú phát triển

- Kotlin 2.3.21, JVM target 17; AGP 8.13.2; Gradle 8.13; compileSdk 35;
  targetSdk 34; minSdk 26.
- RootEncoder 2.8.2 (JitPack) biên dịch bằng Kotlin 2.2, nên dự án phải dùng
  Kotlin từ 2.2 trở lên. Với Kotlin 2.3, `kotlinOptions { jvmTarget = ... }`
  báo lỗi; phải dùng:
  ```
  kotlin {
      compilerOptions {
          jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
      }
  }
  ```
- Cài đặt lưu bằng `commit()` (đồng bộ) thay vì `apply()` (bất đồng bộ) để giá
  trị luôn được ghi ngay.
- Cài đặt persist qua `SettingsRepository` (JSON trong SharedPreferences).