# NekoRecord — Tóm tắt dự án

Tài liệu này đủ để tạo lại dự án ở nơi khác (đã link sẵn Git) và đủ để AI/dev
khác làm tiếp.

## 1. Mục đích

Theo dõi **một tài khoản TikTok**. Khi tài khoản đó lên live:

1. Điện thoại tự bật màn hình, tự mở đúng phiên live.
2. Tự bật chế độ quay: ghi màn hình ra MP4, **hoặc** phát lên RTMP riêng,
   **hoặc** phát lên một buổi live YouTube do app tự tạo.
3. Khi live kết thúc: dừng mọi thứ, và (tuỳ chọn) khởi động lại điện thoại.

Chạy nền bằng foreground service. UI chỉ để cài đặt và xem log.

## 2. Chức năng đã làm

### 2.1 Nhận biết live
- Gọi API web công khai của TikTok, không cần đăng nhập, thử 3 cách theo thứ tự:
  1. `https://www.tiktok.com/api-live/user/room/?aid=1988&sourceType=54&uniqueId=<user>`
  2. `https://webcast.tiktok.com/webcast/room/check_alive/?aid=1988&room_ids=<roomId>`
  3. Tải trang `https://www.tiktok.com/@<user>/live` và tìm `"statusCode":2` / `"status":2`
- Chu kỳ kiểm tra chỉnh được (giây), mặc định 30.
- Không dùng Streamlink. Streamlink không chạy trên Android và không báo được
  trạng thái live rồi kết thúc như cần.

### 2.2 Mở phiên live
- `WakeActivity` (activity trong suốt): bật màn hình, gỡ khoá màn hình, rồi mở TikTok.
- Ưu tiên app TikTok: `snssdk1128://live?room_id=<id>` với các package
  `com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`, `com.zhiliaoapp.musically.go`.
- Không có app thì mở bằng trình duyệt: `https://www.tiktok.com/@<user>/live`.

### 2.3 Chế độ quay / phát
Một pipeline mã hoá duy nhất (thư viện RootEncoder 2.8.2, `RtmpDisplay`):
- Ghi MP4 vào `Android/data/tcuongdz.neko.record/files/Movies/NekoRecord/`.
- Phát RTMP: URL + stream key do người dùng nhập. Endpoint = `url/key`.
- Phát YouTube: xem mục 2.4.
- Chỉnh được: độ phân giải (480p/720p/1080p), FPS, bitrate, keyframe (giây),
  nguồn âm thanh (không có / micro / tiếng trong máy), bật-tắt ghi MP4.
- **Auto bitrate**: so bitrate thật (RootEncoder báo qua `onNewBitrate`) với
  bitrate đặt. Thấp hơn 70% trong 3 lần đo → giảm 20%. Bitrate thật đầy và
  đường mạng còn hơn 2,2 lần → tăng 10%. Chặn trong khoảng min–max.
  Đây là đo gián tiếp, không phải đo gói tin.

### 2.4 YouTube Live (Data API v3)
- OAuth 2.0 authorization code + PKCE, redirect `tcuongdz.neko.record:/oauth2redirect`,
  scope `https://www.googleapis.com/auth/youtube`. Lưu refresh token.
- Khi có live, app:
  1. `GET /liveStreams?mine=true` tìm stream đúng tên "stream key name"; không có
     thì `POST /liveStreams` (ingestionType rtmp, resolution, frameRate).
  2. `POST /liveBroadcasts` với tiêu đề, mô tả, privacy, `enableAutoStart`,
     `enableAutoStop`, `enableDvr`, `scheduledStartTime` = bây giờ + 60 giây.
  3. `POST /liveBroadcasts/bind` để gắn stream vào broadcast.
  4. Phát vào `ingestionAddress/streamName`.
  5. Tắt auto-start thì tự `transition` sang `live`; kết thúc thì `transition` sang `complete`.

### 2.5 Nhận biết live kết thúc (người dùng chọn)
- `OFFLINE_POLL`: sau N lần liên tiếp TikTok báo offline (mặc định 5) → dừng.
- `SCREEN_TEXT`: ML Kit text recognition đọc chữ trên **khung hình đang phát**
  (lấy bằng `GlInterface.takePhoto`, không mở phiên quay thứ hai). Người dùng
  nhập các cụm chữ báo hết live, mỗi dòng một cụm. Sau N lần thấy liên tiếp → dừng.

### 2.6 Khởi động lại máy
Chọn 1 trong 3:
- Root: `su -c reboot`.
- Shizuku: `Shizuku.newProcess(["sh","-c","reboot"])` (gọi qua reflection).
- Device Owner: `DevicePolicyManager.reboot()`; cài bằng
  `adb shell dpm set-device-owner tcuongdz.neko.record/.admin.NekoRecordAdmin`.
