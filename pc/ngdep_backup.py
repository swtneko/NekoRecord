# -*- coding: utf-8 -*-
"""Xuất / nhập cấu hình nhóm, cài đặt và dữ liệu (token, cookies, thumbnail, watermark) thành 1 file .zip."""

import io
import json
import os
import shutil
import time
import zipfile

import ngdep_core as core

# tên phần -> (nhãn hiển thị, đường dẫn trong zip)
PARTS = {
    "config": "Nhóm và cài đặt",
    "tokens": "Token YouTube",
    "cookies": "Cookies TikTok",
    "thumbnails": "Ảnh thumbnail",
    "watermark": "Logo watermark",
}
MAX_IMPORT = 512 * 1024 * 1024        # 512 MB
MAGIC = "nekorecord-backup"


def _dir_for(part):
    base = core.app_dir()
    if part == "tokens":
        return os.path.join(base, core.TOKEN_DIR)
    if part == "cookies":
        return os.path.join(base, core.COOKIE_DIR)
    if part == "watermark":
        return os.path.join(base, core.WM_DIR)
    if part == "thumbnails":
        try:
            return core.resolve_path(core.load_config()["settings"]["thumbnail_dir"])
        except Exception:
            return os.path.join(base, core.THUMB_DIR)
    return ""


def available():
    """Các phần hiện có dữ liệu: {part: số file}."""
    out = {}
    for p in PARTS:
        if p == "config":
            out[p] = 1 if os.path.isfile(core.CONFIG_PATH) else 0
        else:
            d = _dir_for(p)
            n = 0
            if os.path.isdir(d):
                for _, _, fs in os.walk(d):
                    n += len(fs)
            out[p] = n
    return out


def export_zip(dest, parts=None):
    """Ghi file zip ra `dest` (đường dẫn hoặc file-like). Trả danh sách phần đã đưa vào."""
    parts = [p for p in (parts or list(PARTS)) if p in PARTS]
    done = []
    with zipfile.ZipFile(dest, "w", zipfile.ZIP_DEFLATED) as z:
        for p in parts:
            if p == "config":
                if os.path.isfile(core.CONFIG_PATH):
                    z.write(core.CONFIG_PATH, "config.json")
                    done.append(p)
                continue
            d = _dir_for(p)
            if not os.path.isdir(d):
                continue
            n = 0
            for root, _, files in os.walk(d):
                for fn in files:
                    full = os.path.join(root, fn)
                    z.write(full, p + "/" + os.path.relpath(full, d).replace(os.sep, "/"))
                    n += 1
            if n:
                done.append(p)
        z.writestr("manifest.json", json.dumps({"magic": MAGIC, "version": core.APP_VERSION, "parts": done,
                                                 "created": time.strftime("%Y-%m-%d %H:%M:%S")}, ensure_ascii=False))
    return done


def export_bytes(parts=None):
    buf = io.BytesIO()
    done = export_zip(buf, parts)
    return buf.getvalue(), done


def inspect(src):
    """Đọc manifest để hiện nội dung file. Ném ValueError nếu không phải file sao lưu NekoRecord."""
    try:
        with zipfile.ZipFile(src) as z:
            m = json.loads(z.read("manifest.json").decode("utf-8"))
            if m.get("magic") != MAGIC:
                raise ValueError("no")
            counts = {}
            for n in z.namelist():
                top = n.split("/", 1)[0]
                if top == "config.json":
                    top = "config"
                if top in PARTS and n != "manifest.json":
                    counts[top] = counts.get(top, 0) + 1
            return {"version": m.get("version"), "created": m.get("created"), "parts": counts}
    except Exception:
        raise ValueError("Đây không phải file sao lưu NekoRecord (.zip xuất từ app).")


def _safe(name):
    name = name.replace("\\", "/")
    if name.startswith("/") or ".." in name.split("/") or ":" in name.split("/")[0]:
        return None
    return name


def import_zip(src, parts=None):
    """Nhập các phần được chọn. Tự sao lưu dữ liệu hiện tại vào backups/ trước. Trả {part: số file}.
    Gọi xong cần KHỞI ĐỘNG LẠI app để cấu hình mới có hiệu lực."""
    info = inspect(src)
    want = [p for p in (parts or list(info["parts"])) if p in info["parts"]]
    if not want:
        raise ValueError("File sao lưu không có phần nào để nhập.")
    if hasattr(src, "seek"):
        src.seek(0)
    bk_dir = os.path.join(core.app_dir(), "backups")
    os.makedirs(bk_dir, exist_ok=True)
    export_zip(os.path.join(bk_dir, "truoc_khi_nhap_" + time.strftime("%Y%m%d_%H%M%S") + ".zip"), list(PARTS))
    res = {}
    with zipfile.ZipFile(src) as z:
        total = sum(i.file_size for i in z.infolist())
        if total > MAX_IMPORT:
            raise ValueError("File sao lưu quá lớn.")
        for p in want:
            n = 0
            target = core.CONFIG_PATH if p == "config" else _dir_for(p)
            for zi in z.infolist():
                nm = _safe(zi.filename)
                if not nm or zi.is_dir():
                    continue
                if p == "config":
                    if nm != "config.json":
                        continue
                    data = z.read(zi)
                    json.loads(data.decode("utf-8"))            # hỏng thì ném lỗi, chưa ghi gì
                    tmp = target + ".tmp"
                    with open(tmp, "wb") as f:
                        f.write(data)
                    os.replace(tmp, target)
                    n += 1
                elif nm.startswith(p + "/"):
                    dst = os.path.normpath(os.path.join(target, nm[len(p) + 1:]))
                    if not dst.startswith(os.path.normpath(target) + os.sep):
                        continue
                    os.makedirs(os.path.dirname(dst), exist_ok=True)
                    with z.open(zi) as fi, open(dst, "wb") as fo:
                        shutil.copyfileobj(fi, fo)
                    n += 1
            res[p] = n
    return res
