# -*- coding: utf-8 -*-
"""
ngdep_core.py  —  Lõi (engine) của NekoRecord
------------------------------------------------
Giữ nguyên logic của ngdep.py gốc:
  - Phát hiện TikTok live -> tạo broadcast YouTube -> bind stream key -> streamlink | ffmpeg
  - Proc chết mà TikTok vẫn live -> restart (giữ broadcast cũ)
  - TikTok offline -> end broadcast (trừ khi bị revoked)
  - Recover broadcast / PID cũ qua file trạng thái
Khác biệt: mọi cấu hình lấy từ config.json (chỉnh qua UI), mỗi nhóm có thể Chạy/Dừng riêng.
"""

import collections
import copy
import io
import json
import os
import queue
import re
import random
import shlex
import signal
import subprocess
import sys
import threading
import time
import uuid
from datetime import datetime, timezone

IS_WIN = os.name == "nt"
EXE = ".exe" if IS_WIN else ""
NO_WINDOW = getattr(subprocess, "CREATE_NO_WINDOW", 0)
NEW_GROUP = getattr(subprocess, "CREATE_NEW_PROCESS_GROUP", 0)
NEW_CONSOLE = getattr(subprocess, "CREATE_NEW_CONSOLE", 0)

STATE_STOPPED = "STOPPED"
STATE_STARTING = "STARTING"
STATE_OFFLINE = "OFFLINE"
STATE_LIVE = "LIVE"
STATE_ERROR = "ERROR"

VALID_PRIVACY = ("public", "unlisted", "private")


# ============================================================
# ĐƯỜNG DẪN / CẤU HÌNH
# ============================================================

APP_VERSION = "dev"        # workflow GitHub tự thay bằng số phiên bản khi build release

DEV_INFO = {               # thông tin nhà phát triển (hiện ở trang “Giới thiệu” của app và tab Cài đặt trên web)
    "name": "Neko Archive",
    "links": [
        ["YouTube", "https://youtube.com/@meotong.015"],
        ["TikTok", "https://www.tiktok.com/@meotong.015"],
        ["Threads", "https://www.threads.com/@andanhbacham"],
        ["Facebook", "https://www.facebook.com/share/1G1iaYXicB/"],
    ],
}


def resource_path(name):
    """File đi kèm app (logo, icon): trong exe onefile nằm ở thư mục tạm _MEIPASS, khi chạy từ mã nguồn nằm cạnh file .py."""
    base = getattr(sys, "_MEIPASS", None) or os.path.dirname(os.path.abspath(__file__))
    return os.path.join(base, name)


def _resume_file():
    return os.path.join(app_dir(), "resume_after_update.json")


def save_resume(ids):
    """Lưu danh sách nhóm đang chạy để bản mới tự chạy lại sau khi cập nhật."""
    try:
        with open(_resume_file(), "w", encoding="utf-8") as f:
            json.dump(list(ids), f)
    except Exception:
        pass


def pop_resume():
    p = _resume_file()
    try:
        with open(p, encoding="utf-8") as f:
            ids = json.load(f)
        os.remove(p)
        return [str(i) for i in ids] if isinstance(ids, list) else []
    except Exception:
        return []


def app_dir():
    """Thư mục chứa exe (hoặc file .py khi chạy thử)."""
    if getattr(sys, "frozen", False):
        return os.path.dirname(sys.executable)
    return os.path.dirname(os.path.abspath(__file__))


CONFIG_PATH = os.path.join(app_dir(), "config.json")
LOG_FILE = os.path.join(app_dir(), "ngdep.log")


def resolve_path(p):
    """Đường dẫn tương đối -> tính từ thư mục app."""
    if not p:
        return p
    if os.path.isabs(p):
        return p
    return os.path.join(app_dir(), p)


TOKEN_DIR = "tokens"       # thư mục chứa file token OAuth (.json)
COOKIE_DIR = "cookies"     # thư mục chứa file cookies TikTok (.txt)
LOGS_DIR = "logs"          # thư mục chứa log stderr của streamlink / ffmpeg từng nhóm
WM_DIR = "watermark"       # thư mục chứa logo watermark tải lên
THUMB_DIR = "thumbnails"   # thư mục ảnh thumbnail (đặt tên theo tên nhóm)
REC_DIR = "recordings"     # thư mục mặc định chứa video quay về máy


def ensure_dirs():
    for d in (TOKEN_DIR, COOKIE_DIR, LOGS_DIR, WM_DIR, THUMB_DIR):
        try:
            os.makedirs(os.path.join(app_dir(), d), exist_ok=True)
        except Exception:
            pass


def list_folder(sub, exts):
    """File trong thư mục con của app -> [(giá trị lưu vào cấu hình, tên hiển thị)]."""
    base = os.path.join(app_dir(), sub)
    try:
        names = sorted(os.listdir(base), key=str.lower)
    except Exception:
        return []
    return [(f"{sub}/{n}", n) for n in names
            if n.lower().endswith(exts) and os.path.isfile(os.path.join(base, n))]


def migrate_to_folders(cfg):
    """Chép file token/cookies đang nằm thẳng trong thư mục app vào tokens/ và cookies/, trỏ cấu hình sang bản mới
    (giữ nguyên file gốc). Trả về số file đã chuyển."""
    import shutil
    moved = {}

    def fix(holder, key, sub):
        v = str(holder.get(key) or "").strip()
        if not v or os.path.isabs(v) or "/" in v or "\\" in v:
            return
        src = os.path.join(app_dir(), v)
        if not os.path.isfile(src):
            return
        dst_rel = f"{sub}/{v}"
        dst = os.path.join(app_dir(), sub, v)
        try:
            if not os.path.exists(dst):
                shutil.copy2(src, dst)
            holder[key] = dst_rel
            moved[v] = dst_rel
        except Exception:
            pass
    for g in cfg.get("groups", []):
        fix(g, "token_file", TOKEN_DIR)
        fix(g, "cookies_file", COOKIE_DIR)
        for t in g.get("extra_targets") or []:
            fix(t, "token_file", TOKEN_DIR)
    return len(moved)


def rel_if_inside(p):
    """Nếu file nằm trong thư mục app thì trả về đường dẫn tương đối cho gọn."""
    try:
        base = os.path.abspath(app_dir())
        full = os.path.abspath(p)
        if os.path.commonpath([base, full]) == base:
            return os.path.relpath(full, base)
    except Exception:
        pass
    return p


# Lệnh mặc định — sửa tự do trong Cài đặt (chung) hoặc riêng từng nhóm.
# Biến dùng được: {streamlink} {ffmpeg} {url} {user} {quality} {key} {rtmp} {plugin_dir}
DEFAULT_SL = "{streamlink} --ringbuffer-size 128M --plugin-dir {plugin_dir} --stdout {url} {quality}"
DEFAULT_FF = ("{ffmpeg} -threads 2 -hide_banner -loglevel error -i pipe:0 "
              "-c:v copy -c:a aac -b:a 128k -aac_coder fast -af aresample=async=1 -f flv {rtmp}/{key}")

# Watermark logo: chèn vào video đẩy lên YouTube (ffmpeg phải mã hoá lại video 1 lần).
WM_CORNERS = ("br", "bl", "tr", "tl")
WM_PRESETS = ("ultrafast", "superfast", "veryfast")

DEFAULT_SETTINGS = {
    # đường dẫn
    "thumbnail_dir":    THUMB_DIR,   # tương đối = cạnh file exe
    "live_plugin_dir":  "",          # trống = không dùng plugin tuỳ chỉnh của streamlink
    "state_file":       "NW_broadcast_state.json",
    "streamlink_path":  "streamlink",
    "ffmpeg_path":      "ffmpeg",
    # mặc định cho nhóm
    "default_privacy_on_create": "public",
    "default_privacy_on_end":    "public",     # public/unlisted/private/keep
    "default_quality":    "best",
    "default_record_format": "mkv",   # định dạng quay file mặc định cho nhóm (mkv / mp4 / ts)
    "default_resolution": "1440p",
    "default_framerate":  "60fps",
    "default_category":   "24",
    "default_description": "{hashtag}",
    "date_format": "%d/%m/%Y",
    # thời gian
    "poll_interval":  60,
    "poll_jitter":    30,
    "stagger_delay":  3,
    "retry_interval": 15,
    "retry_count":    5,
    # streaming nâng cao
    "show_cmd":        False,
    "rtmp_url":        "rtmp://a.rtmp.youtube.com/live2",
    "streamlink_cmd":  DEFAULT_SL,
    "ffmpeg_cmd":      DEFAULT_FF,
    "max_thumbnail_mb": 2,
    # watermark logo
    "watermark_enabled": False,
    "watermark_path":    "",          # file PNG, nên là nền trong suốt
    "watermark_width":   220,         # chiều rộng logo (px)
    "watermark_margin":  24,          # cách mép video (px)
    "watermark_corner":  "br",        # br/bl/tr/tl
    "watermark_preset":  "ultrafast", # x264 preset: nhẹ nhất -> nét nhất
    "watermark_bitrate": 6000,        # kbps
    # app
    "appearance": "light",
    "auto_start": False,
    "auto_update_check": True,      # mỗi lần mở app tự kiểm tra bản mới trên GitHub
    "auto_update_tools": True,      # tự tải ffmpeg + streamlink bản mới nhất (mỗi lần mở app và mỗi 24 giờ)
    # điều khiển từ xa qua web (điện thoại / trình duyệt)
    "web_enabled":  False,
    "web_host":     "0.0.0.0",
    "web_port":     8080,
    "web_password": "",
}

GROUP_DEFAULTS = {
    "enabled": True,
    "name": "",
    "tiktok_username": "",
    "cookies_file": "",          # tuỳ chọn: file cookies.txt (Netscape) cho streamlink; trống = không dùng
    "live_plugin_dir": "",       # tuỳ chọn: thư mục plugin LIVE riêng của nhóm; trống = dùng thư mục chung (Cài đặt)
    # --- hẹn giờ bật/tắt theo dõi ---
    "schedule_on": False,
    "schedule_days": "all",      # all / weekdays / weekend / mon..sun
    "schedule_start": "08:00",   # HH:MM — giờ bật theo dõi
    "schedule_end": "23:00",     # HH:MM — giờ tắt (nhỏ hơn giờ bật = qua đêm)
    "schedule_end_mode": "wait", # wait: đang live thì chờ live xong rồi tắt | now: tắt ngay + kết thúc live
    # --- chuyển phiên live YouTube sau N giờ (né giới hạn 12 giờ), không tắt streamlink/ffmpeg ---
    "rollover_on": False,
    "rollover_after": "11:45:00",
    # --- chế độ nhóm: "record" = chỉ quay video lưu ổ cứng | "youtube" = chỉ live YouTube | "both" = cả hai.
    #     Để trống = tự suy từ record_on (nhóm tạo ở bản cũ). record_on luôn được đồng bộ theo mode khi lưu. ---
    "mode": "",
    # --- quay video về ổ cứng máy (ghi thêm 1 bản song song với việc đẩy YouTube) ---
    "record_on": False,
    "record_dir": "",            # trống = recordings/<tên nhóm> cạnh file exe
    "record_format": "default",  # default = theo Cài đặt chung | mkv (an toàn khi crash/mất điện) | mp4 (phân mảnh) | ts
    "record_segment": "0",       # chia file mỗi N phút; 0 = 1 file cho cả phiên
    "token_file": "",
    "title_template": "《{date}》 {name}",
    "description": "",
    "quality": "default",
    "thumbnail": "",
    "playlist_id": "",
    "add_to_playlist": True,
    "stream_name": "",
    # --- phiên live thêm: dùng chung 1 luồng streamlink, đẩy sang nhiều key / nhiều kênh ---
    "extra_targets": [],
    "privacy_on_create": "default",
    "privacy_on_end": "default",
    "stream_resolution": "default",
    "stream_framerate": "default",
    "category_id": "default",
    # --- lệnh riêng của nhóm (để trống = dùng lệnh chung trong Cài đặt) ---
    "streamlink_cmd": "",
    "ffmpeg_cmd": "",
}



def new_id():
    return uuid.uuid4().hex[:8]


GROUP_MODES = ("record", "youtube", "both")
MODE_LABELS = {"record": "Quay video lưu vào ổ cứng", "youtube": "Live lên YouTube", "both": "Cả hai (live YouTube + quay file)"}


def group_mode(c):
    m = str(c.get("mode") or "").strip().lower()
    if m in GROUP_MODES:
        return m
    return "both" if c.get("record_on") else "youtube"


def uses_youtube(c):
    return group_mode(c) != "record"


def uses_record(c):
    return group_mode(c) != "youtube"


def sync_mode(g):
    """Chốt mode và đồng bộ record_on theo mode (record_on là cờ cũ mà phần còn lại của code vẫn đọc)."""
    g["mode"] = group_mode(g)
    g["record_on"] = g["mode"] != "youtube"
    return g


def make_group(**kw):
    g = copy.deepcopy(GROUP_DEFAULTS)
    g.update(kw)
    g.setdefault("id", new_id())
    return sync_mode(g)


TARGET_TEXT = ("token_file", "stream_name", "title_template", "description", "thumbnail", "playlist_id")
TARGET_SENTINEL = ("category_id", "privacy_on_create", "privacy_on_end", "stream_resolution", "stream_framerate")


def clean_targets(lst):
    """Chuẩn hoá danh sách phiên live thêm. Mỗi phiên = 1 token + cài đặt YouTube riêng.
    Ô trống / 'default' = dùng theo nhóm."""
    out = []
    for t in lst or []:
        if not isinstance(t, dict):
            continue
        n = {"id": str(t.get("id") or new_id())}
        for k in TARGET_TEXT:
            n[k] = str(t.get(k) or "").strip()
        for k in TARGET_SENTINEL:
            v = str(t.get(k) or "").strip()
            n[k] = v or "default"
        out.append(n)
    return out