- Có thể đặt số giây chờ trước khi restart.

## 3. Công nghệ và phiên bản

| Thành phần | Phiên bản |
|---|---|
| Ngôn ngữ | Kotlin 2.3.21, JVM target 17 |
| Android Gradle Plugin | 8.13.2 |
| Gradle | 8.13 |
| compileSdk / targetSdk / minSdk | 35 / 34 / 26 |
| UI | Jetpack Compose (BOM 2024.10.01), Material 3, biểu mẫu đơn giản 5 tab |
| Mã hoá + RTMP | `com.github.pedroSG94.RootEncoder:library:2.8.2` (JitPack) |
| HTTP | OkHttp 4.12.0 |
| Lưu cài đặt | kotlinx.serialization JSON trong SharedPreferences |
| Nhận dạng chữ | `com.google.mlkit:text-recognition:16.0.1` |
| Reboot không root | `dev.rikka.shizuku:api` + `provider` 13.1.5 |
| CI | GitHub Actions, tự build APK debug + release |

**Quan trọng:** RootEncoder 2.8.2 được biên dịch bằng Kotlin 2.2, nên dự án phải
dùng Kotlin từ 2.2 trở lên. Với Kotlin 2.3, `kotlinOptions { jvmTarget = ... }`
báo lỗi; phải dùng:

```kotlin
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
```

## 4. Cấu trúc file

```
settings.gradle.kts            JitPack cho RootEncoder
build.gradle.kts               Phiên bản plugin
gradle/wrapper/…               Gradle 8.13
app/build.gradle.kts           Cấu hình app + dependency
app/src/main/AndroidManifest.xml
app/src/main/res/…             strings, themes, icon vector, xml/device_admin
.github/workflows/build.yml    Build APK khi push
README.md                      Hướng dẫn dùng, quyền, YouTube, giới hạn
app/src/main/java/com/nekorecord/app/
  App.kt                       Application + notification channel
  data/Settings.kt             Toàn bộ cấu hình (data class, có default)
  data/SettingsRepository.kt   Đọc/ghi JSON
  tiktok/TikTokLiveChecker.kt  Kiểm tra live, 3 cách
  tiktok/TikTokLauncher.kt     Mở TikTok / trình duyệt
  capture/CaptureEngine.kt     RootEncoder: MP4 + RTMP + chụp khung hình
  capture/AdaptiveBitrate.kt   Auto bitrate
  capture/ScreenTextDetector.kt Đọc chữ trên khung hình, so với marker
  youtube/YouTubeApi.kt        Live API v3
  youtube/YouTubeLiveSession.kt Tạo stream + broadcast + bind + transition
  oauth/GoogleOAuth.kt         OAuth 2.0 + PKCE
  power/RebootController.kt    Root / Shizuku / Device Owner
  admin/NekoRecordAdmin.kt      DeviceAdminReceiver
  service/MonitorService.kt    Vòng lặp chính (foreground service)
  service/MonitorBus.kt        StateFlow chia sẻ trạng thái với UI
  ui/MainActivity.kt           Quyền, OAuth redirect, host Compose
  ui/Screens.kt                5 tab: Theo dõi, Phát, YouTube, Kết thúc, Log
  ui/WakeActivity.kt           Bật màn hình + mở TikTok
```

## 5. Cấu hình (Settings)

`tiktokUser`, `pollSeconds`, `openInTikTokApp`,
`streamMode` (SCREEN_RECORD / CUSTOM_RTMP / YOUTUBE), `saveRecording`,
`rtmpUrl`, `rtmpKey`, `videoWidth`, `videoHeight`, `fps`, `bitrateKbps`,
`keyframeSeconds`, `audioSource` (NONE / MIC / INTERNAL),
`adaptiveBitrate`, `minBitrateKbps`, `maxBitrateKbps`,
`ytClientId`, `ytClientSecret`, `ytRefreshToken`, `ytTitle`, `ytDescription`,
`ytStreamName`, `ytPrivacy`, `ytResolution`, `ytFrameRate`, `ytAutoStart`, `ytAutoStop`,
`endMode` (OFFLINE_POLL / SCREEN_TEXT), `endChecks` (mặc định 5), `endMarkers`,
`endCheckIntervalSeconds`, `rebootAfterEnd`, `rebootMethod`, `rebootDelaySeconds`.

## 6. Quyền trong manifest

INTERNET, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE,
FOREGROUND_SERVICE_MEDIA_PROJECTION, FOREGROUND_SERVICE_MICROPHONE, RECORD_AUDIO,
POST_NOTIFICATIONS, WAKE_LOCK, REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, REBOOT,
SYSTEM_ALERT_WINDOW.

`SYSTEM_ALERT_WINDOW` là quyền "Hiển thị trên ứng dụng khác". Android 10+ chặn app
mở activity từ nền; có quyền này thì app mới tự mở TikTok được. Người dùng phải
bật trong Cài đặt.

