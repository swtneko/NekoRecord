# -*- coding: utf-8 -*-
"""
NekoRecord — điều khiển từ xa qua web (điện thoại / trình duyệt).

Chạy ngay trong app (cùng tiến trình với giao diện desktop, dùng chung cấu hình + engine),
chỉ dùng thư viện chuẩn của Python nên không tốn thêm RAM/DLL. Web có đủ chức năng như app desktop.

Bảo mật:
  • Bắt buộc mật khẩu; phiên đăng nhập là cookie ngẫu nhiên (HttpOnly, SameSite=Strict).
  • Sai mật khẩu 5 lần -> khoá IP đó 5 phút.
  • Ai có mật khẩu web = sửa được cả lệnh streamlink/ffmpeg (chạy lệnh trên VPS) -> đặt mật khẩu dài,
    nên đi qua Cloudflare Tunnel / Tailscale (HTTPS) thay vì mở cổng trần.
"""

import copy
import hmac
import json
import os
import re
import secrets
import shutil
import subprocess
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse

import ngdep_core as core
import ngdep_backup
import ngdep_sys
import ngdep_tools
import ngdep_update
from ngdep_webui import PAGE
import ngdep_pwa

# ============================================================
# SCHEMA (web tự dựng form từ đây)
# ============================================================
PRIV_C = [["public", "Công khai (public)"], ["unlisted", "Không công khai (unlisted)"], ["private", "Riêng tư (private)"]]
PRIV_E = PRIV_C + [["keep", "Giữ nguyên (không đổi)"]]
RES = [["720p", "720p"], ["1080p", "1080p"], ["1440p", "1440p (2K)"], ["2160p", "2160p (4K)"], ["variable", "Tự động (variable)"]]
FPS = [["30fps", "30 fps"], ["60fps", "60 fps"], ["variable", "Tự động (variable)"]]
CAT = [["24", "Giải trí"], ["10", "Âm nhạc"], ["20", "Trò chơi"], ["22", "Con người & Blog"], ["25", "Tin tức & Chính trị"],
       ["27", "Giáo dục"], ["28", "Khoa học & Công nghệ"], ["17", "Thể thao"], ["1", "Phim & Hoạt hình"],
       ["23", "Hài kịch"], ["19", "Du lịch & Sự kiện"], ["15", "Thú cưng & Động vật"], ["2", "Xe cộ"],
       ["26", "Phong cách sống"]]
QUAL = [[x, x] for x in ("best", "h265_sd", "h264_hd", "h265_hd", "h265_hd_60", "h265_uhd_60", "h264_origin", "h265_origin", "uhd", "origin", "hd", "sd", "ld", "audio_only", "worst")]


REC_FMT = [["mkv", "Matroska .mkv (khuyên dùng — mất điện/crash vẫn xem được)"],
           ["mp4", "MP4 .mp4 (mở được mọi nơi, vẫn an toàn khi crash)"], ["ts", "MPEG-TS .ts"]]


def _inh(label, base):
    return [["default", label]] + base


def F(k, label, typ="str", opts=None, hint=None, files=None, req=False, rows=None):
    d = {"k": k, "label": label, "type": typ}
    if opts is not None:
        d["opts"] = opts
    if hint:
        d["hint"] = hint
    if files:
        d["files"] = files
    if req:
        d["req"] = True
    if rows:
        d["rows"] = rows
    return d


VARS_HELP = "Biến: {streamlink} {ffmpeg} {url} {user} {quality} {key} {rtmp} {plugin_dir}"

GROUP_SCHEMA = [
    ["Thông tin chung", [
        F("enabled", "Bật nhóm này", "switch", hint="Tắt = bỏ qua khi bấm “Chạy tất cả” (vẫn chạy riêng được)."),
        F("name", "Tên nhóm", hint="Đồng thời là tên stream key & playlist trên YouTube (khớp không phân biệt hoa/thường)."),
        F("mode", "Chế độ nhóm", "select", [[k, core.MODE_LABELS[k]] for k in core.GROUP_MODES],
          hint="Chỉ quay file = lưu video vào ổ cứng máy chạy app, không cần tài khoản YouTube. Live YouTube = đẩy lên kênh. Cả hai = vừa live vừa lưu "
               "(cùng 1 luồng, không tốn thêm băng thông). Mục nào không liên quan tới chế độ đã chọn sẽ tự ẩn. Đổi khi đang live cần “Kill & áp dụng”."),
        F("tiktok_username", "TikTok username", hint="Không cần @ — ví dụ: new.world.019 (dán cả link TikTok cũng được). Cho phép 2 nhóm trùng username."),
        F("quality", "Chất lượng (streamlink)", "combo", _inh("Dùng mặc định", QUAL),
          hint="best (mặc định), h265_sd, h264_hd, h265_hd, h265_hd_60, h265_uhd_60, h264_origin, h265_origin … hoặc gõ tuỳ ý. Áp dụng cho cả live YouTube lẫn quay file."),
        F("cookies_file", "File cookies TikTok", "file", files="cookies",
          hint="Tuỳ chọn — có hay không cũng được. Chọn file trong thư mục cookies/, hoặc bấm “Tải lên”."),
    ]],
    ["Kênh YouTube (phiên chính)", [
        F("token_file", "File token (.json)", "file", files="token", req=True,
          hint="Token OAuth của kênh mà nhóm này live lên (thư mục tokens/). Nhiều nhóm có thể dùng chung 1 token."),
    ]],
    ["Tiêu đề & mô tả", [
        F("title_template", "Mẫu tiêu đề", hint="Biến: {date} {time} {name} {user} {hashtag}"),
        F("description", "Mô tả live", "text", rows=4,
          hint="Để trống = dùng mô tả mặc định ở tab Cài đặt. Dùng được các biến như tiêu đề."),
        F("category_id", "Danh mục video", "select", _inh("Dùng mặc định", CAT)),
    ]],
    ["Stream key YouTube", [
        F("stream_name", "Tên stream key", hint="Của phiên chính. Để trống = dùng Tên nhóm."),
        F("stream_resolution", "Độ phân giải key mới", "select", _inh("Dùng mặc định", RES), hint="Chỉ áp dụng khi TẠO MỚI stream key."),
        F("stream_framerate", "FPS key mới", "select", _inh("Dùng mặc định", FPS),
          hint="Hai mục này phải cùng “Tự động” hoặc cùng thủ công, lệch thì app tự đưa về Tự động."),
    ]],
    ["Lệnh stream (để trống = dùng lệnh chung)", [
        F("streamlink_cmd", "Lệnh streamlink", "text", rows=3, hint="Để trống = dùng lệnh chung ở tab Cài đặt. " + VARS_HELP),
        F("ffmpeg_cmd", "Lệnh ffmpeg", "text", rows=3,
          hint="Để trống = dùng lệnh chung. Phải có {key}. Hai lệnh được tự nối bằng dấu |. Đổi xong, nhóm đang live cần “Kill & áp dụng”."),
    ]],
    ["Plugin streamlink riêng của nhóm (tuỳ chọn)", [
        F("live_plugin_dir", "Thư mục plugin LIVE", "combo", [],
          hint="Đường dẫn trên VPS. Plugin dùng khi lấy luồng đẩy lên YouTube ({plugin_dir}). Trống = dùng thư mục chung. "
               "Đổi xong, nhóm đang live cần “Kill & áp dụng”. Gợi ý: thư mục chung + các thư mục con trong plugins/."),
    ]],
    ["Hẹn giờ bật/tắt theo dõi nhóm", [
        F("schedule_on", "Bật hẹn giờ", "switch",
          hint="Tới giờ bật: tự chạy nhóm; tới giờ tắt: tự dừng theo dõi (theo giờ của máy chạy app). Chỉ tác động đúng lúc tới mốc giờ, "
               "giữa 2 mốc vẫn bật/tắt tay được. Nhóm đang bị tắt ở “Bật nhóm này” sẽ không được tự chạy."),
        F("schedule_days", "Ngày áp dụng", "select", [[v, l] for l, v in core.DAY_OPTS]),
        F("schedule_start", "Giờ bật (HH:MM)", hint="Ví dụ 08:00."),
        F("schedule_end", "Giờ tắt (HH:MM)", hint="Nhỏ hơn giờ bật = qua đêm (vd 20:00 → 02:00, ngày áp dụng tính theo ngày bắt đầu)."),
        F("schedule_end_mode", "Khi hết giờ mà đang live", "select", [[v, l] for l, v in core.END_MODE_OPTS],
          hint="Chờ live xong = đợi TikTok hết live rồi mới tắt giám sát (không cắt live). Tắt ngay = kill stream & kết thúc live trên YouTube."),
    ]],
    ["Chuyển phiên live YouTube (né giới hạn 12 giờ)", [
        F("rollover_on", "Bật chuyển phiên", "switch",
          hint="Đủ thời gian bên dưới: app mở SẴN phiên mới trên stream key dự phòng (ffmpeg đẩy tín hiệu cho key này từ đầu), tự bấm Start, "
               "và CHỈ KHI phiên mới live thành công mới kết thúc phiên cũ. Không tắt streamlink/ffmpeg nên không mất đoạn nào. "
               "Băng thông upload gấp đôi (đẩy 2 key cùng lúc). Bật/tắt khi đang live cần “Kill & áp dụng”."),
        F("rollover_after", "Chuyển phiên sau (HH:MM:SS)",
          hint="Mặc định 11:45:00. Cho phép 00:05:00 – 11:55:00 (YouTube giới hạn 12 giờ/phiên). Muốn thử nhanh có thể đặt 00:10:00."),
    ]],
    ["Quay video về máy (ổ cứng local)", [
        F("record_dir", "Thư mục lưu", hint="Đường dẫn trên máy chạy app. Trống = recordings\\<tên nhóm> cạnh file exe."),
        F("record_format", "Định dạng", "select", [["default", "Theo Cài đặt chung"]] + REC_FMT),
        F("record_segment", "Chia file mỗi (phút)", hint="0 = 1 file cho cả phiên live. Ví dụ 60 = cắt mỗi 60 phút."),
    ]],
    ["Quyền riêng tư", [
        F("privacy_on_create", "Khi tạo live", "select", _inh("Dùng mặc định", PRIV_C)),
        F("privacy_on_end", "Khi hết live", "select", _inh("Dùng mặc định", PRIV_E)),
    ]],
    ["Thumbnail & playlist", [
        F("thumbnail", "Ảnh thumbnail", "file", files="thumb",
          hint="Trống = tự tìm theo tên nhóm trong thư mục thumbnail. Chọn ảnh có sẵn hoặc bấm “Tải lên”."),
        F("add_to_playlist", "Thêm vào playlist", "switch"),
        F("playlist_id", "Playlist ID", hint="Trống = tự tìm / tự tạo playlist trùng tên nhóm."),
    ]],
]

