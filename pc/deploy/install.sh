#!/usr/bin/env bash
# Cài NekoRecord (bản Linux không giao diện) bằng 1 lệnh, trên Ubuntu 22.04/24.04 hoặc Debian 12 (x86_64):
#   curl -fsSL https://raw.githubusercontent.com/swtneko/NekoRecord/main/pc/deploy/install.sh | sudo bash
# Tuỳ chọn (đặt trước lệnh):  PORT=8080 HOST=127.0.0.1 PASSWORD=matkhau  curl ... | sudo -E bash
# Chạy lại lệnh này lần nữa = cập nhật lên bản mới nhất, GIỮ NGUYÊN cấu hình, mật khẩu, token.
set -euo pipefail

PORT="${PORT:-80}"
HOST="${HOST:-0.0.0.0}"
DIR=/opt/nekorecord
URL="https://github.com/swtneko/NekoRecord/releases/latest/download/NekoRecord-linux-x86_64.tar.gz"

say() { printf '\n\033[1;35m==> %s\033[0m\n' "$*"; }
die() { printf '\n\033[1;31mLỗi: %s\033[0m\n' "$*" >&2; exit 1; }

[ "$(id -u)" -eq 0 ] || die "Cần quyền root. Chạy lại với sudo (…| sudo bash)."
command -v apt-get >/dev/null || die "Script này chỉ hỗ trợ Ubuntu/Debian (có apt)."
[ "$(uname -m)" = "x86_64" ] || die "Bản đóng gói chỉ chạy trên máy x86_64 (máy này là $(uname -m))."
command -v systemctl >/dev/null || die "Máy không có systemd."

say "1/5 Cài streamlink và các công cụ cần thiết"
export DEBIAN_FRONTEND=noninteractive
apt-get update -y
apt-get install -y pipx wget ca-certificates curl tar
if ! command -v streamlink >/dev/null; then
  PIPX_HOME=/opt/pipx PIPX_BIN_DIR=/usr/local/bin pipx install streamlink
fi
streamlink --version

say "2/5 Tải NekoRecord bản mới nhất"
id nekorecord >/dev/null 2>&1 || useradd -r -m -s /usr/sbin/nologin nekorecord
mkdir -p "$DIR"
TMP="$(mktemp -d)"
wget -q --show-progress -O "$TMP/nk.tar.gz" "$URL" || die "Không tải được file từ GitHub (bản phát hành mới có thể đang build dở, thử lại sau vài phút)."
tar -xzf "$TMP/nk.tar.gz" -C "$TMP"
NEW_SERVICE="$TMP/NekoRecord/nekorecord.service"
[ -f "$TMP/NekoRecord/NekoRecord-server" ] || die "Gói tải về không đúng định dạng."

# dừng bản cũ (nếu có). KillMode=process nên live đang chạy vẫn giữ, bản mới tự nối lại
systemctl stop nekorecord 2>/dev/null || true
install -m 755 "$TMP/NekoRecord/NekoRecord-server" "$DIR/NekoRecord-server"
cp "$NEW_SERVICE" "$DIR/nekorecord.service"
[ -f "$TMP/NekoRecord/HUONG_DAN_LINUX.md" ] && cp "$TMP/NekoRecord/HUONG_DAN_LINUX.md" "$DIR/"
rm -rf "$TMP"
chown -R nekorecord:nekorecord "$DIR"

# ffmpeg của apt (Ubuntu 24.04 = 6.1.1) không đọc được video H.265 của TikTok -> tải bản mới vào $DIR/bin/ffmpeg
echo "Kiểm tra / cài ffmpeg bản mới (lần đầu tải ~65 MB)…"
runuser -u nekorecord -- "$DIR/NekoRecord-server" ffmpeg || echo "CẢNH BÁO: chưa cài được ffmpeg bản mới. Server sẽ tự thử lại mỗi lần khởi động; xem mục Lỗi ffmpeg trong hướng dẫn."

say "3/5 Đặt mật khẩu và cổng web"
INFO=/root/nekorecord-thongtin.txt
if [ -f "$DIR/config.json" ] && [ -z "${PASSWORD:-}" ]; then
  echo "Đã có cấu hình từ lần cài trước, giữ nguyên mật khẩu và cổng cũ."
  NEWPW=""
else
  PW="${PASSWORD:-$(head -c 400 /dev/urandom | tr -dc 'A-Za-z0-9' | head -c 16)}"
  # lưu cấu hình rồi thoát (timeout: chương trình không tự thoát; cổng <1024 báo Permission denied là bình thường ở bước này)
  NEKORECORD_PASSWORD="$PW" timeout 6 runuser -u nekorecord -- env NEKORECORD_PASSWORD="$PW" \
    "$DIR/NekoRecord-server" --host "$HOST" --port "$PORT" --no-start >/dev/null 2>&1 || true
  [ -f "$DIR/config.json" ] || die "Không lưu được cấu hình. Thử chạy lại lệnh."
  NEWPW="$PW"
fi

say "4/5 Cài dịch vụ chạy nền (tự bật khi khởi động lại máy)"
cp "$DIR/nekorecord.service" /etc/systemd/system/nekorecord.service
mkdir -p /etc/systemd/system/nekorecord.service.d
printf '[Service]\nAmbientCapabilities=CAP_NET_BIND_SERVICE\n' > /etc/systemd/system/nekorecord.service.d/port.conf
systemctl daemon-reload
systemctl enable nekorecord >/dev/null 2>&1
systemctl restart nekorecord
if command -v ufw >/dev/null && [[ "$(ufw status 2>/dev/null)" == *"Status: active"* ]]; then
  ufw allow "$PORT"/tcp >/dev/null && echo "Đã mở cổng $PORT trên ufw."
fi
sleep 3
systemctl is-active --quiet nekorecord || { journalctl -u nekorecord -n 20 --no-pager; die "Dịch vụ chưa chạy, xem log ở trên."; }

say "5/5 Xong!"
IP="$(curl -4 -s --max-time 5 https://api.ipify.org 2>/dev/null || hostname -I | awk '{print $1}')"
CUR="$(grep -o '"web_port": *[0-9]*' "$DIR/config.json" | grep -o '[0-9]*$' || echo "$PORT")"
if [ -n "$NEWPW" ]; then
  {
    echo "Trang điều khiển : http://$IP$([ "$CUR" = 80 ] || echo ":$CUR")"
    echo "Mật khẩu         : $NEWPW"
  } > "$INFO"
  chmod 600 "$INFO"
fi
echo
if [ -f "$INFO" ]; then
  cat "$INFO"
  echo "(Thông tin này cũng được lưu ở $INFO. Nhớ mở cổng $CUR trong tường lửa của nhà cung cấp VPS nếu có.)"
else
  echo "Trang điều khiển : http://$IP$([ "$CUR" = 80 ] || echo ":$CUR")  (mật khẩu giữ nguyên như cũ)"
fi
echo
echo "Lưu ý: web chạy HTTP thường, hãy đăng nhập bằng mạng tin cậy. Cập nhật sau này: chạy lại lệnh cài, hoặc vào web → Cài đặt → Cập nhật."
