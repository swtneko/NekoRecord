"""Kiểm tra ffmpeg có đọc được luồng TikTok không, và tự cài bản đúng trên Linux.

TikTok đẩy H.265 (HEVC) trong FLV theo kiểu "codec id 12". ffmpeg cài bằng apt (Ubuntu 24.04 là 6.1.1) và cả bản release 7.x
không đọc được, báo: "Video codec (c) is not implemented". Bản build mới (BtbN master, cũng là bản gói Windows đang dùng) thì đọc được.
"""
import base64
import os
import shutil
import subprocess
import tarfile
import tempfile
import urllib.request

import ngdep_core as core

# FLV nhỏ (~4 KB): 3 khung H.265 gói kiểu codec id 12, làm mẫu thử
SAMPLE_B64 = (
    "RkxWAQEAAAAJAAAAABIAALgAAAAAAAAAAgAKb25NZXRhRGF0YQgAAAAIAAhkdXJhdGlvbgA/0zMzMzMzMwAFd2lkdGgAQFAAAAAA"
    "AAAABmhlaWdodABAUAAAAAAAAAANdmlkZW9kYXRhcmF0ZQAAAAAAAAAAAAAJZnJhbWVyYXRlAEAkAAAAAAAAAAx2aWRlb2NvZGVj"
    "aWQAQdodmMxAAAAAB2VuY29kZXICAA1MYXZmNjMuMjQuMTAxAAhmaWxlc2l6ZQBAsSMAAAAAAAAACQAAAMMJAAmyAAAAAAAAABwA"
    "AAAAAQQIAAAAnggAAAAAHvAA/P/4+AAADwQgAAEAF0ABDAH//wQIAAADAJ4IAAADAAAekoCQIQABACtCAQEECAAAAwCeCAAAAwAA"
    "HpAEECCyyVJJleAtwICAAQAAAwABAAADAAoIIgABAAhEAcFyhgxCJCcAAQk4TgEF////////////Myyi3gm1F0fbu1Wk/n/C/E54"
    "MjY1IChidWlsZCAyMjUpIC0gNC40KzIzLTM5ZGViZTlhOltMaW51eF1bR0NDIDE2LjIuMF1bNjQgYml0XSA4Yml0KzEwYml0KzEy"
    "Yml0IC0gSC4yNjUvSEVWQyBjb2RlYyAtIENvcHlyaWdodCAyMDEzLTIwMTggKGMpIE11bHRpY29yZXdhcmUsIEluYyAtIGh0dHA6"
    "Ly94MjY1Lm9yZyAtIG9wdGlvbnM6IGNwdWlkPTExMTEwMzkgZnJhbWUtdGhyZWFkcz0xIG5vLXdwcCBuby1wbW9kZSBuby1wbWUg"
    "bm8tcHNuciBuby1zc2ltIGxvZy1sZXZlbD0tMSBiaXRkZXB0aD04IGlucHV0LWNzcD0zIGZwcz0xMC8xIGlucHV0LXJlcz02NHg2"
    "NCBpbnRlcmxhY2U9MCB0b3RhbC1mcmFtZXM9MCBsZXZlbC1pZGM9MCBoaWdoLXRpZXI9MSB1aGQtYmQ9MCByZWY9MyBuby1hbGxv"
    "dy1ub24tY29uZm9ybWFuY2Ugbm8tcmVwZWF0LWhlYWRlcnMgYW5uZXhiIG5vLWF1ZCBuby1lb2Igbm8tZW9zIG5vLWhyZCBpbmZv"
    "IGhhc2g9MCB0ZW1wb3JhbC1sYXllcnM9MCBvcGVuLWdvcCBtaW4ta2V5aW50PTEga2V5aW50PTIgZ29wLWxvb2thaGVhZD0wIGJm"
    "cmFtZXM9MCBiLWFkYXB0PTIgbm8tYi1weXJhbWlkIGJmcmFtZS1iaWFzPTAgcmMtbG9va2FoZWFkPTIwIGxvb2thaGVhZC1zbGlj"
    "ZXM9MCBzY2VuZWN1dD00MCBuby1oaXN0LXNjZW5lY3V0IHJhZGw9MCBuby1zcGxpY2Ugbm8taW50cmEtcmVmcmVzaCBjdHU9NjQg"
    "bWluLWN1LXNpemU9OCBuby1yZWN0IG5vLWFtcCBtYXgtdHUtc2l6ZT0zMiB0dS1pbnRlci1kZXB0aD0xIHR1LWludHJhLWRlcHRo"
    "PTEgbGltaXQtdHU9MCByZG9xLWxldmVsPTAgZHluYW1pYy1yZD0wLjAwIG5vLXNzaW0tcmQgc2lnbmhpZGUgbm8tdHNraXAgbnIt"
    "aW50cmE9MCBuci1pbnRlcj0wIG5vLWNvbnN0cmFpbmVkLWludHJhIHN0cm9uZy1pbnRyYS1zbW9vdGhpbmcgbWF4LW1lcmdlPTMg"
    "bGltaXQtcmVmcz0xIG5vLWxpbWl0LW1vZGVzIG1lPTEgc3VibWU9MiBtZXJhbmdlPTU3IHRlbXBvcmFsLW12cCBuby1mcmFtZS1k"
    "dXAgbm8taG1lIHdlaWdodHAgbm8td2VpZ2h0YiBuby1hbmFseXplLXNyYy1waWNzIGRlYmxvY2s9MDowIHNhbyBuby1zYW8tbm9u"
    "LWRlYmxvY2sgcmQ9MyBzZWxlY3RpdmUtc2FvPTQgZWFybHktc2tpcCByc2tpcCBuby1mYXN0LWludHJhIG5vLWludHJhLTY0eDY0"
    "IG5vLXRza2lwLWZhc3Qgbm8tY3UtbG9zc2xlc3MgYi1pbnRyYSBuby1tbC1jdHUtcHJlZCBuby1zcGxpdHJkLXNraXAgcmRwZW5h"
    "bHR5PTAgcHN5LXJkPTIuMDAgcHN5LXJkb3E9MC4wMCBuby1yZC1yZWZpbmUgbm8tbG9zc2xlc3MgY2JxcG9mZnM9NiBjcnFwb2Zm"
    "cz02IHJjPWNyZiBjcmY9MjguMCBxY29tcD0wLjYwIHFwc3RlcD00IHN0YXRzLXdyaXRlPTAgc3RhdHMtcmVhZD0wIGlwcmF0aW89"
    "MS40MCBhcS1tb2RlPTIgYXEtc3RyZW5ndGg9MS4wMCBjdXRyZWUgem9uZS1jb3VudD0wIG5vLXN0cmljdC1jYnIgcWctc2l6ZT0z"
    "MiBuby1yYy1ncmFpbiBxcG1heD02OSBxcG1pbj0wIG5vLWNvbnN0LXZidiBzYXI9MSBvdmVyc2Nhbj0wIHZpZGVvZm9ybWF0PTUg"
    "cmFuZ2U9MSBjb2xvcnByaW09MiB0cmFuc2Zlcj0yIGNvbG9ybWF0cml4PTAgY2hyb21hbG9jPTAgZGlzcGxheS13aW5kb3c9MCBj"
    "bGw9MCwwIG1pbi1sdW1hPTAgbWF4LWx1bWE9MjU1IGxvZzItbWF4LXBvYy1sc2I9OCB2dWktdGltaW5nLWluZm8gdnVpLWhyZC1p"
    "bmZvIHNsaWNlcz0xIG5vLW9wdC1xcC1wcHMgbm8tb3B0LXJlZi1saXN0LWxlbmd0aC1wcHMgbm8tbXVsdGktcGFzcy1vcHQtcnBz"
    "IHNjZW5lY3V0LWJpYXM9MC4wNSBuby1vcHQtY3UtZGVsdGEtcXAgbm8tYXEtbW90aW9uIG5vLWhkcjEwIG5vLWhkcjEwLW9wdCBu"
    "by1kaGRyMTAtb3B0IG5vLWlkci1yZWNvdmVyeS1zZWkgYW5hbHlzaXMtcmV1c2UtbGV2ZWw9MCBhbmFseXNpcy1zYXZlLXJldXNl"
    "LWxldmVsPTAgYW5hbHlzaXMtbG9hZC1yZXVzZS1sZXZlbD0wIHNjYWxlLWZhY3Rvcj0wIHJlZmluZS1pbnRyYT0wIHJlZmluZS1p"
    "bnRlcj0wIHJlZmluZS1tdj0xIHJlZmluZS1jdHUtZGlzdG9ydGlvbj0wIG5vLWxpbWl0LXNhbyBjdHUtaW5mbz0wIG5vLWxvd3Bh"
    "c3MtZGN0IHJlZmluZS1hbmFseXNpcy10eXBlPTAgY29weS1waWM9MSBtYXgtYXVzaXplLWZhY3Rvcj0xLjAgbm8tc2VpLXVkdS1y"
    "YXcgbm8tZHluYW1pYy1yZWZpbmUgbm8tc2luZ2xlLXNlaSBuby1oZXZjLWFxIG5vLXN2dCBuby1maWVsZCBxcC1hZGFwdGF0aW9u"
    "LXJhbmdlPTEuMDAgc2NlbmVjdXQtYXdhcmUtcXA9MGNvbmZvcm1hbmNlLXdpbmRvdy1vZmZzZXRzIHJpZ2h0PTAgYm90dG9tPTAg"
    "ZGVjb2Rlci1tYXgtcmF0ZT0wIG5vLXZidi1saXZlLW11bHRpLXBhc3Mgbm8tbWNzdGYgbm8tYWxwaGEgbm8tc2JyYyBuby1mcmFt"
    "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"
)