TARGET_SCHEMA = [
    F("token_file", "File token", "file", files="token", hint="Trống = cùng kênh phiên chính (khi đó PHẢI đặt tên stream key khác)."),
    F("stream_name", "Tên stream key", hint="Trống = Tên nhóm."),
    F("title_template", "Mẫu tiêu đề", hint="Trống = dùng mẫu tiêu đề của nhóm. Biến: {date} {time} {name} {user} {hashtag}"),
    F("description", "Mô tả live", "text", rows=3, hint="Trống = dùng mô tả của nhóm."),
    F("category_id", "Danh mục video", "select", _inh("Theo nhóm", CAT)),
    F("privacy_on_create", "Công khai khi tạo live", "select", _inh("Theo nhóm", PRIV_C)),
    F("privacy_on_end", "Công khai khi hết live", "select", _inh("Theo nhóm", PRIV_E)),
    F("stream_resolution", "Độ phân giải key mới", "select", _inh("Theo nhóm", RES), hint="Chỉ áp dụng khi TẠO MỚI stream key trên kênh này."),
    F("stream_framerate", "FPS key mới", "select", _inh("Theo nhóm", FPS)),
    F("thumbnail", "Ảnh thumbnail", "file", files="thumb", hint="Trống = dùng thumbnail của nhóm."),
    F("playlist_id", "Playlist ID", hint="Trống = tự tìm / tự tạo playlist trùng tên nhóm trên kênh này."),
]

APPEAR = [["dark", "Tối"], ["light", "Sáng"], ["system", "Theo hệ thống"]]
WM_CORNERS = [["br", "Góc phải dưới"], ["bl", "Góc trái dưới"], ["tr", "Góc phải trên"], ["tl", "Góc trái trên"]]
WM_PRESETS = [["ultrafast", "ultrafast (nhẹ CPU nhất)"], ["superfast", "superfast"],
              ["veryfast", "veryfast (nét hơn)"]]
WEB_HOSTS = [["0.0.0.0", "Mọi địa chỉ (0.0.0.0)"], ["127.0.0.1", "Chỉ trên máy này (127.0.0.1)"]]

SETTINGS_SCHEMA = [
    ["Thư mục & đường dẫn (trên VPS)", [
        F("thumbnail_dir", "Thư mục thumbnail", hint="Ảnh đặt theo tên nhóm, ví dụ “Nhóm 1.jpg”. Đường dẫn tương đối tính từ thư mục chứa file exe."),
        F("live_plugin_dir", "Thư mục plugin LIVE", hint="Không bắt buộc — để trống nếu không dùng plugin (app sẽ không thêm --plugin-dir). Plugin streamlink dùng khi lấy luồng để đẩy lên YouTube."),
        F("streamlink_path", "streamlink", hint="Để nguyên “streamlink” nếu đã có trong PATH hoặc đặt cạnh exe (thư mục streamlink\\bin)."),
        F("ffmpeg_path", "ffmpeg", hint="Để nguyên “ffmpeg” nếu đã có trong PATH hoặc đặt cạnh exe (thư mục bin)."),
        F("state_file", "File trạng thái", hint="Lưu broadcast/PID đang live để tự nối lại khi mở lại app."),
    ]],
    ["Mặc định cho các nhóm", [
        F("default_privacy_on_create", "Riêng tư khi tạo live", "select", PRIV_C),
        F("default_privacy_on_end", "Riêng tư khi hết live", "select", PRIV_E),
        F("default_quality", "Chất lượng (streamlink)", "combo", QUAL),
        F("default_record_format", "Định dạng quay file mặc định", "select", REC_FMT,
          hint="Nhóm để “Theo Cài đặt chung” sẽ quay theo định dạng này."),
        F("default_resolution", "Độ phân giải key mới", "select", RES),
        F("default_framerate", "FPS key mới", "select", FPS),
        F("default_category", "Danh mục video", "select", CAT),
        F("default_description", "Mô tả live mặc định", "text", rows=3,
          hint="Biến: {date} {time} {name} {user} {hashtag}. Cũng dùng làm mô tả khi tạo playlist mới."),
        F("date_format", "Định dạng ngày {date}", hint="Theo strftime: %d/%m/%Y → 26/11/2026 ; %Y-%m-%d → 2026-11-26"),
    ]],
    ["Thời gian & vòng lặp", [
        F("poll_interval", "Chu kỳ check TikTok (giây)", "int", hint="Khoảng chờ giữa 2 lần dò khi đang offline."),
        F("poll_jitter", "Ngẫu nhiên thêm tối đa (giây)", "int", hint="Cộng ngẫu nhiên 0..N giây để các nhóm không dò cùng lúc."),
        F("stagger_delay", "Giãn cách khởi động nhóm (giây)", "int", hint="Chỉ áp dụng khi bấm “Chạy tất cả”."),
        F("retry_interval", "Giãn cách retry khi stream rớt (giây)", "int"),
        F("retry_count", "Số lần retry khi stream rớt", "int", hint="Hết số lần mà TikTok vẫn offline → end broadcast."),
    ]],
    ["Streaming nâng cao", [
        F("show_cmd", "Hiện cửa sổ CMD khi stream", "switch", hint="Tắt = chạy ngầm hoàn toàn."),
        F("rtmp_url", "RTMP ingest URL", hint="Stream key được tự nối vào cuối."),
        F("max_thumbnail_mb", "Dung lượng thumbnail tối đa (MB)", hint="Ảnh lớn hơn sẽ được nén tự động."),
        F("streamlink_cmd", "Lệnh streamlink (chung)", "text", rows=3,
          hint="Áp dụng cho mọi nhóm, nhóm có thể đặt lệnh riêng. " + VARS_HELP),
        F("ffmpeg_cmd", "Lệnh ffmpeg (chung)", "text", rows=4,
          hint="Phải có {key}. Hai lệnh được tự nối bằng dấu |, đừng gõ dấu | vào."),
    ]],
    ["Watermark logo khi stream", [
        F("watermark_enabled", "Bật watermark", "switch",
          hint="Chèn logo vào video đẩy lên YouTube. Phải mã hoá lại video nên tốn CPU hơn copy."),
        F("watermark_path", "File logo (PNG)", "file", files="wm",
          hint="Tải file PNG lên rồi chọn ở đây. Nên là PNG nền trong suốt."),
        F("watermark_width", "Rộng logo (px)", "int", hint="Video 1440p: 200–260 là vừa mắt."),
        F("watermark_margin", "Cách mép (px)", "int", hint="Khoảng trống từ logo tới mép video."),
        F("watermark_corner", "Góc đặt logo", "select", WM_CORNERS),
        F("watermark_preset", "Preset x264", "select", WM_PRESETS,
          hint="ultrafast = nhẹ CPU nhất. veryfast nét hơn nhưng tốn CPU hơn."),
        F("watermark_bitrate", "Bitrate video (kbps)", "int",
          hint="Preset càng nhẹ thì nên để bitrate càng cao để hình đỡ vỡ."),
    ]],
    ["Điều khiển từ xa qua Web", [
        F("web_host", "Địa chỉ lắng nghe", "select", WEB_HOSTS, hint="Đổi xong web tự khởi động lại, bạn cần đăng nhập lại. Bật/tắt web chỉ làm được trên app desktop."),
        F("web_port", "Cổng (port)", "int", hint="Đổi cổng thì phải vào lại bằng cổng mới."),
        F("web_password", "Mật khẩu web", hint="Đổi xong web tự khởi động lại, đăng nhập lại bằng mật khẩu mới."),
    ]],
    ["Ứng dụng", [
        F("appearance", "Giao diện app desktop", "select", APPEAR),
        F("auto_start", "Tự chạy tất cả khi mở app", "switch", hint="Hợp để đặt app vào Startup của Windows."),
        F("auto_update_tools", "Tự tải ffmpeg + streamlink mới nhất", "switch", hint="Mỗi lần mở app (và mỗi 24 giờ) tải ffmpeg + streamlink bản mới nhất vào bin/ và streamlink/ cạnh app. Live đang chạy không bị ngắt."),
    ]],
]
INT_MIN = {"poll_interval": 1, "poll_jitter": 0, "stagger_delay": 0, "retry_interval": 1, "retry_count": 1,
           "web_port": 1,
           "watermark_width": 1, "watermark_margin": 0, "watermark_bitrate": 200}
