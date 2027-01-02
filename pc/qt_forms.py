# -*- coding: utf-8 -*-
"""
NekoRecord — thành phần form cho giao diện PyQt5 + Fluent Widgets:
bảng mô tả trường (schema), bộ dựng form, các hộp thoại dùng chung.
Không import tkinter.
"""

import os

from PyQt5.QtGui import QPainter, QColor, QPen
from PyQt5.QtCore import Qt, QPropertyAnimation, QEasingCurve, pyqtSignal, QTimer
from PyQt5.QtWidgets import (QLabel, QWidget, QVBoxLayout, QHBoxLayout, QFileDialog, QGraphicsOpacityEffect, QFrame)
from qfluentwidgets import (BodyLabel, CaptionLabel, StrongBodyLabel, SubtitleLabel, LineEdit, PlainTextEdit, ComboBox,
                            EditableComboBox, SwitchButton, PushButton, ToolButton, SimpleCardWidget, FluentIcon as FIF,
                            MessageBox, MessageBoxBase, PrimaryPushButton, isDarkTheme, SegmentedWidget)

import ngdep_core as core

# ============================================================
# HẰNG SỐ CHỌN LỰA
# ============================================================
DEF = ("Dùng mặc định", "default")
INH = ("Theo nhóm", "default")
PRIV_C = [("Công khai (public)", "public"), ("Không công khai (unlisted)", "unlisted"), ("Riêng tư (private)", "private")]
PRIV_E = PRIV_C + [("Giữ nguyên (không đổi)", "keep")]
RES = [("720p", "720p"), ("1080p", "1080p"), ("1440p (2K)", "1440p"), ("2160p (4K)", "2160p"), ("Tự động (variable)", "variable")]
FPS = [("30 fps", "30fps"), ("60 fps", "60fps"), ("Tự động (variable)", "variable")]
CAT = [("Giải trí", "24"), ("Âm nhạc", "10"), ("Trò chơi", "20"), ("Con người & Blog", "22"),
       ("Tin tức & Chính trị", "25"), ("Giáo dục", "27"), ("Khoa học & Công nghệ", "28"),
       ("Thể thao", "17"), ("Phim & Hoạt hình", "1"), ("Hài kịch", "23"), ("Du lịch & Sự kiện", "19"),
       ("Thú cưng & Động vật", "15"), ("Xe cộ", "2"), ("Phong cách sống", "26")]
QUAL = [(x, x) for x in ("best", "h265_sd", "h264_hd", "h265_hd", "h265_hd_60", "h265_uhd_60", "h264_origin", "h265_origin", "uhd", "origin", "hd", "sd", "ld", "audio_only", "worst")]
APPEAR = [("Tối", "dark"), ("Sáng", "light"), ("Theo hệ thống", "system")]
WEB_HOSTS = [("Mọi địa chỉ (0.0.0.0)", "0.0.0.0"), ("Chỉ trên máy này (127.0.0.1)", "127.0.0.1")]
WM_CORNERS = [("Góc phải dưới", "br"), ("Góc trái dưới", "bl"), ("Góc phải trên", "tr"), ("Góc trái trên", "tl")]
WM_PRESETS = [("ultrafast (nhẹ CPU nhất)", "ultrafast"), ("superfast", "superfast"), ("veryfast (nét hơn)", "veryfast")]
REC_FMT = [("Matroska .mkv (khuyên dùng — mất điện/crash vẫn xem được)", "mkv"),
           ("MP4 .mp4 (mở được trên mọi máy, vẫn an toàn khi crash)", "mp4"),
           ("MPEG-TS .ts", "ts")]
REC_FMT_GROUP = [("Theo Cài đặt chung", "default")] + REC_FMT
VARS_HELP = "Biến: {streamlink} {ffmpeg} {url} {user} {quality} {key} {rtmp} {plugin_dir}"
IMG_FILTER = "Ảnh (*.jpg *.jpeg *.png *.webp);;Tất cả (*.*)"
JSON_FILTER = "JSON (*.json);;Tất cả (*.*)"
COOKIE_FILTER = "Cookies (*.txt);;Tất cả (*.*)"

MODE_ITEMS = [("record", "Quay file", "Chỉ lưu video vào ổ cứng"),
              ("youtube", "Live YouTube", "Chỉ đẩy lên kênh YouTube"),
              ("both", "Cả hai", "Vừa live YouTube vừa lưu file")]