## 7. Luồng chạy của MonitorService

1. `MainActivity` lấy consent quay màn hình, gọi `startForegroundService` kèm
   `resultCode` + `data`.
2. Service `startForeground` với type `mediaProjection` (+ `microphone` nếu có
   quyền micro), lấy wake lock.
3. Vòng lặp: chưa live → kiểm tra TikTok mỗi `pollSeconds`. Thấy live →
   mở TikTok → chuẩn bị endpoint (RTMP/YouTube) → `CaptureEngine.start()` →
   (nếu chọn) bật `ScreenTextDetector` → sampling bitrate mỗi 5 giây.
4. Khi live: kiểm tra kết thúc theo `endMode`, đếm đủ `endChecks` thì dừng.
5. Dừng: stop detector, stop encoder, đóng broadcast YouTube, rồi reboot nếu bật.
6. Notification luôn hiện trạng thái và có nút Stop.

## 8. Giới hạn Android phải nói trước với người dùng

- **Mỗi lần cấp quyền quay màn hình chỉ dùng được 1 phiên.** Android 14 chặn
  dùng lại kết quả consent. Muốn theo dõi live thứ 2 trong cùng lần mở app thì
  không được; phải mở app bấm Bắt đầu lại.
- "Quay màn hình" là ghi MP4 bằng MediaProjection. Android không cho app gọi bộ
  quay màn hình có sẵn của hãng.
- TikTok không có API chính thức. Endpoint web có thể đổi hoặc chặn. Chu kỳ
  30–60 giây an toàn hơn chu kỳ ngắn.
- Ghi tiếng trong máy chỉ có từ Android 10.
- Auto bitrate là ước lượng.
- Không tự bật được ADB không dây.

## 9. Build / phát hành

- CI: `.github/workflows/build.yml` chạy khi push lên `main` hoặc bấm tay.
  Cài JDK 17, Android platform 35, build-tools 35.0.0, Gradle 8.13, chạy
  `gradle assembleDebug` và `assembleRelease`, đưa APK lên Artifacts.
- Release đang ký bằng debug keystore cho tiện thử. Muốn phát hành thật thì tạo
  keystore riêng và thêm secret cho CI.
- OAuth của Google cần SHA-1 của keystore đang dùng (hoặc dùng OAuth client loại
  Desktop + redirect `tcuongdz.neko.record:/oauth2redirect`).

## 10. Việc còn lại

- [x] `gradle assembleDebug` → BUILD SUCCESSFUL (Gradle 8.13, JDK 17,
      Android SDK 35). GitHub Actions cũng build và upload APK thành công.
- [ ] Cài APK lên máy thật và thử luồng đầy đủ.
- [ ] Thử thật luồng: consent → chờ live → mở TikTok → ghi MP4/RTMP → kết thúc.
- [ ] Kiểm tra `GlInterface.takePhoto` trả ảnh đúng trên máy thật (dùng cho đọc chữ).
- [ ] Kiểm tra `prepareVideo` với profile `AVCProfileHigh` / level `AVCLevel41` trên
      máy thật; nếu máy từ chối, hạ xuống `AVCProfileBaseline`.
- [ ] Nếu cần theo dõi nhiều live liên tiếp: xin consent lại bằng thông báo cho
      người dùng bấm (Android không cho tự xin lại).
- [ ] Thêm tự chạy lại sau reboot (BroadcastReceiver BOOT_COMPLETED) — vẫn phải
      xin consent quay màn hình lại.

## 11. Đoạn mô tả ngắn để dán vào project mới

> Làm app Android Kotlin + Jetpack Compose. App theo dõi 1 tài khoản TikTok qua API
> web công khai, khi tài khoản lên live thì tự bật màn hình, mở phiên live bằng
> deep link TikTok rồi tự quay màn hình ra MP4 hoặc phát RTMP (dùng RootEncoder
> 2.8.2, có chỉnh độ phân giải, bitrate, keyframe, auto bitrate). Có chế độ phát
> lên YouTube Live qua Data API v3: tự tìm/tạo stream theo tên, tạo broadcast có
> tiêu đề, mô tả, privacy, auto-start, auto-stop, bind rồi transition. Nhận biết
> live kết thúc bằng cách hỏi TikTok N lần liên tiếp hoặc đọc chữ trên khung hình
> bằng ML Kit. Khi kết thúc thì dừng mọi thứ và khởi động lại máy qua Root,
> Shizuku hoặc Device Owner. Chạy bằng foreground service, có log trong app, có
> GitHub Actions tự build APK. Kotlin 2.3.21, AGP 8.13.2, Gradle 8.13,
> compileSdk 35, targetSdk 34, minSdk 26.