SETTINGS_KEYS = [f["k"] for _, fs in SETTINGS_SCHEMA for f in fs]
WEB_KEYS = ("web_host", "web_port", "web_password")

GROUP_KEYS = [f["k"] for _, fs in GROUP_SCHEMA for f in fs]
BOOL_KEYS = {"enabled", "add_to_playlist", "schedule_on", "rollover_on"}
SENTINEL = {"category_id", "quality", "stream_resolution", "stream_framerate", "privacy_on_create", "privacy_on_end"}
SELECT_VALUES = {}
for _, _fs in GROUP_SCHEMA:
    for _f in _fs:
        if _f["type"] == "select":
            SELECT_VALUES[_f["k"]] = {o[0] for o in _f["opts"]}
TARGET_SELECT = {f["k"]: {o[0] for o in f["opts"]} for f in TARGET_SCHEMA if f["type"] == "select"}

USER_RE = re.compile(r"^[A-Za-z0-9_.\-]+$")
NAME_BAD = set('\\/:*?"<>|\r\n\t')       # ký tự không hợp lệ trong tên file (tên nhóm dùng để tìm thumbnail)
UPLOAD_EXT = {"token": (".json",), "cookies": (".txt",), "thumb": (".jpg", ".jpeg", ".png", ".webp"),
              "wm": (".png",)}
UPLOAD_MAX = {"token": 2 * 1024 * 1024, "cookies": 2 * 1024 * 1024, "thumb": 20 * 1024 * 1024,
             "wm": 20 * 1024 * 1024}
FILE_NAME_RE = re.compile(r"^[\w][\w .\-()]{0,90}$")


def _norm(p):
    return (p or "").strip().replace("\\", "/").lower()


# ============================================================
# NGHIỆP VỤ
# ============================================================
REC_EXT = (".mp4", ".mkv", ".ts", ".flv", ".mov", ".webm")
REC_MIME = {".mp4": "video/mp4", ".mkv": "video/x-matroska", ".ts": "video/mp2t", ".flv": "video/x-flv",
            ".mov": "video/quicktime", ".webm": "video/webm"}