# ============================================================
# SCHEMA — (khoá, nhãn, kiểu, tuỳ chọn, ghi chú)
# ============================================================
# Nhóm: mỗi TAB chỉ chứa thứ liên quan; tab YouTube ẩn khi chế độ "Quay file", tab Quay file ẩn khi "Live YouTube".
GROUP_TABS = [
    # (id, tên tab, phạm vi, [(tiêu đề mục, [trường])])
    ("general", "Chung", "all", [
        ("Thông tin nhóm", [
            ("enabled", "Bật nhóm này", "switch", None, "Tắt = bỏ qua khi bấm “Chạy tất cả” (vẫn chạy riêng được)."),
            ("name", "Tên nhóm", "str", None, "Cũng là tên file video khi quay, và tên stream key / playlist trên YouTube."),
            ("tiktok_username", "TikTok username", "str", None,
             "Không cần @ — ví dụ: new.world.019 (dán cả link TikTok cũng được). Cho phép 2 nhóm trùng username."),
            ("quality", "Chất lượng (streamlink)", "combo_edit", [DEF] + QUAL,
             "best (mặc định), h265_sd, h264_hd, h265_hd, h265_hd_60, h265_uhd_60, h264_origin, h265_origin … hoặc gõ tuỳ ý. Áp dụng cho cả live YouTube lẫn quay file."),
            ("cookies_file", "File cookies TikTok", "file", {"filter": COOKIE_FILTER, "rel": True, "clear": True, "initdir": core.COOKIE_DIR},
             "Tuỳ chọn — file cookies.txt (Netscape) dùng cho dò live và lấy luồng. Để trống = không dùng."),
        ]),
    ]),
    ("youtube", "YouTube", "yt", [
        ("Kênh YouTube (phiên chính)", [
            ("token_file", "File token (.json)", "file", {"filter": JSON_FILTER, "rel": True, "initdir": core.TOKEN_DIR},
             "Token OAuth của kênh mà nhóm này live lên. Nhiều nhóm có thể dùng chung 1 token."),
        ]),
        ("Tiêu đề & mô tả", [
            ("title_template", "Mẫu tiêu đề", "str", None, "Biến: {date} {time} {name} {user} {hashtag}"),
            ("description", "Mô tả live", "text", {"height": 4},
             "Để trống = dùng mô tả mặc định ở Cài đặt. Dùng được các biến như tiêu đề."),
            ("category_id", "Danh mục video", "combo", [DEF] + CAT, None),
        ]),
        ("Stream key YouTube", [
            ("stream_name", "Tên stream key", "str", None, "Của phiên chính. Để trống = dùng Tên nhóm."),
            ("stream_resolution", "Độ phân giải key mới", "combo", [DEF] + RES, "Chỉ áp dụng khi TẠO MỚI stream key."),
            ("stream_framerate", "FPS key mới", "combo", [DEF] + FPS,
             "Độ phân giải và FPS phải cùng “Tự động” hoặc cùng thủ công, lệch thì app tự đưa về Tự động."),
        ]),
        ("Quyền riêng tư", [
            ("privacy_on_create", "Khi tạo live", "combo", [DEF] + PRIV_C, None),
            ("privacy_on_end", "Khi hết live", "combo", [DEF] + PRIV_E, "Đổi trạng thái video trước khi kết thúc broadcast."),
        ]),
        ("Thumbnail & playlist", [
            ("thumbnail", "Ảnh thumbnail", "file", {"filter": IMG_FILTER, "clear": True},
             "Để trống = tự tìm “Tên nhóm.jpg/png/webp” trong thư mục thumbnail (Cài đặt)."),
            ("add_to_playlist", "Thêm vào playlist", "switch", None, None),
            ("playlist_id", "Playlist ID", "str", None, "Để trống = tự tìm / tự tạo playlist trùng tên nhóm."),
        ]),
        ("Chuyển phiên live (né giới hạn 12 giờ)", [
            ("rollover_on", "Bật chuyển phiên", "switch", None,
             "Đủ thời gian bên dưới: app mở SẴN 1 phiên mới (stream key dự phòng), tự bấm Start, và CHỈ KHI phiên mới live thành công "
             "mới kết thúc phiên cũ. Không tắt streamlink/ffmpeg nên không mất đoạn nào. Băng thông upload gấp đôi. "
             "Bật/tắt khi đang live cần “Kill & áp dụng”."),
            ("rollover_after", "Chuyển phiên sau (HH:MM:SS)", "str", None,
             "Mặc định 11:45:00. Cho phép 00:05:00 – 11:55:00. Muốn thử nhanh có thể đặt 00:10:00."),
        ]),
    ]),
    ("record", "Quay file", "rec", [
        ("Quay video lưu vào ổ cứng", [
            ("record_dir", "Thư mục lưu video", "dir", {"clear": True},
             "Trống = thư mục recordings\\<tên nhóm> cạnh file exe. 1 giờ video khoảng 3–4 GB tuỳ bitrate. "
             "Khi kết hợp live YouTube thì dùng chung 1 luồng, không tốn thêm băng thông."),
            ("record_format", "Định dạng", "combo", REC_FMT_GROUP,
             "“Theo Cài đặt chung” = dùng định dạng mặc định bạn chọn ở Cài đặt → Quay file. "
             "MP4 ở đây là MP4 phân mảnh: dừng đột ngột hoặc mất điện vẫn xem được phần đã ghi. "
             "Nếu lệnh ffmpeg riêng dùng codec khác H.264 + AAC, hãy chọn mkv."),
            ("record_segment", "Chia file mỗi (phút)", "str", None,
             "0 = 1 file cho cả phiên live. Ví dụ 60 = cắt mỗi 60 phút để file nhỏ, dễ quản lý."),
        ]),
    ]),
    ("schedule", "Hẹn giờ", "all", [
        ("Hẹn giờ bật/tắt theo dõi nhóm", [
            ("schedule_on", "Bật hẹn giờ", "switch", None,
             "Tới giờ bật: app tự chạy nhóm; tới giờ tắt: tự dừng theo dõi (theo giờ máy tính). Chỉ tác động đúng lúc tới mốc giờ, "
             "giữa 2 mốc bạn vẫn bật/tắt tay thoải mái. Nhóm đang bị tắt ở “Bật nhóm này” sẽ không được tự chạy."),
            ("schedule_days", "Ngày áp dụng", "combo", core.DAY_OPTS, None),
            ("schedule_start", "Giờ bật (HH:MM)", "str", None, "Ví dụ 08:00."),
            ("schedule_end", "Giờ tắt (HH:MM)", "str", None, "Nhỏ hơn giờ bật = qua đêm (vd 20:00 → 02:00)."),
            ("schedule_end_mode", "Khi hết giờ mà đang live", "combo", core.END_MODE_OPTS,
             "Chờ live xong = đợi TikTok hết live rồi mới tắt (không cắt live). Tắt ngay = kill stream & kết thúc live."),
        ]),
    ]),
    ("advanced", "Nâng cao", "all", [
        ("Lệnh stream (để trống = dùng lệnh chung)", [
            ("streamlink_cmd", "Lệnh streamlink", "text", {"height": 3},
             "Để trống = dùng lệnh chung ở Cài đặt. " + VARS_HELP),
            ("ffmpeg_cmd", "Lệnh ffmpeg", "text", {"height": 3},
             "Để trống = dùng lệnh chung. Khi live YouTube phải có {key}. Hai lệnh được tự nối bằng dấu |. "
             "Đổi xong, nhóm đang chạy cần “Kill & áp dụng”."),
        ]),
        ("Plugin streamlink riêng của nhóm", [
            ("live_plugin_dir", "Thư mục plugin LIVE", "dir", {"clear": True},
             "Tuỳ chọn. Để trống = dùng thư mục chung. Đổi xong, nhóm đang chạy cần “Kill & áp dụng”."),
        ]),
    ]),
]

