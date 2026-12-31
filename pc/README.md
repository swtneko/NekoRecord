# NekoRecord

Tự động theo dõi TikTok live và phát lại lên YouTube (streamlink ➜ ffmpeg ➜ RTMP). Chạy trên **Windows**, có giao diện desktop và giao diện web để điều khiển từ điện thoại.

## Tính năng chính

- Mỗi **nhóm** = 1 tài khoản TikTok ➜ quay file về ổ cứng, live lên 1 kênh YouTube, hoặc cả hai; tự tạo broadcast, stream key, playlist, thumbnail, tự kết thúc khi hết live. Một nhóm có thể phát nhiều phiên cùng lúc.
- **Xem log streamlink + ffmpeg** từng nhóm (giữ 100 dòng gần nhất mỗi loại).
- **Hẹn giờ bật/tắt** theo dõi từng nhóm (theo ngày trong tuần, hỗ trợ khung giờ qua đêm).
- **Chuyển phiên YouTube** khi live sắp chạm giới hạn 12 giờ: mở sẵn phiên mới, tự bấm Start, phiên mới live ổn mới tắt phiên cũ — không tắt streamlink/ffmpeg nên không mất đoạn nào.
- **Quay video về ổ cứng máy** song song với việc đẩy lên YouTube.
- **Logo watermark** (ffmpeg sẽ encode lại video nên tốn CPU hơn chế độ copy).
- **Plugin streamlink là tuỳ chọn**: không chọn thư mục plugin thì app không thêm `--plugin-dir`.
- Web điều khiển (bật trong Cài đặt, bắt buộc đặt mật khẩu), cài được như app trên điện thoại.

## Tải về

Vào mục **Releases** của repo NekoRecord, mở bản mới nhất (cùng release với file APK Android):

| File | Dùng khi nào |
|---|---|
| `NekoRecord-full-win64.zip` | **Khuyên dùng cho người mới.** Giải nén là chạy, đã kèm ffmpeg + streamlink. |
| `NekoRecord.exe` | Chỉ 1 file exe (Windows 10/11, Server 2016+). Tự cài streamlink + ffmpeg (xem bên dưới). |
| `NekoRecord-win7.exe` | Windows 7 / 8.1 / Server 2012 R2 (không phải bản nào cũng có). |

Windows có thể hiện cảnh báo SmartScreen/antivirus vì file chưa ký số (đặc điểm chung của file build bằng PyInstaller): bấm **More info ➜ Run anyway**.

### ffmpeg và streamlink

App tìm theo thứ tự: đường dẫn bạn nhập trong **Cài đặt** ➜ file cạnh exe (`bin\ffmpeg.exe`, `streamlink\bin\streamlink.exe`) ➜ bản có trong `PATH`.
Dùng bản `full` thì không cần làm gì thêm.

## Chạy lần đầu