class Api:
    def __init__(self, engine, on_change=None, on_settings=None, on_web_change=None, restart_app=None):
        self.restart_app = restart_app          # hàm khởi động lại cả app (host cung cấp); None = không tự làm được
        self.upd = {"phase": "idle", "msg": "", "done": 0, "total": 0, "info": None}
        self.eng = engine
        self.cfg = engine.cfg
        self.on_change = on_change or (lambda: None)
        self.on_settings = on_settings or (lambda: None)
        self.on_web_change = on_web_change or (lambda: None)

    # ---- bản quay (xem / tải / xoá trên web) ----
    def _rec_dir_of(self, g):
        """Thư mục quay của nhóm (kể cả nhóm hiện không bật quay nhưng đã từng quay vào thư mục mặc định)."""
        d = core.record_dir(g)
        if not d:
            d = os.path.join(core.app_dir(), core.REC_DIR, core._safe_filename(g.get("name")))
        return d if os.path.isdir(d) else None

    def recordings(self):
        out, total, now = [], 0, time.time()
        for g in core.ordered_groups(self.cfg):
            d = self._rec_dir_of(g)
            if not d:
                continue
            run = self.eng.is_running(g["id"])
            files = []
            try:
                for n in os.listdir(d):
                    fp = os.path.join(d, n)
                    if os.path.splitext(n)[1].lower() not in REC_EXT or not os.path.isfile(fp):
                        continue
                    stt = os.stat(fp)
                    total += stt.st_size
                    files.append({"name": n, "size": stt.st_size, "mtime": int(stt.st_mtime),
                                  "live": bool(run and now - stt.st_mtime < 30)})
            except OSError:
                continue
            files.sort(key=lambda f: f["mtime"], reverse=True)
            out.append({"id": g["id"], "name": g["name"], "dir": d, "files": files})
        free = None
        try:
            free = shutil.disk_usage(os.path.join(core.app_dir(), core.REC_DIR) if os.path.isdir(os.path.join(core.app_dir(), core.REC_DIR)) else core.app_dir()).free
        except OSError:
            pass
        return {"groups": out, "total": total, "free": free}

    def rec_path(self, gid, name):
        """Đường dẫn file quay an toàn (chỉ nằm trong thư mục quay của nhóm), hoặc None."""
        g = self.group(gid)
        if not g or not name or name != os.path.basename(name) or os.path.splitext(name)[1].lower() not in REC_EXT:
            return None
        d = self._rec_dir_of(g)
        if not d:
            return None
        fp = os.path.realpath(os.path.join(d, name))
        if os.path.dirname(fp) != os.path.realpath(d) or not os.path.isfile(fp):
            return None
        return fp

    def rec_delete(self, gid, name):
        fp = self.rec_path(gid, name)
        if not fp:
            return {"errors": ["Không tìm thấy file."]}
        if self.eng.is_running(gid) and time.time() - os.path.getmtime(fp) < 30:
            return {"errors": ["File đang được ghi, dừng nhóm rồi hãy xoá."]}
        try:
            os.remove(fp)
        except OSError as e:
            return {"errors": [f"Không xoá được: {e}"]}
        return {"ok": True}

    # ---- sao lưu / khôi phục ----
    def backup_info(self):
        return {"parts": [[k, v, ngdep_backup.available().get(k, 0)] for k, v in ngdep_backup.PARTS.items()],
                "can_restart": self.restart_app is not None}

    def backup_import(self, raw, parts):
        import io
        try:
            bio = io.BytesIO(raw)
            info = ngdep_backup.inspect(bio)
            bio.seek(0)
            res = ngdep_backup.import_zip(bio, parts or None)
        except (ValueError, OSError, KeyError) as e:
            return {"errors": [str(e)]}
        core.log("WEB", "Đã nhập sao lưu: " + ", ".join(f"{k} ({n})" for k, n in res.items()), "ok")
        if self.restart_app:
            threading.Timer(1.2, self.restart_app).start()
        return {"ok": True, "result": res, "info": info, "restart": self.restart_app is not None}

    # ---- cập nhật qua web (Linux bản đóng gói) ----
    def update_check(self):
        try:
            info = ngdep_update.git_check() if ngdep_update.git_root() else ngdep_update.check()
        except Exception as e:
            return {"errors": ["Không kiểm tra được: " + str(e)[:160]]}
        self.upd["info"] = info
        return {"current": info["current"], "latest": info["latest"], "tag": info["tag"], "newer": info["newer"],
                "dev": info["dev"], "notes": info["notes"][:600], "git": bool(info.get("git")),
                "can_apply": (ngdep_update.can_web_update() or bool(info.get("git"))) and self.restart_app is not None}

    def update_apply(self):
        info = self.upd.get("info")
        if not (info and info["newer"]):
            return {"errors": ["Chưa có bản mới, hãy kiểm tra cập nhật trước."]}
        if not (ngdep_update.can_web_update() or info.get("git")) or self.restart_app is None:
            return {"errors": ["Bản đang chạy không tự cập nhật được (chạy từ mã nguồn thì dùng git pull)."]}
        if self.upd["phase"] == "downloading":
            return {"ok": True}
        self.upd.update(phase="downloading", msg="Đang tải…", done=0, total=info["size"])

        def work():
            try:
                if info.get("git"):
                    self.upd.update(phase="installing", msg="Đang chạy git pull…")
                    ngdep_update.git_apply()
                else:
                    dest = os.path.join(core.app_dir(), "NekoRecord-update.tar.gz")
                    ngdep_update.download(info["url"], dest, lambda d, t: self.upd.update(done=d, total=t or self.upd["total"]))
                    self.upd.update(phase="installing", msg="Đang cài bản mới…")
                    ngdep_update.linux_apply(dest)
                core.log("WEB", f"Đã cập nhật lên {info['tag']} — khởi động lại", "ok")
                self.upd.update(phase="restarting", msg="Đang khởi động lại…")
                time.sleep(1.0)
                self.restart_app()
            except Exception as e:
                self.upd.update(phase="error", msg=str(e)[:200])
        threading.Thread(target=work, daemon=True).start()
        return {"ok": True}

    def update_status(self):
        u = self.upd
        return {"phase": u["phase"], "msg": u["msg"], "done": u["done"], "total": u["total"]}

    def changed(self):
        core.save_config(self.cfg)
        try:
            self.on_change()
        except Exception:
            pass

    def group(self, gid):
        return self.eng.group(gid)

    # ---- danh sách file (token / cookies / thumbnail) ----
    def file_options(self, kind):
        S = self.cfg["settings"]
        if kind == "token":
            return [list(x) for x in core.list_folder(core.TOKEN_DIR, UPLOAD_EXT["token"])]
        if kind == "cookies":
            return [list(x) for x in core.list_folder(core.COOKIE_DIR, UPLOAD_EXT["cookies"])]
        if kind == "wm":
            return [list(x) for x in core.list_folder(core.WM_DIR, UPLOAD_EXT["wm"])]
        if kind == "thumb":
            d = core.resolve_path(S.get("thumbnail_dir") or "")
            try:
                names = sorted(os.listdir(d), key=str.lower)
            except Exception:
                return []
            return [[os.path.join(S["thumbnail_dir"], n), n] for n in names
                    if n.lower().endswith(UPLOAD_EXT["thumb"]) and os.path.isfile(os.path.join(d, n))]
        return []

    def all_files(self):
        return {k: self.file_options(k) for k in ("token", "cookies", "thumb", "wm")}

    def file_canon(self, kind, new, old=""):
        """Giá trị file hợp lệ (đang dùng, rỗng, hoặc nằm trong danh sách thư mục) -> chuỗi chuẩn; ngược lại None."""
        new = (new or "").strip()
        if not new:
            return ""
        if _norm(new) == _norm(old):
            return (old or "").strip()
        for v, _ in self.file_options(kind):
            if _norm(v) == _norm(new):
                return v
        return None

    def show_file(self, kind, val):
        """Chuẩn hoá để ô chọn trên web khớp với danh sách (khác nhau dấu \\ hay /)."""
        val = (val or "").strip()
        for v, _ in self.file_options(kind):
            if _norm(v) == _norm(val):
                return v
        return val

    # ---- đọc ----
    def state(self):
        eng, snap = self.eng, self.eng.snapshot()
        groups, n_run, n_live = [], 0, 0
        for g in core.ordered_groups(self.cfg):          # nhóm đang bật lên trên
            s = snap.get(g["id"], {})
            st = s.get("state", core.STATE_STOPPED)
            run = eng.is_running(g["id"])
            n_run += run
            n_live += (run and st == core.STATE_LIVE)
            groups.append({
                "id": g["id"], "name": g["name"], "user": g["tiktok_username"], "enabled": g.get("enabled", True),
                "state": st, "msg": s.get("msg", ""), "bids": s.get("bids") or [], "since": s.get("since"),
                "running": run, "sessions": 1 + len(g.get("extra_targets") or []),
                "cookies": bool((g.get("cookies_file") or "").strip()),
                "plugins": bool((g.get("live_plugin_dir") or "").strip()),
                "rec": core.uses_record(g),
                "sched": core.schedule_label(g) if g.get("schedule_on") else "",
                "roll": (g.get("rollover_after") or "") if g.get("rollover_on") else "",
                "roll_at": s.get("roll_at") if (run and st == core.STATE_LIVE) else None,
            })
        sysinfo = None
        try:
            st = ngdep_sys.stats(os.path.join(core.app_dir(), core.REC_DIR))
            sysinfo = {"ok": st.get("ok", False), "config": ngdep_sys.line_config(st), "usage": ngdep_sys.line_usage(st),
                       "cpu": st.get("cpu"), "ram_pct": st.get("ram_pct"), "app_cpu": st.get("app_cpu"),
                       "app_ram": st.get("app_ram"), "tools_cpu": st.get("tools_cpu"), "tools_ram": st.get("tools_ram"),
                       "tools_n": st.get("tools_n"), "ram_used": st.get("ram_used"), "ram_total": st.get("ram_total"),
                       "disk_free": st.get("disk_free"), "info": st.get("info"),
                       "gauges": ngdep_sys.gauges(st), "disk": ngdep_sys.line_disk(st)}
        except Exception:
            pass
        return {"groups": groups, "run": n_run, "live": n_live, "now": time.time(), "sys": sysinfo, "tools": ngdep_tools.progress()}

    def plugin_dir_options(self):
        """Gợi ý cho ô thư mục plugin riêng: thư mục chung đang cài đặt + các thư mục con trong <app>/plugins."""
        S, out = self.cfg["settings"], []
        v = str(S.get("live_plugin_dir") or "").strip()
        if v:
            out.append([v, v])
        base = os.path.join(core.app_dir(), "plugins")
        try:
            for n in sorted(os.listdir(base), key=str.lower)[:40]:
                full = os.path.join(base, n)
                if os.path.isdir(full) and full not in [o[0] for o in out]:
                    out.append([full, full])
        except Exception:
            pass
        return out

    def schema(self):
        group = copy.deepcopy(GROUP_SCHEMA)
        opts = self.plugin_dir_options()
        for _, fs in group:
            for f in fs:
                if f["k"] == "live_plugin_dir":
                    f["opts"] = opts
        return {"group": group, "target": TARGET_SCHEMA, "settings": SETTINGS_SCHEMA, "files": self.all_files(),
                "about": {"name": core.DEV_INFO["name"], "links": core.DEV_INFO["links"], "version": core.APP_VERSION}}

    def group_data(self, gid):
        g = self.group(gid)
        if g is None:
            return None
        S = self.cfg["settings"]
        d = {k: g.get(k, "") for k in GROUP_KEYS}
        for k in SENTINEL:
            if not d[k]:
                d[k] = "default"
        for k, kind in (("token_file", "token"), ("cookies_file", "cookies"), ("thumbnail", "thumb")):
            d[k] = self.show_file(kind, d[k])
        targets = core.clean_targets(g.get("extra_targets"))
        for t in targets:
            t["token_file"] = self.show_file("token", t["token_file"])
            t["thumbnail"] = self.show_file("thumb", t["thumbnail"])
        return {"id": gid, "data": d, "targets": targets, "running": self.eng.is_running(gid),
                "global_cmds": {"streamlink_cmd": S.get("streamlink_cmd") or core.DEFAULT_SL,
                                "ffmpeg_cmd": S.get("ffmpeg_cmd") or core.DEFAULT_FF}}

    def logs(self, after, tag):
        with core._log_lock:
            ring = list(core.LOG_RING)
            last = core._log_seq[0]
        items = [list(e) for e in ring if e[0] > after and (not tag or e[2] == tag)]
        return {"items": items[-400:], "last": last}

    def logs_text(self, tag):
        with core._log_lock:
            ring = list(core.LOG_RING)
        return "".join(f"[{e[1]}] [{e[2]}] {e[3]}\n" for e in ring if not tag or e[2] == tag)

    def proc_logs(self, gid, after_sl, after_ff):
        """Log streamlink + ffmpeg của 1 nhóm (mỗi loại giữ tối đa 100 dòng). after_* = seq đã nhận."""
        g = self.group(gid)
        if g is None:
            return {"errors": ["Không tìm thấy nhóm."]}
        out = {}
        for k, a in (("streamlink", after_sl), ("ffmpeg", after_ff)):
            r = self.eng.proc_log(gid, k, a)
            if a > r["last"]:                       # app đã khởi động lại (seq về 0) -> nạp lại từ đầu
                r = self.eng.proc_log(gid, k, 0)
                r["reset"] = True
            out[k] = r
        out.update({"running": self.eng.is_running(gid), "state": self.eng.state_of(gid), "name": g["name"],
                    "show_cmd": bool(self.cfg["settings"].get("show_cmd"))})
        return out

    def proc_logs_text(self, gid, kind):
        if self.group(gid) is None:
            return ""
        kinds = [kind] if kind in core.PROC_KINDS else list(core.PROC_KINDS)
        return "".join(f"===== {k} =====\n{self.eng.proc_log_text(gid, k)}\n" for k in kinds)

    def settings_data(self, defaults=False):
        S = core.DEFAULT_SETTINGS if defaults else self.cfg["settings"]
        out = {k: S.get(k, "") for k in SETTINGS_KEYS}
        if defaults:                        # không đụng cấu hình web khi “Khôi phục mặc định”
            for k in WEB_KEYS:
                out[k] = self.cfg["settings"].get(k, "")
        out["max_thumbnail_mb"] = str(out.get("max_thumbnail_mb", ""))
        out["streamlink_cmd"] = out.get("streamlink_cmd") or core.DEFAULT_SL
        out["ffmpeg_cmd"] = out.get("ffmpeg_cmd") or core.DEFAULT_FF
        return out

    # ---- xem trước ----
    def _group_from_form(self, data):
        S = self.cfg["settings"]
        d = {}
        for k in GROUP_KEYS:
            v = data.get(k, "")
            d[k] = bool(v) if k in BOOL_KEYS else ("" if v is None else str(v).strip())
        c = core.make_group(**d)
        c["tiktok_username"] = core.parse_username(c["tiktok_username"]) or "username"
        if c["quality"] in ("", "default"):
            c["quality"] = S["default_quality"]
        return c

    def preview_group(self, data):
        S = self.cfg["settings"]
        c = self._group_from_form(data)
        try:
            cmd = core.build_stream_command(c, S, "STREAM_KEY")
        except Exception as e:
            cmd = f"(lệnh không hợp lệ: {e})"
        try:
            t = core.render_template(c["title_template"], c["name"], c["tiktok_username"], S["date_format"])
        except Exception:
            t = "(mẫu không hợp lệ)"
        return {"cmd": cmd, "title": t[:100], "len": len(t)}

    def preview_settings(self, data):
        S = dict(self.cfg["settings"])
        try:
            for k in ("streamlink_cmd", "ffmpeg_cmd", "streamlink_path", "ffmpeg_path", "rtmp_url",
                      "live_plugin_dir", "default_quality", "watermark_path",
                      "watermark_corner", "watermark_preset"):
                if k in data:
                    S[k] = str(data[k] or "").strip()
            for k in ("watermark_enabled", "watermark_width", "watermark_margin", "watermark_bitrate"):
                if k in data:
                    S[k] = data[k]
            g = core.make_group(name="NHOM MAU", tiktok_username="username", quality=S.get("default_quality", "best"))
            return {"cmd": core.build_stream_command(g, S, "STREAM_KEY")}
        except Exception as e:
            return {"cmd": f"(lệnh không hợp lệ: {e})"}

    # ---- upload file ----
    def upload(self, kind, name, data, overwrite):
        if kind not in UPLOAD_EXT:
            return {"errors": ["Loại file không hợp lệ."]}
        name = os.path.basename((name or "").replace("\\", "/")).strip()
        if not FILE_NAME_RE.match(name) or ".." in name:
            return {"errors": ["Tên file không hợp lệ (chỉ chữ, số, khoảng trắng, . _ - ( ))."]}
        if not name.lower().endswith(UPLOAD_EXT[kind]):
            return {"errors": ["Sai định dạng — cần: " + ", ".join(UPLOAD_EXT[kind])]}
        if not data:
            return {"errors": ["File rỗng."]}
        if len(data) > UPLOAD_MAX[kind]:
            return {"errors": [f"File quá lớn (tối đa {UPLOAD_MAX[kind] // 1048576} MB)."]}
        if kind == "token":
            try:
                if not isinstance(json.loads(data.decode("utf-8-sig")), dict):
                    raise ValueError
            except Exception:
                return {"errors": ["Không phải file token JSON hợp lệ."]}
        S = self.cfg["settings"]
        if kind == "token":
            folder, value = os.path.join(core.app_dir(), core.TOKEN_DIR), f"{core.TOKEN_DIR}/{name}"
        elif kind == "cookies":
            folder, value = os.path.join(core.app_dir(), core.COOKIE_DIR), f"{core.COOKIE_DIR}/{name}"
        elif kind == "wm":
            folder, value = os.path.join(core.app_dir(), core.WM_DIR), f"{core.WM_DIR}/{name}"
        else:
            folder, value = core.resolve_path(S["thumbnail_dir"]), os.path.join(S["thumbnail_dir"], name)
        try:
            os.makedirs(folder, exist_ok=True)
            dst = os.path.join(folder, name)
            if os.path.exists(dst) and not overwrite:
                return {"exists": True, "errors": [f"“{name}” đã có trong thư mục."]}
            tmp = dst + ".upload"
            with open(tmp, "wb") as f:
                f.write(data)
            os.replace(tmp, dst)
        except Exception as e:
            return {"errors": [f"Không lưu được file: {e}"]}
        core.log("WEB", f"Đã tải lên {kind}: {name}", "ok")
        return {"ok": True, "value": value}

    # ---- ghi nhóm ----
    def save_group(self, gid, data, targets_in):
        g = self.group(gid)
        if g is None:
            return {"errors": ["Không tìm thấy nhóm."]}
        errs, d = [], {}
        for key in GROUP_KEYS:
            v = data.get(key, g.get(key))
            if key in BOOL_KEYS:
                d[key] = bool(v)
                continue
            v = "" if v is None else str(v).strip()
            if v == "" and key in SENTINEL:
                v = "default"
            d[key] = v
        d["tiktok_username"] = core.parse_username(d["tiktok_username"])
        if not d["name"]:
            errs.append("Tên nhóm không được trống.")
        elif any(c in NAME_BAD for c in d["name"]):
            errs.append("Tên nhóm không được chứa các ký tự: \\ / : * ? \" < > |")
        if not d["tiktok_username"]:
            errs.append("TikTok username không được trống.")
        elif not USER_RE.match(d["tiktok_username"]):
            errs.append("TikTok username chỉ gồm chữ, số, dấu chấm, gạch dưới, gạch ngang.")
        if d["mode"] != "record" and not d["token_file"]:
            errs.append("Chưa chọn file token (nhóm có live YouTube cần tài khoản YouTube).")
        if d["ffmpeg_cmd"] and "{key}" not in d["ffmpeg_cmd"]:
            errs.append("Lệnh ffmpeg phải có {key} (stream key).")
        if "|" in d["streamlink_cmd"] or "|" in d["ffmpeg_cmd"]:
            errs.append("Không gõ dấu | — app tự nối lệnh streamlink với lệnh ffmpeg.")
        for key, vals in SELECT_VALUES.items():
            if d[key] not in vals:
                errs.append(f"Giá trị không hợp lệ ở “{key}”.")
        errs.extend(core.validate_group_times(d))
        if d["live_plugin_dir"] and (core.has_cmd_unsafe(d["live_plugin_dir"])
                                     or not os.path.isdir(core.resolve_path(d["live_plugin_dir"]))):
            errs.append(f"Thư mục plugin LIVE riêng không tồn tại trên máy chạy app (hoặc có ký tự & | < > ^ % \"): {d['live_plugin_dir']}")
        for key, kind in (("token_file", "token"), ("cookies_file", "cookies"), ("thumbnail", "thumb")):
            canon = self.file_canon(kind, d[key], g.get(key))
            if canon is None:
                errs.append(f"File “{d[key]}” không có trong danh sách — hãy chọn từ danh sách hoặc tải lên.")
            else:
                d[key] = canon
        for o in self.cfg["groups"]:
            if o is not g and d["name"] and o["name"].lower() == d["name"].lower():
                errs.append(f"Tên nhóm trùng với “{o['name']}”.")

        old_t = {t["id"]: t for t in core.clean_targets(g.get("extra_targets"))}
        targets = core.clean_targets(targets_in if isinstance(targets_in, list) else [])
        main_stream = d["stream_name"] or d["name"]
        ap = lambda p: os.path.normcase(os.path.abspath(core.resolve_path(p))) if p else ""
        seen = {(ap(d["token_file"]), main_stream.lower()): 1}
        for i, t in enumerate(targets, start=2):
            ot = old_t.get(t["id"], {})
            for key, vals in TARGET_SELECT.items():
                if t[key] not in vals:
                    errs.append(f"Phiên {i}: giá trị không hợp lệ ở “{key}”.")
            for key, kind in (("token_file", "token"), ("thumbnail", "thumb")):
                canon = self.file_canon(kind, t[key], ot.get(key))
                if canon is None:
                    errs.append(f"Phiên {i}: file “{t[key]}” không có trong danh sách.")
                else:
                    t[key] = canon
            if "|" in t["token_file"] or "|" in t["stream_name"]:
                errs.append(f"Phiên {i}: không dùng dấu | trong token / tên stream key.")
            if not t["token_file"] and not t["stream_name"]:
                errs.append(f"Phiên {i}: cần chọn token kênh khác hoặc đặt tên stream key khác.")
                continue
            tok = t["token_file"] or d["token_file"]
            sn = t["stream_name"] or d["name"]
            k = (ap(tok), sn.lower())
            if k in seen:
                errs.append(f"Phiên {i} trùng một phiên khác (cùng token và cùng tên stream key “{sn}”).")
            seen[k] = 1
        if errs:
            return {"errors": errs}
        key_changed = (any(g.get(k) != d[k] for k in ("name", "tiktok_username", "cookies_file", "token_file",
                                                    "stream_name", "streamlink_cmd", "ffmpeg_cmd", "live_plugin_dir", "rollover_on",
                                                    "mode", "record_dir", "record_format", "record_segment"))
                       or core.clean_targets(g.get("extra_targets")) != targets)
        g.update(d)
        g["extra_targets"] = targets
        self.changed()
        return {"ok": True, "key_changed": key_changed and self.eng.is_running(gid)}

    def move_group(self, gid, delta):
        if self.group(gid) is None:
            return {"errors": ["Không tìm thấy nhóm."]}
        if core.move_group(self.cfg, gid, int(delta)):
            self.changed()
        return {"ok": True}

    def set_enabled(self, gid, on):
        g = self.group(gid)
        if g is None:
            return {"errors": ["Không tìm thấy nhóm."]}
        g["enabled"] = bool(on)
        self.changed()
        return {"ok": True}

    def new_group(self):
        groups = self.cfg["groups"]
        base = groups[-1] if groups else {}
        g = core.make_group(name=f"NEW GROUP {len(groups) + 1}", token_file=base.get("token_file", ""),
                            title_template="《{date}》 {name}", quality="default")
        groups.append(g)
        self.changed()
        return {"ok": True, "id": g["id"]}

    def dup_group(self, gid):
        g = self.group(gid)
        if g is None:
            return {"errors": ["Không tìm thấy nhóm."]}
        c = copy.deepcopy(g)
        c["id"], c["name"] = core.new_id(), g["name"] + " (copy)"
        for t in c.get("extra_targets") or []:
            t["id"] = core.new_id()
        self.cfg["groups"].append(c)
        self.changed()
        return {"ok": True, "id": c["id"]}

    def del_group(self, gid):
        g = self.group(gid)
        if g is None:
            return {"errors": ["Không tìm thấy nhóm."]}
        if self.eng.is_running(gid):
            return {"errors": ["Nhóm đang chạy, hãy dừng trước khi xoá."]}
        self.cfg["groups"].remove(g)
        self.changed()
        return {"ok": True}

    # ---- điều khiển ----
    def action(self, op, gid, kill=False):
        """stop/stop_all với kill=True: tắt luôn stream VÀ kết thúc live trên YouTube.
        restart: chỉ kill luồng để áp dụng cấu hình, broadcast được giữ nguyên."""
        eng = self.eng
        if op == "start_all":
            threading.Thread(target=eng.start_all, daemon=True).start()
            return {"ok": True}
        if op == "stop_all":
            threading.Thread(target=eng.stop_all, args=(bool(kill),), daemon=True).start()
            return {"ok": True}
        g = self.group(gid)
        if g is None:
            return {"errors": ["Không tìm thấy nhóm."]}
        if op == "start":
            eng.start_group(gid)
        elif op == "stop":
            threading.Thread(target=eng.stop_group, args=(gid, bool(kill)), daemon=True).start()
        elif op == "restart":
            eng.restart_group(gid)
        else:
            return {"errors": ["Lệnh không hợp lệ."]}
        return {"ok": True}

    # ---- cài đặt (đủ như desktop) ----
    def save_settings(self, data):
        S, errs, new = self.cfg["settings"], [], {}
        for _, fs in SETTINGS_SCHEMA:
            for f in fs:
                k, v = f["k"], data.get(f["k"], S.get(f["k"]))
                if f["type"] == "switch":
                    new[k] = bool(v)
                    continue
                if k in INT_MIN:
                    try:
                        v = int(str(v).strip())
                        if v < INT_MIN[k] or (k == "web_port" and v > 65535):
                            raise ValueError
                    except Exception:
                        errs.append(f"“{f['label']}” phải là số nguyên ≥ {INT_MIN[k]}" + (" và ≤ 65535." if k == "web_port" else "."))
                        continue
                else:
                    v = "" if v is None else str(v).strip()
                    if f["type"] == "select" and v not in {o[0] for o in f["opts"]}:
                        errs.append(f"Giá trị không hợp lệ ở “{f['label']}”.")
                        continue
                new[k] = v
        if not errs:
            try:
                new["max_thumbnail_mb"] = float(str(new["max_thumbnail_mb"]).replace(",", "."))
            except Exception:
                errs.append("Dung lượng thumbnail phải là số.")
            for k in ("streamlink_path", "ffmpeg_path", "rtmp_url", "date_format", "web_password"):
                if not new.get(k):
                    errs.append(f"Mục “{k}” không được để trống.")
            new["streamlink_cmd"] = new.get("streamlink_cmd") or core.DEFAULT_SL
            new["ffmpeg_cmd"] = new.get("ffmpeg_cmd") or core.DEFAULT_FF
            if "{key}" not in new["ffmpeg_cmd"]:
                errs.append("Lệnh ffmpeg phải có {key} (stream key).")
            if "|" in new["streamlink_cmd"] or "|" in new["ffmpeg_cmd"]:
                errs.append("Không gõ dấu | — app tự nối lệnh streamlink với lệnh ffmpeg.")
            try:
                time.strftime(new.get("date_format", ""))
            except Exception:
                errs.append("Định dạng ngày không hợp lệ.")
        if errs:
            return {"errors": errs}
        web_changed = any(S.get(k) != new[k] for k in WEB_KEYS)
        S.update(new)
        core.save_config(self.cfg)
        try:
            self.on_settings()
        except Exception:
            pass
        if web_changed:
            self.on_web_change()
        return {"ok": True, "relogin": web_changed}

    # ---- kiểm tra nhanh ----
    def check_live(self, gid, username, cookies=None, plugin_dir=None):
        if gid:
            g = self.group(gid)
            if g is None:
                return {"errors": ["Không tìm thấy nhóm."]}
            username = g["tiktok_username"]
        username = core.parse_username(username)
        if not username or not USER_RE.match(username):
            return {"errors": ["TikTok username không hợp lệ."]}
        ok = core.check_tiktok_live(username)
        return {"live": bool(ok)}

    def check_token(self, path):
        path = (path or "").strip()
        if not path:
            return {"errors": ["Chưa chọn file token."]}
        known = {g.get("token_file") for g in self.cfg["groups"]}
        for g in self.cfg["groups"]:
            known.update(t.get("token_file") for t in (g.get("extra_targets") or []))
        if path not in known and self.file_canon("token", path) is None:
            return {"errors": ["File token không có trong danh sách."]}
        try:
            return {"channel": core.test_token(path)}
        except Exception as e:
            return {"errors": [str(e)[:200]]}