def group_targets(c):
    """Danh sách phiên live của nhóm. Phiên đầu ('main') = cài đặt của chính nhóm.
    Phiên thêm: bỏ trống token = cùng kênh chính; bỏ trống tên stream = tên nhóm."""
    main_tok = (c.get("token_file") or "").strip()
    out = [{"tid": "main", "token_file": main_tok,
            "stream_name": (c.get("stream_name") or "").strip() or c["name"]}]
    for t in clean_targets(c.get("extra_targets")):
        d = dict(t)
        d["tid"] = d.pop("id")
        d["token_file"] = d["token_file"] or main_tok
        d["stream_name"] = d["stream_name"] or c["name"]
        out.append(d)
    return out


def target_cfg(c, spec):
    """Cấu hình hiệu lực của 1 phiên = cấu hình nhóm (đã resolve), ghi đè bằng cài đặt riêng của phiên."""
    c2 = dict(c)
    c2["stream_name"] = spec["stream_name"]
    for k in ("title_template", "description", "thumbnail"):
        if (spec.get(k) or "").strip():
            c2[k] = spec[k].strip()
    if not _dflt(spec.get("category_id")):
        c2["category_id"] = spec["category_id"]
    if spec.get("privacy_on_create") in VALID_PRIVACY:
        c2["privacy_on_create"] = spec["privacy_on_create"]
    pe = spec.get("privacy_on_end")
    if pe == "keep":
        c2["privacy_on_end"] = None
    elif pe in VALID_PRIVACY:
        c2["privacy_on_end"] = pe
    for k in ("stream_resolution", "stream_framerate"):
        if not _dflt(spec.get(k)):
            c2[k] = spec[k]
    if spec["tid"] != "main":
        c2["playlist_id"] = (spec.get("playlist_id") or "").strip()   # playlist ID là của từng kênh
    return c2


def default_config():
    # 1 nhóm mẫu để người dùng mới điền username TikTok + chọn token YouTube
    groups = [make_group(name="Nhóm 1", tiktok_username="", token_file="",
                         title_template="《{date}》 {name}", quality="best")]
    return {"version": 1, "settings": copy.deepcopy(DEFAULT_SETTINGS), "groups": groups}


def _migrate_commands(old):
    """Chuyển các ô cũ (ring buffer, threads, tuỳ chọn ffmpeg…) thành 2 dòng lệnh mới."""
    tpl = (old.get("command_template") or "").strip()
    if "|" in tpl and "{streamlink}" in tpl:
        a, b = tpl.split("|", 1)
        return {"streamlink_cmd": a.strip(), "ffmpeg_cmd": b.strip()}
    ring = old.get("ringbuffer_size", "128M")
    extra = (old.get("streamlink_extra") or "").strip()
    thr = old.get("ffmpeg_threads", 2)
    opts = old.get("ffmpeg_opts", "-c:v copy -c:a aac -b:a 128k -aac_coder fast -af aresample=async=1")
    ll = "-loglevel error " if old.get("ffmpeg_loglevel_error", True) else ""
    return {
        "streamlink_cmd": f"{{streamlink}} --ringbuffer-size {ring} --plugin-dir {{plugin_dir}} {extra} --stdout {{url}} {{quality}}".replace("  ", " "),
        "ffmpeg_cmd": f"{{ffmpeg}} -threads {thr} -hide_banner {ll}-i pipe:0 {opts} -f flv {{rtmp}}/{{key}}",
    }


def load_config():
    ensure_dirs()
    cfg = None
    if os.path.isfile(CONFIG_PATH):
        try:
            with open(CONFIG_PATH, "r", encoding="utf-8") as f:
                cfg = json.load(f)
        except Exception:
            try:
                os.replace(CONFIG_PATH, CONFIG_PATH + ".broken")
            except Exception:
                pass
            cfg = None
    if not isinstance(cfg, dict):
        cfg = default_config()
        save_config(cfg)
        return cfg
    settings = copy.deepcopy(DEFAULT_SETTINGS)
    old = cfg.get("settings") or {}
    settings.update(old)
    if "streamlink_cmd" not in old and "ffmpeg_cmd" not in old:
        settings.update(_migrate_commands(old))
    groups = []
    for g in cfg.get("groups") or []:
        ng = copy.deepcopy(GROUP_DEFAULTS)
        ng.update(g)
        if not ng.get("id"):
            ng["id"] = new_id()
        ng["extra_targets"] = clean_targets(ng.get("extra_targets"))
        sync_mode(ng)
        groups.append(ng)
    out = {"version": 1, "settings": settings, "groups": groups}
    ensure_dirs()
    if migrate_to_folders(out):
        save_config(out)
    return out


_cfg_lock = threading.Lock()


def save_config(cfg):
    for g in cfg.get("groups") or []:
        sync_mode(g)
    with _cfg_lock:                     # GUI và web có thể lưu cùng lúc
        tmp = CONFIG_PATH + ".tmp"
        with open(tmp, "w", encoding="utf-8") as f:
            json.dump(cfg, f, ensure_ascii=False, indent=2)
        os.replace(tmp, CONFIG_PATH)


# ============================================================
# LOG
# ============================================================

LOG_QUEUE: "queue.Queue" = queue.Queue()
_log_lock = threading.Lock()
LOG_RING = collections.deque(maxlen=1500)      # cho web đọc nhật ký (GUI vẫn dùng LOG_QUEUE)
_log_seq = [0]

try:
    if os.path.isfile(LOG_FILE) and os.path.getsize(LOG_FILE) > 5 * 1024 * 1024:
        os.replace(LOG_FILE, LOG_FILE + ".old")
except Exception:
    pass


def _guess_level(msg):
    m = msg.lower()
    if "lỗi" in m or "thất bại" in m or "exception" in m:
        return "error"
    if "cảnh báo" in m or "miss" in m or "bỏ qua" in m or "revoked" in m:
        return "warn"
    if " ok" in m or m.startswith("ok") or "đã end" in m or "đã tạo" in m or "broadcast:" in m:
        return "ok"
    return "info"


def log(tag, msg, level=None):
    level = level or _guess_level(msg)
    now = datetime.now()
    LOG_QUEUE.put((now.strftime("%H:%M:%S"), tag, msg, level))
    with _log_lock:
        _log_seq[0] += 1
        LOG_RING.append((_log_seq[0], now.strftime("%H:%M:%S"), tag, msg, level))
    try:
        with _log_lock, open(LOG_FILE, "a", encoding="utf-8") as f:
            f.write(f"[{now.strftime('%Y-%m-%d %H:%M:%S')}] [{tag}] {msg}\n")
    except Exception:
        pass


# ============================================================
# TIỆN ÍCH
# ============================================================

def ordered_groups(cfg):
    """Thứ tự hiển thị: nhóm ĐANG BẬT lên trên, nhóm đã tắt xuống dưới; trong mỗi phần giữ thứ tự cấu hình."""
    gs = cfg.get("groups", [])
    return [g for g in gs if g.get("enabled", True)] + [g for g in gs if not g.get("enabled", True)]


def move_group(cfg, gid, delta):
    """Dời nhóm lên (delta=-1) / xuống (+1) 1 vị trí trong danh sách hiển thị, chỉ trong cùng phần bật/tắt.
    Trả về True nếu có thay đổi (chưa lưu file)."""
    og = ordered_groups(cfg)
    ids = [g["id"] for g in og]
    if gid not in ids:
        return False
    i = ids.index(gid)
    j = i + (1 if delta > 0 else -1)
    if j < 0 or j >= len(og) or bool(og[j].get("enabled", True)) != bool(og[i].get("enabled", True)):
        return False
    gs = cfg["groups"]
    a, b = gs.index(og[i]), gs.index(og[j])
    gs[a], gs[b] = gs[b], gs[a]
    return True


def make_hashtag(name):
    """V-WORLD 019 -> #vworld019"""
    return "#" + name.lower().replace(" ", "").replace("-", "")


def render_template(t, name, username, date_fmt="%d/%m/%Y"):
    """Biến: {date} {time} {name} {user} {hashtag}"""
    now = datetime.now()
    try:
        d = now.strftime(date_fmt)
    except Exception:
        d = now.strftime("%d/%m/%Y")
    rep = {
        "{date}": d, "{time}": now.strftime("%H:%M"),
        "{name}": name, "{user}": username, "{tiktok_username}": username, "{username}": username,
        "{hashtag}": make_hashtag(name),
    }
    for k, v in rep.items():
        t = t.replace(k, v)
    return t


def parse_username(s):
    """Chấp nhận '@abc', 'abc', hoặc cả link tiktok."""
    s = (s or "").strip()
    if "tiktok.com/" in s:
        s = s.split("tiktok.com/", 1)[1]
    s = s.split("?", 1)[0].split("/live", 1)[0].strip("/")
    return s.lstrip("@").strip()


def q(path):
    """Bọc dấu ngoặc kép nếu đường dẫn có khoảng trắng."""
    path = (path or "").strip()
    if not IS_WIN:
        return path if path[:1] in "'\"" else shlex.quote(path)
    if " " in path and not path.startswith('"'):
        return f'"{path}"'
    return path


def _dflt(v):
    return v in (None, "", "default")


def plugin_dir_for(c, S, kind):
    """Thư mục plugin streamlink LIVE của nhóm. kind = 'live'.
    Ưu tiên thư mục riêng của nhóm (tương đối -> tính từ thư mục app); trống -> dùng thư mục chung trong Cài đặt."""
    own = str((c or {}).get(f"{kind}_plugin_dir") or "").strip()
    if own:
        return resolve_path(own)
    return S.get(f"{kind}_plugin_dir", "")


# ---------- hẹn giờ & chuyển phiên: tiện ích thời gian ----------
DAY_SETS = {
    "all": (0, 1, 2, 3, 4, 5, 6), "weekdays": (0, 1, 2, 3, 4), "weekend": (5, 6),
    "mon": (0,), "tue": (1,), "wed": (2,), "thu": (3,), "fri": (4,), "sat": (5,), "sun": (6,),
}
DAY_OPTS = [("Hằng ngày", "all"), ("Thứ 2 – Thứ 6", "weekdays"), ("Thứ 7 + Chủ nhật", "weekend"),
            ("Chỉ Thứ 2", "mon"), ("Chỉ Thứ 3", "tue"), ("Chỉ Thứ 4", "wed"), ("Chỉ Thứ 5", "thu"),
            ("Chỉ Thứ 6", "fri"), ("Chỉ Thứ 7", "sat"), ("Chỉ Chủ nhật", "sun")]
END_MODE_OPTS = [("Chờ live xong rồi mới tắt", "wait"), ("Tắt ngay & kết thúc live", "now")]
ROLL_MIN, ROLL_MAX = 5 * 60, 11 * 3600 + 55 * 60      # 00:05:00 .. 11:55:00 (YouTube giới hạn 12 giờ/phiên)
ROLL_STEP_LIMIT = 12                                   # số lần thử chuyển phiên tối đa (mỗi lần cách 60s)


def parse_hms(s):
    """'08:30' / '11:45:00' / '11h45' -> số giây trong ngày; sai định dạng -> None."""
    m = re.fullmatch(r"(\d{1,2}):(\d{2})(?::(\d{2}))?", str(s or "").strip().lower().replace("h", ":"))
    if not m:
        return None
    h, mi, se = int(m.group(1)), int(m.group(2)), int(m.group(3) or 0)
    return h * 3600 + mi * 60 + se if (h < 24 and mi < 60 and se < 60) else None


def fmt_hms(sec):
    sec = int(max(0, sec))
    return f"{sec // 3600:d}:{sec % 3600 // 60:02d}:{sec % 60:02d}"


def schedule_active(c, now=None):
    """None = nhóm không hẹn giờ (hoặc cấu hình sai); True/False = bây giờ có nằm trong khung giờ chạy không.
    Khung qua đêm (vd 20:00 -> 02:00): ngày áp dụng là ngày BẮT ĐẦU."""
    if not c.get("schedule_on"):
        return None
    a, b = parse_hms(c.get("schedule_start")), parse_hms(c.get("schedule_end"))
    if a is None or b is None or a == b:
        return None
    days = DAY_SETS.get(c.get("schedule_days") or "all", DAY_SETS["all"])
    now = now or datetime.now()
    t, wd = now.hour * 3600 + now.minute * 60 + now.second, now.weekday()
    if a < b:
        return wd in days and a <= t < b
    return (wd in days and t >= a) or (((wd - 1) % 7) in days and t < b)


def schedule_label(c):
    lab = dict((v, k) for k, v in DAY_OPTS).get(c.get("schedule_days") or "all", "Hằng ngày")
    return f"{c.get('schedule_start')}–{c.get('schedule_end')} · {lab}"


def validate_group_times(d):
    """Kiểm tra các ô hẹn giờ / chuyển phiên của nhóm. Trả về danh sách lỗi (rỗng = ổn)."""
    errs = []
    if d.get("schedule_on"):
        a, b = parse_hms(d.get("schedule_start")), parse_hms(d.get("schedule_end"))
        if a is None or b is None:
            errs.append("Hẹn giờ: giờ bật / giờ tắt phải có dạng HH:MM (ví dụ 08:00).")
        elif a == b:
            errs.append("Hẹn giờ: giờ bật và giờ tắt không được trùng nhau.")
        if (d.get("schedule_days") or "all") not in DAY_SETS:
            errs.append("Hẹn giờ: giá trị “Ngày áp dụng” không hợp lệ.")
        if (d.get("schedule_end_mode") or "wait") not in ("wait", "now"):
            errs.append("Hẹn giờ: giá trị “Khi hết giờ mà đang live” không hợp lệ.")
    if d.get("rollover_on"):
        r = parse_hms(d.get("rollover_after"))
        if r is None or not (ROLL_MIN <= r <= ROLL_MAX):
            errs.append(f"Chuyển phiên: thời gian phải dạng HH:MM:SS trong khoảng {fmt_hms(ROLL_MIN)} – {fmt_hms(ROLL_MAX)}.")
    if uses_record(d):
        rd = str(d.get("record_dir") or "").strip()
        if rd and (has_cmd_unsafe(rd) or any(ch in rd for ch in "|[]'")):
            errs.append("Quay file: đường dẫn thư mục có ký tự không hợp lệ (& | < > ^ % \" [ ] ').")
        seg = str(d.get("record_segment") or "0").strip()
        if not seg.isdigit() or int(seg) > 1440:
            errs.append("Quay file: số phút chia file phải là số nguyên từ 0 đến 1440 (0 = không chia).")
        if (d.get("record_format") or "default") not in RECORD_FORMATS + ("default",):
            errs.append("Quay file: định dạng phải là mặc định, mkv, mp4 hoặc ts.")
    return errs


