"""Tự tải bản MỚI NHẤT của ffmpeg và streamlink (Windows và Linux), đặt cạnh app.

- ffmpeg: bản build BtbN master (đọc được H.265 của TikTok). Đặt ở  bin/ffmpeg(.exe)
- streamlink: Windows = bản portable của streamlink/windows-builds, đặt ở  streamlink/ ;
              Linux   = cài bằng pip vào môi trường riêng  streamlink/  (python3 -m venv).
Chạy lúc app khởi động (trước khi chạy nhóm) và lặp lại mỗi 24 giờ. Tiến trình đang live không bị ngắt: file đang dùng
trên Windows không thay được thì bỏ qua, lần sau thử lại. Ô đường dẫn riêng trong Cài đặt thì app không đụng tới.
"""
import json
import os
import platform
import re
import shutil
import subprocess
import tarfile
import tempfile
import threading
import time
import urllib.request
import zipfile

import ngdep_core as core

CHECK_EVERY = 24 * 3600
FF_REPO = "BtbN/FFmpeg-Builds"
SL_REPO = "streamlink/windows-builds"
_NOWIN = 0x08000000 if core.IS_WIN else 0


# ---- tiến trình tải (cho thanh tiến trình ở WebUI / app desktop) ----
_plock = threading.Lock()
_prog = {"active": False, "label": "", "phase": "", "done": 0, "total": 0, "msg": "", "step": "", "err": "", "seq": 0}


def progress():
    """Bản chụp trạng thái: active (đang tải/cài), label (ffmpeg/streamlink), phase (download/extract/install),
    done/total (byte, total=0 là chưa biết), msg. err: lỗi lần gần nhất (để giao diện báo)."""
    with _plock:
        return dict(_prog)


def _p(**kw):
    with _plock:
        _prog.update(kw)


def _begin(label, msg, phase="download"):
    _p(active=True, label=label, phase=phase, done=0, total=0, msg=msg, err="")


def _end(err=""):
    _p(active=False, phase="", done=0, total=0, msg="", err=err, seq=_prog["seq"] + 1)


def _log(msg, level="info"):
    core.log("Công cụ", msg, level)


def _ctx():
    import ngdep_update
    return ngdep_update._ctx()


def _env():
    """Môi trường sạch cho python/pip hệ thống (PyInstaller đổi LD_LIBRARY_PATH làm hỏng chúng)."""
    e = dict(os.environ)
    if "LD_LIBRARY_PATH_ORIG" in e:
        e["LD_LIBRARY_PATH"] = e.pop("LD_LIBRARY_PATH_ORIG")
    else:
        e.pop("LD_LIBRARY_PATH", None)
    return e


def _open(url, method="GET"):
    """Không dùng api.github.com (giới hạn 60 lượt/giờ mỗi IP, VPS dùng chung IP dễ dính): chỉ tải từ github.com."""
    req = urllib.request.Request(url, method=method, headers={"User-Agent": "NekoRecord"})
    return urllib.request.urlopen(req, timeout=30, context=_ctx())


def _stamp(url):
    """Dấu hiệu bản tải về đã đổi chưa: ETag (hoặc Last-Modified) của file, hỏi bằng HEAD, không tải file."""
    with _open(url, "HEAD") as r:
        return r.headers.get("ETag") or r.headers.get("Last-Modified")


def _download(url, dest, log, label):
    req = urllib.request.Request(url, headers={"User-Agent": "NekoRecord"})
    with urllib.request.urlopen(req, timeout=60, context=_ctx()) as r, open(dest, "wb") as out:
        total = int(r.headers.get("Content-Length") or 0)
        got, mark = 0, 0
        log(f"Đang tải {label}{f' (~{total >> 20} MB)' if total else ''}…")
        _p(phase="download", done=0, total=total, msg=f"Đang tải {label}")
        while True:
            b = r.read(1 << 20)
            if not b:
                break
            out.write(b)
            got += len(b)
            _p(done=got)
            if total and got * 4 // total > mark:
                mark = got * 4 // total
                if mark < 4:
                    log(f"  {label}: {mark * 25}%")


# ---------- trạng thái: nhớ bản đã cài ----------
def _bin_dir():
    return os.path.join(core.app_dir(), "bin")