# ============================================================
# HTTP
# ============================================================
SESSION_TTL = 30 * 86400
MAX_BODY = 512 * 1024


def core_upload_limit(kind):
    return UPLOAD_MAX.get(kind, 0)


class Handler(BaseHTTPRequestHandler):
    server_version = "NekoRecord"
    sys_version = ""

    def log_message(self, *a):
        pass

    # ---- tiện ích ----
    @property
    def web(self):
        return self.server.web

    def _send(self, code, body, ctype="application/json; charset=utf-8", extra=None):
        if isinstance(body, str):
            body = body.encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("X-Frame-Options", "DENY")
        for k, v in (extra or []):
            self.send_header(k, v)
        self.end_headers()
        self.wfile.write(body)

    def _json(self, obj, code=200, extra=None):
        self._send(code, json.dumps(obj, ensure_ascii=False), extra=extra)

    def _cookie(self):
        for part in (self.headers.get("Cookie") or "").split(";"):
            k, _, v = part.strip().partition("=")
            if k == "nw_session":
                return v
        return ""

    def _secure(self):
        return (self.headers.get("X-Forwarded-Proto") or "").lower() == "https"

    def _body(self):
        try:
            n = int(self.headers.get("Content-Length") or 0)
        except ValueError:
            n = 0
        if n <= 0:
            return {}
        if n > MAX_BODY:
            raise ValueError("body too large")
        try:
            d = json.loads(self.rfile.read(n).decode("utf-8"))
            return d if isinstance(d, dict) else {}
        except Exception:
            return {}

    def _rec_file(self, q):
        """Phát / tải file quay. Có Range (tua được). remux=1: mkv/ts/flv -> mp4 phân mảnh qua ffmpeg để trình duyệt nào cũng phát được."""
        gid, name = (q.get("g") or [""])[0], (q.get("f") or [""])[0]
        fp = self.web.api.rec_path(gid, name)
        if not fp:
            return self._json({"error": "not found"}, 404)
        ext = os.path.splitext(fp)[1].lower()
        dl = (q.get("dl") or ["0"])[0] == "1"
        from urllib.parse import quote
        disp = ("attachment" if dl else "inline") + f"; filename*=UTF-8''{quote(name)}"
        try:
            if (q.get("remux") or ["0"])[0] == "1" and ext != ".mp4" and not dl:
                return self._rec_remux(fp)
            size = os.path.getsize(fp)
            a, b, code = 0, size - 1, 200
            m = re.match(r"bytes=(\d*)-(\d*)$", (self.headers.get("Range") or "").strip())
            if m and (m.group(1) or m.group(2)):
                if m.group(1):
                    a = int(m.group(1))
                    b = int(m.group(2)) if m.group(2) else size - 1
                else:                                   # bytes=-N : N byte cuối
                    a = max(0, size - int(m.group(2)))
                b = min(b, size - 1)
                if a > b or a >= size:
                    self.send_response(416)
                    self.send_header("Content-Range", f"bytes */{size}")
                    self.send_header("Content-Length", "0")
                    self.end_headers()
                    return
                code = 206
            self.send_response(code)
            self.send_header("Content-Type", REC_MIME.get(ext, "application/octet-stream"))
            self.send_header("Content-Length", str(b - a + 1))
            self.send_header("Accept-Ranges", "bytes")
            if code == 206:
                self.send_header("Content-Range", f"bytes {a}-{b}/{size}")
            self.send_header("Content-Disposition", disp)
            self.send_header("Cache-Control", "private, max-age=0")
            self.send_header("X-Content-Type-Options", "nosniff")
            self.end_headers()
            left = b - a + 1
            with open(fp, "rb") as f:
                f.seek(a)
                while left > 0:
                    chunk = f.read(min(262144, left))
                    if not chunk:
                        break
                    self.wfile.write(chunk)
                    left -= len(chunk)
        except (BrokenPipeError, ConnectionResetError, ConnectionAbortedError, TimeoutError):
            pass                                        # trình duyệt đóng / tua sang chỗ khác: bình thường

    def _rec_remux(self, fp):
        ff = core.tool_path(self.web.api.cfg["settings"], "ffmpeg_path", "ffmpeg")
        cmd = [ff, "-v", "error", "-i", fp, "-map", "0:v:0?", "-map", "0:a:0?", "-c", "copy",
               "-movflags", "frag_keyframe+empty_moov+default_base_moof", "-f", "mp4", "pipe:1"]
        try:
            pr = subprocess.Popen(cmd, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, stdin=subprocess.DEVNULL,
                                  creationflags=core.NO_WINDOW)
        except OSError:
            return self._json({"error": "ffmpeg"}, 500)
        try:
            self.send_response(200)
            self.send_header("Content-Type", "video/mp4")
            self.send_header("Cache-Control", "no-store")
            self.send_header("Connection", "close")
            self.end_headers()
            self.close_connection = True
            while True:
                chunk = pr.stdout.read(131072)
                if not chunk:
                    break
                self.wfile.write(chunk)
        except (BrokenPipeError, ConnectionResetError, ConnectionAbortedError, TimeoutError):
            pass
        finally:
            try:
                pr.kill()
            except OSError:
                pass
            pr.wait()

    # ---- định tuyến ----
    def do_GET(self):
        self._route("GET")

    def do_POST(self):
        self._route("POST")

    def _route(self, method):
        u = urlparse(self.path)
        p, q = u.path, parse_qs(u.query)
        try:
            if method == "GET" and p in ("/", "/index.html"):
                return self._send(200, PAGE, "text/html; charset=utf-8")
            if method == "GET" and p in ("/manifest.webmanifest", "/manifest.json"):
                return self._send(200, ngdep_pwa.MANIFEST, "application/manifest+json; charset=utf-8")
            if method == "GET" and p == "/sw.js":
                return self._send(200, ngdep_pwa.SW, "text/javascript; charset=utf-8")
            if method == "GET" and p in ("/icon-192.png", "/icon-512.png", "/apple-touch-icon.png"):
                return self._send(200, ngdep_pwa.icon_bytes(p.lstrip("/")), "image/png")
            if method == "POST" and p == "/api/login":
                return self._login()
            if not p.startswith("/api/"):
                return self._json({"error": "not found"}, 404)
            if not self.web.valid_session(self._cookie()):
                return self._json({"error": "auth"}, 401)
            if method == "POST" and self.headers.get("X-NW") != "1":
                return self._json({"error": "forbidden"}, 403)
            api = self.web.api
            if method == "GET":
                if p == "/api/state":
                    return self._json(api.state())
                if p == "/api/schema":
                    return self._json(api.schema())
                if p == "/api/group":
                    r = api.group_data((q.get("id") or [""])[0])
                    return self._json(r if r else {"errors": ["Không tìm thấy nhóm."]})
                if p == "/api/logs":
                    try:
                        after = int((q.get("after") or ["0"])[0])
                    except ValueError:
                        after = 0
                    return self._json(api.logs(after, (q.get("tag") or [""])[0]))
                if p == "/api/proclog":
                    def _n(key):
                        try:
                            return max(0, int((q.get(key) or ["0"])[0]))
                        except ValueError:
                            return 0
                    return self._json(api.proc_logs((q.get("id") or [""])[0], _n("a"), _n("b")))
                if p == "/api/proclog.txt":
                    txt = api.proc_logs_text((q.get("id") or [""])[0], (q.get("kind") or [""])[0])
                    return self._send(200, txt, "text/plain; charset=utf-8",
                                      extra=[("Content-Disposition", 'attachment; filename="log-stream.txt"')])
                if p == "/api/logs.txt":
                    txt = api.logs_text((q.get("tag") or [""])[0])
                    return self._send(200, txt, "text/plain; charset=utf-8",
                                      extra=[("Content-Disposition", 'attachment; filename="nhat-ky.txt"')])
                if p == "/api/settings":
                    return self._json(api.settings_data())
                if p == "/api/backup/info":
                    return self._json(api.backup_info())
                if p == "/api/backup/export":
                    parts = [x for x in (q.get("parts") or [""])[0].split(",") if x] or None
                    data, done = ngdep_backup.export_bytes(parts)
                    fn = "nekorecord-backup-" + time.strftime("%Y%m%d-%H%M%S") + ".zip"
                    return self._send(200, data, "application/zip",
                                      extra=[("Content-Disposition", f'attachment; filename="{fn}"')])
                if p == "/api/update/check":
                    return self._json(api.update_check())
                if p == "/api/update/status":
                    return self._json(api.update_status())
                if p == "/api/recs":
                    return self._json(api.recordings())
                if p == "/api/rec/file":
                    return self._rec_file(q)
                if p == "/api/settings_defaults":
                    return self._json(api.settings_data(defaults=True))
                return self._json({"error": "not found"}, 404)
            if p == "/api/backup/import":
                try:
                    n = int(self.headers.get("Content-Length") or 0)
                except ValueError:
                    n = 0
                if n <= 0 or n > ngdep_backup.MAX_IMPORT:
                    return self._json({"errors": ["File rỗng hoặc quá lớn."]}, 413)
                raw = self.rfile.read(n)
                parts = [x for x in (q.get("parts") or [""])[0].split(",") if x]
                return self._json(api.backup_import(raw, parts))
            if p == "/api/update/apply":
                return self._json(api.update_apply())
            if p == "/api/upload":
                try:
                    n = int(self.headers.get("Content-Length") or 0)
                except ValueError:
                    n = 0
                kind = (q.get("kind") or [""])[0]
                if n <= 0 or n > core_upload_limit(kind):
                    return self._json({"errors": ["File rỗng hoặc quá lớn."]}, 413)
                raw = self.rfile.read(n)
                return self._json(api.upload(kind, (q.get("name") or [""])[0], raw, (q.get("overwrite") or ["0"])[0] == "1"))
            b = self._body()
            gid = str(b.get("id") or "")
            if p == "/api/rec/delete":
                return self._json(api.rec_delete(gid, str(b.get("name") or "")))
            if p == "/api/logout":
                self.web.drop_session(self._cookie())
                return self._json({"ok": True}, extra=[("Set-Cookie", "nw_session=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict")])
            if p == "/api/action":
                return self._json(api.action(str(b.get("op") or ""), gid, b.get("kill")))
            if p == "/api/move":
                return self._json(api.move_group(gid, b.get("delta") or 0))
            if p == "/api/enable":
                return self._json(api.set_enabled(gid, b.get("on")))
            if p == "/api/save_group":
                return self._json(api.save_group(gid, b.get("data") or {}, b.get("targets") or []))
            if p == "/api/new_group":
                return self._json(api.new_group())
            if p == "/api/dup_group":
                return self._json(api.dup_group(gid))
            if p == "/api/del_group":
                return self._json(api.del_group(gid))
            if p == "/api/save_settings":
                return self._json(api.save_settings(b.get("data") or {}))
            if p == "/api/preview":
                return self._json(api.preview_group(b.get("data") or {}))
            if p == "/api/preview_settings":
                return self._json(api.preview_settings(b.get("data") or {}))
            if p == "/api/check_live":
                return self._json(api.check_live(gid, b.get("username")))
            if p == "/api/check_token":
                return self._json(api.check_token(b.get("path")))
            return self._json({"error": "not found"}, 404)
        except Exception as e:           # không để lỗi làm sập luồng phục vụ
            core.log("WEB", f"Lỗi xử lý {p}: {e}", "error")
            try:
                self._json({"errors": [f"Lỗi máy chủ: {e}"]}, 500)
            except Exception:
                pass

    def _login(self):
        ip = self.client_address[0]
        w = self.web
        wait = w.locked(ip)
        if wait:
            return self._json({"errors": [f"Sai quá nhiều lần, thử lại sau {wait} giây."]}, 429)
        b = self._body()
        given = str(b.get("password") or "")
        real = w.password()
        if real and hmac.compare_digest(given.encode("utf-8"), real.encode("utf-8")):
            w.clear_fail(ip)
            tok = w.new_session()
            ck = f"nw_session={tok}; Path=/; Max-Age={SESSION_TTL}; HttpOnly; SameSite=Strict"
            if self._secure():
                ck += "; Secure"
            core.log("WEB", f"Đăng nhập web từ {ip}", "ok")
            return self._json({"ok": True}, extra=[("Set-Cookie", ck)])
        w.add_fail(ip)
        core.log("WEB", f"Sai mật khẩu web từ {ip}", "warn")
        time.sleep(0.8)                  # làm chậm dò mật khẩu
        return self._json({"errors": ["Sai mật khẩu."]}, 401)