BAD_MARK = "is not implemented"        # dòng lỗi của ffmpeg cũ: "Video codec (c) is not implemented. Update your FFmpeg..."
HINT = ("ffmpeg này quá cũ, không đọc được video H.265 của TikTok. Cài bản mới: chạy lại lệnh cài 1 dòng, "
        "hoặc xem mục “Lỗi ffmpeg” trong HUONG_DAN_LINUX.md. Nếu ô ffmpeg trong Cài đặt là đường dẫn (vd /usr/bin/ffmpeg) thì xoá đi.")


def _asset():
    import platform
    m = platform.machine().lower()
    arch = "linuxarm64" if m in ("aarch64", "arm64") else "linux64" if m in ("x86_64", "amd64") else None
    return arch


def check(path, timeout=25):
    """(ok, thông báo). ok=True khi ffmpeg đọc được mẫu H.265 kiểu TikTok."""
    fd, tmp = tempfile.mkstemp(suffix=".flv")
    try:
        with os.fdopen(fd, "wb") as f:
            f.write(base64.b64decode(SAMPLE_B64))
        r = subprocess.run([path, "-hide_banner", "-v", "error", "-i", tmp, "-f", "null", "-"],
                           capture_output=True, timeout=timeout)
        err = (r.stderr or b"").decode("utf-8", "replace")
        if r.returncode == 0 and BAD_MARK not in err:
            return True, "ffmpeg OK"
        return False, HINT
    except FileNotFoundError:
        return False, "Không tìm thấy ffmpeg (%s)" % path
    except Exception as e:
        return False, "Không chạy thử được ffmpeg: %s" % e
    finally:
        try:
            os.remove(tmp)
        except OSError:
            pass


