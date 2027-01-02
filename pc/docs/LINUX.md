# Cài NekoRecord trên Linux (VPS, không giao diện, điều khiển bằng WebUI)

Phù hợp VPS nhỏ (2 core / 2 GB RAM), tốn khoảng 200–300 MB RAM. Bạn điều khiển bằng trình duyệt trên điện thoại hoặc máy tính.

**Nên chọn hệ điều hành:** Ubuntu **24.04** hoặc 22.04 (`x86_64`), hoặc Debian 12. Không dùng Alpine (bản đóng gói không chạy được),
các bản CentOS/Alma/Rocky/Fedora dùng lệnh `dnf` nên các bước dưới đây sẽ không khớp.

**Làm từ điện thoại:** cài app **Termius** (Android / iPhone), tạo host với IP, user `root` và mật khẩu VPS, rồi dán từng khối lệnh bên dưới.
Không cần upload file, VPS tự tải từ GitHub.

## Cách nhanh nhất: cài bằng 1 dòng lệnh

Trên VPS Ubuntu 22.04/24.04 hoặc Debian 12, đăng nhập `root` rồi dán đúng một dòng này:

```bash
curl -fsSL https://raw.githubusercontent.com/swtneko/NekoRecord/main/pc/deploy/install.sh | sudo bash
```

Script tự làm tất cả: tải **ffmpeg + streamlink bản mới nhất**, tải bản mới nhất, tạo dịch vụ chạy nền (tự bật khi khởi động lại máy), đặt cổng web **80**,
tạo **mật khẩu ngẫu nhiên** và in ra địa chỉ trang điều khiển cùng mật khẩu ở cuối (cũng lưu ở `/root/nekorecord-thongtin.txt`).
Bạn chỉ việc mở địa chỉ đó trên điện thoại.

- Muốn tự chọn cổng / mật khẩu / chỉ nghe nội bộ: `curl -fsSL https://raw.githubusercontent.com/swtneko/NekoRecord/main/pc/deploy/install.sh | sudo PORT=8080 HOST=127.0.0.1 PASSWORD=matkhau bash`
- **Chạy lại đúng dòng lệnh này = cập nhật** lên bản mới nhất, giữ nguyên cấu hình, mật khẩu và token.
- Nếu VPS có tường lửa riêng trong trang quản lý của nhà cung cấp, nhớ mở cổng 80 ở đó.
- Muốn xem script trước khi chạy: mở link `raw.githubusercontent.com` ở trên trên trình duyệt.

Các mục bên dưới là cách làm **từng bước bằng tay** (khi bạn muốn hiểu rõ từng việc, hoặc dùng `git clone`).

## 1. Cài công cụ cần thiết

```bash
sudo apt update
sudo apt install -y python3 python3-venv git
```

**Không cần cài ffmpeg và streamlink bằng `apt`/`pipx`** (bản của Ubuntu quá cũ). NekoRecord tự tải **bản mới nhất** của cả hai (ffmpeg vào `bin/`, streamlink vào `streamlink/`, cạnh chương trình) ở lần chạy đầu, rồi kiểm tra lại mỗi lần mở và mỗi 24 giờ. Tắt bằng công tắc *Tự tải ffmpeg + streamlink mới nhất* trong Cài đặt.


## 2. Lấy NekoRecord — chọn 1 trong 2 cách

### Cách A (khuyên dùng): bản đóng gói sẵn, không cần Python

```bash
cd /tmp
wget https://github.com/swtneko/NekoRecord/releases/latest/download/NekoRecord-linux-x86_64.tar.gz
sudo useradd -r -m -s /usr/sbin/nologin nekorecord
sudo mkdir -p /opt/nekorecord
sudo tar -xzf NekoRecord-linux-x86_64.tar.gz -C /opt/nekorecord --strip-components=1
sudo chown -R nekorecord:nekorecord /opt/nekorecord
ls /opt/nekorecord          # phải thấy NekoRecord-server và nekorecord.service
```