TARGET_FIELDS = [
    ("token_file", "File token", "file", {"filter": JSON_FILTER, "rel": True, "clear": True, "initdir": core.TOKEN_DIR},
     "Trống = cùng kênh với phiên chính (khi đó PHẢI đặt tên stream key khác)."),
    ("stream_name", "Tên stream key", "str", None, "Trống = Tên nhóm."),
    ("title_template", "Mẫu tiêu đề", "str", None, "Trống = dùng mẫu của nhóm. Biến: {date} {time} {name} {user} {hashtag}"),
    ("description", "Mô tả live", "text", {"height": 3}, "Trống = dùng mô tả của nhóm."),
    ("category_id", "Danh mục video", "combo", [INH] + CAT, None),
    ("privacy_on_create", "Công khai khi tạo live", "combo", [INH] + PRIV_C, None),
    ("privacy_on_end", "Công khai khi hết live", "combo", [INH] + PRIV_E, None),
    ("stream_resolution", "Độ phân giải key mới", "combo", [INH] + RES, "Chỉ áp dụng khi TẠO MỚI stream key trên kênh này."),
    ("stream_framerate", "FPS key mới", "combo", [INH] + FPS, None),
    ("thumbnail", "Ảnh thumbnail", "file", {"filter": IMG_FILTER, "clear": True}, "Trống = dùng thumbnail của nhóm."),
    ("playlist_id", "Playlist ID", "str", None, "Trống = tự tìm / tự tạo playlist trùng tên nhóm trên kênh này."),
]