def install(log=print):
    """Tải ffmpeg bản mới vào <thư mục app>/bin/ffmpeg (Linux). Trả về đường dẫn, hoặc ném lỗi."""
    arch = _asset()
    if core.IS_WIN or not arch:
        raise RuntimeError("Chỉ tự cài được ffmpeg cho Linux x86_64 / arm64")
    url = "https://github.com/BtbN/FFmpeg-Builds/releases/download/latest/ffmpeg-master-latest-%s-gpl.tar.xz" % arch
    bindir = os.path.join(core.app_dir(), "bin")
    os.makedirs(bindir, exist_ok=True)
    import ngdep_update
    tmpd = tempfile.mkdtemp(prefix="ffdl_", dir=bindir)
    try:
        tar_path = os.path.join(tmpd, "ff.tar.xz")
        log("Đang tải ffmpeg bản mới (~65 MB)…")
        req = urllib.request.Request(url, headers={"User-Agent": "NekoRecord"})
        with urllib.request.urlopen(req, timeout=60, context=ngdep_update._ctx()) as r, open(tar_path, "wb") as out:
            shutil.copyfileobj(r, out, 1 << 20)
        with tarfile.open(tar_path, "r:xz") as t:
            m = next((x for x in t.getmembers() if x.isfile() and x.name.endswith("/bin/ffmpeg")), None)
            if m is None:
                raise RuntimeError("Gói tải về không có ffmpeg")
            m.name = "ffmpeg.new"
            t.extract(m, tmpd)
        new = os.path.join(tmpd, "ffmpeg.new")
        os.chmod(new, 0o755)
        ok, msg = check(new)
        if not ok:
            raise RuntimeError("ffmpeg vừa tải vẫn không đọc được mẫu thử: " + msg)
        dest = os.path.join(bindir, "ffmpeg")
        os.replace(new, dest)
        return dest
    finally:
        shutil.rmtree(tmpd, ignore_errors=True)


def ensure(S, log=print):
    """Gọi lúc khởi động server: thử ffmpeg đang dùng, hỏng thì (Linux) tự cài bản đúng. Không bao giờ ném lỗi."""
    try:
        path = core.tool_path(S, "ffmpeg_path", "ffmpeg")
        if shutil.which(path) is None and not os.path.isfile(path):
            log("Không tìm thấy ffmpeg (%s)" % path, "error")
            ok = False
        else:
            ok, msg = check(path)
            log(msg, "ok" if ok else "warn")
            if ok:
                return True
        own = str(S.get("ffmpeg_path") or "ffmpeg").strip() or "ffmpeg"
        if any(ch in own for ch in "\\/:"):
            log("Ô ffmpeg trong Cài đặt đang là đường dẫn riêng (%s), app không tự thay. Xoá ô đó để app dùng bản trong bin/." % own, "warn")
            return False
        if core.IS_WIN:
            return False
        try:
            dest = install(lambda m: log(m, "info"))
        except Exception as e:
            log("Tự cài ffmpeg không được: %s" % e, "error")
            return False
        ok, msg = check(dest)
        log("Đã cài ffmpeg mới: " + dest if ok else msg, "ok" if ok else "error")
        return ok
    except Exception as e:
        log("Kiểm tra ffmpeg lỗi: %s" % e, "warn")
        return False