Đặt mật khẩu WebUI (gõ 2 lần, không hiện ký tự), thấy dòng "Web điều khiển đang chạy" thì nhấn Ctrl+C:

```bash
sudo -u nekorecord /opt/nekorecord/NekoRecord-server --set-password --host 127.0.0.1 --port 8080
```

Bật chạy thường trực:

```bash
sudo cp /opt/nekorecord/nekorecord.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now nekorecord
sudo systemctl status nekorecord        # thấy "active (running)" là xong, nhấn q để thoát
```

### Cách B: `git clone` (chạy từ mã nguồn)

```bash
sudo apt install -y python3 python3-venv python3-pip
sudo useradd -r -m -s /usr/sbin/nologin nekorecord
sudo git clone --depth 1 https://github.com/swtneko/NekoRecord /opt/nekorecord-src
sudo ln -sfn /opt/nekorecord-src/pc /opt/nekorecord
cd /opt/nekorecord
sudo python3 -m venv venv
sudo ./venv/bin/pip install google-api-python-client google-auth google-auth-httplib2 google-auth-oauthlib psutil
sudo chown -R nekorecord:nekorecord /opt/nekorecord-src
sudo -u nekorecord ./venv/bin/python nekorecord_server.py --set-password --host 127.0.0.1 --port 8080   # xong nhấn Ctrl+C
sudo cp deploy/nekorecord.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now nekorecord
```


## 3. Mở WebUI

**An toàn nhất (mặc định `127.0.0.1`):** dùng đường hầm SSH.
Termius → **Port Forwarding** → New Rule → Local: cổng `8080`, đích `127.0.0.1:8080`, chọn host VPS, bật. Trên điện thoại mở `http://localhost:8080`.
Từ máy tính: `ssh -L 8080:localhost:8080 user@ip-vps` rồi mở `http://localhost:8080`.

**Mở thẳng bằng IP (tiện nhưng kém an toàn):** đặt `--host 0.0.0.0` và chọn cổng tuỳ ý, ví dụ 80:

```bash
sudo -u nekorecord /opt/nekorecord/NekoRecord-server --set-password --host 0.0.0.0 --port 80   # xong nhấn Ctrl+C
sudo mkdir -p /etc/systemd/system/nekorecord.service.d
printf '[Service]\nAmbientCapabilities=CAP_NET_BIND_SERVICE\n' | sudo tee /etc/systemd/system/nekorecord.service.d/port.conf
sudo systemctl daemon-reload && sudo systemctl restart nekorecord
sudo ufw allow 80/tcp        # chỉ khi VPS đang bật ufw; nhớ mở cổng trong trang quản lý của nhà cung cấp nếu có tường lửa riêng
```

(Cổng dưới 1024 cần dòng `AmbientCapabilities` vì dịch vụ chạy bằng user thường.) Sau đó vào `http://IP-VPS`.

**Lưu ý bảo mật:** WebUI chạy HTTP thường, mật khẩu đi qua mạng không mã hoá. Nếu mở thẳng ra Internet hãy đặt mật khẩu dài,
tránh đăng nhập bằng wifi công cộng, hoặc đặt sau Nginx/Caddy có HTTPS. App tự khoá IP khi nhập sai mật khẩu nhiều lần.

## 4. Lấy token YouTube

Cách dễ nhất: lấy token trên app Windows (bấm **Đăng nhập Google**), rồi tải file `tokens/*.json` lên ngay trong WebUI (ô chọn file token).

Cách lấy ngay trên VPS (bản đóng gói có sẵn đăng nhập Google):

```bash
# cửa sổ 1 (máy của bạn): mở đường hầm để Google gọi lại được về VPS
ssh -L 8085:localhost:8085 user@ip-vps
# cửa sổ 2 (trên VPS), bản đóng gói:
sudo -u nekorecord /opt/nekorecord/NekoRecord-server auth kenh_cua_toi
# (cách B: sudo -u nekorecord ./venv/bin/python nekorecord_server.py auth kenh_cua_toi)
# mở link in ra bằng trình duyệt trên máy của bạn, đăng nhập đúng kênh
```