def _state_path():
    return os.path.join(_bin_dir(), "tools.json")


def _state():
    try:
        with open(_state_path(), "r", encoding="utf-8") as f:
            return json.load(f)
    except Exception:
        return {}


def _save_state(st):
    os.makedirs(_bin_dir(), exist_ok=True)
    with open(_state_path(), "w", encoding="utf-8") as f:
        json.dump(st, f)


def _custom(S, key, exe):
    """Người dùng tự nhập đường dẫn riêng -> app không thay."""
    v = str(S.get(key) or exe).strip() or exe
    return any(ch in v for ch in "\\/:")


def _run(cmd, timeout=60):
    r = subprocess.run(cmd, capture_output=True, timeout=timeout, env=_env(), creationflags=_NOWIN)
    return r.returncode, (r.stdout or b"").decode("utf-8", "replace") + (r.stderr or b"").decode("utf-8", "replace")


def sl_version(path):
    """'streamlink 7.1.2' -> '7.1.2' (None nếu không chạy được)."""
    try:
        rc, out = _run([path, "--version"], 30)
        parts = out.strip().split()
        return parts[-1] if rc == 0 and parts else None
    except Exception:
        return None


# ---------- ffmpeg ----------
def _ff_asset():
    m = platform.machine().lower()
    arm = m in ("aarch64", "arm64")
    if core.IS_WIN:
        return "ffmpeg-master-latest-%s-gpl.zip" % ("winarm64" if arm else "win64")
    if m in ("x86_64", "amd64") or arm:
        return "ffmpeg-master-latest-%s-gpl.tar.xz" % ("linuxarm64" if arm else "linux64")
    return None


def update_ffmpeg(S, log=_log):
    if _custom(S, "ffmpeg_path", "ffmpeg"):
        log("Ô ffmpeg trong Cài đặt là đường dẫn riêng, app không tự cập nhật (xoá ô đó để dùng bản tự tải trong bin/).", "warn")
        return
    name = _ff_asset()
    if not name:
        log("Máy này chưa hỗ trợ tự tải ffmpeg.", "warn")
        return
    dest = os.path.join(_bin_dir(), "ffmpeg" + core.EXE)
    cur = core.tool_path(S, "ffmpeg_path", "ffmpeg")
    cur_ok = shutil.which(cur) is not None or os.path.isfile(cur)
    url = f"https://github.com/{FF_REPO}/releases/download/latest/{name}"
    try:
        stamp = _stamp(url)
        if not stamp:
            raise RuntimeError("GitHub không trả thông tin phiên bản")
    except Exception as e:
        log("Không hỏi được GitHub để kiểm tra ffmpeg mới: %s" % e, "warn" if cur_ok else "error")
        return
    st = _state()
    if cur_ok and os.path.isfile(dest) and st.get("ffmpeg") == stamp:
        log("ffmpeg đã là bản mới nhất.", "ok")
        return
    tmpd = tempfile.mkdtemp(prefix="ffdl_", dir=(os.makedirs(_bin_dir(), exist_ok=True) or _bin_dir()))
    err = ""
    try:
        _begin("ffmpeg", "Đang tải ffmpeg")
        arc = os.path.join(tmpd, name)
        _download(url, arc, log, "ffmpeg")
        _p(phase="extract", done=0, total=0, msg="Đang giải nén ffmpeg")
        want = "/bin/ffmpeg" + core.EXE
        if name.endswith(".zip"):
            with zipfile.ZipFile(arc) as z:
                m = next((i for i in z.namelist() if i.endswith(want)), None)
                if m is None:
                    raise RuntimeError("Gói tải về không có ffmpeg")
                with z.open(m) as src, open(os.path.join(tmpd, "ffmpeg.new"), "wb") as out:
                    shutil.copyfileobj(src, out, 1 << 20)
        else:
            with tarfile.open(arc, "r:xz") as t:
                m = next((x for x in t.getmembers() if x.isfile() and x.name.endswith(want)), None)
                if m is None:
                    raise RuntimeError("Gói tải về không có ffmpeg")
                m.name = "ffmpeg.new"
                t.extract(m, tmpd)
        new = os.path.join(tmpd, "ffmpeg.new")
        os.chmod(new, 0o755)
        try:
            os.replace(new, dest)
        except OSError:
            log("ffmpeg đang được dùng bởi một live, sẽ cập nhật ở lần kiểm tra sau.", "info")
            return
        st["ffmpeg"] = stamp
        _save_state(st)
        log("Đã cập nhật ffmpeg bản mới nhất: " + dest, "ok")
    except Exception as e:
        err = "Tải ffmpeg không được: %s" % e
        log("Cập nhật ffmpeg không được: %s" % e, "error")
    finally:
        shutil.rmtree(tmpd, ignore_errors=True)
        _end(err)


