# Chạy NekoRecord trên Linux (không giao diện, điều khiển bằng WebUI)

Phù hợp VPS nhỏ (2 core / 2 GB RAM): Ubuntu 22.04/24.04 hoặc Debian 12 server chỉ tốn khoảng 200–300 MB RAM.
Không cần Tkinter hay màn hình; bạn điều khiển bằng WebUI từ điện thoại/máy tính.

> **Cách nhanh (không cần Python):** tải `NekoRecord-linux-x86_64.tar.gz` ở mục Releases, giải nén vào `/opt/nekorecord`,
> chạy `./NekoRecord-server --set-password --host 127.0.0.1`, dùng file `nekorecord.service` đi kèm (xem chú thích đầu file).
> Vẫn cần cài ffmpeg và streamlink (bước 1). Các bước 2–3 bên dưới dành cho cách chạy từ mã nguồn.

## 1. Cài gói cần thiết

```bash
sudo apt update
sudo apt install -y python3 python3-venv python3-pip ffmpeg git
```

Cài streamlink bản mới (bản trong apt thường cũ):

```bash
sudo apt install -y pipx && sudo PIPX_HOME=/opt/pipx PIPX_BIN_DIR=/usr/local/bin pipx install streamlink   # hoặc: pip install streamlink trong venv bên dưới
streamlink --version && ffmpeg -version | head -1
```

## 2. Lấy mã nguồn

```bash
sudo useradd -r -m -s /usr/sbin/nologin nekorecord
sudo git clone https://github.com/swtneko/NekoRecord /opt/nekorecord-src && sudo ln -sfn /opt/nekorecord-src/pc /opt/nekorecord
cd /opt/nekorecord
sudo python3 -m venv venv
sudo ./venv/bin/pip install google-api-python-client google-auth google-auth-httplib2 google-auth-oauthlib
sudo chown -R nekorecord:nekorecord /opt/nekorecord
```

Nếu streamlink cài bằng pip, thêm `streamlink` vào venv (`sudo ./venv/bin/pip install streamlink`)
và trong WebUI → Cài đặt, ô **streamlink** điền `/opt/nekorecord/venv/bin/streamlink`.

Sau này cập nhật: mở WebUI → Cài đặt → **Cập nhật phiên bản** (server tự `git pull` rồi khởi động lại), hoặc chạy `git -C /opt/nekorecord-src pull` rồi `sudo systemctl restart nekorecord`.

## 3. Đặt mật khẩu WebUI

```bash
sudo -u nekorecord ./venv/bin/python nekorecord_server.py --set-password --host 127.0.0.1 --port 8080
# nhập mật khẩu, rồi Ctrl+C
```

**Về bảo mật:** WebUI chạy HTTP thường. Khuyên dùng `--host 127.0.0.1` rồi truy cập qua SSH tunnel
(`ssh -L 8080:localhost:8080 user@ip-vps` → mở `http://localhost:8080`) hoặc đặt sau Nginx/Caddy có HTTPS.
Nếu để `--host 0.0.0.0` thì phải đặt mật khẩu mạnh và mở tường lửa (`ufw`) đúng cổng bạn cần.

## 4. Lấy token YouTube

Cách dễ nhất: lấy token trên máy Windows bằng app desktop (xem README), rồi copy file `tokens/*.json`
lên VPS — hoặc tải lên trực tiếp trong WebUI (mục chọn file token).

Cách lấy ngay trên VPS:

```bash
# cửa sổ 1 (máy của bạn): mở đường hầm để Google gọi lại được về VPS
ssh -L 8085:localhost:8085 user@ip-vps
# cửa sổ 2 (trên VPS):
# bản build chính thức (có đăng nhập sẵn):
sudo -u nekorecord ./venv/bin/python nekorecord_server.py auth kenh_cua_toi
# hoặc dùng OAuth client riêng của bạn:
sudo -u nekorecord ./venv/bin/python nekorecord_server.py auth kenh_cua_toi --client-secret client_secret.json
# mở link in ra bằng trình duyệt trên máy của bạn, đăng nhập đúng kênh
```

## 5. Chạy thành dịch vụ (tự bật khi khởi động, tự chạy lại khi lỗi)

```bash
sudo cp deploy/nekorecord.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now nekorecord
journalctl -u nekorecord -f        # xem log
```

Mặc định `KillMode=process`: khởi động lại dịch vụ **không** làm đứt live đang chạy,
bản mới mở lên tự nối vào stream cũ. Muốn tắt hẳn stream khi `systemctl stop`, đổi thành `KillMode=control-group`
và thêm `--kill-on-exit` vào `ExecStart`.

## Khác biệt so với bản Windows

- Không có "Hiện cửa sổ CMD" (bỏ qua nếu bật).
- Khi dừng stream, app gửi SIGTERM trước (để ffmpeg đóng file quay gọn gàng), 8 giây sau mới SIGKILL.
- Nên đặt thư mục quay file trên ổ còn nhiều dung lượng (1 giờ ≈ 3–4 GB); dùng chia file 30–60 phút.
- Muốn tiết kiệm CPU: không bật logo watermark (phải encode lại video).