SETTINGS_TABS = [
    ("general", "Chung", [
        ("Thư mục & công cụ", [
            ("thumbnail_dir", "Thư mục thumbnail", "dir", None,
             "Ảnh đặt theo tên nhóm, ví dụ “Nhóm 1.jpg”. Đường dẫn tương đối tính từ thư mục chứa file exe."),
            ("streamlink_path", "streamlink", "file", None, "Để nguyên “streamlink” nếu đã có trong PATH hoặc đặt cạnh exe (streamlink\\bin)."),
            ("ffmpeg_path", "ffmpeg", "file", None, "Để nguyên “ffmpeg” nếu đã có trong PATH hoặc đặt cạnh exe (thư mục bin)."),
            ("live_plugin_dir", "Thư mục plugin LIVE", "dir", {"clear": True},
             "Không bắt buộc — để trống nếu không dùng plugin (app sẽ không thêm --plugin-dir)."),
            ("state_file", "File trạng thái", "file", {"filter": JSON_FILTER, "rel": True},
             "Lưu broadcast/PID đang live để tự nối lại khi mở lại app. Có thể gõ tay tên file mới."),
        ]),
        ("Mặc định chung", [
            ("default_quality", "Chất lượng (streamlink)", "combo_edit", QUAL, "Dùng cho cả live YouTube lẫn quay file."),
        ]),
        ("Thời gian & vòng lặp", [
            ("poll_interval", "Chu kỳ check TikTok (giây)", "int", None, "Khoảng chờ giữa 2 lần dò khi đang offline."),
            ("poll_jitter", "Ngẫu nhiên thêm tối đa (giây)", "int", None, "Cộng ngẫu nhiên 0..N giây để các nhóm không dò cùng lúc."),
            ("stagger_delay", "Giãn cách khởi động nhóm (giây)", "int", None, "Chỉ áp dụng khi bấm “Chạy tất cả”."),
            ("retry_interval", "Giãn cách retry khi stream rớt (giây)", "int", None, None),
            ("retry_count", "Số lần retry khi stream rớt", "int", None, "Hết số lần mà TikTok vẫn offline → kết thúc phiên."),
        ]),
    ]),
    ("record", "Quay file", [
        ("Mặc định khi quay video vào ổ cứng", [
            ("default_record_format", "Định dạng quay mặc định", "combo", REC_FMT,
             "Các nhóm để “Theo Cài đặt chung” sẽ quay theo định dạng này; từng nhóm vẫn chọn riêng được ở tab Quay file."),
        ]),
    ]),
    ("youtube", "YouTube", [
        ("Mặc định khi live lên YouTube", [
            ("default_privacy_on_create", "Riêng tư khi tạo live", "combo", PRIV_C, None),
            ("default_privacy_on_end", "Riêng tư khi hết live", "combo", PRIV_E, None),
            ("default_resolution", "Độ phân giải key mới", "combo", RES, None),
            ("default_framerate", "FPS key mới", "combo", FPS, None),
            ("default_category", "Danh mục video", "combo", CAT, None),
            ("default_description", "Mô tả live mặc định", "text", {"height": 4},
             "Biến: {date} {time} {name} {user} {hashtag}. Cũng dùng làm mô tả khi tạo playlist mới."),
            ("date_format", "Định dạng ngày {date}", "str", None, "Theo strftime: %d/%m/%Y → 26/11/2026 ; %Y-%m-%d → 2026-11-26"),
            ("max_thumbnail_mb", "Dung lượng thumbnail tối đa (MB)", "str", None, "Ảnh lớn hơn sẽ được nén tự động."),
        ]),
        ("Đẩy luồng", [
            ("rtmp_url", "RTMP ingest URL", "str", None, "Stream key được tự nối vào cuối."),
        ]),
    ]),
    ("stream", "Lệnh và Watermark", [
        ("Lệnh stream chung", [
            ("show_cmd", "Hiện cửa sổ CMD khi stream", "switch", None, "Tắt = chạy ngầm hoàn toàn."),
            ("streamlink_cmd", "Lệnh streamlink (chung)", "text", {"height": 3},
             "Áp dụng cho mọi nhóm, nhóm có thể đặt lệnh riêng. " + VARS_HELP),
            ("ffmpeg_cmd", "Lệnh ffmpeg (chung)", "text", {"height": 4},
             "Phải có {key}. Hai lệnh được tự nối bằng dấu |, đừng gõ dấu | vào."),
        ]),
        ("Watermark logo khi live YouTube", [
            ("watermark_enabled", "Bật watermark", "switch", None,
             "Chèn logo vào video đẩy lên YouTube. Phải mã hoá lại video nên tốn CPU hơn copy."),
            ("watermark_path", "File logo (PNG)", "file", {"filter": IMG_FILTER, "clear": True},
             "Nên là PNG nền trong suốt. Logo được thu nhỏ 1 lần rồi dùng lại."),
            ("watermark_width", "Rộng logo (px)", "int", None, "Video 1440p: 200–260 là vừa mắt."),
            ("watermark_margin", "Cách mép (px)", "int", None, "Khoảng trống từ logo tới mép video."),
            ("watermark_corner", "Góc đặt logo", "combo", WM_CORNERS, None),
            ("watermark_preset", "Preset x264", "combo", WM_PRESETS, "ultrafast = nhẹ CPU nhất. veryfast nét hơn nhưng tốn CPU hơn."),
            ("watermark_bitrate", "Bitrate video (kbps)", "int", None, "Preset càng nhẹ thì nên để bitrate càng cao."),
        ]),
    ]),
    ("web", "Web và Ứng dụng", [
        ("Điều khiển từ xa qua Web (điện thoại)", [
            ("web_enabled", "Bật web điều khiển", "switch", None,
             "Mở trang web ngay trong app để xem trạng thái, chạy/dừng, sửa nhóm, xem nhật ký từ điện thoại."),
            ("web_host", "Địa chỉ lắng nghe", "combo", WEB_HOSTS,
             "“Mọi địa chỉ” để truy cập từ ngoài. Nếu dùng tunnel (Cloudflare/Tailscale) hãy chọn “Chỉ trên máy này”."),
            ("web_port", "Cổng (port)", "int", None, "Mặc định 8080. Truy cập: http://IP-máy:cổng"),
            ("web_password", "Mật khẩu web", "str", None,
             "BẮT BUỘC. Để trống mà bật web thì app tự tạo mật khẩu ngẫu nhiên. Đặt dài & khó đoán."),
        ]),
        ("Ứng dụng", [
            ("appearance", "Giao diện", "combo", APPEAR, None),
            ("auto_start", "Tự chạy tất cả khi mở app", "switch", None, "Hợp để đặt app vào Startup của Windows."),
        ]),
    ]),
]

