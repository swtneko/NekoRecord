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


### Sao lưu, khôi phục và cập nhật

- **Xuất / nhập** nhóm, cài đặt, token YouTube, cookies, thumbnail và watermark ra một file `.zip`: Cài đặt → **Sao lưu** (app Windows), Cài đặt → **Sao lưu và khôi phục** (WebUI, cả bản Linux). Nhập xong app tự khởi động lại, stream đang chạy vẫn được giữ, dữ liệu cũ tự lưu vào thư mục `backups/`.
- **Linux**: WebUI → Cài đặt → **Cập nhật phiên bản** để kiểm tra, tải bản mới, thay file và tự khởi động lại server (chỉ với bản `NekoRecord-linux-x86_64.tar.gz` đóng gói sẵn; chạy từ mã nguồn thì dùng `git pull`).

## Tải về

Vào mục **Releases** của repo NekoRecord, mở bản mới nhất (cùng release với file APK Android):

| File | Dùng khi nào |
|---|---|
| `NekoRecord-Setup.exe` | **Khuyên dùng.** Bộ cài cho Windows 10/11, Server 2016+. Hỏi thư mục cài, tuỳ chọn tạo shortcut ngoài Desktop và tự khởi động cùng Windows, tick "Chạy NekoRecord ngay" khi cài xong. Không cần quyền Admin. |
| `NekoRecord-win7-Setup.exe` | Bộ cài tương tự cho Windows 7 / 8.1 / Server 2012 R2 (giao diện Tkinter nhẹ). |
| `NekoRecord-full-win64.zip` | Không muốn cài: giải nén là chạy, đã kèm ffmpeg + streamlink. |
| `NekoRecord.exe`, `NekoRecord-win7.exe` | Chỉ 1 file exe (bản lẻ, không cài). Cũng là file mà tính năng tự cập nhật trong app tải về. |

**Bộ cài:** thư mục cài mặc định là `%LocalAppData%\Programs\NekoRecord`. Đừng chọn `C:\Program Files` vì app ghi cấu hình, token và video ngay cạnh file exe. Gỡ cài đặt **không xoá** các dữ liệu đó. Chuyển từ bản zip sang bản cài: dùng **Cài đặt ➜ Sao lưu** để xuất rồi nhập lại. Mã nguồn bộ cài: `pc/installer/NekoRecord.iss` (Inno Setup, build tự động trong CI).

Windows có thể hiện cảnh báo SmartScreen/antivirus vì file chưa ký số (đặc điểm chung của file build bằng PyInstaller): bấm **More info ➜ Run anyway**.

### ffmpeg và streamlink