class AttachedProc:
    """Giả lập Popen để attach lại proc cũ theo PID."""
    def __init__(self, pid):
        self.pid = pid
        self.returncode = None

    def poll(self):
        if not IS_WIN:
            try:                              # sau khi app tự khởi động lại, stream cũ vẫn là tiến trình CON của app:
                r, _ = os.waitpid(self.pid, os.WNOHANG)     # nó thoát mà không ai "thu" thì thành zombie, kill(pid,0) vẫn báo sống
                if r == self.pid:
                    self.returncode = 0
                    return 0
            except ChildProcessError:
                pass                          # không phải con của app (init đã thu hộ) -> kiểm tra như thường
            except OSError:
                pass
            try:
                with open(f"/proc/{self.pid}/stat", "rb") as f:
                    if f.read().rsplit(b")", 1)[-1].split()[:1] == [b"Z"]:
                        self.returncode = 0
                        return 0
            except OSError:
                pass
            try:
                os.kill(self.pid, 0)          # tín hiệu 0 = chỉ kiểm tra tiến trình còn sống không
                return None
            except PermissionError:
                return None
            except OSError:
                self.returncode = 0
                return 0
        try:
            chk = subprocess.run(
                ["tasklist", "/FI", f"PID eq {self.pid}", "/NH"],
                capture_output=True, text=True, errors="replace",
                creationflags=NO_WINDOW, stdin=subprocess.DEVNULL,
            )
            if str(self.pid) in chk.stdout:
                return None
        except Exception:
            pass
        self.returncode = 0
        return 0