SETTINGS_TABS.append(("backup", "Sao lưu", []))
SETTINGS_TABS.append(("update", "Cập nhật", [
    ("Tự động", [
        ("auto_update_check", "Tự kiểm tra cập nhật khi mở app", "switch", None,
         "Chỉ báo có bản mới, không tự cài. Có thể kiểm tra tay ở Bảng điều khiển hoặc ngay tại đây."),
        ("auto_update_tools", "Tự tải ffmpeg + streamlink mới nhất", "switch", None,
         "Mỗi lần mở app (và mỗi 24 giờ) tải ffmpeg + streamlink bản mới nhất vào bin/ và streamlink/ cạnh app. Live đang chạy không bị ngắt."),
    ]),
]))

INT_KEYS = {"poll_interval": 1, "poll_jitter": 0, "stagger_delay": 0, "retry_interval": 1, "retry_count": 1, "web_port": 1,
            "watermark_width": 1, "watermark_margin": 0, "watermark_bitrate": 200}

BOOL_KEYS = {"enabled", "add_to_playlist", "schedule_on", "rollover_on"}
BOOL_DEFAULT_TRUE = {"enabled", "add_to_playlist"}
SENTINEL_KEYS = {"quality", "category_id", "stream_resolution", "stream_framerate",
                 "privacy_on_create", "privacy_on_end", "record_format"}
GROUP_KEYS = [f[0] for t in GROUP_TABS for sec in t[3] for f in sec[1]]