# ---------- streamlink ----------
def _sl_dir():
    return os.path.join(core.app_dir(), "streamlink")


def _sl_exe():
    return os.path.join(_sl_dir(), "bin", "streamlink" + core.EXE)


def update_streamlink(S, log=_log):
    if _custom(S, "streamlink_path", "streamlink"):
        log("Ô streamlink trong Cài đặt là đường dẫn riêng, app không tự cập nhật.", "warn")
        return
    (_sl_windows if core.IS_WIN else _sl_linux)(log)


def _sl_windows(log):
    try:
        with _open(f"https://github.com/{SL_REPO}/releases/latest") as r:
            tag = r.geturl().rstrip("/").rsplit("/", 1)[-1]           # vd "7.1.2-1" (GitHub chuyển /latest sang /tag/<bản>)
            r.read(1)
        with _open(f"https://github.com/{SL_REPO}/releases/expanded_assets/{tag}") as r:
            html = r.read().decode("utf-8", "replace")
        hrefs = re.findall(r'href="([^"]+x86_64\.zip)"', html)
        if not hrefs or not tag:
            raise RuntimeError("không thấy gói streamlink trên trang phát hành")
        zip_url = "https://github.com" + hrefs[0]
    except Exception as e:
        log("Không hỏi được GitHub để kiểm tra streamlink mới: %s" % e, "warn")
        return
    latest = tag.split("-")[0]
    have = sl_version(_sl_exe()) if os.path.isfile(_sl_exe()) else None
    st = _state()
    if have and (have == latest or st.get("streamlink") == tag):
        st["streamlink"] = tag
        _save_state(st)
        log(f"streamlink đã là bản mới nhất ({have}).", "ok")
        return
    base = core.app_dir()
    tmpd = tempfile.mkdtemp(prefix="sldl_", dir=base)
    err = ""
    try:
        _begin("streamlink", "Đang tải streamlink " + latest)
        arc = os.path.join(tmpd, "sl.zip")
        _download(zip_url, arc, log, "streamlink " + latest)
        _p(phase="extract", done=0, total=0, msg="Đang giải nén streamlink")
        ex = os.path.join(tmpd, "x")
        with zipfile.ZipFile(arc) as z:
            z.extractall(ex)
        root = ex if os.path.isdir(os.path.join(ex, "bin")) else next(
            (os.path.join(ex, d) for d in os.listdir(ex) if os.path.isdir(os.path.join(ex, d))), ex)
        if not os.path.isfile(os.path.join(root, "bin", "streamlink.exe")):
            raise RuntimeError("Không thấy streamlink.exe trong gói tải về")
        old = _sl_dir() + ".old"
        shutil.rmtree(old, ignore_errors=True)
        if os.path.isdir(_sl_dir()):
            try:
                os.rename(_sl_dir(), old)
            except OSError:
                log("streamlink đang được dùng bởi một live, sẽ cập nhật ở lần kiểm tra sau.", "info")
                return
        shutil.move(root, _sl_dir())
        shutil.rmtree(old, ignore_errors=True)
        st["streamlink"] = tag
        _save_state(st)
        log(f"Đã cập nhật streamlink {have or '(mới cài)'} → {latest}", "ok")
    except Exception as e:
        err = "Tải streamlink không được: %s" % e
        log("Cập nhật streamlink không được: %s" % e, "error")
    finally:
        shutil.rmtree(tmpd, ignore_errors=True)
        _end(err)