class StateStore:
    """File trạng thái broadcast/PID để recover khi mở lại app.
    Khoá theo ID nhóm (không theo username -> 2 nhóm trùng username vẫn không đè nhau).
    Mỗi nhóm: 1 PID (1 luồng streamlink|ffmpeg) + nhiều broadcast: {tid: bid}."""
    def __init__(self, path_getter):
        self._path = path_getter
        self.lock = threading.Lock()

    def _load(self):
        p = self._path()
        if not os.path.exists(p):
            return {}
        try:
            with open(p, encoding="utf-8") as f:
                return json.load(f)
        except Exception:
            return {}

    def _write(self, data):
        with open(self._path(), "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)

    def save(self, gid, name, bids, pid=None, since_ts=None):
        with self.lock:
            data = self._load()
            data[gid] = {"name": name, "bids": dict(bids), "pid": pid, "status": "LIVE",
                         "since": datetime.now().strftime("%H:%M:%S"), "since_ts": since_ts}
            self._write(data)

    def clear(self, *keys):
        with self.lock:
            data = self._load()
            for k in keys:
                if k:
                    data.pop(k, None)
            self._write(data)

    def get(self, gid, legacy_user=None):
        """Trả {'bids': {tid: bid}, 'pid': pid} hoặc None. legacy_user: đọc được file trạng thái bản cũ (khoá theo username)."""
        data = self._load()
        e = data.get(gid)
        if e is None and legacy_user:
            e = data.get(legacy_user)
        if e is None:
            return None
        if not isinstance(e, dict):
            return {"bids": {"main": e}, "pid": None}
        if "bids" in e:
            return {"bids": e.get("bids") or {}, "pid": e.get("pid"), "since_ts": e.get("since_ts")}
        bid = e.get("bid") or e.get("broadcast_id")
        return {"bids": {"main": bid} if bid else {}, "pid": e.get("pid")}


# ============================================================
# TIKTOK CHECK
# ============================================================

def cookie_arg(cookies_file):
    """'--http-cookies "<file>"' cho streamlink; rỗng nếu không dùng cookies hoặc không thấy file."""
    f = resolve_path((cookies_file or "").strip())
    return f'--http-cookies "{f}"' if f and os.path.isfile(f) else ""


def _http_get_text(url, referer=None, timeout=15):
    """GET một URL public của TikTok, trả về text hoặc None nếu lỗi."""
    try:
        import urllib.request
        req = urllib.request.Request(url, headers={
            "User-Agent": "Mozilla/5.0 (Linux; Android 13; Pixel 6) AppleWebKit/537.36 "
                          "(KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36",
            "Accept": "application/json, text/html",
            "Accept-Language": "en-US,en;q=0.9",
        })
        if referer:
            req.add_header("Referer", referer)
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return resp.read().decode("utf-8", "replace")
    except Exception:
        return None


def _first_non_empty(*values):
    for v in values:
        if v is not None and str(v).strip() not in ("", "null", "0"):
            return str(v).strip()
    return None


def check_tiktok_live_api(username):
    """Kiểm tra TikTok live qua API/HTML public (giống NekoRecord), không cần streamlink.

    Trả về True/False nếu kết luận được, None nếu không chắc -> caller fallback streamlink.
    """
    user = (username or "").strip().lstrip("@")
    if not user:
        return False

    # 1. api-live/user/room
    api_live = None
    room_id = None
    try:
        import json as _json
        body = _http_get_text(
            f"https://www.tiktok.com/api-live/user/room/?aid=1988&sourceType=54&uniqueId={user}",
            referer=f"https://www.tiktok.com/@{user}/live",
        )
        if body:
            root = _json.loads(body)
            data = root.get("data") or {}
            live_room = data.get("liveRoom") or {}
            user_obj = data.get("user") or {}
            room_info = data.get("roomInfo") or {}
            room_id = _first_non_empty(
                live_room.get("roomId"), user_obj.get("roomId"), room_info.get("roomId"),
            )
            status = live_room.get("status", -1)
            if status is None:
                status = -1
            is_live = (status == 2) or (live_room.get("live") is True) or \
                      (status != 4 and room_id is not None)
            api_live = bool(is_live)
    except Exception:
        api_live = None

    if api_live is True:
        return True

    # 2. webcast/room/check_alive
    if room_id:
        try:
            import json as _json
            body2 = _http_get_text(
                f"https://webcast.tiktok.com/webcast/room/check_alive/?aid=1988&room_ids={room_id}",
                referer="https://www.tiktok.com/",
            )
            if body2:
                arr = (_json.loads(body2).get("data") or [])
                if arr:
                    alive = arr[0].get("alive")
                    if alive is True:
                        return True
                    if alive is False:
                        # TikTok báo rõ offline -> kết luận offline (trừ khi html nói khác)
                        pass
        except Exception:
            pass

    # 3. trang HTML live
    try:
        body3 = _http_get_text(f"https://www.tiktok.com/@{user}/live")
        if body3:
            m = re.search(r'\"roomId\":\"(\d+)\"', body3)
            if not m:
                m = re.search(r'"roomId":"(\d+)"', body3)
            html_room = m.group(1) if m else None
            html_live = ('\"statusCode\":2' in body3) or ('"statusCode":2' in body3) or \
                        ('\"status\":2' in body3) or ('"status":2' in body3)
            if html_live:
                return True
    except Exception:
        pass

    if api_live is False:
        return False
    return None


def tiktok_live_state(username):
    """Cùng cách kiểm tra như lúc dò live, nhưng 3 giá trị: True = đang live, False = TikTok báo rõ đã hết, None = không chắc (lỗi mạng...)."""
    try:
        return check_tiktok_live_api(username)
    except Exception as e:
        log(username, f"check_live_api lỗi: {e}")
        return None


def check_tiktok_live(username, S=None, cookies_file=None, plugin_dir=None):
    """Kiểm tra TikTok có live không qua API/HTML public (không cần streamlink/plugin)."""
    try:
        return bool(check_tiktok_live_api(username))
    except Exception as e:
        log(username, f"check_live_api lỗi: {e}")
        return False


# ============================================================
# YOUTUBE
# ============================================================

def get_youtube_service(token_path):
    from google.oauth2.credentials import Credentials
    from googleapiclient.discovery import build
    creds = Credentials.from_authorized_user_file(token_path)
    return build("youtube", "v3", credentials=creds)


def test_token(token_path):
    """Trả về tên kênh YouTube của token (ném lỗi nếu hỏng)."""
    yt = get_youtube_service(resolve_path(token_path))
    r = yt.channels().list(part="snippet", mine=True).execute()
    items = r.get("items", [])
    if not items:
        return "(token hợp lệ nhưng không có kênh)"
    return items[0]["snippet"]["title"]


def stream_cdn_values(c):
    """(resolution, frameRate); lệch cặp variable/thủ công -> về tự động."""
    res, fps = c["stream_resolution"], c["stream_framerate"]
    if (res == "variable") != (fps == "variable"):
        return "variable", "variable"
    return res, fps


def resolve_stream(youtube, c, tag):
    from googleapiclient.errors import HttpError
    want = (c.get("stream_name") or c["name"]).strip()
    page = None
    while True:
        resp = None
        for attempt in range(1, 4):
            try:
                resp = youtube.liveStreams().list(
                    part="id,snippet,cdn", mine=True, maxResults=50, pageToken=page,
                ).execute()
                break
            except HttpError as e:
                code = getattr(e, "status_code", None) or getattr(getattr(e, "resp", None), "status", None)
                log(tag, f"liveStreams.list lỗi {code} (lần {attempt}/3)")
                if code in (500, 502, 503) and attempt < 3:
                    time.sleep(5 * attempt)
                else:
                    raise
        for it in resp.get("items", []):
            if it.get("snippet", {}).get("title", "").lower() == want.lower():
                key = it.get("cdn", {}).get("ingestionInfo", {}).get("streamName", "")
                log(tag, f"OK stream key: '{it['snippet']['title']}' (...{key[-6:]})")
                return it["id"], key
        page = resp.get("nextPageToken")
        if not page:
            break

    res, fps = stream_cdn_values(c)
    log(tag, f"MISS stream '{want}' -> tạo stream key mới [{res} / {fps}]")
    new = youtube.liveStreams().insert(
        part="snippet,cdn",
        body={"snippet": {"title": want},
              "cdn": {"frameRate": fps, "ingestionType": "rtmp", "resolution": res}},
    ).execute()
    key = new["cdn"]["ingestionInfo"]["streamName"]
    log(tag, f"Đã tạo stream mới {new['id']} (...{key[-6:]})")
    return new["id"], key


def resolve_playlist(youtube, c, S, tag):
    if (c.get("playlist_id") or "").strip():
        return c["playlist_id"].strip()
    name, page = c["name"], None
    while True:
        resp = youtube.playlists().list(
            part="id,snippet", mine=True, maxResults=50, pageToken=page).execute()
        for it in resp.get("items", []):
            if it["snippet"]["title"].lower() == name.lower():
                log(tag, f"Playlist OK: {it['id']}")
                return it["id"]
        page = resp.get("nextPageToken")
        if not page:
            break
    desc = render_template(S["default_description"], name, c["tiktok_username"], S["date_format"])
    new = youtube.playlists().insert(
        part="snippet,status",
        body={"snippet": {"title": name, "description": desc},
              "status": {"privacyStatus": "public"}},
    ).execute()
    log(tag, f"Playlist mới: {new['id']}")
    return new["id"]


def find_thumbnail(c, S, tag):
    p = (c.get("thumbnail") or "").strip()
    if p:
        p = resolve_path(p)
        if os.path.isfile(p):
            return p
        log(tag, f"Cảnh báo: không thấy thumbnail '{p}' -> bỏ qua")
        return None
    for ext in ("jpg", "jpeg", "png", "webp"):
        path = os.path.join(resolve_path(S["thumbnail_dir"]), f"{c['name']}.{ext}")
        if os.path.isfile(path):
            return path
    return None


def compress_image_if_needed(file_path, max_bytes):
    with open(file_path, "rb") as f:
        raw = f.read()
    if len(raw) <= max_bytes:
        mime = "image/png" if file_path.lower().endswith(".png") else "image/jpeg"
        return raw, mime
    from PIL import Image                  # chỉ cần khi ảnh lớn hơn giới hạn và phải nén
    img = Image.open(io.BytesIO(raw)).convert("RGB")
    for quality in range(90, 20, -10):
        buf = io.BytesIO()
        img.save(buf, format="JPEG", quality=quality)
        data = buf.getvalue()
        if len(data) <= max_bytes:
            return data, "image/jpeg"
    w, h = img.size
    data = raw
    while w >= 200:
        w, h = int(w * 0.85), int(h * 0.85)
        buf = io.BytesIO()
        img.resize((w, h)).save(buf, format="JPEG", quality=70)
        data = buf.getvalue()
        if len(data) <= max_bytes:
            return data, "image/jpeg"
    return data, "image/jpeg"


def upload_thumbnail(youtube, video_id, file_path, S, tag):
    from googleapiclient.http import MediaIoBaseUpload
    try:
        mb = float(S.get("max_thumbnail_mb", 2))
        img, mime = compress_image_if_needed(file_path, int(mb * 1024 * 1024))
        youtube.thumbnails().set(
            videoId=video_id,
            media_body=MediaIoBaseUpload(io.BytesIO(img), mimetype=mime, resumable=True),
        ).execute()
        log(tag, f"Thumbnail OK: {os.path.basename(file_path)}")
    except Exception as e:
        log(tag, f"Lỗi upload thumbnail: {e}")


def set_video_category(youtube, video_id, category_id, tag):
    """liveBroadcasts.insert không nhận categoryId -> đặt qua videos.update."""
    try:
        resp = youtube.videos().list(part="snippet", id=video_id).execute()
        items = resp.get("items", [])
        if not items:
            return
        sn = items[0]["snippet"]
        if sn.get("categoryId") == category_id:
            return
        youtube.videos().update(
            part="snippet",
            body={"id": video_id, "snippet": {
                "title": sn["title"],
                "description": sn.get("description", ""),
                "categoryId": category_id,
                **({"tags": sn["tags"]} if sn.get("tags") else {}),
            }},
        ).execute()
    except Exception as e:
        log(tag, f"Lỗi đặt danh mục: {e}")


def create_and_bind_broadcast(youtube, c, S, stream_id, playlist_id, manual_start=False):
    """manual_start=True: không auto-start (dùng cho chuyển phiên — app tự chuyển sang live sau khi kiểm tra tín hiệu)."""
    tag = c["name"]
    title = render_template(c["title_template"], c["name"], c["tiktok_username"], S["date_format"])[:100]
    desc = render_template(c["description"] or S["default_description"],
                           c["name"], c["tiktok_username"], S["date_format"])

    content = {"enableAutoStart": not manual_start, "enableAutoStop": False}
    if manual_start:
        content["monitorStream"] = {"enableMonitorStream": False}     # cho phép ready -> live thẳng, không qua testing
    body = {
        "snippet": {"title": title, "description": desc,
                    "scheduledStartTime": datetime.now(timezone.utc).isoformat()},
        "status": {"privacyStatus": c["privacy_on_create"], "selfDeclaredMadeForKids": False},
        "contentDetails": content,
    }
    try:
        broadcast = youtube.liveBroadcasts().insert(part="snippet,status,contentDetails", body=body).execute()
    except Exception as e:
        if not manual_start:
            raise
        log(tag, f"Tạo broadcast với monitorStream=off bị từ chối ({e}) -> thử lại không có monitorStream")
        content.pop("monitorStream", None)
        broadcast = youtube.liveBroadcasts().insert(part="snippet,status,contentDetails", body=body).execute()
    bid = broadcast["id"]
    youtube.liveBroadcasts().bind(id=bid, part="id", streamId=stream_id).execute()
    set_video_category(youtube, bid, c["category_id"], tag)

    thumb = find_thumbnail(c, S, tag)
    if thumb:
        upload_thumbnail(youtube, bid, thumb, S, tag)

    if c.get("add_to_playlist", True) and playlist_id:
        try:
            youtube.playlistItems().insert(
                part="snippet",
                body={"snippet": {"playlistId": playlist_id,
                                  "resourceId": {"kind": "youtube#video", "videoId": bid}}},
            ).execute()
        except Exception as e:
            log(tag, f"Lỗi thêm playlist: {e}")
    log(tag, f"Đã tạo broadcast: {bid} | '{title}' | {c['privacy_on_create']}")
    return bid


def end_broadcast(youtube, broadcast_id, tag, privacy=None, retries=3, delay=5):
    if privacy:
        try:
            youtube.liveBroadcasts().update(
                part="status",
                body={"id": broadcast_id,
                      "status": {"privacyStatus": privacy, "selfDeclaredMadeForKids": False}},
            ).execute()
            log(tag, f"Đã đổi broadcast {broadcast_id} sang {privacy}")
        except Exception as e:
            log(tag, f"Lỗi đổi {privacy} {broadcast_id}: {e} (bỏ qua)")

    for attempt in range(1, retries + 1):
        try:
            youtube.liveBroadcasts().transition(
                broadcastStatus="complete", id=broadcast_id, part="id").execute()
            log(tag, f"Đã end broadcast {broadcast_id}")
            return
        except Exception as e:
            err = str(e)
            if "invalidTransition" in err or "Invalid transition" in err:
                log(tag, f"Broadcast {broadcast_id} chưa live -> xoá")
                try:
                    youtube.liveBroadcasts().delete(id=broadcast_id).execute()
                    log(tag, f"Đã xoá broadcast {broadcast_id}")
                except Exception as e2:
                    log(tag, f"Lỗi xoá broadcast {broadcast_id}: {e2}")
                return
            elif attempt < retries:
                log(tag, f"Lỗi end broadcast (lần {attempt}/{retries}): {e} — thử lại sau {delay}s")
                time.sleep(delay)
            else:
                log(tag, f"Lỗi end broadcast sau {retries} lần: {e}")


def get_broadcast_status(youtube, broadcast_id):
    try:
        resp = youtube.liveBroadcasts().list(part="status", id=broadcast_id).execute()
        items = resp.get("items", [])
        return items[0].get("status", {}).get("lifeCycleStatus") if items else None
    except Exception:
        return None


def parse_iso_ts(s):
    """'2026-05-01T12:00:00.123Z' -> epoch (giây); lỗi -> None."""
    if not s:
        return None
    try:
        return datetime.fromisoformat(re.sub(r"\.\d+", "", str(s)).replace("Z", "+00:00")).timestamp()
    except Exception:
        return None


def get_broadcast_info(youtube, broadcast_id):
    """{'life': lifeCycleStatus, 'start': actualStartTime (epoch|None), 'stream': boundStreamId} hoặc None nếu lỗi."""
    try:
        resp = youtube.liveBroadcasts().list(part="status,snippet,contentDetails", id=broadcast_id).execute()
        items = resp.get("items", [])
        if not items:
            return None
        it = items[0]
        return {"life": it.get("status", {}).get("lifeCycleStatus"),
                "start": parse_iso_ts(it.get("snippet", {}).get("actualStartTime")),
                "stream": it.get("contentDetails", {}).get("boundStreamId")}
    except Exception:
        return None


def stream_status(youtube, stream_id):
    """(streamStatus, healthStatus) của 1 stream key; lỗi -> (None, None)."""
    try:
        r = youtube.liveStreams().list(part="status", id=stream_id).execute()
        items = r.get("items") or []
        if not items:
            return None, None
        st = items[0].get("status", {})
        return st.get("streamStatus"), (st.get("healthStatus") or {}).get("status")
    except Exception:
        return None, None


def wait_stream_active(youtube, stream_id, timeout=90, abort=None):
    """Chờ stream key nhận được tín hiệu (streamStatus=active). Hết giờ -> ném lỗi."""
    t0, last = time.time(), None
    while time.time() - t0 < timeout:
        if abort and abort():
            raise RuntimeError("bị dừng giữa chừng")
        last, _ = stream_status(youtube, stream_id)
        if last == "active":
            return True
        time.sleep(3)
    raise RuntimeError(f"stream dự phòng chưa nhận tín hiệu sau {timeout}s (streamStatus={last}) — "
                       "cần bật “Chuyển phiên” TRƯỚC khi ffmpeg khởi động (Kill & áp dụng) để ffmpeg đẩy sẵn sang key dự phòng")


def go_live_manual(youtube, bid, tag, timeout=180, abort=None):
    """Tự bấm “Bắt đầu phát” cho broadcast: ready -> (testing) -> live. Ném lỗi nếu không lên live được."""
    t0, last_err = time.time(), None
    while time.time() - t0 < timeout:
        if abort and abort():
            raise RuntimeError("bị dừng giữa chừng")
        st = get_broadcast_status(youtube, bid)
        if st == "live":
            return
        if st in ("complete", "revoked"):
            raise RuntimeError(f"broadcast đang ở trạng thái {st}")
        if st in ("created", "ready", "testing"):
            try:
                youtube.liveBroadcasts().transition(broadcastStatus="live", id=bid, part="status").execute()
            except Exception as e:
                last_err = e
                if st in ("created", "ready"):          # monitor stream còn bật -> phải qua testing trước
                    try:
                        youtube.liveBroadcasts().transition(broadcastStatus="testing", id=bid, part="status").execute()
                    except Exception as e2:
                        last_err = e2
        time.sleep(4)
    raise RuntimeError(f"không chuyển được sang live trong {timeout}s (lỗi cuối: {last_err})")


# ============================================================
# STREAMLINK | FFMPEG
# ============================================================

# ---------- công cụ ngoài (streamlink/ffmpeg đi kèm), quay file local, đăng nhập YouTube ----------
def tool_path(S, key, exe):
    """Đường dẫn streamlink/ffmpeg. Người dùng chưa chỉnh (để tên trơn) -> ưu tiên bản đi kèm cạnh file exe
    (bin\\ffmpeg.exe, streamlink\\bin\\streamlink.exe), không có thì dùng bản trong PATH."""
    v = str(S.get(key) or exe).strip() or exe
    if any(ch in v for ch in "\\/:"):
        return v
    base = app_dir()
    for cand in (os.path.join(base, "bin", exe + EXE), os.path.join(base, exe + EXE),
                 os.path.join(base, "streamlink", "bin", exe + EXE), os.path.join(base, exe, "bin", exe + EXE)):
        if os.path.isfile(cand):
            return cand
    return v


_PLUGIN_ARG = re.compile(r"--plugin-dir(?:\s+|=)\{plugin_dir\}\s*")


def _safe_filename(s):
    return re.sub(r'[\\/:*?"<>|%\[\]\'&^;,]+', "_", str(s or "")).strip(" ._") or "live"


def record_dir(c):
    """Thư mục lưu video của nhóm (None = nhóm không quay file). Trống -> recordings/<tên nhóm> cạnh file exe."""
    if not uses_record(c):
        return None
    own = str(c.get("record_dir") or "").strip()
    return resolve_path(own) if own else os.path.join(app_dir(), REC_DIR, _safe_filename(c.get("name")))


def open_folder(path):
    """Mở thư mục trong trình quản lý file của hệ điều hành (tạo thư mục nếu chưa có)."""
    os.makedirs(path, exist_ok=True)
    if IS_WIN:
        os.startfile(path)
    else:
        subprocess.Popen(["open" if sys.platform == "darwin" else "xdg-open", path],
                         stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


RECORD_FORMATS = ("mkv", "mp4", "ts")
# MP4 thường chỉ ghi "moov" ở cuối file -> mất điện/crash là hỏng hết. Dùng MP4 phân mảnh (fragmented):
# moov ghi ngay đầu file, mỗi keyframe là 1 mảnh -> file vẫn xem được tới đúng lúc dừng. flush_packets=1 để dữ liệu
# xuống đĩa ngay chứ không nằm trong bộ đệm. Trong tee, dấu : trong giá trị phải viết \\: (escape 2 lớp).
_MP4_OPTS = "movflags=frag_keyframe+empty_moov+default_base_moof"
# Windows (cmd): chuỗi tee nằm trong "..." nên chỉ cần 2 dấu \\ cho ffmpeg. Linux (sh): trong "..." mỗi \\\\ còn 1 -> cần 4.
_ESC = "\\\\" if IS_WIN else "\\\\\\\\"


def record_format(c):
    f = str(c.get("record_format") or "mkv").lower()
    return f if f in RECORD_FORMATS else "mkv"


def record_muxer(c):
    """(đuôi file, muxer, tuỳ chọn cho 1 file, tuỳ chọn cho segment) của định dạng quay file."""
    f = record_format(c)
    if f == "mp4":
        return "mp4", "mp4", ":" + _MP4_OPTS + ":flush_packets=1", ":segment_format_options=" + _MP4_OPTS + _ESC + ":flush_packets=1"
    if f == "ts":
        return "ts", "mpegts", "", ""
    return "mkv", "matroska", "", ""


def record_spec(c):
    """Đầu ra tee để ghi file về ổ cứng song song với việc đẩy YouTube (None = không quay).
    Dùng dấu / trong đường dẫn vì tee coi \\ là ký tự escape."""
    d = record_dir(c)
    if not d:
        return None
    fmt, muxer, opts, seg_opts = record_muxer(c)
    try:
        seg = max(0, int(str(c.get("record_segment") or 0).strip() or 0))
    except ValueError:
        seg = 0
    base = d.replace("\\", "/").rstrip("/") + "/" + _safe_filename(c.get("name")) + "_" + time.strftime("%Y%m%d_%H%M%S")
    if seg:
        return f"[f=segment:segment_time={seg * 60}:segment_format={muxer}{seg_opts}:reset_timestamps=1:onfail=ignore]{base}_%03d.{fmt}"
    return f"[f={muxer}{opts}:onfail=ignore]{base}.{fmt}"


YT_SCOPES = ["https://www.googleapis.com/auth/youtube"]


OAUTH_CLIENT_FILE = "oauth_client.json"


def builtin_client_config():
    """Cấu hình OAuth client được gắn sẵn vào app khi build (file oauth_client.json do CI tạo từ secret của GitHub,
    KHÔNG nằm trong mã nguồn). Trả None nếu bản này không kèm. Thứ tự tìm: trong exe/cạnh .py -> cạnh file exe."""
    for p in (resource_path(OAUTH_CLIENT_FILE), os.path.join(app_dir(), OAUTH_CLIENT_FILE)):
        try:
            with open(p, encoding="utf-8") as f:
                d = json.load(f)
            cfg = d.get("installed") or d.get("web") or {}
            if cfg.get("client_id"):
                cfg.setdefault("auth_uri", "https://accounts.google.com/o/oauth2/auth")
                cfg.setdefault("token_uri", "https://oauth2.googleapis.com/token")
                return {"installed": cfg}
        except Exception:
            continue
    return None


def has_builtin_login():
    return builtin_client_config() is not None


def _write_token(info, token_name):
    """Ghi token dạng authorized_user (đủ client_id / client_secret / refresh_token) vào tokens/<tên>.json, trả đường dẫn tương đối."""
    name = _safe_filename(token_name)
    folder = os.path.join(app_dir(), TOKEN_DIR)
    os.makedirs(folder, exist_ok=True)
    info.setdefault("client_secret", "")          # client dùng PKCE có thể không có secret, nhưng thư viện vẫn đòi có khoá này
    info.setdefault("token_uri", "https://oauth2.googleapis.com/token")
    path = os.path.join(folder, name + ".json")
    with open(path, "w", encoding="utf-8") as f:
        json.dump(info, f, ensure_ascii=False, indent=2)
    try:
        os.chmod(path, 0o600)
    except OSError:
        pass
    return f"{TOKEN_DIR}/{name}.json"


def authorize_youtube(client_secret_path, token_name):
    """Mở trình duyệt cho người dùng đăng nhập Google, lưu token vào tokens/<token_name>.json.
    client_secret_path: file OAuth client (Desktop app) của chính người dùng; None = dùng client gắn sẵn trong app.
    Trả về đường dẫn token (tương đối)."""
    from google_auth_oauthlib.flow import InstalledAppFlow
    if client_secret_path:
        flow = InstalledAppFlow.from_client_secrets_file(client_secret_path, YT_SCOPES)
    else:
        cfg = builtin_client_config()
        if not cfg:
            raise RuntimeError("Bản app này không kèm đăng nhập Google sẵn. Hãy nhập file token có sẵn.")
        flow = InstalledAppFlow.from_client_config(cfg, YT_SCOPES)
    kw = dict(port=0, prompt="consent", access_type="offline", authorization_prompt_message="",
              success_message="Đã xác thực xong! Bạn có thể đóng tab này và quay lại NekoRecord.")
    try:
        creds = flow.run_local_server(timeout_seconds=300, **kw)
    except TypeError:                               # bản thư viện cũ chưa có timeout_seconds
        creds = flow.run_local_server(**kw)
    return _write_token(json.loads(creds.to_json()), token_name)


def import_token(src_path, token_name):
    """Nhập file token có sẵn (token.json có refresh_token, giống app Android) vào tokens/. Thiếu client_id/secret thì
    điền bằng client gắn sẵn. Trả đường dẫn tương đối; ném lỗi nếu file không dùng được."""
    try:
        with open(src_path, encoding="utf-8") as f:
            d = json.load(f)
    except Exception:
        raise RuntimeError("File không đọc được — cần file token .json")
    if not isinstance(d, dict):
        raise RuntimeError("File không đúng định dạng token")
    d = d.get("installed") and d or d
    refresh = d.get("refresh_token")
    if not refresh:
        raise RuntimeError("File token này không có refresh_token (cần đăng nhập lại để lấy token mới)")
    info = {"token": d.get("token") or d.get("access_token") or "", "refresh_token": refresh,
            "client_id": d.get("client_id") or "", "client_secret": d.get("client_secret") or "",
            "token_uri": d.get("token_uri") or "https://oauth2.googleapis.com/token",
            "scopes": d.get("scopes") or YT_SCOPES}
    if not info["client_id"]:
        cfg = builtin_client_config()
        if not cfg:
            raise RuntimeError("File token thiếu client_id và bản app này không kèm client Google sẵn để điền thay")
        info["client_id"] = cfg["installed"]["client_id"]
        info["client_secret"] = cfg["installed"].get("client_secret", "")
    return _write_token(info, token_name)


def command_vars(c, S, stream_key):
    ck = cookie_arg(c.get("cookies_file"))     # tự gắn ngay sau streamlink nếu nhóm có cookies
    return {
        "streamlink": q(tool_path(S, "streamlink_path", "streamlink")) + (" " + ck if ck else ""),
        "ffmpeg": q(tool_path(S, "ffmpeg_path", "ffmpeg")),
        "url": f"https://www.tiktok.com/@{c['tiktok_username']}", "user": c["tiktok_username"],
        "quality": c["quality"], "key": stream_key, "rtmp": S["rtmp_url"].rstrip("/"),
        "plugin_dir": q(plugin_dir_for(c, S, "live")),
    }


def _render(tpl, v):
    # thay {tên_biến}; ngoặc nhọn khác (ví dụ trong bộ lọc ffmpeg) được giữ nguyên
    return " ".join(re.sub(r"\{(\w+)\}", lambda m: str(v.get(m.group(1), m.group(0))), tpl).split())


_FF_OUT = re.compile(r"(?:-f\s+flv\s+)?\{rtmp\}/\{key\}")


def build_stream_command(c, S, stream_key, log_paths=None):
    """Ưu tiên: lệnh riêng của nhóm > lệnh chung trong Cài đặt > lệnh mặc định. Ghép: streamlink | ffmpeg.
    stream_key: 1 key (str) hoặc list key. Nhiều key -> 1 ffmpeg đẩy ra nhiều nơi bằng muxer tee
    (video copy, audio chỉ encode 1 lần; 1 đầu ra lỗi không kéo sập các đầu ra khác)."""
    keys = [stream_key] if isinstance(stream_key, str) else [k for k in stream_key if k]
    rec_only = group_mode(c) == "record"
    if rec_only:
        keys = []                                          # chế độ chỉ quay file: không đẩy RTMP nơi nào cả
    elif not keys:
        keys = [""]
    v = command_vars(c, S, keys[0] if keys else "")
    sl = (c.get("streamlink_cmd") or "").strip() or (S.get("streamlink_cmd") or "").strip() or DEFAULT_SL
    ff = (c.get("ffmpeg_cmd") or "").strip() or (S.get("ffmpeg_cmd") or "").strip() or DEFAULT_FF
    if not str(plugin_dir_for(c, S, "live") or "").strip():
        sl = _PLUGIN_ARG.sub("", sl)                       # không chọn thư mục plugin -> bỏ hẳn --plugin-dir
    ff, own_map = apply_watermark(ff, S, c.get("name", "?"))
    rec = record_spec(c)
    if rec_only and not rec:
        raise RuntimeError("Chế độ chỉ quay file nhưng không xác định được thư mục lưu video")
    if len(keys) > 1 or rec:
        if _FF_OUT.search(ff):
            parts = [f"[f=flv:onfail=ignore]{v['rtmp']}/{k}" for k in keys]
            if rec:
                parts.append(rec)                          # ghi thêm 1 bản về ổ cứng, lỗi ổ đĩa không làm sập live
            tee = "|".join(parts)
            rep = f'-f tee "{tee}"' if own_map else f'-map 0 -f tee "{tee}"'
            ff = _FF_OUT.sub(lambda m: rep, ff, count=1)
        else:
            log(c.get("name", "?"), "Cảnh báo: lệnh ffmpeg không có '{rtmp}/{key}' nên không đẩy nhiều phiên / quay file được", "warn")
    a, b = _render(sl, v), _render(ff, v)
    if log_paths:       # (file log streamlink, file log ffmpeg): ghi stderr của từng tiến trình ra file để app đọc
        a += f' 2>"{log_paths[0]}"'
        b += f' 2>"{log_paths[1]}"'
    return f"{a} | {b}"


def _stop_posix(proc):
    """Dừng cả nhóm tiến trình (sh + streamlink + ffmpeg). SIGTERM trước để ffmpeg kịp đóng file quay; 8 giây sau vẫn sống thì SIGKILL."""
    def alive():
        return proc.poll() is None
    for sig, wait in ((signal.SIGTERM, 8), (signal.SIGKILL, 3)):
        if not alive():
            break
        try:
            os.killpg(proc.pid, sig)
        except ProcessLookupError:
            break
        except OSError:
            try:
                os.kill(proc.pid, sig)
            except OSError:
                break
        t0 = time.time()
        while alive() and time.time() - t0 < wait:
            if hasattr(proc, "wait"):
                try:
                    proc.wait(timeout=0.3)
                except subprocess.TimeoutExpired:
                    pass
            else:
                time.sleep(0.3)


def stop_stream_script(proc, tag):
    if proc is None or proc.poll() is not None:
        return
    log(tag, f"Kill PID={proc.pid}")
    if not IS_WIN:
        _stop_posix(proc)
        return
    try:
        subprocess.run(["taskkill", "/PID", str(proc.pid), "/T", "/F"],
                       capture_output=True, timeout=15,
                       creationflags=NO_WINDOW, stdin=subprocess.DEVNULL)
        if hasattr(proc, "wait"):
            proc.wait(timeout=10)
    except subprocess.TimeoutExpired:
        try:
            proc.kill()
        except Exception:
            pass
    except Exception as e:
        log(tag, f"Lỗi stop: {e}")


# ============================================================
# LOG STREAMLINK / FFMPEG (mỗi nhóm giữ 100 dòng gần nhất cho từng loại)
# ============================================================

PROC_LOG_MAX = 100
PROC_KINDS = ("streamlink", "ffmpeg")
_PL_ERR = re.compile(r"\b(error|fatal|traceback|exception|failed|unable|invalid|broken pipe)\b", re.I)
_PL_WARN = re.compile(r"\b(warn|warning|timeout|timed out|retry|retrying|discontinuity|dropped?)\b", re.I)
# Windows: ký tự làm hỏng dòng lệnh cmd. Linux/macOS: ký tự shell hiểu đặc biệt trong dấu ngoặc kép.
_CMD_UNSAFE = set('&|<>^%"') if IS_WIN else set('&|<>;"$`%\\\n')


def has_cmd_unsafe(path):
    """True nếu đường dẫn có ký tự làm hỏng dòng lệnh cmd (& | < > ^ % ")."""
    return any(ch in _CMD_UNSAFE for ch in (path or ""))


WM_CACHE = {}


def watermark_ready(S):
    """Logo đã sẵn sàng cho ffmpeg: (đường dẫn, phải scale trong bộ lọc không?). None = không dùng được.
    Logo được thu nhỏ đúng 1 lần rồi lưu cạnh app, để ffmpeg không phải scale lại mỗi khung hình."""
    src = (S.get("watermark_path") or "").strip()
    if not src:
        return None
    path = resolve_path(src)
    if not os.path.isfile(path):
        return None
    try:
        w = int(str(S.get("watermark_width") or 220).strip())
    except Exception:
        w = 220
    if w <= 0:
        return path, False
    try:
        stamp = os.path.getmtime(path)
    except OSError:
        return None
    ff = tool_path(S, "ffmpeg_path", "ffmpeg")
    dst = os.path.join(app_dir(), f"watermark_{w}.png")
    key = (path, w, stamp)
    if WM_CACHE.get("key") == key and os.path.isfile(dst):
        return dst, False
    try:
        if not (os.path.isfile(dst) and os.path.getmtime(dst) >= stamp):
            subprocess.run([ff, "-v", "error", "-y", "-i", path, "-vf", f"scale={w}:-1",
                            "-frames:v", "1", dst],
                           capture_output=True, timeout=60, creationflags=NO_WINDOW,
                           stdin=subprocess.DEVNULL)
        if os.path.isfile(dst) and os.path.getsize(dst) > 0:
            WM_CACHE["key"] = key
            return dst, False
    except Exception:
        pass
    return path, True        # không thu nhỏ được -> scale ngay trong bộ lọc (vẫn chạy, tốn CPU hơn)


def apply_watermark(ff, S, tag=None):
    """Chèn logo vào lệnh ffmpeg: thêm input logo, lọc overlay, mã hoá lại video 1 lần.
    Trả (lệnh mới, đã tự map video chưa)."""
    if not S.get("watermark_enabled"):
        return ff, False
    if "-filter_complex" in ff or "-filter:v" in ff or "-vf " in ff:
        log(tag or "?", "Lệnh ffmpeg đã có bộ lọc riêng nên bỏ qua watermark", "warn")
        return ff, False
    if "-i pipe:0" not in ff:
        log(tag or "?", "Lệnh ffmpeg không có “-i pipe:0” nên bỏ qua watermark", "warn")
        return ff, False
    ready = watermark_ready(S)
    if not ready:
        log(tag or "?", "Bật watermark nhưng file logo PNG không dùng được — bỏ qua watermark", "warn")
        return ff, False
    path, need_scale = ready
    if has_cmd_unsafe(path):
        log(tag or "?", "Đường dẫn logo có ký tự & | < > ^ % \" nên bỏ qua watermark", "warn")
        return ff, False
    try:
        w = int(str(S.get("watermark_width") or 220).strip()) or 220
    except Exception:
        w = 220
    try:
        mg = max(0, int(str(S.get("watermark_margin") or 24).strip()))
    except Exception:
        mg = 24
    corner = str(S.get("watermark_corner") or "br").strip()
    if corner not in WM_CORNERS:
        corner = "br"
    x = f"W-w-{mg}" if corner in ("br", "tr") else str(mg)
    y = f"H-h-{mg}" if corner in ("br", "bl") else str(mg)
    if need_scale:
        graph = f"[1:v]scale={w}:-1[wml];[0:v][wml]overlay={x}:{y}:format=auto,format=yuv420p[v]"
    else:
        graph = f"[0:v][1:v]overlay={x}:{y}:format=auto,format=yuv420p[v]"
    preset = str(S.get("watermark_preset") or "ultrafast").strip()
    if preset not in WM_PRESETS:
        preset = "ultrafast"
    try:
        br = max(200, int(str(S.get("watermark_bitrate") or 6000).strip()))
    except Exception:
        br = 6000
    add = (f'-filter_complex "{graph}" -map "[v]" -map 0:a? '
           f'-c:v libx264 -preset {preset} -bf 0 -b:v {br}k -maxrate {br}k -bufsize {br * 2}k')
    ff = ff.replace("-c:v copy", " ", 1)
    ff = ff.replace("-i pipe:0", f"-i pipe:0 -i {q(path)}", 1)
    hit = _FF_OUT.search(ff)
    ff = (ff[:hit.start()] + add + " " + ff[hit.start():]) if hit else f"{ff} {add}"
    return ff, True


def _proc_level(text):
    if _PL_ERR.search(text):
        return "error"
    if _PL_WARN.search(text):
        return "warn"
    return "info"


class ProcLog:
    """Bộ đệm vòng 100 dòng: thêm dòng mới mà đầy thì tự bỏ dòng cũ nhất ở đầu rồi nối tiếp.
    Mỗi dòng có số thứ tự tăng dần (seq) để web/GUI chỉ lấy phần mới."""

    def __init__(self, maxlen=PROC_LOG_MAX):
        self.lock = threading.Lock()
        self.buf = collections.deque(maxlen=maxlen)
        self.seq = 0

    def add(self, text, level=None):
        text = (text or "").rstrip()
        if not text:
            return
        if len(text) > 2000:
            text = text[:2000] + " …"
        with self.lock:
            self.seq += 1
            self.buf.append((self.seq, time.strftime("%H:%M:%S"), text, level or _proc_level(text)))

    def since(self, after=0):
        """(danh sách [seq, giờ, nội dung, mức], seq mới nhất)."""
        with self.lock:
            return [list(e) for e in self.buf if e[0] > after], self.seq

    def text(self):
        with self.lock:
            return "".join(f"[{e[1]}] {e[2]}\n" for e in self.buf)


class ProcLogs:
    """Gom log stderr của streamlink và ffmpeg theo nhóm.
    Tiến trình chạy `streamlink ... 2>file | ffmpeg ... 2>file` nên log vẫn được ghi cả khi app đóng,
    và mở lại app (recover PID cũ) thì đọc nối tiếp từ file."""

    def __init__(self):
        self.lock = threading.Lock()
        self.logs = {}
        self.gen = {}

    def get(self, gid, kind):
        with self.lock:
            return self.logs.setdefault((gid, kind), ProcLog())

    def paths(self, gid):
        base = os.path.join(app_dir(), LOGS_DIR)
        return {k: os.path.join(base, f"{gid}_{k}.log") for k in PROC_KINDS}

    def can_capture(self, gid):
        """False nếu đường dẫn có ký tự làm hỏng dòng lệnh cmd (& | < > ^ % ")."""
        return not any(has_cmd_unsafe(p) for p in self.paths(gid).values())

    def reset_files(self, gid):
        """Tạo/xoá trắng file log trước khi chạy tiến trình mới (tiến trình cũ đã chết)."""
        try:
            os.makedirs(os.path.join(app_dir(), LOGS_DIR), exist_ok=True)
        except Exception:
            pass
        for p in self.paths(gid).values():
            try:
                open(p, "wb").close()
            except Exception:
                pass

    def note(self, gid, text, level="info", kinds=PROC_KINDS):
        for k in kinds:
            self.get(gid, k).add(text, level)

    def begin(self, gid, fresh=True, note=None):
        """Bắt đầu đọc file log của nhóm. fresh=False: nối lại tiến trình cũ -> đọc ~16KB cuối file rồi theo dõi tiếp."""
        with self.lock:
            g = self.gen[gid] = self.gen.get(gid, 0) + 1
        if note:
            self.note(gid, note, "ok")
        for k in PROC_KINDS:
            threading.Thread(target=self._tail, args=(gid, k, g, fresh), daemon=True,
                             name=f"proclog-{gid}-{k}").start()

    def end(self, gid):
        """Dừng các luồng đọc của nhóm (sau khi đọc nốt phần còn lại)."""
        with self.lock:
            self.gen[gid] = self.gen.get(gid, 0) + 1

    def _stale(self, gid, g):
        with self.lock:
            return self.gen.get(gid) != g

    def _tail(self, gid, kind, g, fresh):
        path, pl = self.paths(gid)[kind], self.get(gid, kind)
        f, rest, t0, warned = None, b"", time.time(), False
        try:
            while True:
                if f is None:
                    if os.path.isfile(path):
                        f = open(path, "rb")
                        if not fresh:
                            size = os.path.getsize(path)
                            if size > 16384:
                                f.seek(size - 16384)
                                f.readline()                 # bỏ dòng bị cắt dở
                    elif self._stale(gid, g) or time.time() - t0 > 30:
                        return
                    else:
                        time.sleep(0.5)
                        continue
                chunk = f.read(65536)
                if chunk:
                    parts = re.split(rb"[\r\n]+", rest + chunk)
                    rest = parts.pop()                       # phần chưa xuống dòng, đợi lần đọc sau
                    for ln in parts:
                        if ln.strip():
                            txt = ln.decode("utf-8", "replace")
                            pl.add(txt)
                            if kind == "ffmpeg" and "is not implemented" in txt and not warned:
                                warned = True
                                pl.add("ffmpeg quá cũ, không đọc được video H.265 của TikTok -> cài ffmpeg bản mới "
                                       "(Linux: NekoRecord-server ffmpeg, rồi Kill & áp dụng nhóm).", "error")
                    continue
                if self._stale(gid, g):
                    if rest.strip():
                        pl.add(rest.decode("utf-8", "replace"))
                    return
                try:                                         # file bị xoá trắng (chạy lại) -> đọc từ đầu
                    if os.path.getsize(path) < f.tell():
                        f.seek(0)
                        rest = b""
                except Exception:
                    pass
                time.sleep(0.6)
        except Exception as e:
            pl.add(f"(lỗi đọc log: {e})", "error")
        finally:
            if f is not None:
                try:
                    f.close()
                except Exception:
                    pass


# ============================================================
# WORKER (1 nhóm = 1 luồng theo dõi)
# ============================================================

class Target:
    """1 phiên live = 1 kênh YouTube (token) + 1 stream key.
    Nhiều phiên của cùng 1 nhóm dùng chung 1 luồng streamlink | ffmpeg."""
    def __init__(self, spec):
        self.spec = spec
        self.tid = spec["tid"]
        self.label = f"{os.path.basename(spec['token_file'])} / {spec['stream_name']}"
        self.youtube = None
        self.stream_id = None
        self.stream_key = None
        self.playlist_id = None
        self.bid = None
        # --- chuyển phiên: stream key dự phòng (luôn được ffmpeg đẩy sẵn tín hiệu) ---
        self.alt_id = None
        self.alt_key = None
        self.live_ts = None           # epoch lúc nhóm bắt đầu live (giữ qua cập nhật/khởi động lại để đồng hồ không về 0)
        self.live_since = None        # epoch lúc broadcast hiện tại bắt đầu live
        self.since_ok = False         # đã lấy giờ bắt đầu chính xác từ YouTube chưa
        self.since_tries = 0
        self.fails = 0
        self.next_try = 0.0
        self.warned = False
        self.dead = False             # đã bỏ chuyển phiên sau quá nhiều lần lỗi


class Worker(threading.Thread):
    def __init__(self, engine, gid):
        super().__init__(daemon=True, name=f"worker-{gid}")
        self.engine = engine
        self.gid = gid
        self.stop_evt = threading.Event()
        self.wake = threading.Event()
        self.proc = None
        self.targets = []
        self.end_live = False      # True: khi dừng thì kết thúc luôn live trên YouTube
        self.stop_after_live = False   # hẹn giờ: hết giờ nhưng đang live -> đợi live xong rồi tự dừng giám sát

    # ---- tiện ích ----
    def c(self):
        return self.engine.eff(self.gid)

    @property
    def S(self):
        return self.engine.cfg["settings"]

    def say(self, msg, level=None):
        log(self.c()["name"], msg, level)

    def status(self, state, msg="", **kw):
        self.engine.set_status(self.gid, state, msg, **kw)

    def sleep(self, secs):
        self.wake.wait(secs)
        self.wake.clear()

    def request_stop(self, end_live=False):
        self.end_live = bool(end_live)
        self.stop_evt.set()
        self.wake.set()

    def _end_broadcasts(self, c):
        """End các broadcast đang có (đổi riêng tư theo cài đặt 'khi hết live') rồi xoá trạng thái recover."""
        for t in self.targets:
            if not t.bid:
                continue
            try:
                st = get_broadcast_status(t.youtube, t.bid)
                if st == "revoked":
                    self.say(f"Broadcast [{t.label}] bị revoked -> giữ nguyên, không end", "warn")
                else:
                    self.say(f"Broadcast [{t.label}] status={st} -> end")
                    end_broadcast(t.youtube, t.bid, c["name"],
                                  privacy=target_cfg(c, t.spec)["privacy_on_end"])
            except Exception as e:
                self.say(f"Lỗi xử lý broadcast [{t.label}]: {e}", "error")
            t.bid = None
            t.live_since = None
        self.engine.store.clear(self.gid, self._legacy_user())

    def _bids(self):
        return {t.tid: t.bid for t in self.targets if t.bid}

    def _save_state(self):
        c = self.c()
        self.engine.store.save(self.gid, c["name"], self._bids(),
                               pid=self.proc.pid if self.proc is not None else None,
                               since_ts=self.live_ts or None)
        legacy = self._legacy_user()
        if legacy:
            self.engine.store.clear(legacy)     # dọn khoá cũ theo username

    def _legacy_user(self):
        u = (self.c().get("tiktok_username") or "")
        n = sum(1 for g in self.engine.cfg["groups"]
                if (g.get("tiktok_username") or "").lower() == u.lower())
        return u if (u and n == 1) else None

    def _set_live(self, msg, since=None):
        if not uses_youtube(self.c()):
            msg = msg.replace("Đang phát", "Đang quay file")
        bids = [t.bid for t in self.targets if t.bid]
        kw = {"bid": bids[0] if bids else None, "bids": bids, "roll_at": self._next_roll_at()}
        if since is not None:
            kw["since"] = since
        self.status(STATE_LIVE, msg, **kw)

    # ---- chuẩn bị ----
    def prepare(self):
        c, S = self.c(), self.S
        name = c["name"]
        self.targets = []
        if not uses_youtube(c):
            return                                   # chế độ chỉ quay file: không đụng tới YouTube
        errs, services = [], {}
        for spec in group_targets(c):
            t = Target(spec)
            try:
                tok = resolve_path(spec["token_file"])
                if not os.path.isfile(tok):
                    raise RuntimeError(f"không thấy file token '{tok}'")
                if tok not in services:
                    services[tok] = get_youtube_service(tok)
                t.youtube = services[tok]
                c2 = target_cfg(c, spec)
                t.stream_id, t.stream_key = resolve_stream(t.youtube, c2, name)
                if c.get("rollover_on"):
                    try:
                        c_alt = dict(c2)
                        c_alt["stream_name"] = f"{spec['stream_name']} [B]"
                        t.alt_id, t.alt_key = resolve_stream(t.youtube, c_alt, name)
                    except Exception as e:
                        t.alt_id = t.alt_key = None
                        self.say(f"Stream dự phòng [{t.label}] lỗi: {e} -> phiên này KHÔNG chuyển phiên được", "error")
                if c.get("add_to_playlist", True):
                    try:
                        t.playlist_id = resolve_playlist(t.youtube, c2, S, name)
                    except Exception as e:
                        self.say(f"Playlist bỏ qua [{t.label}] — lỗi: {e}", "warn")
                self.targets.append(t)
            except Exception as e:
                errs.append(f"[{t.label}] {e}")
                self.say(f"Phiên [{t.label}] chuẩn bị thất bại: {e}", "error")
        if not self.targets:
            raise RuntimeError("; ".join(errs))
        if errs:
            self.say(f"Cảnh báo: {len(errs)} phiên bị bỏ qua, chạy với {len(self.targets)} phiên còn lại", "warn")

    def ensure_broadcasts(self, c, S):
        """Tạo broadcast cho các phiên chưa có. True nếu có ít nhất 1 phiên sẵn sàng."""
        if not uses_youtube(c):
            return True
        for t in self.targets:
            if t.bid:
                continue
            c2 = target_cfg(c, t.spec)
            try:
                t.bid = create_and_bind_broadcast(t.youtube, c2, S, t.stream_id, t.playlist_id)
            except Exception as e:
                self.say(f"Lỗi tạo broadcast [{t.label}]: {e}", "error")
        return any(t.bid for t in self.targets)

    # ---- chuyển phiên (rollover) ----
    def _swap(self, t):
        t.stream_id, t.alt_id = t.alt_id, t.stream_id
        t.stream_key, t.alt_key = t.alt_key, t.stream_key

    def _roll_secs(self, c):
        return parse_hms(c.get("rollover_after")) if c.get("rollover_on") else None

    def _roll_due(self, t, roll):
        return max(t.live_since + roll, t.next_try)

    def _can_roll(self, t):
        return bool(t.bid and t.alt_id and t.live_since and not t.dead)

    def _mark_live_start(self):
        for t in self.targets:
            if t.bid and t.live_since is None:
                t.live_since, t.since_ok, t.since_tries = time.time(), False, 0
                t.fails, t.next_try, t.warned, t.dead = 0, 0.0, False, False

    def _next_roll_at(self):
        roll = self._roll_secs(self.c())
        if not roll:
            return None
        due = [self._roll_due(t, roll) for t in self.targets if self._can_roll(t)]
        return min(due) if due else None

    def _refine_starts(self):
        """Lấy giờ bắt đầu live thật từ YouTube (actualStartTime) để canh mốc chuyển phiên chính xác."""
        for t in self.targets:
            if t.bid and t.live_since and not t.since_ok and time.time() - t.live_since >= 90:
                info = get_broadcast_info(t.youtube, t.bid)
                t.since_tries += 1
                if info and info.get("start"):
                    t.live_since, t.since_ok = info["start"], True
                elif t.since_tries >= 3:
                    t.since_ok = True

    def _rollover_wait(self, c):
        """Số giây tới lần chuyển phiên gần nhất (None = không có)."""
        roll = self._roll_secs(c)
        if not roll:
            return None
        rems = [self._roll_due(t, roll) - time.time() for t in self.targets if self._can_roll(t)]
        return min(rems) if rems else None

    def _rollover_tick(self, c, S):
        roll = self._roll_secs(c)
        if not roll:
            return
        for t in self.targets:
            if self.stop_evt.is_set():
                return
            if not self._can_roll(t):
                continue
            now = time.time()
            if not t.warned and now >= t.live_since + roll - 600:      # báo sớm 10 phút nếu key dự phòng chưa có tín hiệu
                t.warned = True
                ss, hh = stream_status(t.youtube, t.alt_id)
                if ss == "active":
                    self.say(f"🔁 [{t.label}] Stream dự phòng đang nhận tín hiệu (health={hh}) — sẵn sàng chuyển phiên")
                else:
                    self.say(f"🔁 [{t.label}] CẢNH BÁO: stream dự phòng chưa nhận tín hiệu (streamStatus={ss}). "
                             "Nếu bật “Chuyển phiên” khi đang live thì cần “Kill & áp dụng” để ffmpeg đẩy sẵn key dự phòng.", "warn")
            if now < self._roll_due(t, roll):
                continue
            try:
                self._rollover(t, c, S)
            except Exception as e:
                t.fails += 1
                t.next_try = time.time() + 60
                self.say(f"🔁 [{t.label}] Chuyển phiên lỗi (lần {t.fails}/{ROLL_STEP_LIMIT}): {e} "
                         "— phiên cũ vẫn đang chạy, thử lại sau 60s", "error")
                if t.fails >= ROLL_STEP_LIMIT:
                    t.dead = True
                    self.say(f"🔁 [{t.label}] Bỏ chuyển phiên sau {ROLL_STEP_LIMIT} lần lỗi. Phiên hiện tại vẫn phát; "
                             "hãy xử lý tay trước khi chạm giới hạn 12 giờ của YouTube.", "error")
                self._set_live(f"Chuyển phiên lỗi [{t.label}]")

    def _rollover(self, t, c, S):
        """Mở phiên mới trên stream key dự phòng (đã có tín hiệu sẵn), tự bấm start, CHỈ KHI phiên mới live thành công
        mới kết thúc phiên cũ. Không đụng tới streamlink/ffmpeg."""
        yt, c2, tag = t.youtube, target_cfg(c, t.spec), c["name"]
        old_bid = t.bid
        self.say(f"🔁 [{t.label}] Phiên đã chạy {fmt_hms(time.time() - t.live_since)} -> mở phiên mới trên stream dự phòng "
                 "(giữ nguyên streamlink/ffmpeg, phiên cũ chỉ tắt sau khi phiên mới live)")
        self.status(STATE_LIVE, f"Đang chuyển phiên [{t.label}]...")
        abort = self.stop_evt.is_set
        wait_stream_active(yt, t.alt_id, 90, abort)
        new_bid = create_and_bind_broadcast(yt, c2, S, t.alt_id, t.playlist_id, manual_start=True)
        try:
            go_live_manual(yt, new_bid, tag, 180, abort)
        except Exception:
            end_broadcast(yt, new_bid, tag)             # chưa live -> xoá, không để rác
            raise
        self._swap(t)                                   # stream dự phòng thành stream chính, và ngược lại
        t.bid, t.live_since, t.since_ok = new_bid, time.time(), True
        t.fails, t.next_try, t.warned = 0, 0.0, False
        self._save_state()                              # lưu broadcast mới TRƯỚC khi end phiên cũ (an toàn nếu app tắt giữa chừng)
        self.say(f"🔁 [{t.label}] Phiên mới đã live: {new_bid} -> kết thúc phiên cũ {old_bid}", "ok")
        if get_broadcast_status(yt, old_bid) == "revoked":
            self.say(f"Broadcast cũ {old_bid} bị revoked -> giữ nguyên, không end", "warn")
        else:
            end_broadcast(yt, old_bid, tag, privacy=c2["privacy_on_end"])
        self._set_live(f"Đã chuyển phiên [{t.label}] sang {new_bid}")

    # ---- tiến trình stream ----
    def start_stream(self):
        c, S = self.c(), self.S
        ready = [t for t in self.targets if t.bid] or self.targets
        keys = []
        for t in ready:
            keys.append(t.stream_key)
            if c.get("rollover_on") and t.alt_key:        # luôn đẩy sẵn sang key dự phòng để chuyển phiên không đứt tín hiệu
                keys.append(t.alt_key)
        n_alt = len(keys) - len(ready)
        if uses_record(c):
            try:
                os.makedirs(record_dir(c), exist_ok=True)
                self.say(f"💾 Quay file về máy: {record_dir(c)} (.{record_muxer(c)[0]})")
            except Exception as e:
                if not uses_youtube(c):
                    raise RuntimeError(f"Không tạo được thư mục quay file: {e}")
                self.say(f"Không tạo được thư mục quay file: {e} -> live vẫn chạy nhưng không có file", "error")
        try:                                  # lần đầu trong tiến trình: tải/cập nhật ffmpeg + streamlink mới nhất (các nhóm khác chờ)
            import ngdep_tools
            ngdep_tools.ensure_once(S)
        except Exception as e:
            self.say(f"Không kiểm tra được ffmpeg/streamlink: {e}", "warn")
        plogs = self.engine.plogs
        capture = not (S.get("show_cmd") and IS_WIN) and plogs.can_capture(self.gid)
        if capture:
            paths = plogs.paths(self.gid)
            plogs.reset_files(self.gid)
            cmd = build_stream_command(c, S, keys, (paths["streamlink"], paths["ffmpeg"]))
        else:
            cmd = build_stream_command(c, S, keys)
        safe_title = "".join(ch if ch not in '&|<>^"%' else " " for ch in c["name"])
        full_cmd = f'cmd /c "title {safe_title} & {cmd}"'
        if not IS_WIN:
            # Linux/macOS: chạy qua sh trong 1 phiên riêng (pid = id nhóm tiến trình) để dừng được cả streamlink lẫn ffmpeg
            proc = subprocess.Popen(cmd, shell=True, executable="/bin/sh", start_new_session=True,
                                    stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        elif S.get("show_cmd"):
            proc = subprocess.Popen(full_cmd, creationflags=NEW_CONSOLE | NEW_GROUP)
        else:
            proc = subprocess.Popen(
                full_cmd, creationflags=NO_WINDOW | NEW_GROUP,
                stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        if capture:
            plogs.begin(self.gid, True, f"── Chạy stream PID={proc.pid} ({len(ready)} phiên"
                                        f"{f' + {n_alt} key dự phòng' if n_alt else ''}) ──")
        elif S.get("show_cmd") and IS_WIN:
            plogs.note(self.gid, "Đang bật “Hiện cửa sổ CMD”: log hiện trong cửa sổ CMD, app không lấy được. "
                                 "Tắt mục đó trong Cài đặt rồi “Kill & áp dụng” để xem log ở đây.", "warn")
        else:
            plogs.note(self.gid, "Đường dẫn thư mục app có ký tự đặc biệt (& | < > ^ %) nên không ghi được log stream.", "warn")
        self.say(f"{'Mở cửa sổ' if S.get('show_cmd') and IS_WIN else 'Chạy ngầm'} stream PID={proc.pid} "
                 f"({len(ready)} phiên{f' + {n_alt} key dự phòng' if n_alt else ''}, 1 streamlink)")
        return proc

    def _watch_proc(self):
        while not self.stop_evt.is_set():
            p = self.proc
            if p is not None and not isinstance(p, AttachedProc) and p.poll() is not None:
                self.wake.set()
            self.stop_evt.wait(1)

    def _gone_while_running(self, c, S):
        """Stream còn chạy nhưng TikTok có còn live không? Mỗi poll_interval hỏi 1 lần (cùng cách dò như lúc chờ live).
        Báo offline thì hỏi tiếp đủ retry_count lần, mỗi lần cách retry_interval giây; TẤT CẢ đều báo hết live mới kết luận.
        Lỗi mạng / không chắc (None) thì coi như vẫn live để không cắt nhầm."""
        now = time.time()
        if now - getattr(self, "_live_chk", 0) < float(S["poll_interval"]):
            return False
        self._live_chk = now
        if tiktok_live_state(c["tiktok_username"]) is not False:
            return False
        n = int(S["retry_count"])
        self.say(f"Stream còn chạy nhưng TikTok báo hết live -> kiểm tra lại (tối đa {n} lần x {S['retry_interval']}s)...")
        for attempt in range(1, n + 1):
            st = tiktok_live_state(c["tiktok_username"])
            if st is not False:
                self.say(f"  lần {attempt}/{n}: {'vẫn live' if st else 'không chắc'} -> giữ stream")
                return False
            self.say(f"  lần {attempt}/{n}: offline" + (f", chờ {S['retry_interval']}s..." if attempt < n else ""))
            if attempt < n and self.stop_evt.wait(float(S["retry_interval"])):
                return False
        return not self.stop_evt.is_set()

    # ---- vòng đời ----
    def run(self):
        try:
            self._run()
        except Exception as e:
            self.say(f"Worker lỗi: {e}", "error")
            self.status(STATE_ERROR, f"Lỗi: {e}", bid=None, since=None)
        finally:
            self.engine.plogs.end(self.gid)       # ngừng đọc log (đọc nốt phần còn lại)

    def _run(self):
        self.status(STATE_STARTING, "Đang lấy stream key / playlist..." if uses_youtube(self.c()) else "Đang chuẩn bị...",
                    bid=None, since=None)
        try:
            self.prepare()
        except Exception as e:
            self.say(f"Chuẩn bị thất bại: {e}", "error")
            self.status(STATE_ERROR, f"Chuẩn bị thất bại: {e}", bid=None, since=None)
            return
        if self.stop_evt.is_set():
            return

        c, S = self.c(), self.S
        store = self.engine.store
        legacy = self._legacy_user()
        ckf = (c.get("cookies_file") or "").strip()
        if ckf and not cookie_arg(ckf):
            self.say(f"Không thấy file cookies '{resolve_path(ckf)}' -> chạy KHÔNG cookies", "warn")
        self.say(f"Bắt đầu theo dõi | chế độ: {MODE_LABELS[group_mode(c)]} | "
                 f"{'có cookies' if cookie_arg(ckf) else 'không cookies'} | {len(self.targets)} phiên: "
                 + ", ".join(t.label for t in self.targets)
                 + (f" | tạo={c['privacy_on_create']} | hết live={c['privacy_on_end'] or 'giữ nguyên'}"
                    if uses_youtube(c) else "")
                 + (f" | plugin LIVE riêng: {plugin_dir_for(c, S, 'live')}"
                    if str(c.get("live_plugin_dir") or "").strip() else ""))
        state = STATE_OFFLINE
        self.status(STATE_OFFLINE, "Đang chờ TikTok live...", bid=None, since=None)

        # --- RECOVER ---
        saved = store.get(self.gid, legacy)
        if saved:
            recovered = 0
            if not uses_youtube(c) and saved.get("pid") and AttachedProc(saved["pid"]).poll() is None:
                recovered = 1                    # chế độ chỉ quay file: còn tiến trình ghi file đang chạy -> nối lại, khỏi ghi trùng
            for t in self.targets:
                sb = (saved.get("bids") or {}).get(t.tid)
                if not sb:
                    continue
                info = get_broadcast_info(t.youtube, sb) or {}
                st = info.get("life")
                if st in ("live", "liveStarting", "ready"):
                    t.bid = sb
                    if t.alt_id and info.get("stream") == t.alt_id:     # broadcast đang ở key dự phòng -> đổi vai
                        self._swap(t)
                    t.live_since, t.since_ok = info.get("start") or saved.get("since_ts") or time.time(), True
                    recovered += 1
                    self.say(f"Recover broadcast cũ [{t.label}]: {sb} (status={st})")
                else:
                    self.say(f"Broadcast cũ {sb} [{t.label}] status={st} -> bỏ qua")
            if recovered:
                state = STATE_LIVE
                pid, attached = saved.get("pid"), False
                if pid:
                    cand = AttachedProc(pid)
                    if cand.poll() is None:
                        self.proc, attached = cand, True
                        self.say(f"Attached lại proc cũ PID={pid}")
                        if not S.get("show_cmd") and self.engine.plogs.can_capture(self.gid):
                            self.engine.plogs.begin(self.gid, False, f"── Nối lại tiến trình cũ PID={pid} (đọc tiếp log từ file) ──")
                    else:
                        self.say(f"PID {pid} không còn -> mở stream mới")
                if not attached:
                    self.ensure_broadcasts(c, S)      # phiên nào chưa có broadcast thì tạo luôn
                    self.proc = self.start_stream()
                self._mark_live_start()
                # giữ mốc bắt đầu cũ: ưu tiên giờ bắt đầu thật trên YouTube, rồi giờ đã lưu, cuối cùng mới tính từ bây giờ
                ys = [t.live_since for t in self.targets if t.bid and t.live_since and t.since_ok]
                self.live_ts = min(ys) if ys else (saved.get("since_ts") or time.time())
                self._save_state()
                self._set_live("Đang phát (recover)", since=self.live_ts)
            else:
                store.clear(self.gid, legacy)

        threading.Thread(target=self._watch_proc, daemon=True).start()

        while not self.stop_evt.is_set():
            c, S = self.c(), self.S
            poll = float(S["poll_interval"])
            jitter = lambda: random.uniform(0, float(S["poll_jitter"]))

            if self.stop_after_live and state == STATE_OFFLINE:          # hẹn giờ: hết giờ + live đã xong
                self.say("⏰ Hết khung giờ chạy -> dừng theo dõi", "ok")
                self.status(STATE_STOPPED, "Đã dừng theo hẹn giờ", bid=None, since=None)
                break

            # ── OFFLINE ──────────────────────────────
            if state == STATE_OFFLINE:
                try:
                    is_live = check_tiktok_live(c["tiktok_username"])
                except Exception as e:
                    self.say(f"check_live exception: {e}", "error")
                    self.sleep(poll + jitter())
                    continue
                if not is_live:
                    self.sleep(poll + jitter())
                    continue

                if uses_youtube(c):
                    self.say(f"LIVE phát hiện -> tạo broadcast ({len(self.targets)} phiên)...")
                    self.status(STATE_STARTING, "Phát hiện live -> tạo broadcast...")
                else:
                    self.say("LIVE phát hiện -> bắt đầu quay file")
                    self.status(STATE_STARTING, "Phát hiện live -> bắt đầu quay file...")
                if not self.ensure_broadcasts(c, S):
                    self.say("Lỗi tạo broadcast (không phiên nào tạo được) -> thử lại sau", "error")
                    self.status(STATE_OFFLINE, "Lỗi tạo broadcast")
                    self.sleep(poll + jitter())
                    continue

                self.proc = self.start_stream()
                self.stop_evt.wait(5)           # chờ streamlink/ffmpeg khởi động
                self.wake.clear()
                if self.stop_evt.is_set():
                    break
                self._mark_live_start()
                self.live_ts = time.time()
                self._save_state()
                state = STATE_LIVE
                self._set_live("Đang phát", since=self.live_ts)

            # ── LIVE ─────────────────────────────────
            elif state == STATE_LIVE:
                rem = self._rollover_wait(c)
                self.wake.wait(poll if rem is None else max(1.0, min(poll, rem)))
                if self.stop_evt.is_set():
                    break
                self._refine_starts()
                self._rollover_tick(c, S)
                if self.stop_evt.is_set():
                    break
                p = self.proc
                if p is None or p.poll() is None:
                    self.wake.clear()
                    if p is None or not self._gone_while_running(c, S):
                        continue
                    # TikTok đã hết live nhưng tiến trình stream vẫn treo (không tự thoát) -> tắt stream, kết thúc broadcast
                    self.say("Đã offline (stream còn treo) -> tắt stream và kiểm tra trạng thái broadcast")
                    stop_stream_script(p, c["name"])
                    self._end_broadcasts(c)
                    self.engine.plogs.end(self.gid)
                    self.proc, state = None, STATE_OFFLINE
                    self.status(STATE_OFFLINE, "Đang chờ TikTok live...", bid=None, since=None)
                    continue

                self.wake.clear()
                self.engine.plogs.note(self.gid, f"── Tiến trình stream đã thoát (exit={p.returncode}) ──", "warn")
                self.say(f"Proc thoát (exit={p.returncode}) -> kiểm tra TikTok "
                         f"(tối đa {S['retry_count']} lần x {S['retry_interval']}s)...")
                self.status(STATE_LIVE, "Stream rớt -> đang kiểm tra TikTok...")

                still_live = False
                n = int(S["retry_count"])
                for attempt in range(1, n + 1):
                    try:
                        if check_tiktok_live(c["tiktok_username"]):
                            still_live = True
                            break
                        self.say(f"  lần {attempt}/{n}: offline, chờ {S['retry_interval']}s...")
                    except Exception as e:
                        self.say(f"  lần {attempt}/{n} lỗi: {e}", "error")
                    if attempt < n and self.stop_evt.wait(float(S["retry_interval"])):
                        break
                if self.stop_evt.is_set():
                    break

                if still_live:
                    self.say("Vẫn live -> restart stream (giữ broadcast cũ)")
                    self.ensure_broadcasts(c, S)      # phiên nào còn thiếu broadcast thì tạo lại
                    self._mark_live_start()
                    self.proc = self.start_stream()
                    self._save_state()
                    self._set_live("Đang phát (đã restart stream)")
                else:
                    self.say("Đã offline -> kiểm tra trạng thái broadcast")
                    self._end_broadcasts(c)
                    self.engine.plogs.end(self.gid)
                    self.proc, state = None, STATE_OFFLINE
                    self.status(STATE_OFFLINE, "Đang chờ TikTok live...", bid=None, since=None)

        # --- thoát vòng lặp: dừng bằng tay ---
        if self.end_live and any(t.bid for t in self.targets):
            self.say("Dừng & tắt stream -> kết thúc live trên YouTube")
            self._end_broadcasts(self.c())


# ============================================================
# ENGINE
# ============================================================

class Engine:
    def __init__(self, cfg):
        self.cfg = cfg            # dict dùng chung với UI (UI sửa tại chỗ)
        self.workers = {}
        self.status = {}
        self.lock = threading.RLock()
        self.store = StateStore(lambda: resolve_path(self.cfg["settings"]["state_file"]))
        self.plogs = ProcLogs()
        self._sched_state = {}
        threading.Thread(target=self._sched_loop, daemon=True, name="scheduler").start()

    # ---- cấu hình ----
    def group(self, gid):
        return next((g for g in self.cfg["groups"] if g["id"] == gid), None)

    def eff(self, gid):
        """Cấu hình hiệu lực của nhóm = giá trị nhóm, rơi về mặc định chung nếu để trống."""
        g = self.group(gid)
        if g is None:
            raise KeyError(gid)
        S = self.cfg["settings"]
        e = dict(g)
        pc = S["default_privacy_on_create"] if _dflt(g.get("privacy_on_create")) else g["privacy_on_create"]
        e["privacy_on_create"] = pc if pc in VALID_PRIVACY else "public"
        pe = S["default_privacy_on_end"] if _dflt(g.get("privacy_on_end")) else g["privacy_on_end"]
        e["privacy_on_end"] = None if pe == "keep" else (pe if pe in VALID_PRIVACY else "public")
        e["quality"] = S["default_quality"] if _dflt(g.get("quality")) else g["quality"]
        rf = str(g.get("record_format") or "default").lower()
        if rf not in RECORD_FORMATS:
            rf = str(S.get("default_record_format") or "mkv").lower()
        e["record_format"] = rf if rf in RECORD_FORMATS else "mkv"
        e["category_id"] = S["default_category"] if _dflt(g.get("category_id")) else g["category_id"]
        e["stream_resolution"] = S["default_resolution"] if _dflt(g.get("stream_resolution")) else g["stream_resolution"]
        e["stream_framerate"] = S["default_framerate"] if _dflt(g.get("stream_framerate")) else g["stream_framerate"]
        return e

    def validate(self, gid):
        g = self.group(gid)
        if not (g.get("name") or "").strip():
            return "Thiếu tên nhóm"
        if not (g.get("tiktok_username") or "").strip():
            return "Thiếu TikTok username"
        yt = uses_youtube(g)
        if yt and not (g.get("token_file") or "").strip():
            return "Thiếu file token (chưa đăng nhập YouTube cho nhóm này)"
        if yt and not os.path.isfile(resolve_path(g["token_file"])):
            return f"Không thấy file token '{g['token_file']}'"
        terr = validate_group_times(g)
        if terr:
            return terr[0]
        if not yt:
            try:
                os.makedirs(record_dir(g), exist_ok=True)
            except Exception as e:
                return f"Không tạo được thư mục lưu video '{record_dir(g)}': {e}"
        if (yt and g.get("rollover_on")) or uses_record(g):
            S = self.cfg["settings"]
            ff = (g.get("ffmpeg_cmd") or "").strip() or (S.get("ffmpeg_cmd") or "").strip() or DEFAULT_FF
            if not _FF_OUT.search(ff):
                return "Chuyển phiên / quay file cần lệnh ffmpeg kết thúc bằng '-f flv {rtmp}/{key}' (để ghép thêm đầu ra)"
        own = str(g.get("live_plugin_dir") or "").strip()
        if own and (has_cmd_unsafe(own) or not os.path.isdir(resolve_path(own))):
            return f"Không thấy thư mục plugin LIVE riêng '{own}' (hoặc đường dẫn có ký tự & | < > ^ % \")"
        seen = {}
        for i, t in enumerate(group_targets(g) if yt else []):
            tok = resolve_path(t["token_file"])
            if not os.path.isfile(tok):
                return f"Phiên {i + 1}: không thấy file token '{t['token_file']}'"
            k = (os.path.normcase(os.path.abspath(tok)), t["stream_name"].lower())
            if k in seen:
                return (f"Phiên {i + 1} trùng phiên {seen[k] + 1} (cùng token và cùng tên stream key "
                        f"'{t['stream_name']}') — hãy đặt tên stream key khác")
            seen[k] = i
        return None

    # ---- log streamlink / ffmpeg ----
    def proc_log(self, gid, kind, after=0):
        """{'items': [[seq, giờ, nội dung, mức], ...], 'last': seq} — chỉ phần mới hơn `after`."""
        if kind not in PROC_KINDS:
            return {"items": [], "last": 0}
        items, last = self.plogs.get(gid, kind).since(after)
        return {"items": items, "last": last}

    def proc_log_text(self, gid, kind):
        return self.plogs.get(gid, kind).text() if kind in PROC_KINDS else ""

    # ---- trạng thái ----
    def set_status(self, gid, state, msg="", **kw):
        with self.lock:
            s = self.status.setdefault(gid, {"bid": None, "bids": [], "since": None})
            s["state"], s["msg"] = state, msg
            if "bid" in kw and "bids" not in kw:
                kw["bids"] = [kw["bid"]] if kw["bid"] else []
            s.update(kw)

    def snapshot(self):
        with self.lock:
            return {k: dict(v) for k, v in self.status.items()}

    def state_of(self, gid):
        with self.lock:
            return self.status.get(gid, {}).get("state", STATE_STOPPED)

    def is_running(self, gid):
        w = self.workers.get(gid)
        return bool(w and w.is_alive())

    def any_running(self):
        return any(w.is_alive() for w in self.workers.values())

    def any_live(self):
        return any(self.state_of(g) == STATE_LIVE and self.is_running(g) for g in self.workers)

    # ---- hẹn giờ bật/tắt theo dõi ----
    def _sched_loop(self):
        time.sleep(3)
        while True:
            try:
                self._sched_tick()
            except Exception as e:
                log("HẸN GIỜ", f"Lỗi: {e}", "error")
            time.sleep(15)

    def _sched_tick(self):
        """Chỉ tác động đúng lúc ĐỔI trạng thái (tới giờ bật / tới giờ tắt) nên bật/tắt tay giữa 2 mốc vẫn được tôn trọng."""
        now = datetime.now()
        for g in list(self.cfg["groups"]):
            gid, name = g["id"], g.get("name") or "?"
            want = schedule_active(g, now)
            if want is None:
                self._sched_state.pop(gid, None)
                continue
            prev = self._sched_state.get(gid)
            self._sched_state[gid] = want
            if prev == want:
                continue
            w = self.workers.get(gid)
            running = bool(w and w.is_alive())
            if want:
                if running:
                    if w.stop_after_live:
                        w.stop_after_live = False
                        log(name, "⏰ Vào lại khung giờ chạy -> huỷ lệnh tự tắt", "ok")
                elif g.get("enabled", True):
                    log(name, f"⏰ Đến giờ chạy ({schedule_label(g)}) -> bật theo dõi", "ok")
                    self.start_group(gid)
                else:
                    log(name, "⏰ Đến giờ chạy nhưng nhóm đang bị tắt (“Bật nhóm này”) -> bỏ qua", "warn")
            elif running:
                # lần đầu thấy nhóm (mở app / vừa bật hẹn giờ) luôn dùng kiểu "chờ live xong" cho an toàn
                if g.get("schedule_end_mode") == "now" and prev is not None:
                    log(name, "⏰ Hết giờ chạy -> dừng nhóm, tắt stream & kết thúc live", "ok")
                    threading.Thread(target=self.stop_group, args=(gid, True, True), daemon=True).start()
                elif self.state_of(gid) == STATE_LIVE:
                    w.stop_after_live = True
                    log(name, "⏰ Hết giờ chạy nhưng đang live -> chờ live xong rồi tự dừng giám sát", "ok")
                else:
                    log(name, "⏰ Hết giờ chạy -> dừng theo dõi", "ok")
                    threading.Thread(target=self.stop_group, args=(gid,), daemon=True).start()

    # ---- điều khiển ----
    def start_group(self, gid):
        with self.lock:
            if self.is_running(gid):
                return False
            g = self.group(gid)
            if g is None:
                return False
            err = self.validate(gid)
            if err:
                log(g.get("name") or "?", f"Không chạy được: {err}", "error")
                self.set_status(gid, STATE_ERROR, err, bid=None, since=None)
                return False
            w = Worker(self, gid)
            self.workers[gid] = w
            self.set_status(gid, STATE_STARTING, "Đang khởi động...", bid=None, since=None)
            w.start()
            return True

    def running_ids(self):
        return [gid for gid, w in self.workers.items() if w.is_alive()]

    def resume_ids(self, ids):
        """Chạy lại đúng các nhóm đang chạy trước khi cập nhật (giãn cách stagger_delay)."""
        def work():
            for gid in ids:
                if self.group(gid) and not self.is_running(gid) and self.start_group(gid):
                    time.sleep(float(self.cfg["settings"]["stagger_delay"]))
        threading.Thread(target=work, daemon=True).start()

    def start_all(self):
        """Chạy các nhóm đang bật, giãn cách stagger_delay giữa các nhóm."""
        for g in ordered_groups(self.cfg):
            if not g.get("enabled", True) or self.is_running(g["id"]):
                continue
            if not (g.get("tiktok_username") or "").strip():
                log(g.get("name") or "?", "Bỏ qua nhóm này: chưa điền TikTok username (vào Nhóm để điền, hoặc tắt/xoá nhóm mẫu)", "info")
                continue
            if self.start_group(g["id"]):
                time.sleep(float(self.cfg["settings"]["stagger_delay"]))

    def _stop(self, items, kill, end_live=None):
        """kill=True: tắt luôn tiến trình stream. end_live (mặc định = kill): kết thúc luôn live trên YouTube."""
        end_live = kill if end_live is None else end_live
        for _, w in items:
            w.request_stop(end_live)
        if kill:
            for _, w in items:
                if w.proc is not None:
                    stop_stream_script(w.proc, w.c()["name"] if self.group(w.gid) else "?")
        t0 = time.time()
        for gid, w in items:
            w.join(timeout=max(2, (45 - (time.time() - t0)) if end_live else 2))
            if kill and end_live:
                msg = "Đã dừng (đã tắt stream & kết thúc live trên YouTube)"
            elif kill:
                msg = "Đã dừng (đã tắt stream)"
            else:
                msg = "Đã dừng giám sát (stream vẫn chạy ngầm nếu đang live)"
            self.set_status(gid, STATE_STOPPED, msg, bid=None, since=None)

    def stop_group(self, gid, kill=False, end_live=None):
        w = self.workers.get(gid)
        if w and w.is_alive():
            self._stop([(gid, w)], kill, end_live)
        else:
            self.set_status(gid, STATE_STOPPED, "Đã dừng", bid=None, since=None)

    def stop_all(self, kill=False, end_live=None):
        items = [(gid, w) for gid, w in self.workers.items() if w.is_alive()]
        self._stop(items, kill, end_live)

    def restart_group(self, gid):
        """Kill tiến trình stream rồi chạy lại để áp dụng cấu hình mới (broadcast YouTube được giữ nguyên).
        Chạy ở luồng nền, trả về ngay."""
        g = self.group(gid)
        if g is None:
            return False
        if not self.is_running(gid):
            return self.start_group(gid)
        name = g["name"]

        def work():
            self.stop_group(gid, True, end_live=False)      # chỉ kill luồng, GIỮ broadcast để nối lại
            t0 = time.time()
            while self.is_running(gid) and time.time() - t0 < 20:
                time.sleep(0.3)
            if self.is_running(gid):
                log(name, "Chưa dừng hẳn được nhóm — thử lại sau vài giây", "error")
                return
            log(name, "Đã kill stream, đang chạy lại để áp dụng thay đổi", "ok")
            self.start_group(gid)
        threading.Thread(target=work, daemon=True).start()
        return True