def norm_group(d):
    out = {}
    for k in GROUP_KEYS:
        v = d.get(k)
        if k in BOOL_KEYS:
            out[k] = bool(v) if v is not None else (k in BOOL_DEFAULT_TRUE)
        else:
            v = "" if v is None else str(v).strip()
            out[k] = "default" if (v == "" and k in SENTINEL_KEYS) else v
    out["mode"] = core.group_mode(d)
    return out


def scope_visible(scope, mode):
    return scope == "all" or (scope == "yt" and mode != "record") or (scope == "rec" and mode != "youtube")


# ============================================================
# MÀU & TIỆN ÍCH
# ============================================================
def pal(key):
    """(nền, chữ, viền) pastel theo sáng/tối."""
    dark = isDarkTheme()
    t = {
        "off": ("#2F2A33", "#B9B0C4", "#463F4D") if dark else ("#F1EEF4", "#7C7488", "#E2DCE8"),
        "pk": ("#4A2A33", "#FFB4C2", "#6A3A47") if dark else ("#FFEFF2", "#D94E67", "#FAD0D9"),
        "mt": ("#1F3A31", "#8FE3BE", "#2F5A4A") if dark else ("#E6F7F0", "#1E825C", "#C6EAD9"),
        "bt": ("#4A3A1D", "#FFCB7A", "#6B5528") if dark else ("#FFF6DF", "#C86D1F", "#F7E2AF"),
        "tr": ("#35294F", "#CDB8FF", "#4D3C75") if dark else ("#F3EFFE", "#6B48B8", "#DDD3F7"),
        "er": ("#4B2A1D", "#FFB08A", "#6F3F2C") if dark else ("#FFE6DC", "#C2410C", "#F8C9B5"),
    }
    return t[key]


# Bảng màu “kem” giống WebUI
CREAM = {"bg": "#FFFDF9", "dot": "#F2E9DB", "card": "#FFFFFF", "line": "#F0EAE1"}
COCOA = {"bg": "#241C1A", "dot": "#2F2522", "card": "#352A27", "line": "#4A3B35"}


def cream():
    return COCOA if isDarkTheme() else CREAM


class Card(SimpleCardWidget):
    """Thẻ trắng bo tròn viền kem — giống thẻ của WebUI."""

    def paintEvent(self, e):
        c = cream()
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        p.setBrush(QColor(c["card"]))
        p.setPen(QPen(QColor(c["line"]), 1.6))
        p.drawRoundedRect(self.rect().adjusted(1, 1, -1, -1), 18, 18)


class DotPage(QWidget):
    """Trang nền kem có chấm bi như WebUI."""

    def paintEvent(self, e):
        c = cream()
        p = QPainter(self)
        p.fillRect(self.rect(), QColor(c["bg"]))
        p.setPen(QPen(QColor(c["dot"]), 2.2, Qt.SolidLine, Qt.RoundCap))
        step = 22
        for y in range(11, self.height(), step):
            for x in range(11, self.width(), step):
                p.drawPoint(x, y)


def muted_color():
    return "#B9B0C4" if isDarkTheme() else "#7C7488"


GREEN, RED, AMBER = "#22c55e", "#ef4444", "#f59e0b"


class Badge(QLabel):
    def __init__(self, text="", key="off", parent=None):
        super().__init__(text, parent)
        self.key = key
        self.restyle()

    def set(self, text, key):
        self.setText(text)
        self.key = key
        self.restyle()

    def restyle(self):
        bg, fg, line = pal(self.key)
        self.setStyleSheet(f"background:{bg};color:{fg};border:1px solid {line};border-radius:12px;"
                           f"padding:3px 12px;font-weight:600;font-size:12px;")


def fade_in(widget, delay=0, duration=320):
    """Hiện dần widget (dùng cho thẻ khi mở trang)."""
    eff = QGraphicsOpacityEffect(widget)
    eff.setOpacity(0.0)
    widget.setGraphicsEffect(eff)
    anim = QPropertyAnimation(eff, b"opacity", widget)
    anim.setDuration(duration)
    anim.setStartValue(0.0)
    anim.setEndValue(1.0)
    anim.setEasingCurve(QEasingCurve.OutCubic)
    anim.finished.connect(lambda: widget.setGraphicsEffect(None))
    widget._fade = anim
    QTimer.singleShot(delay, anim.start)