class WebServer:
    def __init__(self, engine, on_change=None, on_settings=None, restart_app=None):
        self.engine = engine
        self.cfg = engine.cfg
        self.api = Api(engine, on_change, on_settings, self.schedule_restart, restart_app)
        self.httpd = None
        self.thread = None
        self.sessions = {}
        self.fails = {}
        self.lock = threading.Lock()
        self.last_error = ""

    # ---- phiên / khoá IP ----
    def password(self):
        return str(self.cfg["settings"].get("web_password") or "")

    def new_session(self):
        tok = secrets.token_urlsafe(32)
        now = time.time()
        with self.lock:
            self.sessions = {k: v for k, v in self.sessions.items() if v > now}
            self.sessions[tok] = now + SESSION_TTL
        return tok

    def valid_session(self, tok):
        if not tok:
            return False
        with self.lock:
            exp = self.sessions.get(tok)
            return bool(exp and exp > time.time())

    def drop_session(self, tok):
        with self.lock:
            self.sessions.pop(tok, None)

    def locked(self, ip):
        with self.lock:
            n, until = self.fails.get(ip, (0, 0))
            left = int(until - time.time())
            return left if (n >= 5 and left > 0) else 0

    def add_fail(self, ip):
        with self.lock:
            n, until = self.fails.get(ip, (0, 0))
            if until and until < time.time():
                n = 0
            n += 1
            self.fails[ip] = (n, time.time() + 300 if n >= 5 else 0)

    def clear_fail(self, ip):
        with self.lock:
            self.fails.pop(ip, None)

    # ---- vòng đời ----
    @property
    def running(self):
        return self.httpd is not None

    def url_hint(self):
        S = self.cfg["settings"]
        return f"http://<IP-VPS>:{S.get('web_port')}" if S.get("web_host") not in ("127.0.0.1", "localhost") \
            else f"http://127.0.0.1:{S.get('web_port')}"

    def start(self):
        """Trả về chuỗi trạng thái: 'on' | 'off' | thông báo lỗi."""
        S = self.cfg["settings"]
        self.last_error = ""
        if self.httpd is not None:
            return "on"
        if not S.get("web_enabled"):
            return "off"
        if not self.password():
            self.last_error = "Chưa đặt mật khẩu web nên không bật."
            core.log("WEB", self.last_error, "error")
            return self.last_error
        host = (S.get("web_host") or "0.0.0.0").strip()
        try:
            port = int(S.get("web_port") or 8080)
            httpd = ThreadingHTTPServer((host, port), Handler)
        except Exception as e:
            self.last_error = f"Không mở được cổng web {S.get('web_port')}: {e}"
            if getattr(e, "errno", 0) == 13 and int(S.get("web_port") or 0) < 1024:
                self.last_error += (" → Cổng dưới 1024 cần quyền đặc biệt. Chạy bằng dịch vụ systemd có "
                                    "AmbientCapabilities=CAP_NET_BIND_SERVICE (xem docs/LINUX.md), hoặc dùng cổng từ 1024 trở lên (ví dụ 8080).")
            elif getattr(e, "errno", 0) in (98, 10048):
                self.last_error += " → Cổng đang được chương trình khác dùng, hãy đổi cổng khác."
            core.log("WEB", self.last_error, "error")
            return self.last_error
        httpd.web = self
        httpd.daemon_threads = True
        self.httpd = httpd
        with self.lock:
            self.sessions.clear()
        self.thread = threading.Thread(target=httpd.serve_forever, kwargs={"poll_interval": 0.5},
                                       daemon=True, name="web")
        self.thread.start()
        core.log("WEB", f"Web điều khiển đang chạy: {self.url_hint()}", "ok")
        return "on"

    def stop(self):
        h, self.httpd = self.httpd, None
        if h is not None:
            try:
                h.shutdown()
                h.server_close()
            except Exception:
                pass
            core.log("WEB", "Đã tắt web điều khiển")
        with self.lock:
            self.sessions.clear()

    def restart(self):
        self.stop()
        return self.start()

    def schedule_restart(self, delay=1.5):
        """Đổi cổng/mật khẩu từ chính web: khởi động lại sau khi đã trả lời xong request."""
        t = threading.Timer(delay, self.restart)
        t.daemon = True
        t.start()