**App tự tải bản mới nhất** của cả hai (ffmpeg vào `bin\`, streamlink vào `streamlink\`, cạnh file exe; tiến độ hiện thành thanh tiến trình ở trang chủ): lần đầu khi chạy nhóm, rồi kiểm tra lại mỗi lần mở app và mỗi 24 giờ. Live đang chạy không bị ngắt; file đang dùng thì cập nhật ở lần sau. Tắt bằng công tắc *Tự tải ffmpeg + streamlink mới nhất* trong Cài đặt.
App dùng theo thứ tự: đường dẫn bạn nhập trong **Cài đặt** (khi đó app không tự cập nhật) ➜ file cạnh exe (`bin\ffmpeg.exe`, `streamlink\bin\streamlink.exe`) ➜ bản có trong `PATH`.

## Chạy lần đầu

1. Mở `NekoRecord.exe`. Dữ liệu (`config.json`, `tokens\`, `cookies\`, `logs\`, `recordings\`, `thumbnails\`) được lưu **cạnh file exe** — hãy đặt exe trong một thư mục riêng.
2. Tab **Nhóm** ➜ nhập username TikTok ➜ chọn file token YouTube ➜ bấm **Chạy**.
3. Video quay về máy: nút **Thư mục quay** trên thẻ nhóm mở thẳng thư mục chứa video. Cũng xem được trong WebUI (tab **Bản quay**).

### Xem video đã quay trên WebUI (Windows, Linux)

Tab **Bản quay** của WebUI liệt kê video theo nhóm: bấm để xem trực tiếp (tua được), tải về hoặc xoá. Máy chủ Linux không có màn hình nên xem video bằng cách này. `mkv`/`ts`/`flv` mà trình duyệt không phát được thì tự chuyển sang mp4 bằng ffmpeg (lúc đó không tua được). Video H.265 có thể không phát được trên một số trình duyệt: khi đó bấm tải về.

## Chế độ nhóm

Khi **Thêm nhóm** (hoặc đổi trong phần chỉnh sửa nhóm) bạn chọn 1 trong 3 chế độ:

| Chế độ | Làm gì | Cần |
|---|---|---|
| **Quay video lưu vào ổ cứng** | Chỉ ghi video buổi live vào máy, không đụng tới YouTube | Chọn thư mục lưu (trống = `recordings\\<tên nhóm>`) |
| **Live lên YouTube** | Phát lại buổi live lên kênh YouTube | Tài khoản YouTube (token) |
| **Cả hai** | Vừa live YouTube vừa lưu 1 bản video (cùng 1 luồng, không tốn thêm băng thông) | Cả hai thứ trên |

Các mục không liên quan tới chế độ đang chọn sẽ tự ẩn khỏi form. Nhóm tạo từ bản cũ tự được xếp vào “Live lên YouTube”, hoặc “Cả hai” nếu trước đó đã bật quay file.

### Kết nối tài khoản YouTube (chế độ có live YouTube)

Ở nút **Thêm tài khoản… / Kết nối…** có 2 cách:

1. **Đăng nhập Google** — dùng OAuth client gắn sẵn trong bản build chính thức: bấm, đăng nhập đúng kênh trong trình duyệt là xong. (Chỉ có ở bản build kèm client; bản tự build thiếu sẽ không hiện nút này.)
2. **Nhập file token có sẵn** — chọn file `token.json` đã có `refresh_token` (ví dụ file dùng ở app Android); app chép vào `tokens\\`.

#### Dành cho người tự build: gắn client Google mà không lộ ra mã nguồn

Client ID/secret **không** được commit. Khi build bằng GitHub Actions, thêm 2 secret trong *Settings ➜ Secrets and variables ➜ Actions*:
`PC_GOOGLE_CLIENT_ID` và `PC_GOOGLE_CLIENT_SECRET` (secret lấy ở Google Cloud ➜ Credentials ➜ OAuth client loại *Desktop app*). Workflow tự tạo `oauth_client.json` và gói vào exe. Build tay thì đặt file `oauth_client.json` (cùng dạng với `client_secret.json` tải từ Google) cạnh `ngdep_core.py`; file này đã nằm trong `.gitignore`.
Lưu ý: exe phát hành cho người khác thì client trong đó về nguyên tắc có thể bị trích ra — với app dạng desktop Google cũng coi client secret là không bí mật tuyệt đối; cái được bảo vệ ở đây là không để nó nằm công khai trong mã nguồn.

### Lấy token YouTube

Bấm **Đăng nhập Google** rồi chọn đúng kênh. File token tự lưu vào `tokens\`. Muốn dùng lại token ở máy khác, copy file đó hoặc chọn **Nhập file token…**.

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

Không cần tag riêng. Mỗi lần push lên `main`, workflow "Build APK + PC" (`.github/workflows/build.yml`) build Android, Windows và Linux, rồi tạo **một** release `v020209.N` chứa đủ APK + file PC.
Phần PC lỗi thì release vẫn có APK.

## Nhà phát triển

**Neko Archive**

- YouTube: https://youtube.com/@meotong.015
- TikTok: https://www.tiktok.com/@meotong.015
- Threads: https://www.threads.com/@andanhbacham
- Facebook: https://www.facebook.com/share/1G1iaYXicB/