# ============================================================
# Ô NHẬP
# ============================================================
class PathEdit(QWidget):
    changed = pyqtSignal()

    def __init__(self, kind="file", filt="Tất cả (*.*)", rel=False, clearable=False, initdir=None, parent=None):
        super().__init__(parent)
        self.kind, self.filt, self.rel, self.initdir = kind, filt, rel, initdir
        lay = QHBoxLayout(self)
        lay.setContentsMargins(0, 0, 0, 0)
        lay.setSpacing(6)
        self.line = LineEdit(self)
        self.line.textChanged.connect(lambda *_: self.changed.emit())
        lay.addWidget(self.line, 1)
        self.btn = PushButton("Chọn…", self, FIF.FOLDER)
        self.btn.clicked.connect(self.browse)
        lay.addWidget(self.btn)
        self.extra = []
        if clearable:
            c = ToolButton(FIF.CLOSE, self)
            c.setToolTip("Xoá")
            c.clicked.connect(lambda: self.line.setText(""))
            lay.addWidget(c)
        self.lay = lay

    def add_button(self, text, cb, icon=None):
        b = PushButton(text, self, icon) if icon else PushButton(text, self)
        b.clicked.connect(cb)
        self.lay.insertWidget(self.lay.count(), b)
        return b

    def text(self):
        return self.line.text().strip()

    def setText(self, t):
        self.line.setText("" if t is None else str(t))

    def browse(self):
        cur = self.text()
        full = core.resolve_path(cur) if cur else ""
        if self.kind == "dir":
            p = QFileDialog.getExistingDirectory(self, "Chọn thư mục", full if os.path.isdir(full) else core.app_dir())
        else:
            start = os.path.dirname(full) if full and os.path.dirname(full) else core.app_dir()
            if not cur and self.initdir:
                d = os.path.join(core.app_dir(), self.initdir)
                os.makedirs(d, exist_ok=True)
                start = d
            p, _ = QFileDialog.getOpenFileName(self, "Chọn file", start, self.filt)
        if p:
            p = os.path.normpath(p)
            self.setText(core.rel_if_inside(p) if self.rel else p)


class MultiCombo(ComboBox):
    """ComboBox lưu cặp (nhãn, giá trị)."""

    def __init__(self, opts, parent=None):
        super().__init__(parent)
        self.vals = []
        for label, val in opts:
            self.addItem(label)
            self.vals.append(val)
        self.setMinimumWidth(260)

    def value(self):
        i = self.currentIndex()
        return self.vals[i] if 0 <= i < len(self.vals) else (self.vals[0] if self.vals else "")

    def setv(self, v):
        v = "" if v is None else str(v)
        for i, x in enumerate(self.vals):
            if str(x) == v:
                self.setCurrentIndex(i)
                return
        self.setCurrentIndex(0)


class EditCombo(EditableComboBox):
    """Ô chọn có gõ tay; nhãn có thể khác giá trị (vd “Dùng mặc định” ↔ default)."""

    def __init__(self, opts, parent=None):
        super().__init__(parent)
        self.l2v = {l: v for l, v in opts}
        self.v2l = {v: l for l, v in opts}
        self.addItems([l for l, _ in opts])
        self.setMinimumWidth(260)

    def value(self):
        t = self.text().strip()
        return self.l2v.get(t, t)

    def setv(self, v):
        v = "" if v is None else str(v)
        self.setText(self.v2l.get(v, v))


# ============================================================
# FORM
# ============================================================
class SectionCard(Card):
    """1 mục = 1 thẻ bo góc: tiêu đề + các dòng (nhãn, ô nhập, ghi chú)."""

    def __init__(self, title, parent=None):
        super().__init__(parent)
        self.vl = QVBoxLayout(self)
        self.vl.setContentsMargins(22, 16, 22, 18)
        self.vl.setSpacing(4)
        self.title = SubtitleLabel(title, self)
        self.vl.addWidget(self.title)
        self.hints = []

    def add_row(self, label, widget, hint=None, inline=False):
        box = QWidget(self)
        v = QVBoxLayout(box)
        v.setContentsMargins(0, 10, 0, 0)
        v.setSpacing(4)
        if inline:
            h = QHBoxLayout()
            h.addWidget(BodyLabel(label, box), 1)
            h.addWidget(widget, 0, Qt.AlignRight)
            v.addLayout(h)
        else:
            if label:
                v.addWidget(StrongBodyLabel(label, box))
            v.addWidget(widget)
        if hint:
            hl = CaptionLabel(hint, box)
            hl.setWordWrap(True)
            hl.setTextColor("#7C7488", "#B9B0C4")
            v.addWidget(hl)
        self.vl.addWidget(box)
        return box