## 5. Cập nhật, sao lưu

- **Cập nhật:** WebUI → Cài đặt → **Cập nhật phiên bản** → kiểm tra → cập nhật. Server tự tải bản mới (cách A) hoặc `git pull` (cách B) rồi khởi động lại, live đang chạy vẫn được giữ.
  Nếu bản mới cần thêm thư viện Python (cách B), chạy lại lệnh `pip install` ở mục 2.
- **Sao lưu / chuyển máy:** WebUI → Cài đặt → **Sao lưu và khôi phục** → Xuất ra file `.zip` (nhóm, cài đặt, token, cookies, thumbnail, watermark). Máy mới nhập lại bằng nút Nhập.
- Xem log: `journalctl -u nekorecord -f`.

Mặc định `KillMode=process`: khởi động lại dịch vụ **không** làm đứt live đang chạy, bản mới mở lên tự nối vào stream cũ.
Muốn tắt hẳn stream khi `systemctl stop`, đổi thành `KillMode=control-group` và thêm `--kill-on-exit` vào `ExecStart`.

## Khác biệt so với bản Windows

- Không có "Hiện cửa sổ CMD" (bỏ qua nếu bật).
- Khi dừng stream, app gửi SIGTERM trước (để ffmpeg đóng file quay gọn gàng), 8 giây sau mới SIGKILL.
- Nên đặt thư mục quay file trên ổ còn nhiều dung lượng (1 giờ ≈ 3–4 GB); dùng chia file 30–60 phút.
- Muốn tiết kiệm CPU: không bật logo watermark (phải encode lại video).

## Xem video đã quay

Máy chủ không có màn hình nên xem video ngay trong WebUI: tab **Bản quay** liệt kê video theo nhóm, bấm để xem (tua được), tải về hoặc xoá. File `mkv`/`ts` mà trình duyệt không phát được sẽ tự chuyển sang mp4 bằng ffmpeg (không tua được). Video lưu ở `recordings/<tên nhóm>/` cạnh chương trình (hoặc thư mục bạn đặt trong nhóm).

## Lỗi ffmpeg: “Video codec (c) is not implemented”

Log ffmpeg báo:

```
[flv @ ...] Video codec (c) is not implemented. Update your FFmpeg version to the newest one from Git.
```

**Nguyên nhân:** TikTok đang gửi video H.265 (HEVC) gói kiểu “codec id 12” trong FLV. ffmpeg cài bằng `apt` (6.1.1 của Ubuntu 24.04) và cả ffmpeg 7.x bản phát hành đều không đọc được; chỉ bản build mới (BtbN) đọc được. Bản Windows đã dùng sẵn bản này nên không gặp.

**NekoRecord tự xử lý:** mỗi lần khởi động (và mỗi 24 giờ) app tải ffmpeg mới nhất nếu có bản mới hơn. Dòng `ffmpeg đã là bản mới nhất` hoặc `Đã cập nhật ffmpeg…` trong log là ổn.

**Làm tay (nếu server báo không tự cài được):**

```bash
sudo -u nekorecord /opt/nekorecord/NekoRecord-server tools      # bản đóng gói (tải ffmpeg + streamlink mới nhất)
# hoặc, nếu chạy từ git clone:  python3 pc/nekorecord_server.py tools
sudo systemctl restart nekorecord
journalctl -u nekorecord -n 30 --no-pager | grep -i ffmpeg
```

Sau đó vào WebUI bấm **Kill & áp dụng** cho các nhóm đang live, vì tiến trình ffmpeg cũ vẫn đang dùng bản cũ.

- Ô **ffmpeg** trong Cài đặt phải để trống hoặc `ffmpeg`. Nếu ghi `/usr/bin/ffmpeg` thì app dùng đúng file đó và không tự thay: hãy xoá đi.
- VPS ARM (`uname -m` ra `aarch64`) cũng được hỗ trợ.
