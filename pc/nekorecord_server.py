# -*- coding: utf-8 -*-
"""
NekoRecord — bản chạy nền không giao diện (Linux / macOS / Windows), điều khiển bằng WebUI.

  python3 nekorecord_server.py                      chạy (mở WebUI theo cấu hình trong config.json)
  python3 nekorecord_server.py --set-password       đặt mật khẩu WebUI (hỏi, không lộ trên màn hình) rồi bật web
  python3 nekorecord_server.py --host 127.0.0.1 --port 8080 --set-password
  python3 nekorecord_server.py auth ten_token [--client-secret file.json]   lấy token YouTube (xem docs/LINUX.md)

Mặc định: tự chạy tất cả nhóm đang bật; thoát (Ctrl+C / systemctl stop) thì GIỮ stream chạy ngầm
để lần mở lại tự nối. Thêm --kill-on-exit nếu muốn tắt hẳn stream khi thoát.
"""

import argparse
import getpass
import json
import os
import queue
import signal
import sys
import threading
import time

import ngdep_core as core
import ngdep_ffcheck
import ngdep_update
import ngdep_web


def _save(cfg):
    core.save_config(cfg)


def cmd_auth(a):
    """Lấy token YouTube ngay trên máy chủ: dùng client gắn sẵn trong bản build, hoặc --client-secret của riêng bạn."""
    if a.client_secret and not os.path.isfile(a.client_secret):
        sys.exit(f"Không thấy file {a.client_secret}")
    from google_auth_oauthlib.flow import InstalledAppFlow
    if a.client_secret:
        flow = InstalledAppFlow.from_client_secrets_file(a.client_secret, core.YT_SCOPES)
    else:
        cfg = core.builtin_client_config()
        if not cfg:
            sys.exit("Bản này không kèm sẵn đăng nhập Google. Thêm --client-secret client_secret.json "
                     "hoặc dùng token có sẵn (core.import_token / tải lên trong WebUI).")
        flow = InstalledAppFlow.from_client_config(cfg, core.YT_SCOPES)
    print(f"\nMở link bên dưới trên trình duyệt (máy của bạn), đăng nhập đúng kênh YouTube.\n"
          f"Nếu máy chủ ở xa, mở thêm 1 cửa sổ chạy:  ssh -L {a.port}:localhost:{a.port} <user>@<ip-vps>\n"
          f"để trang xác thực quay về được máy chủ.\n")
    creds = flow.run_local_server(host="localhost", port=a.port, open_browser=False,
                                  prompt="consent", access_type="offline",
                                  success_message="Đã xác thực xong! Bạn có thể đóng tab này.")
    rel = core._write_token(json.loads(creds.to_json()), a.token_name)
    print(f"Đã lưu token: {rel}")


def main():
    ap = argparse.ArgumentParser(description="NekoRecord chạy nền (không giao diện)")
    ap.add_argument("--host", help="địa chỉ web lắng nghe (127.0.0.1 = chỉ máy này; 0.0.0.0 = mọi địa chỉ)")
    ap.add_argument("--port", type=int, help="cổng web (mặc định 8080)")
    ap.add_argument("--set-password", action="store_true", help="đặt / đổi mật khẩu WebUI rồi bật web")
    ap.add_argument("--no-start", action="store_true", help="không tự chạy các nhóm khi mở")
    ap.add_argument("--kill-on-exit", action="store_true", help="thoát thì tắt luôn stream và kết thúc live")
    sub = ap.add_subparsers(dest="cmd")
    sub.add_parser("ffmpeg", help="kiểm tra ffmpeg có đọc được video TikTok không, cũ thì tự cài bản mới (Linux)")
    au = sub.add_parser("auth", help="đăng nhập Google để lấy token YouTube")
    au.add_argument("token_name")
    au.add_argument("--client-secret", dest="client_secret", help="file client_secret.json riêng (bỏ trống = dùng client gắn sẵn)")
    au.add_argument("--port", type=int, default=8085)
    a = ap.parse_args()
    if a.cmd == "auth":
        return cmd_auth(a)
    if a.cmd == "ffmpeg":
        ok = ngdep_ffcheck.ensure(core.load_config()["settings"], lambda m, lvl="info": print(m, flush=True))
        sys.exit(0 if ok else 1)

    cfg = core.load_config()
    S = cfg["settings"]
    changed = False
    if a.host:
        S["web_host"], changed = a.host, True
    if a.port:
        S["web_port"], changed = a.port, True
    pw = os.environ.get("NEKORECORD_PASSWORD", "")
    if a.set_password and not pw:
        pw = getpass.getpass("Mật khẩu WebUI mới: ")
        if pw != getpass.getpass("Nhập lại: "):
            sys.exit("Hai lần nhập không khớp.")
    if pw:
        S["web_password"], changed = pw, True
    if changed or a.set_password:
        S["web_enabled"] = True
        _save(cfg)
        print("Đã lưu cài đặt web.")

    engine = core.Engine(cfg)
    holder = {}

    def restart_app():
        """Nhập sao lưu / cập nhật xong: dừng giám sát (stream vẫn chạy ngầm), rồi chạy lại chính server này."""
        try:
            engine.stop_all(False)
            holder["web"].stop()
        except Exception:
            pass
        print("Đang khởi động lại…", flush=True)
        ngdep_update.restart_self()
        os._exit(0)                     # Windows: bản mới do tiến trình phụ mở; Linux không tới được dòng này

    web = ngdep_web.WebServer(engine, restart_app=restart_app)
    holder["web"] = web
    res = web.start()
    if res != "on":
        print(f"[!] WebUI chưa chạy ({res}). Chạy lại với --set-password để bật.", file=sys.stderr)

    stop = threading.Event()
    for sig in (signal.SIGINT, signal.SIGTERM):
        try:
            signal.signal(sig, lambda *_: stop.set())
        except (ValueError, OSError):
            pass

    def boot():
        ngdep_ffcheck.ensure(S, lambda m, lvl="info": core.log("ffmpeg", m, lvl))     # ffmpeg cũ -> tự cài bản đúng trước khi chạy nhóm
        engine.start_all()

    if not a.no_start:
        threading.Thread(target=boot, daemon=True, name="start_all").start()

    while not stop.is_set():          # in log ra stdout (journalctl) và giữ hàng đợi log không phình ra
        try:
            while True:
                ts, tag, msg, lvl = core.LOG_QUEUE.get_nowait()
                print(f"{ts} [{tag}] {msg}", flush=True)
        except queue.Empty:
            pass
        stop.wait(0.5)

    print("Đang thoát…", flush=True)
    if engine.any_running():
        engine.stop_all(a.kill_on_exit)
    web.stop()


if __name__ == "__main__":
    main()