def _sl_linux(log):
    py = shutil.which("python3")
    if not py:
        log("Thiếu python3: chạy  sudo apt install -y python3 python3-venv  rồi mở lại app.", "error")
        return
    exe, d = _sl_exe(), _sl_dir()
    before = sl_version(exe) if os.path.isfile(exe) else None
    if before:                                   # đã có: chỉ cập nhật khi PyPI báo bản mới hơn
        try:
            with _open("https://pypi.org/pypi/streamlink/json") as r:
                latest = json.loads(r.read().decode("utf-8"))["info"]["version"]
        except Exception as e:
            log("Không hỏi được PyPI để kiểm tra streamlink mới (%s), giữ bản %s." % (e, before), "warn")
            return
        if latest == before:
            log(f"streamlink đã là bản mới nhất ({before}).", "ok")
            return
        log(f"Có streamlink mới: {before} → {latest}")
    err = ""
    try:
        _begin("streamlink", "Đang cài streamlink" if before is None else "Đang cập nhật streamlink", "install")
        if not os.path.isfile(os.path.join(d, "bin", "python")):
            shutil.rmtree(d, ignore_errors=True)
            rc, out = _run([py, "-m", "venv", d], 180)
            if rc != 0:
                raise RuntimeError("không tạo được môi trường python (cần: sudo apt install -y python3-venv): " + out.strip()[-200:])
        if before is None:
            log("Đang cài streamlink…")
        rc, out = _run([os.path.join(d, "bin", "python"), "-m", "pip", "install", "--upgrade", "--disable-pip-version-check",
                        "--quiet", "pip", "streamlink"], 600)
        if rc != 0:
            raise RuntimeError("pip báo lỗi: " + out.strip()[-300:])
        after = sl_version(exe)
        if not after:
            raise RuntimeError("cài xong nhưng không chạy được streamlink")
        if before == after:
            log(f"streamlink đã là bản mới nhất ({after}).", "ok")
        else:
            log(f"Đã cập nhật streamlink {before or '(mới cài)'} → {after}", "ok")
    except Exception as e:
        err = "Cài streamlink không được: %s" % e
        log("Cập nhật streamlink không được: %s" % e, "error")
    finally:
        _end(err)


# ---------- gọi từ bộ cài Windows ----------
def cli_install(argv):
    """NekoRecord.exe --install-tools <file tiến độ>: tải ffmpeg + streamlink mới nhất rồi thoát (bộ cài hiển thị tiến độ).
    File tiến độ gồm 4 dòng: trạng thái (run|done), phần trăm 0-100, nhãn (ffmpeg|streamlink), pha (download|extract|install)."""
    path = argv[0] if argv else ""
    stop = threading.Event()

    def write(state):
        p = progress()
        pct = int(min(100, p["done"] * 100 / p["total"])) if p["phase"] == "download" and p["total"] else (100 if state == "done" else 0)
        try:
            tmp = path + ".tmp"
            with open(tmp, "w", encoding="ascii") as f:
                f.write(f"{state}\n{pct}\n{p['label']}\n{p['phase']}\n")
            os.replace(tmp, path)
        except OSError:
            pass

    def loop():
        while not stop.wait(0.3):
            write("run")

    if path:
        threading.Thread(target=loop, daemon=True).start()
    try:
        update_all(core.load_config()["settings"], lambda m, lvl="info": core.log("Công cụ", m, lvl))
    finally:
        stop.set()
        if path:
            write("done")


# ---------- điều phối ----------
def update_all(S, log=_log):
    for fn in (update_streamlink, update_ffmpeg):
        try:
            fn(S, log)
        except Exception as e:
            log("Lỗi cập nhật công cụ: %s" % e, "error")


def _missing(S):
    for key, exe in (("ffmpeg_path", "ffmpeg"), ("streamlink_path", "streamlink")):
        p = core.tool_path(S, key, exe)
        if shutil.which(p) is None and not os.path.isfile(p):
            return True
    return False


_lock = threading.Lock()
_started = [False]


def ensure_once(S, log=_log):
    """Gọi trước khi chạy nhóm: lần đầu trong tiến trình thì kiểm tra/cập nhật (các nhóm khác chờ), rồi bật vòng lặp 24 giờ."""
    with _lock:
        if _started[0]:
            return
        _started[0] = True
        auto = S.get("auto_update_tools", True)
        if auto or _missing(S):
            update_all(S, log)

    def loop():
        while True:
            time.sleep(CHECK_EVERY)
            if S.get("auto_update_tools", True):
                update_all(S, log)
    threading.Thread(target=loop, daemon=True, name="tools-update").start()