class FormBuilder:
    """Dựng các trường theo schema vào các SectionCard; get_all()/set_all() để đọc/ghi."""

    def __init__(self, on_change=None):
        self.w, self.getters, self.setters, self.rows = {}, {}, {}, {}
        self.on_change = on_change or (lambda: None)

    def _changed(self, *_):
        self.on_change()

    def add_field(self, card, key, label, kind, opts=None, hint=None):
        opts = opts or ({} if kind in ("file", "dir", "text") else None)
        if kind in ("str", "int"):
            w = LineEdit(card)
            w.textChanged.connect(self._changed)
            if kind == "int":
                w.setMaximumWidth(220)
            get, st = (lambda w=w: w.text().strip()), (lambda x, w=w: w.setText("" if x is None else str(x)))
            row = card.add_row(label, w, hint)
        elif kind in ("file", "dir"):
            w = PathEdit(kind, opts.get("filter", "Tất cả (*.*)"), opts.get("rel", False), opts.get("clear", False),
                         opts.get("initdir"), card)
            w.changed.connect(self._changed)
            get, st = w.text, w.setText
            row = card.add_row(label, w, hint)
        elif kind == "switch":
            w = SwitchButton(card)
            w.setOnText("Bật")
            w.setOffText("Tắt")
            w.checkedChanged.connect(self._changed)
            get, st = (lambda w=w: w.isChecked()), (lambda x, w=w: w.setChecked(bool(x)))
            row = card.add_row(label, w, hint, inline=True)
        elif kind == "text":
            w = PlainTextEdit(card)
            w.setFixedHeight(int(opts.get("height", 4)) * 22 + 18)
            w.textChanged.connect(self._changed)
            get, st = (lambda w=w: w.toPlainText().strip()), (lambda x, w=w: w.setPlainText("" if x is None else str(x)))
            row = card.add_row(label, w, hint)
        elif kind == "combo_edit":
            w = EditCombo(opts, card)
            w.currentTextChanged.connect(self._changed)
            get, st = w.value, w.setv
            row = card.add_row(label, w, hint)
        else:  # combo
            w = MultiCombo(opts, card)
            w.currentIndexChanged.connect(self._changed)
            get, st = w.value, w.setv
            row = card.add_row(label, w, hint)
        self.w[key], self.getters[key], self.setters[key], self.rows[key] = w, get, st, row
        return w

    def get_all(self):
        return {k: g() for k, g in self.getters.items()}

    def set_all(self, d):
        for k, s in self.setters.items():
            s(d.get(k))


# ============================================================
# HỘP THOẠI
# ============================================================
def amp(t):
    """Nút Qt coi & là phím tắt: gõ && để hiện đúng 1 dấu &."""
    return t.replace("&", "&&")


def ask2(parent, title, text, yes="Đồng ý", no="Huỷ"):
    m = MessageBox(title, text, parent)
    m.yesButton.setText(amp(yes))
    m.cancelButton.setText(amp(no))
    return bool(m.exec_())


def warn(parent, title, text):
    m = MessageBox(title, text, parent)
    m.yesButton.setText("Đã hiểu")
    m.cancelButton.hide()
    m.exec_()


class ChoiceDialog(MessageBoxBase):
    """Hộp thoại có nhiều nút lựa chọn xếp dọc; result_index = nút được bấm (None = huỷ)."""

    def __init__(self, parent, title, text, labels, cancel="Huỷ"):
        super().__init__(parent)
        self.result_index = None
        self.viewLayout.addWidget(SubtitleLabel(title, self))
        lb = BodyLabel(text, self)
        lb.setWordWrap(True)
        self.viewLayout.addWidget(lb)
        self.viewLayout.addSpacing(6)
        for i, name in enumerate(labels):
            b = PrimaryPushButton(amp(name), self) if i == 0 else PushButton(amp(name), self)
            b.clicked.connect(lambda _=False, i=i: self._pick(i))
            self.viewLayout.addWidget(b)
        self.yesButton.hide()
        self.cancelButton.setText(amp(cancel))
        self.widget.setMinimumWidth(460)

    def _pick(self, i):
        self.result_index = i
        self.accept()


def choose(parent, title, text, labels, cancel="Huỷ"):
    d = ChoiceDialog(parent, title, text, labels, cancel)
    d.exec_()
    return d.result_index


def ask3(parent, title, text, yes, no, cancel="Huỷ"):
    """True = nút 1, False = nút 2, None = huỷ."""
    r = choose(parent, title, text, [yes, no], cancel)
    return None if r is None else (r == 0)
