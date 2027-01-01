"""Thông tin máy + mức dùng CPU/RAM của app (và ffmpeg/streamlink do app chạy). Cần psutil; không có thì trả ok=False."""
import os
import platform
import threading
import time

try:
    import psutil
except Exception:                      # thiếu psutil -> ẩn thông tin, không làm hỏng app
    psutil = None

_lock = threading.Lock()
_procs = {}
_static = None
_cache = (0.0, None)


def _cpu_name():
    try:
        if os.name == "nt":
            import winreg
            with winreg.OpenKey(winreg.HKEY_LOCAL_MACHINE, r"HARDWARE\DESCRIPTION\System\CentralProcessor\0") as k:
                return str(winreg.QueryValueEx(k, "ProcessorNameString")[0]).strip()
        with open("/proc/cpuinfo", encoding="utf-8", errors="replace") as f:
            for ln in f:
                if ln.lower().startswith("model name"):
                    return ln.split(":", 1)[1].strip()
    except Exception:
        pass
    return platform.processor() or "CPU"


def _os_name():
    try:
        if os.name == "nt":
            return f"Windows {platform.release()} ({platform.version()})"
        import distro  # noqa
    except Exception:
        pass
    try:
        with open("/etc/os-release", encoding="utf-8") as f:
            d = dict(ln.strip().split("=", 1) for ln in f if "=" in ln)
        return d.get("PRETTY_NAME", "").strip('"') or platform.platform()
    except Exception:
        return platform.platform()


def static_info():
    global _static
    if _static is None:
        info = {"os": _os_name(), "cpu": _cpu_name(), "python": platform.python_version(),
                "arch": platform.machine(), "host": platform.node(), "cores": os.cpu_count() or 1}
        if psutil:
            try:
                info["cores"] = psutil.cpu_count(logical=True) or info["cores"]
                info["cores_phys"] = psutil.cpu_count(logical=False) or 0
                info["ram_total"] = psutil.virtual_memory().total
            except Exception:
                pass
        _static = info
    return _static


def _track(p):
    with _lock:
        q = _procs.get(p.pid)
        if q is None:
            q = _procs[p.pid] = p
            try:
                q.cpu_percent(None)
            except Exception:
                pass
        return q


def stats(rec_dir=None):
    """Trả dict; gọi mỗi 1-3 giây. Có cache 1 giây để nhiều nơi gọi cũng không tốn."""
    global _cache
    t, v = _cache
    if v is not None and time.time() - t < 1.0:
        return v
    info = static_info()
    out = {"ok": False, "info": info}
    if psutil:
        try:
            n = max(1, info.get("cores", 1))
            me = _track(psutil.Process())
            kids = []
            try:
                kids = [_track(c) for c in me.children(recursive=True)]
            except Exception:
                pass
            alive = {me.pid} | {k.pid for k in kids}
            with _lock:
                for pid in [x for x in _procs if x not in alive]:
                    _procs.pop(pid, None)

            def tot(ps):
                cpu = ram = 0.0
                for q in ps:
                    try:
                        cpu += q.cpu_percent(None)
                        ram += q.memory_info().rss
                    except Exception:
                        pass
                return cpu / n, ram
            a_cpu, a_ram = tot([me])
            k_cpu, k_ram = tot(kids)
            vm = psutil.virtual_memory()
            out.update(ok=True, cpu=psutil.cpu_percent(None), ram_used=vm.total - vm.available, ram_total=vm.total,
                       ram_pct=vm.percent, app_cpu=a_cpu, app_ram=a_ram, tools_cpu=k_cpu, tools_ram=k_ram,
                       tools_n=len(kids))
            try:
                d = rec_dir if rec_dir and os.path.isdir(rec_dir) else os.getcwd()
                du = psutil.disk_usage(d)
                out.update(disk_free=du.free, disk_total=du.total)
            except Exception:
                pass
        except Exception:
            pass
    _cache = (time.time(), out)
    return out


def fmt_bytes(n):
    n = float(n or 0)
    for u in ("B", "KB", "MB", "GB", "TB"):
        if n < 1024 or u == "TB":
            return f"{n:.0f} {u}" if u in ("B", "KB") else f"{n:.1f} {u}"
        n /= 1024


def line_config(s):
    i = s["info"]
    ram = f" · RAM {fmt_bytes(i['ram_total'])}" if i.get("ram_total") else ""
    return f"{i['cpu']} · {i['cores']} luồng{ram} · {i['os']}"


def line_usage(s):
    if not s.get("ok"):
        return "Chưa đọc được CPU/RAM (thiếu thư viện psutil)."
    disk = f" · Ổ quay còn {fmt_bytes(s['disk_free'])}" if s.get("disk_free") is not None else ""
    return (f"Máy: CPU {s['cpu']:.0f}% · RAM {fmt_bytes(s['ram_used'])}/{fmt_bytes(s['ram_total'])} ({s['ram_pct']:.0f}%)"
            f" | App: CPU {s['app_cpu']:.1f}% · RAM {fmt_bytes(s['app_ram'])}"
            f" | ffmpeg/streamlink ({s['tools_n']}): CPU {s['tools_cpu']:.1f}% · RAM {fmt_bytes(s['tools_ram'])}{disk}")


def gauges(s):
    """4 đồng hồ tròn: (tiêu đề, % đã dùng, chú thích). Rỗng nếu chưa đọc được."""
    if not s.get("ok"):
        return []
    tot = s.get("ram_total") or 1
    app_ram = (s.get("app_ram") or 0) + (s.get("tools_ram") or 0)
    app_cpu = (s.get("app_cpu") or 0) + (s.get("tools_cpu") or 0)
    return [
        {"title": "CPU máy", "pct": s["cpu"], "sub": f"{s['info'].get('cores', '?')} luồng"},
        {"title": "RAM máy", "pct": s["ram_pct"], "sub": f"{fmt_bytes(s['ram_used'])} / {fmt_bytes(tot)}"},
        {"title": "CPU của app", "pct": app_cpu, "sub": f"app {s['app_cpu']:.1f}% + ffmpeg/streamlink {s['tools_cpu']:.1f}%"},
        {"title": "RAM của app", "pct": app_ram * 100.0 / tot, "sub": f"{fmt_bytes(app_ram)} (ffmpeg/streamlink {fmt_bytes(s['tools_ram'])})"},
    ]


def gauge_level(pct):
    """0 ổn, 1 cao (vàng), 2 quá cao (đỏ)."""
    return 2 if pct >= 85 else (1 if pct >= 65 else 0)


def line_disk(s):
    return f"Ổ quay video còn trống {fmt_bytes(s['disk_free'])} / {fmt_bytes(s['disk_total'])}" if s.get("disk_free") is not None else ""
