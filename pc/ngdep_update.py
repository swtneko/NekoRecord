# -*- coding: utf-8 -*-
"""Tự cập nhật NekoRecord PC từ GitHub Releases (repo swtneko/NekoRecord) — giống cách app Android kiểm tra."""

import json
import os
import re
import subprocess
import sys
import urllib.request

import ngdep_core as core

REPO = "swtneko/NekoRecord"
API = f"https://api.github.com/repos/{REPO}/releases?per_page=20"
UA = "NekoRecord-PC-Updater"


def build_number(version):
    """'020209.208' -> 208 ; 'dev' -> 0."""
    m = re.findall(r"\d+", str(version or ""))
    return int(m[-1]) if m and str(version) != "dev" else 0


def frozen_exe():
    return sys.executable if getattr(sys, "frozen", False) else ""


def wanted_asset():
    """Tên file release hợp với máy này: bản Win7 hay bản Win10/11 (hay bản Linux)."""
    if not core.IS_WIN:
        return "NekoRecord-linux-x86_64.tar.gz"
    exe = os.path.basename(frozen_exe()).lower()
    if "win7" in exe or sys.version_info < (3, 9):
        return "NekoRecord-win7.exe"
    return "NekoRecord.exe"


def can_self_update():
    return core.IS_WIN and bool(frozen_exe())


def _ctx():
    """Bộ chứng chỉ gốc đi kèm app (certifi). Windows 7/8/Server 2012 cũ thường thiếu chứng chỉ gốc mới -> lỗi CERTIFICATE_VERIFY_FAILED."""
    import ssl
    try:
        import certifi
        return ssl.create_default_context(cafile=certifi.where())
    except Exception:
        return ssl.create_default_context()


def _get(url, timeout=20):
    req = urllib.request.Request(url, headers={"User-Agent": UA, "Accept": "application/vnd.github+json"})
    with urllib.request.urlopen(req, timeout=timeout, context=_ctx()) as r:
        return r.read()


def check():
    """Trả dict: current, latest, newer, tag, url, name, size, notes. Ném lỗi nếu không có mạng."""
    cur = build_number(core.APP_VERSION)
    want = wanted_asset()
    best = None
    for rel in json.loads(_get(API).decode("utf-8")):
        if rel.get("draft") or rel.get("prerelease"):
            continue
        n = build_number(rel.get("tag_name"))
        asset = next((a for a in rel.get("assets", []) if a.get("name") == want), None)
        if not asset or not n:
            continue
        if best is None or n > best["latest"]:
            best = {"latest": n, "tag": rel.get("tag_name"), "url": asset["browser_download_url"],
                    "name": asset["name"], "size": asset.get("size", 0), "notes": (rel.get("body") or "").strip()}
    if best is None:
        raise RuntimeError("Chưa có bản phát hành nào kèm file " + want)
    best["current"] = cur
    best["newer"] = cur > 0 and best["latest"] > cur
    best["dev"] = cur == 0
    return best


def download(url, dest, progress=None, cancel=lambda: False, magic=None):
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    tmp = dest + ".part"
    with urllib.request.urlopen(req, timeout=30, context=_ctx()) as r, open(tmp, "wb") as f:
        total = int(r.headers.get("Content-Length") or 0)
        done = 0
        while True:
            chunk = r.read(256 * 1024)
            if not chunk:
                break
            if cancel():
                raise RuntimeError("Đã huỷ tải")
            f.write(chunk)
            done += len(chunk)
            if progress:
                progress(done, total)
    if total and done != total:
        raise RuntimeError("Tải không đủ dung lượng, thử lại")
    magic = magic or (b"MZ" if core.IS_WIN else b"\x1f\x8b")
    with open(tmp, "rb") as f:
        if f.read(2) != magic:
            raise RuntimeError("File tải về bị lỗi (sai định dạng), thử lại")
    os.replace(tmp, dest)


def cleanup_old():
    """Xoá file .old còn sót sau lần cập nhật trước."""
    exe = frozen_exe()
    for ext in (".old", ".new", ".new.part"):
        if exe and os.path.exists(exe + ext):
            try:
                os.remove(exe + ext)
            except OSError:
                pass


def apply_and_restart(new_file):
    """Thay exe đang chạy bằng file mới rồi mở lại. Windows cho đổi tên exe đang chạy nên đổi tên -> .old."""
    exe = frozen_exe()
    if not (core.IS_WIN and exe):
        raise RuntimeError("Chỉ tự cập nhật được bản .exe trên Windows")
    old = exe + ".old"
    if os.path.exists(old):
        try:
            os.remove(old)
        except OSError:
            pass
    os.replace(exe, old)
    try:
        os.replace(new_file, exe)
    except Exception:
        os.replace(old, exe)          # hoàn tác nếu thất bại
        raise
    env = {k: v for k, v in os.environ.items() if not k.startswith("_MEI") and k != "_PYI_APPLICATION_HOME_DIR"}
    env["PYINSTALLER_RESET_ENVIRONMENT"] = "1"
    # chờ tiến trình cũ thoát hẳn (onefile dọn thư mục tạm) rồi mới mở bản mới
    cmd = f'ping -n 4 127.0.0.1 >nul & start "" "{exe}"'
    flags = 0x00000008 | 0x00000200 | 0x08000000   # DETACHED | NEW_PROCESS_GROUP | NO_WINDOW
    subprocess.Popen(["cmd", "/c", cmd], env=env, creationflags=flags, close_fds=True, cwd=os.path.dirname(exe))