1. Mở `NekoRecord.exe`. Dữ liệu (`config.json`, `tokens\`, `cookies\`, `logs\`, `recordings\`, `thumbnails\`) được lưu **cạnh file exe** — hãy đặt exe trong một thư mục riêng.
2. Tab **Nhóm** ➜ nhập username TikTok ➜ chọn file token YouTube ➜ bấm **Chạy**.

## Chế độ nhóm

Khi **Thêm nhóm** (hoặc đổi trong phần chỉnh sửa nhóm) bạn chọn 1 trong 3 chế độ:

| Chế độ | Làm gì | Cần |
|---|---|---|
| **Quay video lưu vào ổ cứng** | Chỉ ghi video buổi live vào máy, không đụng tới YouTube | Chọn thư mục lưu (trống = `recordings\\<tên nhóm>`) |
| **Live lên YouTube** | Phát lại buổi live lên kênh YouTube | Tài khoản YouTube (token) |
| **Cả hai** | Vừa live YouTube vừa lưu 1 bản video (cùng 1 luồng, không tốn thêm băng thông) | Cả hai thứ trên |

Các mục không liên quan tới chế độ đang chọn sẽ tự ẩn khỏi form. Nhóm tạo từ bản cũ tự được xếp vào “Live lên YouTube”, hoặc “Cả hai” nếu trước đó đã bật quay file.

### Kết nối tài khoản YouTube (chế độ có live YouTube)

Ở nút **Thêm tài khoản… / Kết nối…** có 3 cách:

1. **Đăng nhập Google** — dùng OAuth client gắn sẵn trong bản build chính thức: bấm, đăng nhập đúng kênh trong trình duyệt là xong. (Chỉ có ở bản build kèm client; bản tự build thiếu sẽ không hiện nút này.)
2. **Dùng `client_secret.json` của bạn** — làm theo mục “Lấy token YouTube” bên dưới.
3. **Nhập file token có sẵn** — chọn file `token.json` đã có `refresh_token` (ví dụ file dùng ở app Android); app chép vào `tokens\\`.

#### Dành cho người tự build: gắn client Google mà không lộ ra mã nguồn

Client ID/secret **không** được commit. Khi build bằng GitHub Actions, thêm 2 secret trong *Settings ➜ Secrets and variables ➜ Actions*:
`PC_GOOGLE_CLIENT_ID` và `PC_GOOGLE_CLIENT_SECRET` (secret lấy ở Google Cloud ➜ Credentials ➜ OAuth client loại *Desktop app*). Workflow tự tạo `oauth_client.json` và gói vào exe. Build tay thì đặt file `oauth_client.json` (cùng dạng với `client_secret.json` tải từ Google) cạnh `ngdep_core.py`; file này đã nằm trong `.gitignore`.
Lưu ý: exe phát hành cho người khác thì client trong đó về nguyên tắc có thể bị trích ra — với app dạng desktop Google cũng coi client secret là không bí mật tuyệt đối; cái được bảo vệ ở đây là không để nó nằm công khai trong mã nguồn.

### Lấy token YouTube (1 lần cho mỗi kênh)

Mỗi người dùng tạo "OAuth client" của riêng mình (miễn phí):

1. Vào [Google Cloud Console](https://console.cloud.google.com/), tạo một project.
2. **APIs & Services ➜ Library** ➜ bật **YouTube Data API v3**.
3. **OAuth consent screen**: chọn *External*, điền tên app + email. Thêm tài khoản Google của bạn vào **Test users**.
   **Quan trọng:** bấm **Publish app** (chuyển sang *In production*). Nếu để ở chế độ *Testing*, Google sẽ thu hồi token sau 7 ngày. Màn hình cảnh báo "Google hasn't verified this app" là bình thường với app của riêng bạn: *Advanced ➜ Go to … (unsafe)*.
4. **Credentials ➜ Create credentials ➜ OAuth client ID ➜ Application type: Desktop app** ➜ tải file JSON về (`client_secret.json`).
5. Trong app: tab **Nhóm ➜ File token ➜ Thêm tài khoản…** ➜ chọn `client_secret.json` ➜ đăng nhập đúng kênh YouTube trong trình duyệt. File token được lưu vào `tokens\`.

Kênh YouTube cần được bật tính năng phát trực tiếp (Studio ➜ Create ➜ Go live; lần đầu Google có thể mất tới 24 giờ để kích hoạt).

## Quay video về máy

Nhóm ➜ **Quay video về máy** ➜ bật. Video được ghi thêm vào ổ cứng từ cùng một luồng đang đẩy lên YouTube (không tốn thêm băng thông mạng).

- Mặc định lưu ở `recordings\<tên nhóm>\` cạnh exe; có thể chọn thư mục khác.
- Định dạng `.mkv` (khuyên dùng — mất điện hoặc crash vẫn xem được phần đã ghi), `.mp4` hoặc `.ts`. `.mp4` ở đây là MP4 phân mảnh (fragmented): mở được trên mọi máy/điện thoại và dừng đột ngột vẫn xem được phần đã ghi; cần luồng H.264 + AAC (mặc định của TikTok).
- **Chia file mỗi N phút** (0 = 1 file cho cả phiên). Mỗi lần stream khởi động lại sẽ tạo file mới.
- Dung lượng: khoảng 3–4 GB cho mỗi giờ video, tuỳ bitrate nguồn — nhớ chừa ổ đĩa. Lỗi ghi đĩa (đầy ổ…) không làm sập live trên YouTube.
- Nếu lệnh ffmpeg riêng của bạn không kết thúc bằng `-f flv {rtmp}/{key}` thì không ghép thêm được đầu ra quay file.

## Hẹn giờ & chuyển phiên

- **Hẹn giờ**: chỉ tác động đúng lúc tới mốc giờ bật/tắt, giữa 2 mốc bạn vẫn bật/tắt tay bình thường. Khi hết giờ mà đang live: chọn *chờ live xong rồi tắt* hoặc *tắt ngay*.
- **Chuyển phiên**: ffmpeg đẩy sẵn tín hiệu sang một stream key dự phòng (`<tên stream> [B]`), nên **băng thông upload gấp đôi**. Bật/tắt mục này khi đang live thì cần *Kill & áp dụng* một lần. Mặc định chuyển sau `11:45:00` (cho phép 00:05:00 – 11:55:00).

## Chạy trên Linux (VPS, không giao diện)

Có bản chạy nền `nekorecord_server.py` điều khiển bằng WebUI, kèm file systemd. Xem hướng dẫn: [docs/LINUX.md](docs/LINUX.md).

## Chạy từ mã nguồn / tự build

```bat
pip install -r requirements.txt
python ngdep_gui.py
```

Build 1 file exe tại máy: chạy `build.bat` (kết quả ở `dist\NekoRecord.exe`).

## Phát hành bản mới (dành cho người duy trì repo)

Không cần tag riêng. Mỗi lần push lên `main`, workflow "Build APK" tạo release `v020209.N` kèm APK, sau đó `.github/workflows/pc-release.yml` tự build Windows/Linux và đính kèm vào **chính release đó**.
Build lại bản PC cho một release có sẵn: Actions → "PC Build & Release" → Run workflow, nhập tag (vd `v020209.12`).

## Nhà phát triển

**Neko Archive**

- YouTube: https://youtube.com/@meotong.015
- TikTok: https://www.tiktok.com/@meotong.015
- Threads: https://www.threads.com/@andanhbacham
- Facebook: https://www.facebook.com/share/1G1iaYXicB/