# ---------- Linux: cập nhật ngay trong WebUI ----------
def can_web_update():
    """Bản Linux đóng gói sẵn (PyInstaller) thì web tự cập nhật được; chạy từ mã nguồn thì dùng git pull."""
    return (not core.IS_WIN) and bool(frozen_exe())


def linux_apply(tar_path):
    """Giải nén NekoRecord-server từ file .tar.gz và thay thế file đang chạy (Linux cho phép đổi tên file đang chạy)."""
    import shutil
    import tarfile
    import tempfile
    exe = frozen_exe()
    if not can_web_update():
        raise RuntimeError("Chỉ tự cập nhật được bản Linux đóng gói sẵn")
    tmpd = tempfile.mkdtemp(prefix="nkupd_", dir=os.path.dirname(exe))
    try:
        with tarfile.open(tar_path, "r:gz") as t:
            m = next((x for x in t.getmembers() if x.isfile() and os.path.basename(x.name) == "NekoRecord-server"), None)
            if m is None:
                raise RuntimeError("Gói tải về không có file NekoRecord-server")
            m.name = "NekoRecord-server"
            t.extract(m, tmpd)
        new = os.path.join(tmpd, "NekoRecord-server")
        os.chmod(new, 0o755)
        os.replace(new, exe)
    finally:
        shutil.rmtree(tmpd, ignore_errors=True)
        try:
            os.remove(tar_path)
        except OSError:
            pass


def restart_self():
    """Chạy lại chính tiến trình này (Linux: exec tại chỗ, giữ nguyên PID nên systemd không thấy gì).
    Windows: mở bản mới sau vài giây rồi tiến trình cũ tự thoát (người gọi phải tự thoát)."""
    exe = frozen_exe()
    rest = [x for x in sys.argv[1:] if x != "--set-password"]      # không hỏi lại mật khẩu khi chạy lại
    argv = [exe] + rest if exe else [sys.executable, sys.argv[0]] + rest
    if core.IS_WIN:
        env = {k: v for k, v in os.environ.items() if not k.startswith("_MEI") and k != "_PYI_APPLICATION_HOME_DIR"}
        env["PYINSTALLER_RESET_ENVIRONMENT"] = "1"
        cmd = "ping -n 4 127.0.0.1 >nul & start \"\" " + " ".join('"%s"' % a for a in argv)
        subprocess.Popen(["cmd", "/c", cmd], env=env, creationflags=0x00000008 | 0x00000200 | 0x08000000,
                         close_fds=True, cwd=core.app_dir())
        return
    env = dict(os.environ)
    if exe:
        env["PYINSTALLER_RESET_ENVIRONMENT"] = "1"
    os.execve(argv[0], argv, env)


# ---------- Linux chạy từ git clone: cập nhật bằng git pull ----------
def git_root():
    """Thư mục gốc git nếu app đang chạy từ bản git clone (không phải bản đóng gói)."""
    if frozen_exe():
        return ""
    d = core.app_dir()
    for _ in range(4):
        if os.path.isdir(os.path.join(d, ".git")):
            return d
        nd = os.path.dirname(d)
        if nd == d:
            break
        d = nd
    return ""


def _git(root, *args, timeout=90):
    r = subprocess.run(["git", "-C", root] + list(args), capture_output=True, text=True, timeout=timeout)
    if r.returncode != 0:
        raise RuntimeError((r.stderr or r.stdout or "git lỗi").strip()[:200])
    return r.stdout.strip()


def git_check():
    """Trả dict giống check(): newer, tag (mã commit ngắn), notes (các commit mới)."""
    root = git_root()
    if not root:
        raise RuntimeError("Không phải bản git clone")
    _git(root, "fetch", "--quiet", "origin")
    br = _git(root, "rev-parse", "--abbrev-ref", "HEAD")
    up = f"origin/{br}"
    behind = int(_git(root, "rev-list", "--count", f"HEAD..{up}") or 0)
    notes = _git(root, "log", "--pretty=- %s", "-n", "15", f"HEAD..{up}") if behind else ""
    return {"newer": behind > 0, "dev": False, "current": 0, "latest": behind, "size": 0, "url": "",
            "tag": _git(root, "rev-parse", "--short", up), "notes": notes, "git": True}


def git_apply():
    root = git_root()
    if not root:
        raise RuntimeError("Không phải bản git clone")
    _git(root, "pull", "--ff-only", timeout=180)
