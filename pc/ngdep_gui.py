# -*- coding: utf-8 -*-
"""
NekoRecord — giao diện siêu nhẹ (Tkinter, không cần Qt/DLL ngoài).
Chạy thử:  python ngdep_gui.py      |      Đóng gói exe:  build.bat
Chạy được trên Windows 7 / 8.1 / Server 2012 R2 / 10 / 11 (Python 3.8 trở lên).
"""

import copy
import gc
import os
import queue
import secrets
import sys
import threading
import time
import tkinter as tk
import webbrowser
from tkinter import filedialog, ttk
from tkinter import font as tkfont

import ngdep_backup
import ngdep_core as core
import ngdep_sys
import ngdep_tools
import ngdep_update
import ngdep_web

# ============================================================
# THEME (màu đặc, không dùng rgba để Tk vẽ nhanh & nhẹ)
# ============================================================
# Bảng màu lấy theo WebUI: "Kem Sữa" (sáng) và "Cacao Đêm" (tối), thêm các tông pastel cho nhãn/nút.
DARK = dict(bg="#241C1A", side="#2B2220", card="#352A27", input="#2B2220", border="#4A3B35",
            hover="#43352F", text="#F8EBDD", muted="#CDB9A8", accent="#B79CF2", accent_h="#A688E8",
            accent_ink="#2B1B54", soft="#40335E", toggle_off="#4A3C36", on="#47B58A", jelly="#150F0E",
            pk="#4A2A33", pk_ink="#FFB4C2", pk_line="#6A3A47", mt="#1F3A31", mt_ink="#8FE3BE", mt_line="#2F5A4A",
            bt="#4A3A1D", bt_ink="#FFCB7A", bt_line="#6B5528", tr="#35294F", tr_ink="#CDB8FF", tr_line="#4D3C75",
            er="#4B2A1D", er_ink="#FFB08A", er_line="#6F3F2C", dark=True)
LIGHT = dict(bg="#FFFDF9", side="#FFFFFF", card="#FFFFFF", input="#FFFAF1", border="#F0EAE1",
             hover="#F6EFE3", text="#4B3B31", muted="#8D7B6D", accent="#7A58C9", accent_h="#6B49B8",
             accent_ink="#FFFFFF", soft="#F3EFFE", toggle_off="#EDE6DA", on="#7ED6AC", jelly="#EFE8DC",
             pk="#FFEFF2", pk_ink="#D94E67", pk_line="#FAD0D9", mt="#E6F7F0", mt_ink="#1E825C", mt_line="#C6EAD9",
             bt="#FFF6DF", bt_ink="#C86D1F", bt_line="#F7E2AF", tr="#F3EFFE", tr_ink="#6B48B8", tr_line="#DDD3F7",
             er="#FFE6DC", er_ink="#C2410C", er_line="#F8C9B5", dark=False)
T = dict(DARK)

GREEN, RED, AMBER, BLUE, GRAY, ORANGE = "#22c55e", "#ef4444", "#f59e0b", "#3b82f6", "#B9A999", "#f97316"

# trạng thái -> (nhãn, khoá màu pastel trong T)
STATE_STYLE = {
    core.STATE_STOPPED:  ("Đã dừng", "off"),
    core.STATE_STARTING: ("Đang khởi động", "bt"),
    core.STATE_OFFLINE:  ("Đang theo dõi", "tr"),
    core.STATE_LIVE:     ("● ĐANG LIVE", "pk"),
    core.STATE_ERROR:    ("Lỗi", "er"),
}


def pastel(key):
    """(nền, chữ, viền) của 1 tông pastel."""
    if key == "off":
        return T["input"], T["muted"], T["border"]
    return T[key], T[key + "_ink"], T[key + "_line"]


FF = "Segoe UI"
FONT = (FF, 10)
FONT_B = (FF, 10, "bold")
FONT_S = (FF, 9)
FONT_H2 = (FF, 11, "bold")
FONT_T = (FF, 20, "bold")
FONT_LOGO = (FF, 14, "bold")

_DEF = ("Dùng mặc định", "default")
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
WM_PRESETS = [("ultrafast (nhẹ CPU nhất)", "ultrafast"), ("superfast", "superfast"),
              ("veryfast (nét hơn)", "veryfast")]
VARS_HELP = "Biến: {streamlink} {ffmpeg} {url} {user} {quality} {key} {rtmp} {plugin_dir}"
IMG_FILTER = [("Ảnh", "*.jpg *.jpeg *.png *.webp"), ("Tất cả", "*.*")]
JSON_FILTER = [("JSON", "*.json"), ("Tất cả", "*.*")]
COOKIE_FILTER = [("Cookies", "*.txt"), ("Tất cả", "*.*")]


# ============================================================
# TIỆN ÍCH HỆ THỐNG
# ============================================================
def system_is_dark():
    try:
        import winreg
        k = winreg.OpenKey(winreg.HKEY_CURRENT_USER,
                           r"Software\Microsoft\Windows\CurrentVersion\Themes\Personalize")
        return winreg.QueryValueEx(k, "AppsUseLightTheme")[0] == 0
    except Exception:
        return True


def apply_theme(mode):
    dark = system_is_dark() if mode == "system" else mode != "light"
    T.clear()
    T.update(DARK if dark else LIGHT)
    return dark


def set_titlebar(win, dark):
    if not core.IS_WIN:
        return
    try:
        import ctypes
        win.update_idletasks()
        hwnd = ctypes.windll.user32.GetParent(win.winfo_id())
        val = ctypes.c_int(1 if dark else 0)
        for attr in (20, 19):
            ctypes.windll.dwmapi.DwmSetWindowAttribute(hwnd, attr, ctypes.byref(val), ctypes.sizeof(val))
    except Exception:
        pass


def trim_memory():
    """Trả RAM chưa dùng về cho Windows (Task Manager sẽ thấy số rất nhỏ khi app đang rảnh)."""
    gc.collect()
    if not core.IS_WIN:
        return
    try:
        import ctypes
        k = ctypes.windll.kernel32
        k.GetCurrentProcess.restype = ctypes.c_void_p
        k.SetProcessWorkingSetSize.argtypes = [ctypes.c_void_p, ctypes.c_size_t, ctypes.c_size_t]
        k.SetProcessWorkingSetSize(k.GetCurrentProcess(), ctypes.c_size_t(-1), ctypes.c_size_t(-1))
    except Exception:
        pass


def set_dpi_aware():
    if not core.IS_WIN:
        return
    try:
        import ctypes
        try:
            ctypes.windll.shcore.SetProcessDpiAwareness(1)
        except Exception:
            ctypes.windll.user32.SetProcessDPIAware()
    except Exception:
        pass


# ============================================================
# WIDGET DÙNG CHUNG
# ============================================================
def kind_colors(kind):
    """(nền, nền khi rê chuột, màu chữ, viền)"""
    if kind == "primary":
        return T["accent"], T["accent_h"], T["accent_ink"], T["accent"]
    if kind == "success":
        return T["mt"], T["mt_line"], T["mt_ink"], T["mt_line"]
    if kind == "danger":
        return T["pk"], T["pk_line"], T["pk_ink"], T["pk_line"]
    if kind == "warn":
        return T["bt"], T["bt_line"], T["bt_ink"], T["bt_line"]
    if kind == "tonal":
        return T["tr"], T["tr_line"], T["tr_ink"], T["tr_line"]
    return T["card"], T["hover"], T["text"], T["border"]


def round_rect(cv, x1, y1, x2, y2, r, **kw):
    r = max(1, min(r, (x2 - x1) // 2, (y2 - y1) // 2))
    pts = [x1 + r, y1, x2 - r, y1, x2, y1, x2, y1 + r, x2, y2 - r, x2, y2, x2 - r, y2,
           x1 + r, y2, x1, y2, x1, y2 - r, x1, y1 + r, x1, y1]
    return cv.create_polygon(pts, smooth=True, **kw)


class Gauge(tk.Canvas):
    """Đồng hồ tròn: số % ở giữa, vòng quanh biểu thị mức dùng; cao quá thì đổi đỏ."""
    def __init__(self, parent, bg):
        super().__init__(parent, width=150, height=178, bg=bg, highlightthickness=0, bd=0)
        self._bg, self._key = bg, None
        self._f1 = tkfont.Font(family=FF, size=14, weight="bold")
        self._f2 = tkfont.Font(family=FF, size=9, weight="bold")
        self._f3 = tkfont.Font(family=FF, size=8)

    def set(self, title, pct, sub):
        pct = max(0.0, min(100.0, float(pct or 0)))
        key = (title, round(pct), sub)
        if key == self._key:
            return
        self._key = key
        lvl = ngdep_sys.gauge_level(pct)
        col = [T["accent"], "#F0A020", "#E5484D"][lvl]
        self.delete("all")
        x0, y0, x1, y1 = 29, 8, 121, 100
        self.create_oval(x0, y0, x1, y1, outline=T["border"], width=10)
        if pct >= 99.5:
            self.create_oval(x0, y0, x1, y1, outline=col, width=10)
        elif pct > 0.4:
            self.create_arc(x0, y0, x1, y1, start=90, extent=-pct * 3.6, style="arc", outline=col, width=10)
        self.create_text(75, 54, text=f"{pct:.0f}%", font=self._f1, fill=col if lvl == 2 else T["text"])
        self.create_text(75, 112, text=title, font=self._f2, fill=T["text"])
        self.create_text(75, 126, text=sub, font=self._f3, fill=T["muted"], width=146, justify="center", anchor="n")


class Btn(tk.Canvas):
    """Nút bo tròn kiểu viên thuốc, đổi màu khi rê chuột. Dùng configure(text=...) để đổi chữ."""
    def __init__(self, parent, text, cmd, kind="ghost", width=None, small=False):
        self._font = tkfont.Font(family=FF, size=9 if small else 10, weight="bold")
        self._minw = (width or 0) * self._font.measure("0")
        self._padx, self._h = (10 if small else 16), (28 if small else 36)
        super().__init__(parent, height=self._h, bg=parent_bg(parent), highlightthickness=0, bd=0, cursor="hand2")
        self.cmd, self.kind, self.enabled, self._text, self._hov = cmd, kind, True, text, False
        self.bind("<Enter>", lambda e: self._set_hover(True))
        self.bind("<Leave>", lambda e: self._set_hover(False))
        self.bind("<ButtonRelease-1>", self._click)
        self.bind("<Configure>", lambda e: self._draw(e.width) if e.width != self._shown else None)
        self._shown = 0
        self._draw()

    def _draw(self, real=0):
        self.delete("all")
        w = max(self._font.measure(self._text) + 2 * self._padx, self._minw)
        super().configure(width=w, bg=parent_bg(self.master))
        w = max(w, real)
        self._shown = w
        bg, hv, fg, bd = kind_colors(self.kind)
        if not self.enabled:
            bg, fg, bd = T["input"], T["muted"], T["border"]
        elif self._hov:
            bg = hv
        round_rect(self, 1, 1, w - 1, self._h - 1, self._h // 2, fill=bg, outline=bd, width=1)
        self.create_text(w // 2, self._h // 2, text=self._text, fill=fg, font=self._font)

    def configure(self, cnf=None, **kw):
        if "text" in kw:
            self._text = kw.pop("text")
            self._draw()
        if cnf or kw:
            return super().configure(cnf, **kw)

    config = configure

    def _set_hover(self, on):
        if self.enabled and on != self._hov:
            self._hov = on
            self._draw()

    def _click(self, e):
        if self.enabled and 0 <= e.x < self.winfo_width() and 0 <= e.y < self.winfo_height():
            self.cmd()

    def set_kind(self, kind):
        if kind != self.kind:
            self.kind = kind
            self._draw()

    def set_enabled(self, on):
        self.enabled = on
        super().configure(cursor="hand2" if on else "arrow")
        self._draw()


def parent_bg(w):
    try:
        return w.cget("bg")
    except Exception:
        return T["bg"]


class Toggle(tk.Canvas):
    def __init__(self, parent, bg, cb=None):
        super().__init__(parent, width=42, height=24, bg=bg, highlightthickness=0, bd=0, cursor="hand2")
        self.on, self.cb = False, cb
        self.bind("<Button-1>", lambda e: self.set(not self.on, True))
        self._draw()

    def _draw(self):
        self.delete("all")
        c = T["on"] if self.on else T["toggle_off"]
        self.create_oval(1, 1, 23, 23, fill=c, outline=c)
        self.create_oval(19, 1, 41, 23, fill=c, outline=c)
        self.create_rectangle(12, 1, 30, 23, fill=c, outline=c)
        x = 21 if self.on else 3
        self.create_oval(x, 3, x + 18, 21, fill="#ffffff", outline="#ffffff")

    def set(self, v, fire=False):
        self.on = bool(v)
        self._draw()
        if fire and self.cb:
            self.cb()

    def get(self):
        return self.on


def mk_entry(parent, var=None):
    return tk.Entry(parent, textvariable=var, font=FONT, bg=T["input"], fg=T["text"],
                    insertbackground=T["text"], relief="flat", bd=0, highlightthickness=1,
                    highlightbackground=T["border"], highlightcolor=T["accent"],
                    selectbackground=T["accent"], selectforeground="#ffffff")


def mk_label(parent, text="", bg=None, fg=None, font=FONT, **kw):
    return tk.Label(parent, text=text, bg=bg or T["bg"], fg=fg or T["text"], font=font, **kw)


class Combo(ttk.Combobox):
    def __init__(self, parent, opts, editable=False):
        super().__init__(parent, values=[l for l, _ in opts], font=FONT, style="D.TCombobox",
                         state="normal" if editable else "readonly")
        self.items, self.editable = list(opts), editable
        self.bind("<<ComboboxSelected>>", lambda e: self.selection_clear())

    def value(self):
        t = self.get().strip()
        for lb, v in self.items:
            if lb == t:
                return v
        return t

    def setv(self, v):
        for lb, val in self.items:
            if val == v:
                self.set(lb)
                return
        if self.editable:
            self.set("" if v is None else str(v))
        elif self.items:
            self.current(0)


class Scroll(tk.Frame):
    """Vùng cuộn: 1 Canvas + 1 Frame, thanh cuộn mảnh. on_width(w) để bố cục theo chiều rộng."""
    def __init__(self, parent, bg=None, on_width=None):
        bg = bg or T["bg"]
        super().__init__(parent, bg=bg)
        self.on_width = on_width
        self.cv = tk.Canvas(self, bg=bg, highlightthickness=0, bd=0, yscrollincrement=18)
        self.sb = ttk.Scrollbar(self, orient="vertical", command=self.cv.yview, style="D.Vertical.TScrollbar")
        self.cv.configure(yscrollcommand=self.sb.set)
        self.sb.pack(side="right", fill="y")
        self.cv.pack(side="left", fill="both", expand=True)
        self.inner = tk.Frame(self.cv, bg=bg)
        self.win = self.cv.create_window(0, 0, window=self.inner, anchor="nw")
        self.inner.bind("<Configure>", lambda e: self.cv.configure(scrollregion=self.cv.bbox("all")))
        self.cv.bind("<Configure>", self._cfg)
        self.cv._scroller = self

    def _cfg(self, e):
        self.cv.itemconfigure(self.win, width=e.width)
        if self.on_width:
            self.on_width(e.width)

    def wheel(self, delta):
        if self.inner.winfo_reqheight() > self.cv.winfo_height():
            self.cv.yview_scroll(int(-delta / 120) * 3, "units")


class CardArea:
    """Xếp các khối (Section) thành 1 hoặc 2 cột tuỳ chiều rộng -> không bị trống bên phải."""
    def __init__(self, holder, breakpoint=10 ** 9):      # mặc định 1 cột cho dễ nhìn
        self.holder, self.bp, self.mode = holder, breakpoint, 0
        self.cols = [tk.Frame(holder, bg=T["bg"]), tk.Frame(holder, bg=T["bg"])]
        self.cards, self.hidden, self._w, self._sig = [], set(), 0, None

    def add(self, card):
        self.cards.append(card)

    def set_hidden(self, cards):
        """Ẩn các khối trong `cards` (khối khác hiện lại) rồi xếp lại."""
        self.hidden = set(cards)
        self.layout(self._w)

    def layout(self, width):
        self._w = width
        mode = 2 if width >= self.bp else 1
        sig = (mode, frozenset(id(c) for c in self.hidden))
        if sig == self._sig:
            return
        self._sig, self.mode = sig, mode
        for c in self.cols:
            c.pack_forget()
        for c in self.cards:
            c.pack_forget()
        self.cols[0].pack(side="left", fill="both", expand=True, anchor="n")
        if mode == 2:
            self.cols[1].pack(side="left", fill="both", expand=True, anchor="n", padx=(14, 0))
        heights = [0, 0]
        for c in (x for x in self.cards if x not in self.hidden):
            i = 0 if (mode == 1 or heights[0] <= heights[1]) else 1
            c.pack(in_=self.cols[i], fill="x", pady=(0, 14))
            heights[i] += c.winfo_reqheight() + 14


def on_wheel(e):
    root = e.widget.winfo_toplevel()
    w = root.winfo_containing(e.x_root, e.y_root)
    while w is not None:
        if isinstance(w, tk.Text):
            return
        sc = getattr(w, "_scroller", None)
        if sc is not None:
            sc.wheel(e.delta)
            return
        w = w.master


def dialog(app, title, text, buttons, kinds=None):
    """Hộp thoại chung. Trả về chỉ số nút được bấm, None nếu đóng/Esc."""
    top = tk.Toplevel(app.root)
    top.withdraw()
    top.title(title)
    top.configure(bg=T["bg"])
    top.transient(app.root)
    top.resizable(False, False)
    res = [None]
    body = tk.Frame(top, bg=T["card"], highlightthickness=1, highlightbackground=T["border"])
    body.pack(fill="both", expand=True, padx=12, pady=12)
    mk_label(body, title, T["card"], font=FONT_H2).pack(anchor="w", padx=20, pady=(16, 6))
    mk_label(body, text, T["card"], T["muted"], justify="left", wraplength=440).pack(anchor="w", padx=20, pady=(0, 18))
    row = tk.Frame(body, bg=T["card"])
    row.pack(anchor="e", padx=20, pady=(0, 16))
    kinds = kinds or (["primary"] + ["ghost"] * (len(buttons) - 1))

    def pick(i):
        res[0] = i
        top.destroy()
    for i, b in enumerate(buttons):
        Btn(row, b, lambda i=i: pick(i), kinds[i]).pack(side="left", padx=(8, 0))
    top.bind("<Escape>", lambda e: top.destroy())
    top.update_idletasks()
    w, h = top.winfo_reqwidth(), top.winfo_reqheight()
    r = app.root
    x = r.winfo_rootx() + max(0, (r.winfo_width() - w) // 2)
    y = r.winfo_rooty() + max(0, (r.winfo_height() - h) // 3)
    top.geometry(f"+{x}+{y}")
    top.deiconify()
    set_titlebar(top, T["dark"])
    top.grab_set()
    top.focus_set()
    top.wait_window()
    return res[0]


def ask3(app, title, text, yes, no, cancel="Huỷ"):
    """True = nút 1, False = nút 2, None = huỷ."""
    r = dialog(app, title, text, [yes, no, cancel], ["primary", "ghost", "ghost"])
    return True if r == 0 else (False if r == 1 else None)


def ask2(app, title, text, yes="Đồng ý", no="Huỷ"):
    return dialog(app, title, text, [yes, no]) == 0


def warn(app, title, text):
    dialog(app, title, text, ["Đóng"])


# ============================================================
# FORM
# ============================================================
class PathEdit(tk.Frame):
    def __init__(self, parent, kind="file", filt=None, rel=False, clearable=False, initdir=None):
        super().__init__(parent, bg=T["card"])
        self.kind, self.filt, self.rel = kind, filt or [("Tất cả", "*.*")], rel
        self.initdir = initdir          # thư mục con của app mở sẵn khi chưa có giá trị (tokens / cookies)
        self.var = tk.StringVar()
        self.line = mk_entry(self, self.var)
        self.line.configure(width=8)
        self.line.pack(side="left", fill="x", expand=True, ipady=6)
        self.add_button("Chọn…", self.browse)
        if clearable:
            self.add_button("✕", lambda: self.var.set(""))

    def add_button(self, text, cb):
        b = Btn(self, text, cb, small=True)
        b.pack(side="left", padx=(6, 0))
        return b

    def browse(self):
        cur = self.var.get().strip()
        full = core.resolve_path(cur) if cur else ""
        if self.kind == "dir":
            p = filedialog.askdirectory(title="Chọn thư mục", initialdir=full if os.path.isdir(full) else core.app_dir())
        else:
            start = os.path.dirname(full) if full and os.path.dirname(full) else core.app_dir()
            if not cur and self.initdir:
                d = os.path.join(core.app_dir(), self.initdir)
                os.makedirs(d, exist_ok=True)
                start = d
            p = filedialog.askopenfilename(title="Chọn file", initialdir=start, filetypes=self.filt)
        if p:
            p = os.path.normpath(p)
            self.var.set(core.rel_if_inside(p) if self.rel else p)


class Section(tk.Frame):
    """Khối form có tiêu đề, bấm vào tiêu đề để thu gọn / mở ra. Mỗi hàng = nhãn + ô nhập (+ gợi ý nhỏ)."""
    LBL_W = 180

    def __init__(self, parent, title, open_=True):
        super().__init__(parent, bg=T["card"], highlightthickness=1, highlightbackground=T["border"])
        self.head = tk.Frame(self, bg=T["card"], cursor="hand2")
        self.head.grid(row=0, column=0, columnspan=2, sticky="ew", padx=20, pady=(14, 6))
        self.chev = mk_label(self.head, "▾", T["card"], T["accent"], FONT_H2, cursor="hand2")
        self.chev.pack(side="left")
        self.ttl = mk_label(self.head, title, T["card"], T["text"], FONT_H2, cursor="hand2")
        self.ttl.pack(side="left", padx=(8, 0))
        for w in (self.head, self.chev, self.ttl):
            w.bind("<Button-1>", lambda e: self.toggle())
        self.columnconfigure(0, minsize=self.LBL_W)
        self.columnconfigure(1, weight=1)
        self.r, self.hints, self._wl = 1, [], 0
        self.body, self.opened = [], True
        self.bind("<Configure>", self._cfg)
        self._want_open = open_

    def _cfg(self, e):
        wl = max(160, e.width - self.LBL_W - 60)
        if wl != self._wl:
            self._wl = wl
            for h in self.hints:
                h.configure(wraplength=wl)

    def toggle(self, on=None):
        on = (not self.opened) if on is None else on
        if on == self.opened:
            return
        self.opened = on
        self.chev.configure(text="▾" if on else "▸")
        for w in self.body:
            if on:
                w.grid()
            else:
                w.grid_remove()

    def row(self, text, w, hint=None):
        lb = mk_label(self, text, T["card"], T["text"], anchor="nw", justify="left", wraplength=self.LBL_W - 12)
        lb.grid(row=self.r, column=0, sticky="nw", padx=(20, 8), pady=(10, 0))
        w.grid(row=self.r, column=1, sticky="w" if isinstance(w, Toggle) else "ew", padx=(0, 20), pady=(8, 0))
        self.body += [lb, w]
        self.r += 1
        if hint:
            h = mk_label(self, hint, T["card"], T["muted"], FONT_S, anchor="nw", justify="left",
                         wraplength=max(self._wl, 300))
            h.grid(row=self.r, column=1, sticky="ew", padx=(0, 20), pady=(3, 0))
            self.hints.append(h)
            self.body.append(h)
            self.r += 1

    def finish(self):
        sp = tk.Frame(self, bg=T["card"], height=14)
        sp.grid(row=self.r, column=0, columnspan=2)
        self.body.append(sp)
        if not self._want_open:
            self.toggle(False)


MODE_CHOICES = (
    ("record", "💾  Quay video lưu vào ổ cứng", "Chỉ ghi video của buổi live vào máy (chọn thư mục lưu). Không cần tài khoản YouTube."),
    ("youtube", "📺  Live lên YouTube", "Phát lại buổi live TikTok lên kênh YouTube của bạn (đăng nhập Google hoặc dùng file token có sẵn)."),
    ("both", "✨  Cả hai", "Vừa live lên YouTube vừa lưu thêm 1 bản video vào ổ cứng."),
)


class ModePicker(tk.Frame):
    """3 thẻ chọn chế độ nhóm (bấm để chọn). get()/set() giá trị: record | youtube | both."""
    def __init__(self, parent, cb=None, bg=None):
        self.bg = bg or T["card"]
        super().__init__(parent, bg=self.bg)
        self.cb, self.val, self.cards = cb, "youtube", {}
        for key, title, desc in MODE_CHOICES:
            c = tk.Frame(self, bg=self.bg, highlightthickness=2, highlightbackground=T["border"], cursor="hand2")
            c.pack(fill="x", pady=(0, 6))
            t = tk.Label(c, text=title, bg=self.bg, fg=T["text"], font=FONT_B, anchor="w", cursor="hand2")
            t.pack(fill="x", padx=12, pady=(8, 0))
            d = tk.Label(c, text=desc, bg=self.bg, fg=T["muted"], font=FONT_S, anchor="w", justify="left",
                         wraplength=380, cursor="hand2")
            d.pack(fill="x", padx=12, pady=(0, 8))
            for w in (c, t, d):
                w.bind("<Button-1>", lambda e, k=key: self.set(k, True))
            c.bind("<Configure>", lambda e, d=d: d.configure(wraplength=max(200, e.width - 28)))
            self.cards[key] = (c, t, d)
        self._paint()

    def _paint(self):
        for k, (c, t, d) in self.cards.items():
            on = k == self.val
            bg = T["soft"] if on else self.bg
            c.configure(bg=bg, highlightbackground=T["accent"] if on else T["border"])
            t.configure(bg=bg, fg=T["accent"] if on else T["text"])
            d.configure(bg=bg)

    def set(self, v, fire=False):
        self.val = v if v in core.GROUP_MODES else "youtube"
        self._paint()
        if fire and self.cb:
            self.cb()

    def get(self):
        return self.val


class Form:
    """Dựng form theo bảng mô tả; get_all()/set_all() để đọc/ghi dữ liệu."""
    def __init__(self, area):
        self.area, self.acc, self.w, self.secs, self.by_title = area, {}, {}, {}, {}

    def section(self, title, fields, open_=True):
        sec = Section(self.area.holder, title, open_)
        for f in fields:
            self.field(sec, *f)
        sec.finish()
        self.area.add(sec)
        self.by_title[title] = sec
        return sec

    def field(self, sec, key, text, kind, opts=None, hint=None):
        if kind in ("str", "int"):
            var = tk.StringVar()
            w = mk_entry(sec, var)
            get, st = (lambda var=var: var.get().strip()), (lambda x, var=var: var.set("" if x is None else str(x)))
            sec.row(text, w, hint)
            w.grid_configure(ipady=6)
            self.w[key] = var
        elif kind in ("dir", "file"):
            o = opts or {}
            w = PathEdit(sec, kind, o.get("filter"), o.get("rel", False), o.get("clear", False), o.get("initdir"))
            get, st = (lambda w=w: w.var.get().strip()), (lambda x, w=w: w.var.set("" if x is None else str(x)))
            sec.row(text, w, hint)
            self.w[key] = w
        elif kind == "switch":
            w = Toggle(sec, T["card"])
            get, st = (lambda w=w: w.get()), (lambda x, w=w: w.set(bool(x)))
            sec.row(text, w, hint)
            self.w[key] = w
        elif kind == "mode":
            w = ModePicker(sec)
            get, st = w.get, (lambda x, w=w: w.set(x))
            sec.row(text, w, hint)
            self.w[key] = w
        elif kind == "text":
            w = tk.Text(sec, height=(opts or {}).get("height", 4), font=FONT, wrap="word", bg=T["input"], fg=T["text"],
                        insertbackground=T["text"], relief="flat", bd=0, highlightthickness=1,
                        highlightbackground=T["border"], highlightcolor=T["accent"], padx=8, pady=6,
                        selectbackground=T["accent"], selectforeground="#ffffff", undo=True)

            def st(x, w=w):
                w.delete("1.0", "end")
                w.insert("1.0", x or "")
            get = (lambda w=w: w.get("1.0", "end").strip())
            sec.row(text, w, hint)
            self.w[key] = w
        else:  # combo / combo_edit
            w = Combo(sec, opts, kind == "combo_edit")
            get, st = w.value, w.setv
            sec.row(text, w, hint)
            self.w[key] = w
        self.acc[key] = (get, st)
        self.secs[key] = sec

    def get_all(self):
        return {k: g() for k, (g, _) in self.acc.items()}

    def set_all(self, d):
        for k, (_, s) in self.acc.items():
            s(d.get(k))

    def on_text(self, key, cb):
        w = self.w[key]
        var = w.var if isinstance(w, PathEdit) else w
        var.trace_add("write", lambda *_: cb())


def page_header(parent, title):
    """Hàng tiêu đề trang; trả về (frame, nơi đặt nút bên phải)."""
    top = tk.Frame(parent, bg=T["bg"])
    top.pack(fill="x", pady=(0, 14))
    mk_label(top, title, font=FONT_T).pack(side="left")
    right = tk.Frame(top, bg=T["bg"])
    right.pack(side="right")
    return top, right


def flash(label, msg, color=GREEN, ms=3500):
    label.configure(text=msg, fg=color)
    if getattr(label, "_job", None):
        label.after_cancel(label._job)
    label._job = label.after(ms, lambda: label.configure(text=""))


# ============================================================
# TRANG 1: BẢNG ĐIỀU KHIỂN
# ============================================================
def jelly_card(parent, live=False):
    """Thẻ kiểu WebUI: viền mảnh + vệt 'thạch' đậm hơn ở đáy. Trả về (khung ngoài, khung trong)."""
    outer = tk.Frame(parent, bg=T["pk_line"] if live else T["jelly"])
    inner = tk.Frame(outer, bg=T["card"], highlightthickness=1,
                     highlightbackground=T["pk_line"] if live else T["border"])
    inner.pack(fill="both", expand=True, pady=(0, 3))
    return outer, inner


def pill(parent, text, key, bg=None):
    bgc, fg, line = pastel(key)
    return tk.Label(parent, text=text, bg=bgc, fg=fg, font=FONT_S, padx=10, pady=3,
                    highlightthickness=1, highlightbackground=line)


class GroupCard(tk.Frame):
    """Thẻ nhóm ở Bảng điều khiển, bố cục giống WebUI: biểu tượng + tên + nhãn trạng thái, dòng tin nhắn, hàng nút."""
    def __init__(self, parent, app, g):
        super().__init__(parent, bg=T["bg"])
        self.app, self.gid, self.g = app, g["id"], g
        self.enabled = g.get("enabled", True)
        self._state, self._running, self._live = None, None, None
        self.build()

    def build(self, live=False):
        for w in self.winfo_children():
            w.destroy()
        app, g = self.app, self.g
        outer, c = jelly_card(self, live)
        outer.pack(fill="x")
        self.c = c
        head = tk.Frame(c, bg=T["card"])
        head.pack(fill="x", padx=16, pady=(14, 4))
        self.av = tk.Canvas(head, width=44, height=44, bg=T["card"], highlightthickness=0, bd=0)
        self.av.pack(side="left", padx=(0, 12))
        self.av_c = self.av.create_oval(2, 2, 42, 42, fill=T["input"], outline=T["border"], width=2)
        self.av.create_text(22, 22, text=(g["name"][:1] or "?").upper(), fill=T["accent"], font=(FF, 14, "bold"))
        col = tk.Frame(head, bg=T["card"])
        col.pack(side="left", fill="x", expand=True)
        self.name_lb = mk_label(col, g["name"] or "(chưa đặt tên)", T["card"],
                                T["text"] if self.enabled else T["muted"], FONT_H2, anchor="w")
        self.name_lb.pack(fill="x")
        bits = [f"@{g['tiktok_username']}"]
        mode = core.group_mode(g)
        if mode == "record":
            bits.append("💾 chỉ quay file")
        else:
            bits.append(os.path.basename(g.get("token_file") or "—"))
        n_ex = len(g.get("extra_targets") or []) if mode != "record" else 0
        if n_ex:
            bits.append(f"{n_ex + 1} phiên live")
        if g.get("schedule_on"):
            bits.append(f"⏰ {core.schedule_label(g)}")
        if g.get("rollover_on") and mode != "record":
            bits.append(f"🔁 chuyển phiên sau {g.get('rollover_after')}")
        if mode != "youtube":
            bits.append(f".{core.record_muxer(g)[0]} → {core.record_dir(g)}" if mode == "record"
                        else f"💾 quay file .{core.record_muxer(g)[0]}")
        if not self.enabled:
            bits.append("đang ngủ")
        self.sub_lb = mk_label(col, "  ·  ".join(bits), T["card"], T["muted"], FONT_S, anchor="w", justify="left")
        self.sub_lb.pack(fill="x", pady=(2, 0))
        col.bind("<Configure>", lambda e: self.sub_lb.configure(wraplength=max(160, e.width - 4)))
        self.badge = tk.Label(head, text="", font=FONT_B, padx=12, pady=4, highlightthickness=1)
        self.badge.pack(side="right", padx=(8, 0))
        self.timer = mk_label(c, "", T["card"], T["pk_ink"], FONT_B, anchor="w")
        self.detail = mk_label(c, "", T["card"], T["muted"], FONT_S, anchor="w", justify="left")
        c.bind("<Configure>", lambda e: self.detail.configure(wraplength=max(200, e.width - 40)))
        acts = tk.Frame(c, bg=T["card"])
        acts.pack(fill="x", padx=16, pady=(8, 6))
        self.b_toggle = Btn(acts, "▶  Chạy", lambda: app.toggle_group(self.gid), "success", width=9, small=True)
        self.b_toggle.pack(side="left")
        self.b_restart = Btn(acts, "↻  Kill & áp dụng", lambda: app.restart_group(self.gid), "warn", small=True)
        self.b_restart.pack(side="left", padx=(6, 0))
        Btn(acts, "Log", lambda: app.open_proc_log(self.gid), "tonal", small=True).pack(side="left", padx=(6, 0))
        self.b_link = Btn(acts, "↗  Xem", lambda: app.open_live(self.gid), "tonal", small=True)
        self.b_link.pack(side="left", padx=(6, 0))
        if core.uses_record(g):
            Btn(acts, "📂  Thư mục quay", lambda: app.open_rec_dir(self.gid), "tonal", small=True).pack(side="left", padx=(6, 0))
        self.b_restart.set_enabled(False)
        self.b_link.set_enabled(False)
        foot = tk.Frame(c, bg=T["input"])
        foot.pack(fill="x")
        fr = tk.Frame(foot, bg=T["input"])
        fr.pack(fill="x", padx=16, pady=8)
        mk_label(fr, "Bật nhóm", T["input"], T["muted"], FONT_S).pack(side="left")
        self.tg_en = Toggle(fr, T["input"], lambda: app.set_group_enabled(self.gid, self.tg_en.get()))
        self.tg_en.set(self.enabled)
        self.tg_en.pack(side="right")
        self._state = self._running = None

    def update_view(self, s, running):
        state = s.get("state", core.STATE_STOPPED)
        live = state == core.STATE_LIVE and running
        if live != self._live:                      # viền hồng khi đang live
            self._live = live
            self.build(live)
        shown = (state, running if not self.enabled else None)
        if shown != self._state:
            text, key = STATE_STYLE.get(state, STATE_STYLE[core.STATE_STOPPED])
            if not self.enabled and state == core.STATE_STOPPED and not running:
                text, key = "Đã tắt", "off"
            bg, fg, line = pastel(key)
            self.badge.configure(text=text, bg=bg, fg=fg, highlightbackground=line)
            self.av.itemconfigure(self.av_c, fill=bg, outline=line)
            self._state = shown
        timer = ""
        detail = s.get("msg", "")
        if live and s.get("since"):
            el = int(time.time() - s["since"])
            timer = f"Đã phát {el // 3600:d}:{el % 3600 // 60:02d}:{el % 60:02d}"
            if s.get("roll_at"):
                timer += f"   ·   🔁 chuyển phiên lúc {time.strftime('%H:%M:%S', time.localtime(s['roll_at']))}"
        if self.timer.cget("text") != timer:
            had = bool(self.timer.cget("text"))
            self.timer.configure(text=timer)
            if timer and not had:
                self.timer.pack(fill="x", padx=16, after=self.c.winfo_children()[0])
            elif not timer:
                self.timer.pack_forget()
        if self.detail.cget("text") != detail:
            self.detail.configure(text=detail)
            if detail:
                self.detail.pack(fill="x", padx=16, pady=(2, 0), after=self.timer if timer else self.c.winfo_children()[0])
            else:
                self.detail.pack_forget()
        if running != self._running:
            self.b_toggle.configure(text="■  Dừng" if running else "▶  Chạy")
            self.b_toggle.set_kind("danger" if running else "success")
            self._running = running
        self.b_link.set_enabled(bool(s.get("bid")) and running)
        if self.b_restart.enabled != running:
            self.b_restart.set_enabled(running)


CHEERS = ["Meo~ cố lên nha! 🐾", "Bé đang canh live giúp bạn nè 👀", "Nhớ uống nước nhé 💧",
          "Hôm nay live thật nhiều nha ✨", "Ăn nhẹ chút rồi làm tiếp nè 🍪", "Thả tim cho bạn nè 💖"]


def load_logo(px):
    """Ảnh logo vuông cỡ px (PhotoImage) hoặc None nếu thiếu file/thư viện."""
    path = core.resource_path("logo.png")
    try:
        from PIL import Image, ImageTk
        im = Image.open(path).convert("RGBA").resize((px, px), Image.LANCZOS)
        return ImageTk.PhotoImage(im)
    except Exception:
        try:
            img = tk.PhotoImage(file=path)
            k = max(1, img.width() // px)
            return img.subsample(k, k)
        except Exception:
            return None


class DashboardPage(tk.Frame):
    def __init__(self, parent, app):
        super().__init__(parent, bg=T["bg"])
        self.app, self.cards, self._cols, self._cheer = app, {}, 0, ""
        mk_label(self, "Điều khiển", font=FONT_T).pack(anchor="w", pady=(0, 12))

        # --- khối bento: linh vật + lời nhắn | 2 ô số liệu | nút chạy / dừng tất cả ---
        bento = tk.Frame(self, bg=T["bg"])
        bento.pack(fill="x", pady=(0, 14))
        hero_o, hero = jelly_card(bento)
        hero.configure(bg=T["bt"], highlightbackground=T["bt_line"])
        hero_o.configure(bg=T["bt_line"])
        hero_o.pack(side="left", fill="both", expand=True)
        self.logo = load_logo(72)
        mas = tk.Label(hero, image=self.logo, bg=T["bt"], cursor="hand2") if self.logo else \
            tk.Label(hero, text="🐱", font=(FF, 32), bg=T["bt"], cursor="hand2")
        mas.pack(side="left", padx=(16, 12), pady=10)
        mas.bind("<Button-1>", lambda e: self.cheer())
        say = tk.Frame(hero, bg=T["bt"])
        say.pack(side="left", fill="x", expand=True)
        self.say = mk_label(say, "Đang xem hệ thống…", T["bt"], T["bt_ink"], FONT_H2, anchor="w", justify="left")
        self.say.pack(fill="x")
        self.say2 = mk_label(say, "Chạm bé mèo để nhận lời chúc nè", T["bt"], T["muted"], FONT_S, anchor="w")
        self.say2.pack(fill="x")

        chips = tk.Frame(bento, bg=T["bg"])
        chips.pack(side="left", padx=(12, 0), fill="y")
        self.n_run = self._chip(chips, "Đang chạy", "mt")
        self.n_live = self._chip(chips, "Đang LIVE", "pk")
        acts = tk.Frame(bento, bg=T["bg"])
        acts.pack(side="left", padx=(12, 0), fill="y")
        Btn(acts, "▶  Chạy tất cả", app.start_all, "success").pack(fill="x", pady=(0, 8))
        Btn(acts, "■  Dừng tất cả", app.stop_all, "danger").pack(fill="x", pady=(0, 8))
        Btn(acts, "⟳  Kiểm tra cập nhật", lambda: app.check_update(True), "tonal", small=True).pack(fill="x")

        self.sys_cfg = mk_label(self, "", T["bg"], T["muted"], FONT_S, anchor="w", justify="left")
        self.sys_cfg.pack(fill="x", pady=(0, 2))
        grow = tk.Frame(self, bg=T["bg"])
        grow.pack(fill="x")
        self.gauges = [Gauge(grow, T["bg"]) for _ in range(4)]
        for g in self.gauges:
            g.pack(side="left", padx=(0, 6))
        self.sys_disk = mk_label(self, "", T["bg"], T["muted"], FONT_S, anchor="w", justify="left")
        self.sys_disk.pack(fill="x", pady=(0, 8))
        self.bind("<Configure>", lambda e: [x.configure(wraplength=max(300, e.width - 8)) for x in (self.sys_cfg, self.sys_disk)], add="+")

        # thanh báo có bản mới / đang tải (ẩn khi không cần)
        self.ban = tk.Frame(self, bg=T["bt"], highlightthickness=1, highlightbackground=T["bt_ink"])
        self.ban_lb = mk_label(self.ban, "", T["bt"], T["bt_ink"], FONT_S, anchor="w", justify="left")
        self.ban_lb.pack(side="left", padx=12, pady=8, fill="x", expand=True)
        self.ban_pb = ttk.Progressbar(self.ban, length=160, mode="determinate")
        self.ban_btn = Btn(self.ban, "Cập nhật ngay", app.install_update, "success", small=True)
        self.ban_btn.pack(side="right", padx=10, pady=6)

        # thanh tiến trình tải ffmpeg / streamlink (ẩn khi không có gì đang tải)
        self.tool_fr = tk.Frame(self, bg=T["mt"], highlightthickness=1, highlightbackground=T["mt_ink"])
        self.tool_lb = mk_label(self.tool_fr, "", T["mt"], T["mt_ink"], FONT_S, anchor="w", justify="left")
        self.tool_lb.pack(fill="x", padx=12, pady=(8, 2))
        self.tool_pb = ttk.Progressbar(self.tool_fr, mode="determinate", maximum=100)
        self.tool_pb.pack(fill="x", padx=12, pady=(0, 2))
        self.tool_sub = mk_label(self.tool_fr, "", T["mt"], T["muted"], FONT_S, anchor="w", justify="left")
        self.tool_sub.pack(fill="x", padx=12, pady=(0, 8))
        self._tool_ind = False

        self.scroll = Scroll(self, on_width=self._on_width)
        self.scroll.pack(fill="both", expand=True)
        self.lay = self.scroll.inner
        self.rebuild()

    def refresh_tools(self):
        t = ngdep_tools.progress()
        if not t["active"] and not t["err"]:
            if self.tool_fr.winfo_ismapped():
                self.tool_pb.stop()
                self._tool_ind = False
                self.tool_fr.pack_forget()
            return
        if not self.tool_fr.winfo_ismapped():
            self.tool_fr.pack(fill="x", pady=(0, 8), before=self.scroll)
        mb = lambda b: f"{b / 1048576:.1f}"
        if t["active"]:
            known = t["phase"] == "download" and t["total"] > 0
            pct = min(100.0, t["done"] * 100 / t["total"]) if known else 0
            self.tool_lb.configure(text="⬇ " + (t["msg"] or "Đang tải công cụ") + (f" — {pct:.0f}%" if known else "…"))
            if known:
                if self._tool_ind:
                    self.tool_pb.stop()
                    self._tool_ind = False
                self.tool_pb.configure(mode="determinate")
                self.tool_pb["value"] = pct
            elif not self._tool_ind:
                self.tool_pb.configure(mode="indeterminate")
                self.tool_pb.start(14)
                self._tool_ind = True
            self.tool_sub.configure(text=(f"{mb(t['done'])} / {mb(t['total'])} MB" if known else
                                          f"{mb(t['done'])} MB" if t["phase"] == "download" else "Gần xong, đợi xíu nhé"))
        else:
            self.tool_pb.stop()
            self._tool_ind = False
            self.tool_pb.configure(mode="determinate")
            self.tool_pb["value"] = 0
            self.tool_lb.configure(text="⚠ " + t["err"])
            self.tool_sub.configure(text="Sẽ tự thử lại lần sau, hoặc xem tab Nhật ký.")

    def _chip(self, parent, label, key):
        bg, fg, line = pastel(key)
        o, c = jelly_card(parent)
        c.configure(bg=bg, highlightbackground=line)
        o.configure(bg=line)
        o.pack(fill="x", pady=(0, 8))
        mk_label(c, label, bg, fg, FONT_S).pack(anchor="w", padx=16, pady=(8, 0))
        v = mk_label(c, "–", bg, fg, (FF, 18, "bold"))
        v.pack(anchor="w", padx=16, pady=(0, 6))
        c.configure(width=130)
        return v

    def cheer(self):
        import random
        self.say2.configure(text=random.choice(CHEERS))

    def _on_width(self, w):
        cols = 2 if w >= 900 else 1
        if cols != self._cols and self.cards:
            self._cols = cols
            self._grid()

    def _grid(self):
        cols = max(1, self._cols)
        for c in self.cards.values():
            c.grid_forget()
        for i in range(2):
            self.lay.columnconfigure(i, weight=1 if i < cols else 0, uniform="g" if i < cols else "")
        order = [self.cards[g["id"]] for g in core.ordered_groups(self.app.cfg) if g["id"] in self.cards]
        row = 0
        for i, c in enumerate(order):
            c.grid(row=row + i // cols, column=i % cols, sticky="new", padx=(0, 12), pady=(0, 10))
        self._rows = len(order)

    def rebuild(self):
        for w in self.lay.winfo_children():
            w.destroy()
        self.cards = {}
        groups = core.ordered_groups(self.app.cfg)
        if not groups:
            mk_label(self.lay, "Chưa có nhóm nào — sang tab “Nhóm” để thêm nhé 🌷", fg=T["muted"]).grid(
                row=0, column=0, sticky="w", pady=8)
        for g in groups:
            self.cards[g["id"]] = GroupCard(self.lay, self.app, g)
        self._cols = self._cols or 1
        self._grid()
        self.update_view(self.app.engine.snapshot())

    def update_view(self, snap):
        self.refresh_tools()
        eng = self.app.engine
        n_run = n_live = 0
        for gid, c in self.cards.items():
            s = snap.get(gid, {})
            running = eng.is_running(gid)
            n_run += running
            n_live += (s.get("state") == core.STATE_LIVE and running)
            c.update_view(s, running)
        self.n_run.configure(text=str(n_run))
        self.n_live.configure(text=str(n_live))
        if any(snap.get(g, {}).get("state") == core.STATE_ERROR and eng.is_running(g) for g in self.cards):
            msg = "Có bé gặp lỗi rồi, mình xem nhật ký nha 🥺"
        elif n_live:
            msg = f"Có {n_live} nhóm đang LIVE rực rỡ nè 🎉"
        elif n_run:
            msg = "Hệ thống đang chạy ngoan ngoãn nè ✨"
        else:
            msg = "Chưa nhóm nào chạy, bấm “Chạy tất cả” nhé 🌼"
        if self.say.cget("text") != msg:
            self.say.configure(text=msg)
        try:
            st = ngdep_sys.stats(os.path.join(core.app_dir(), core.REC_DIR))
            cfg = ngdep_sys.line_config(st)
            if self.sys_cfg.cget("text") != cfg:
                self.sys_cfg.configure(text=cfg)
            gs = ngdep_sys.gauges(st)
            for g, d in zip(self.gauges, gs):
                g.set(d["title"], d["pct"], d["sub"])
            self.sys_disk.configure(text=ngdep_sys.line_disk(st) if gs else "Chưa đọc được CPU/RAM (thiếu thư viện psutil).")
        except Exception:
            pass
        self.app.set_summary(n_run, n_live)


# ============================================================
# TRANG 2: NHÓM
# ============================================================
GROUP_FORM = [
    ("Thông tin chung", [
        ("enabled", "Bật nhóm này", "switch", None, "Tắt = bỏ qua khi bấm “Chạy tất cả” (vẫn chạy riêng được)."),
        ("name", "Tên nhóm", "str", None, "Đồng thời là tên stream key & playlist trên YouTube (khớp không phân biệt hoa/thường) và tên file video khi quay."),
        ("mode", "Chế độ nhóm", "mode", None, "Đổi chế độ xong bấm Lưu; nhóm đang chạy cần “Kill & áp dụng”."),
        ("tiktok_username", "TikTok username", "str", None, "Không cần @ — ví dụ: new.world.019 (dán cả link TikTok cũng được). Cho phép 2 nhóm trùng username."),
        ("quality", "Chất lượng (streamlink)", "combo_edit", [_DEF] + QUAL, "uhd / origin / best / hd / sd … hoặc gõ tuỳ ý. Áp dụng cho cả live YouTube lẫn quay file."),
        ("cookies_file", "File cookies TikTok", "file", {"filter": COOKIE_FILTER, "rel": True, "clear": True, "initdir": core.COOKIE_DIR},
         "Tuỳ chọn — có hay không cũng được. File cookies.txt định dạng Netscape, dùng cho cả dò live lẫn lấy luồng. Để trống = không dùng cookies."),
    ]),
    ("Kênh YouTube (phiên chính)", [
        ("token_file", "File token (.json)", "file", {"filter": JSON_FILTER, "rel": True, "initdir": core.TOKEN_DIR},
         "Token OAuth của kênh mà nhóm này live lên. Nhiều nhóm có thể dùng chung 1 token. Muốn live thêm sang kênh/key khác: xem khối “Phiên live thêm” bên dưới."),
    ]),
    ("Tiêu đề & mô tả", [
        ("title_template", "Mẫu tiêu đề", "str", None, "Biến: {date} {time} {name} {user} {hashtag}"),
        ("description", "Mô tả live", "text", None, "Để trống = dùng mô tả mặc định ở tab Cài đặt. Dùng được các biến như tiêu đề."),
        ("category_id", "Danh mục video", "combo", [_DEF] + CAT, None),
    ]),
    ("Stream key YouTube", [
        ("stream_name", "Tên stream key", "str", None, "Của phiên chính. Để trống = dùng Tên nhóm."),
        ("stream_resolution", "Độ phân giải key mới", "combo", [_DEF] + RES, "Chỉ áp dụng khi TẠO MỚI stream key."),
        ("stream_framerate", "FPS key mới", "combo", [_DEF] + FPS, "Hai mục này phải cùng “Tự động” hoặc cùng thủ công, lệch thì app tự đưa về Tự động."),
    ]),
    ("Lệnh stream (để trống = dùng lệnh chung)", [
        ("streamlink_cmd", "Lệnh streamlink", "text", {"height": 3},
         "Để trống = dùng lệnh chung ở tab Cài đặt. " + VARS_HELP),
        ("ffmpeg_cmd", "Lệnh ffmpeg", "text", {"height": 3},
         "Để trống = dùng lệnh chung. Phải có {key}. Hai lệnh được tự nối bằng dấu |. Đổi xong, nhóm đang live cần “Kill & áp dụng”."),
    ]),
    ("Plugin streamlink riêng của nhóm (tuỳ chọn)", [
        ("live_plugin_dir", "Thư mục plugin LIVE", "dir", {"clear": True},
         "Plugin dùng khi lấy luồng để đẩy lên YouTube ({plugin_dir} trong lệnh streamlink). Để trống = dùng thư mục chung. "
         "Đổi xong, nhóm đang live cần “Kill & áp dụng”."),
    ]),
    ("Hẹn giờ bật/tắt theo dõi nhóm", [
        ("schedule_on", "Bật hẹn giờ", "switch", None,
         "Tới giờ bật: app tự chạy nhóm; tới giờ tắt: app tự dừng theo dõi (theo giờ máy tính). Chỉ tác động đúng lúc tới mốc giờ, "
         "nên giữa 2 mốc bạn vẫn bật/tắt tay thoải mái. Nhóm đang bị tắt ở “Bật nhóm này” sẽ không được tự chạy."),
        ("schedule_days", "Ngày áp dụng", "combo", core.DAY_OPTS, None),
        ("schedule_start", "Giờ bật (HH:MM)", "str", None, "Ví dụ 08:00."),
        ("schedule_end", "Giờ tắt (HH:MM)", "str", None,
         "Nhỏ hơn giờ bật = qua đêm (vd 20:00 → 02:00, ngày áp dụng tính theo ngày bắt đầu)."),
        ("schedule_end_mode", "Khi hết giờ mà đang live", "combo", core.END_MODE_OPTS,
         "Chờ live xong = đợi TikTok hết live rồi mới tắt giám sát (không cắt live). Tắt ngay = kill stream & kết thúc live trên YouTube."),
    ]),
    ("Chuyển phiên live YouTube (né giới hạn 12 giờ)", [
        ("rollover_on", "Bật chuyển phiên", "switch", None,
         "Khi phiên YouTube chạy đủ thời gian bên dưới: app mở SẴN 1 phiên mới (stream key dự phòng đã được ffmpeg đẩy tín hiệu từ đầu), "
         "tự bấm Start, và CHỈ KHI phiên mới live thành công mới kết thúc phiên cũ. Không tắt streamlink/ffmpeg nên không mất đoạn nào. "
         "Lưu ý: băng thông upload gấp đôi (đẩy 2 key cùng lúc). Bật/tắt mục này khi đang live cần “Kill & áp dụng”."),
        ("rollover_after", "Chuyển phiên sau (HH:MM:SS)", "str", None,
         "Mặc định 11:45:00. Cho phép từ 00:05:00 đến 11:55:00 (YouTube giới hạn 12 giờ/phiên). Muốn thử nhanh có thể đặt 00:10:00."),
    ]),
    ("Quay video lưu vào ổ cứng", [
        ("record_dir", "Thư mục lưu video", "dir", {"clear": True},
         "Bấm “Chọn…” để chọn thư mục. Trống = thư mục recordings\\<tên nhóm> cạnh file exe. "
         "Chừa dung lượng ổ đĩa: 1 giờ video khoảng 3–4 GB tuỳ bitrate. Khi kết hợp với live YouTube thì dùng chung 1 luồng, không tốn thêm băng thông."),
        ("record_format", "Định dạng", "combo",
         [("Matroska .mkv (khuyên dùng — mất điện/crash vẫn xem được)", "mkv"),
          ("MP4 .mp4 (mở được trên mọi máy/điện thoại, vẫn an toàn khi crash)", "mp4"),
          ("MPEG-TS .ts", "ts")],
         "MP4 ở đây là MP4 phân mảnh: dừng đột ngột hoặc mất điện vẫn xem được phần đã ghi (khác MP4 thường sẽ hỏng cả file). "
         "Cần luồng nguồn là H.264 + AAC (mặc định của TikTok); nếu lệnh ffmpeg riêng của bạn dùng codec khác, hãy chọn mkv."),
        ("record_segment", "Chia file mỗi (phút)", "str", None,
         "0 = 1 file cho cả phiên live. Ví dụ 60 = cắt mỗi 60 phút để file nhỏ, dễ quản lý."),
    ]),
    ("Quyền riêng tư", [
        ("privacy_on_create", "Khi tạo live", "combo", [_DEF] + PRIV_C, None),
        ("privacy_on_end", "Khi hết live", "combo", [_DEF] + PRIV_E, "Đổi trạng thái video trước khi kết thúc broadcast."),
    ]),
    ("Thumbnail & playlist", [
        ("thumbnail", "Ảnh thumbnail", "file", {"filter": IMG_FILTER, "clear": True},
         "Để trống = tự tìm “Tên nhóm.jpg/png/webp” trong thư mục thumbnail (tab Cài đặt)."),
        ("add_to_playlist", "Thêm vào playlist", "switch", None, None),
        ("playlist_id", "Playlist ID", "str", None, "Để trống = tự tìm / tự tạo playlist trùng tên nhóm."),
    ]),
]
GROUP_KEYS = [f[0] for sec in GROUP_FORM for f in sec[1]]
BOOL_KEYS = {"enabled", "add_to_playlist", "schedule_on", "rollover_on"}
YT_ONLY_SECTIONS = ("Kênh YouTube (phiên chính)", "Tiêu đề & mô tả", "Stream key YouTube",
                    "Chuyển phiên live YouTube (né giới hạn 12 giờ)", "Quyền riêng tư", "Thumbnail & playlist")
BOOL_DEFAULT_TRUE = {"enabled", "add_to_playlist"}
SENTINEL_KEYS = {"quality", "category_id", "stream_resolution", "stream_framerate",
                 "privacy_on_create", "privacy_on_end"}


def norm_group(d):
    out = {}
    for k in GROUP_KEYS:
        v = d.get(k)
        if k in BOOL_KEYS:
            out[k] = bool(v) if v is not None else (k in BOOL_DEFAULT_TRUE)
        else:
            v = "" if v is None else str(v).strip()
            out[k] = "default" if (v == "" and k in SENTINEL_KEYS) else v
    return out


def norm_targets(lst):
    return core.clean_targets(lst)


_INH = ("Theo nhóm", "default")


class TargetRow(tk.Frame):
    """1 phiên live thêm = 1 token + cài đặt YouTube riêng (tiêu đề, mô tả, công khai...).
    Ô trống / “Theo nhóm” = dùng cài đặt của nhóm."""
    def __init__(self, parent, page, data):
        super().__init__(parent, bg=T["card"], highlightthickness=1, highlightbackground=T["border"])
        self.tid = data.get("id") or core.new_id()
        head = tk.Frame(self, bg=T["card"])
        head.pack(fill="x", padx=12, pady=(8, 0))
        self.title_lb = mk_label(head, "", T["card"], T["accent"], FONT_H2)
        self.title_lb.pack(side="left")
        Btn(head, "✕  Xoá phiên", lambda: page.remove_target_row(self)).pack(side="right")
        body = tk.Frame(self, bg=T["card"])
        body.pack(fill="x", padx=12, pady=(2, 12))
        body.columnconfigure(1, weight=1)
        self._r = 0
        self.w = {}

        def add(key, label, w, hint=None, ipady=0):
            mk_label(body, label, T["card"], T["text"], FONT_S, anchor="nw", justify="left",
                     wraplength=140).grid(row=self._r, column=0, sticky="nw", pady=(10, 0))
            w.grid(row=self._r, column=1, sticky="ew", padx=(10, 0), pady=(8, 0), ipady=ipady)
            self._r += 1
            if hint:
                mk_label(body, hint, T["card"], T["muted"], FONT_S, anchor="w", justify="left",
                         wraplength=620).grid(row=self._r, column=1, sticky="w", padx=(10, 0), pady=(2, 0))
                self._r += 1
            self.w[key] = w

        def entry(key, label, hint=None):
            var = tk.StringVar(value=data.get(key, ""))
            add(key, label, mk_entry(body, var), hint, 5)
            self.w[key] = var

        def combo(key, label, opts, hint=None):
            cb = Combo(body, opts)
            cb.setv(data.get(key) or "default")
            add(key, label, cb, hint, 2)

        tok = PathEdit(body, "file", JSON_FILTER, rel=True, clearable=True, initdir=core.TOKEN_DIR)
        tok.var.set(data.get("token_file", ""))
        add("token_file", "File token", tok, "Trống = cùng kênh với phiên chính (khi đó PHẢI đặt tên stream key khác).")
        entry("stream_name", "Tên stream key", "Trống = Tên nhóm.")
        entry("title_template", "Mẫu tiêu đề", "Trống = dùng mẫu tiêu đề của nhóm. Biến: {date} {time} {name} {user} {hashtag}")
        desc = tk.Text(body, height=3, font=FONT, wrap="word", bg=T["input"], fg=T["text"],
                       insertbackground=T["text"], relief="flat", bd=0, highlightthickness=1,
                       highlightbackground=T["border"], highlightcolor=T["accent"], padx=8, pady=6,
                       selectbackground=T["accent"], selectforeground="#ffffff", undo=True)
        desc.insert("1.0", data.get("description", ""))
        add("description", "Mô tả live", desc, "Trống = dùng mô tả của nhóm.")
        combo("category_id", "Danh mục video", [_INH] + CAT)
        combo("privacy_on_create", "Công khai khi tạo live", [_INH] + PRIV_C)
        combo("privacy_on_end", "Công khai khi hết live", [_INH] + PRIV_E)
        combo("stream_resolution", "Độ phân giải key mới", [_INH] + RES, "Chỉ áp dụng khi TẠO MỚI stream key trên kênh này.")
        combo("stream_framerate", "FPS key mới", [_INH] + FPS)
        th = PathEdit(body, "file", IMG_FILTER, clearable=True)
        th.var.set(data.get("thumbnail", ""))
        add("thumbnail", "Ảnh thumbnail", th, "Trống = dùng thumbnail của nhóm.")
        entry("playlist_id", "Playlist ID", "Trống = tự tìm / tự tạo playlist trùng tên nhóm trên kênh này.")
        self.tok, self.th, self.desc = tok, th, desc

    def get(self):
        w = self.w
        d = {"id": self.tid, "token_file": self.tok.var.get().strip(),
             "thumbnail": self.th.var.get().strip(), "description": self.desc.get("1.0", "end").strip()}
        for k in ("stream_name", "title_template", "playlist_id"):
            d[k] = w[k].get().strip()
        for k in core.TARGET_SENTINEL:
            d[k] = w[k].value()
        return d


def unique_token_name(name):
    folder = os.path.join(core.app_dir(), core.TOKEN_DIR)
    taken = {os.path.splitext(n)[0] for n in os.listdir(folder)} if os.path.isdir(folder) else set()
    name = (name or "").strip() or "youtube"
    base, k = name, 2
    while core._safe_filename(name) in taken:
        name, k = f"{base}_{k}", k + 1
    return name


def choose_account(app, name_hint, on_done, on_status=None):
    """Hộp thoại chọn cách có token YouTube cho nhóm:
    1) đăng nhập Google bằng client gắn sẵn trong app
    2) nhập file token.json có sẵn (giống app Android).
    on_done(đường_dẫn_token_tương_đối) được gọi trên luồng giao diện khi xong."""
    builtin = core.has_builtin_login()
    labels, acts = [], []
    if builtin:
        labels.append("Đăng nhập Google")
        acts.append("builtin")
    labels += ["Nhập file token…", "Huỷ"]
    acts += ["token", None]
    text = ("Chọn cách kết nối kênh YouTube:\n\n"
            + ("• Đăng nhập Google: mở trình duyệt, đăng nhập đúng kênh — nhanh nhất.\n" if builtin else
               "• Bản app này chưa có đăng nhập Google sẵn, hãy nhập file token.\n")
            + "• Nhập file token: chọn file token.json có sẵn, ví dụ file đã dùng ở app Android.")
    kinds = ["primary" if i == 0 else "ghost" for i in range(len(labels))]
    r = dialog(app, "Kết nối tài khoản YouTube", text, labels, kinds)
    act = acts[r] if r is not None else None
    if act is None:
        return
    src = None
    if act == "token":
        src = filedialog.askopenfilename(title="Chọn file token (.json)",
                                         filetypes=JSON_FILTER)
        if not src:
            return
    nm = unique_token_name(name_hint)
    if on_status:
        on_status("Đang mở trình duyệt… hãy đăng nhập và cho phép quyền (tối đa 5 phút)." if act != "token"
                  else "Đang nhập token…", T["muted"])

    def work():
        try:
            if act == "token":
                rel = core.import_token(src, nm)
            else:
                rel = core.authorize_youtube(None, nm)
            app.post(lambda: on_done(rel))
        except Exception as e:
            msg = str(e)[:200]
            if on_status:
                app.post(lambda: on_status(f"✗ Không kết nối được: {msg}", RED))
    threading.Thread(target=work, daemon=True).start()


def new_group_dialog(app):
    """Hộp thoại tạo nhóm: tên, TikTok, chế độ (quay file / YouTube / cả hai) + thư mục lưu + tài khoản YouTube.
    Trả dict các trường hoặc None nếu huỷ."""
    top = tk.Toplevel(app.root)
    top.withdraw()
    top.title("Thêm nhóm")
    top.configure(bg=T["bg"])
    top.transient(app.root)
    top.resizable(False, False)
    res = [None]
    body = tk.Frame(top, bg=T["card"], highlightthickness=1, highlightbackground=T["border"])
    body.pack(fill="both", expand=True, padx=12, pady=12)
    mk_label(body, "Thêm nhóm mới", T["card"], font=FONT_H2).pack(anchor="w", padx=20, pady=(16, 2))
    mk_label(body, "Mỗi nhóm = 1 tài khoản TikTok. Chọn xem nhóm sẽ làm gì với buổi live.", T["card"], T["muted"],
             FONT_S).pack(anchor="w", padx=20, pady=(0, 10))
    v_name, v_user = tk.StringVar(), tk.StringVar()
    for label, var, ph in (("Tên nhóm", v_name, ""), ("TikTok username", v_user, "ví dụ new.world.019 (dán cả link cũng được)")):
        mk_label(body, label, T["card"], font=FONT_B).pack(anchor="w", padx=20)
        e = mk_entry(body, var)
        e.pack(fill="x", padx=20, pady=(2, 2 if ph else 10), ipady=5)
        if ph:
            mk_label(body, ph, T["card"], T["muted"], FONT_S).pack(anchor="w", padx=20, pady=(0, 10))
    mk_label(body, "Chế độ", T["card"], font=FONT_B).pack(anchor="w", padx=20, pady=(0, 4))
    picker = ModePicker(body)
    picker.pack(fill="x", padx=20)
    rec_box = tk.Frame(body, bg=T["card"])
    mk_label(rec_box, "Thư mục lưu video", T["card"], font=FONT_B).pack(anchor="w")
    rec_dir = PathEdit(rec_box, "dir", None, False, True, None)
    rec_dir.pack(fill="x", pady=(2, 2))
    mk_label(rec_box, "Để trống = thư mục recordings\\<tên nhóm> cạnh file exe.", T["card"], T["muted"], FONT_S).pack(anchor="w")
    yt_box = tk.Frame(body, bg=T["card"])
    mk_label(yt_box, "Tài khoản YouTube", T["card"], font=FONT_B).pack(anchor="w")
    tok = {"rel": ""}
    row = tk.Frame(yt_box, bg=T["card"])
    row.pack(fill="x", pady=(2, 0))
    tok_lb = mk_label(row, "Chưa kết nối (có thể làm sau trong tab Nhóm).", T["card"], T["muted"], FONT_S, anchor="w",
                      justify="left", wraplength=300)

    def status(t, c):
        if top.winfo_exists():
            tok_lb.configure(text=t, fg=c)

    def done(rel):
        tok["rel"] = rel
        status(f"✓ Đã kết nối: {rel}", GREEN)

    Btn(row, "Kết nối…", lambda: choose_account(app, v_name.get().strip() or "youtube", done, status), "tonal",
        small=True).pack(side="left")
    tok_lb.pack(side="left", padx=10)

    def on_mode():
        m = picker.get()
        rec_box.pack_forget()
        yt_box.pack_forget()
        if m in ("record", "both"):
            rec_box.pack(fill="x", padx=20, pady=(10, 0), before=err)
        if m in ("youtube", "both"):
            yt_box.pack(fill="x", padx=20, pady=(10, 0), before=err)
        top.update_idletasks()
    picker.cb = on_mode
    err = mk_label(body, "", T["card"], RED, FONT_S, anchor="w", justify="left", wraplength=420)
    err.pack(anchor="w", padx=20, pady=(10, 0))
    btns = tk.Frame(body, bg=T["card"])
    btns.pack(anchor="e", padx=20, pady=(8, 16))

    def ok():
        name, user = v_name.get().strip(), core.parse_username(v_user.get())
        if not name:
            err.configure(text="Tên nhóm không được trống.")
            return
        if any(g["name"].lower() == name.lower() for g in app.cfg["groups"]):
            err.configure(text=f"Đã có nhóm tên “{name}”.")
            return
        if not user:
            err.configure(text="TikTok username không được trống.")
            return
        m = picker.get()
        rd = rec_dir.var.get().strip() if m != "youtube" else ""
        if rd and (core.has_cmd_unsafe(rd) or any(ch in rd for ch in "|[]'")):
            err.configure(text="Đường dẫn thư mục có ký tự không hợp lệ (& | < > ^ % \" [ ] ').")
            return
        res[0] = {"name": name, "tiktok_username": user, "mode": m, "record_dir": rd,
                  "token_file": tok["rel"] if m != "record" else ""}
        top.destroy()

    Btn(btns, "Huỷ", top.destroy).pack(side="left")
    Btn(btns, "Tạo nhóm", ok, "primary").pack(side="left", padx=(8, 0))
    on_mode()
    top.bind("<Escape>", lambda e: top.destroy())
    top.update_idletasks()
    w, h = top.winfo_reqwidth(), top.winfo_reqheight()
    r = app.root
    top.geometry(f"+{r.winfo_rootx() + max(0, (r.winfo_width() - w) // 2)}+{r.winfo_rooty() + max(0, (r.winfo_height() - h) // 4)}")
    top.deiconify()
    set_titlebar(top, T["dark"])
    top.grab_set()
    top.focus_set()
    top.wait_window()
    return res[0]


class GroupsPage(tk.Frame):
    def __init__(self, parent, app):
        super().__init__(parent, bg=T["bg"])
        self.app, self.sel, self.rows = app, None, {}

        # --- danh sách bên trái ---
        left = tk.Frame(self, bg=T["card"], width=260, highlightthickness=1, highlightbackground=T["border"])
        left.pack(side="left", fill="y", padx=(0, 16))
        left.pack_propagate(False)
        mk_label(left, "Danh sách nhóm", T["card"], font=FONT_H2).pack(anchor="w", padx=16, pady=(16, 8))
        bottom = tk.Frame(left, bg=T["card"])
        bottom.pack(side="bottom", fill="x", padx=12, pady=12)
        Btn(bottom, "＋  Thêm nhóm", self.add_group, "primary").pack(fill="x")
        Btn(bottom, "⇕  Mở / thu gọn các mục", self.toggle_all, "tonal", small=True).pack(fill="x", pady=(8, 0))
        r2 = tk.Frame(bottom, bg=T["card"])
        r2.pack(fill="x", pady=(8, 0))
        Btn(r2, "Nhân bản", self.dup_group, small=True).pack(side="left", fill="x", expand=True, padx=(0, 4))
        Btn(r2, "Xoá", self.del_group, "danger", small=True).pack(side="left", fill="x", expand=True, padx=(4, 0))
        r3 = tk.Frame(bottom, bg=T["card"])
        r3.pack(fill="x", pady=(8, 0))
        Btn(r3, "▲ Lên", lambda: self.move_cur(-1), small=True).pack(side="left", fill="x", expand=True, padx=(0, 4))
        Btn(r3, "▼ Xuống", lambda: self.move_cur(1), small=True).pack(side="left", fill="x", expand=True, padx=(4, 0))
        self.list = Scroll(left, T["card"])
        self.list.pack(fill="both", expand=True, padx=(8, 0))

        # --- form bên phải ---
        right = tk.Frame(self, bg=T["bg"])
        right.pack(side="left", fill="both", expand=True)
        top = tk.Frame(right, bg=T["bg"])
        top.pack(fill="x", pady=(0, 14))
        self.title = mk_label(top, "Chỉnh sửa nhóm", font=FONT_T)
        self.title.pack(side="left")
        Btn(top, "Lưu", self.save, "primary", small=True).pack(side="right")
        Btn(top, "Hoàn tác", self.revert, small=True).pack(side="right", padx=(0, 6))
        Btn(top, "↻ Kill & áp dụng", self.restart_cur, "warn", small=True).pack(side="right", padx=(0, 6))
        self.toast = mk_label(top, "", font=FONT_B)
        self.toast.pack(side="right", padx=12)

        self.area = None
        self.scroll = Scroll(right, on_width=lambda w: self.area and self.area.layout(w))
        self.scroll.pack(fill="both", expand=True)
        self.area = CardArea(self.scroll.inner)
        self.form = Form(self.area)
        self.tg_rows = []
        for n, (title, fields) in enumerate(GROUP_FORM):
            self.form.section(title, fields, open_=n < 2)
            if title.startswith("Kênh YouTube"):
                self._targets_section()
        self._extras()
        self._cmd_preview_setup()
        self.form.w["mode"].cb = self.apply_mode
        self.refresh_list()

    def apply_mode(self):
        """Ẩn các mục không liên quan tới chế độ đang chọn (chỉ quay file thì ẩn hết phần YouTube, và ngược lại)."""
        m = self.form.w["mode"].get()
        hide = []
        if m == "record":
            hide += [self.form.by_title[t] for t in YT_ONLY_SECTIONS] + [self.sec_extra]
        if m == "youtube":
            hide.append(self.form.by_title["Quay video lưu vào ổ cứng"])
        self.area.set_hidden(hide)

    # ---- phiên live thêm ----
    def _targets_section(self):
        sec = Section(self.area.holder, "Phiên live thêm (nhiều kênh / nhiều stream key)", False)
        self.tg_box = tk.Frame(sec, bg=T["card"])
        sec.row("Các phiên thêm", self.tg_box,
                "Mỗi phiên thêm = 1 broadcast nữa, vẫn dùng CHUNG 1 luồng streamlink (1 streamlink + 1 ffmpeg đẩy ra nhiều nơi). "
                "Mỗi phiên có cài đặt YouTube riêng theo token: tiêu đề, mô tả, danh mục, công khai, thumbnail, playlist… Ô trống / “Theo nhóm” = dùng của nhóm. "
                "Để trống token = live thêm 1 phiên trong cùng kênh chính (phải đặt tên stream key khác). "
                "Đổi xong cần “Kill & áp dụng” nếu nhóm đang chạy.")
        holder = tk.Frame(sec, bg=T["card"])
        Btn(holder, "＋  Thêm phiên live", self.add_target_row).pack(side="left")
        sec.row("", holder)
        sec.finish()
        self.area.add(sec)
        self.sec_extra = sec

    def _add_row(self, data):
        r = TargetRow(self.tg_box, self, data)
        r.pack(fill="x", pady=(0, 8))
        self.tg_rows.append(r)
        self._renumber()

    def _renumber(self):
        for i, r in enumerate(self.tg_rows):
            r.title_lb.configure(text=f"Phiên {i + 2}")

    def add_target_row(self):
        self._add_row({})

    def remove_target_row(self, r):
        r.destroy()
        self.tg_rows.remove(r)
        self._renumber()

    def set_targets(self, lst):
        for r in self.tg_rows:
            r.destroy()
        self.tg_rows = []
        for t in lst or []:
            self._add_row(t)

    def get_targets(self):
        return norm_targets([r.get() for r in self.tg_rows])

    def _extras(self):
        f = self.form
        f.w["token_file"].add_button("Kiểm tra", self.check_token)
        f.w["token_file"].add_button("Thêm tài khoản…", self.add_account)
        self.tok_lbl = mk_label(f.secs["token_file"], "", T["card"], T["muted"], FONT_S, anchor="w", justify="left", wraplength=360)
        f.secs["token_file"].row("", self.tok_lbl)
        f.secs["token_file"].hints.append(self.tok_lbl)
        self.prev_lbl = mk_label(f.secs["title_template"], "", T["card"], T["accent"], FONT_B, anchor="w", justify="left", wraplength=360)
        f.secs["title_template"].row("Xem trước", self.prev_lbl)
        f.secs["title_template"].hints.append(self.prev_lbl)
        for k in ("title_template", "name", "tiktok_username"):
            f.on_text(k, self.update_preview)
        holder = tk.Frame(f.secs["tiktok_username"], bg=T["card"])
        Btn(holder, "Kiểm tra TikTok có đang live không", self.check_tiktok).pack(side="left")
        self.tt_lbl = mk_label(holder, "", T["card"], T["muted"], FONT_S)
        self.tt_lbl.pack(side="left", padx=10)
        f.secs["tiktok_username"].row("", holder)

    def _cmd_preview_setup(self):
        f = self.form
        sec = f.secs["ffmpeg_cmd"]
        self.cmd_lbl = tk.Label(sec, text="", bg=T["input"], fg=T["text"], font=("Consolas", 9), anchor="nw",
                                justify="left", wraplength=420, padx=10, pady=8, cursor="arrow")
        holder = tk.Frame(sec, bg=T["card"])
        Btn(holder, "Lấy lệnh chung làm mẫu", self.fill_from_global).pack(side="left")
        Btn(holder, "Xoá (dùng lệnh chung)", self.clear_cmds).pack(side="left", padx=(8, 0))
        sec.row("", holder)
        sec.row("Lệnh sẽ chạy", self.cmd_lbl)
        sec.hints.append(self.cmd_lbl)
        f.on_text("live_plugin_dir", self.update_cmd_preview)
        for key in ("streamlink_cmd", "ffmpeg_cmd", "quality", "tiktok_username"):
            w = f.w[key]
            if isinstance(w, tk.StringVar):
                w.trace_add("write", lambda *_: self.update_cmd_preview())
            elif isinstance(w, tk.Text):
                w.bind("<KeyRelease>", lambda e: self.update_cmd_preview(), add="+")
            elif isinstance(w, Combo):
                w.bind("<<ComboboxSelected>>", lambda e, w=w: (w.selection_clear(), self.update_cmd_preview()))
                w.bind("<KeyRelease>", lambda e: self.update_cmd_preview(), add="+")

    def fill_from_global(self):
        S = self.app.cfg["settings"]
        self.form.acc["streamlink_cmd"][1](S.get("streamlink_cmd") or core.DEFAULT_SL)
        self.form.acc["ffmpeg_cmd"][1](S.get("ffmpeg_cmd") or core.DEFAULT_FF)
        self.update_cmd_preview()

    def clear_cmds(self):
        self.form.acc["streamlink_cmd"][1]("")
        self.form.acc["ffmpeg_cmd"][1]("")
        self.update_cmd_preview()

    def update_cmd_preview(self):
        d = norm_group(self.form.get_all())
        S = self.app.cfg["settings"]
        d["tiktok_username"] = core.parse_username(d["tiktok_username"]) or "username"
        if d["quality"] in ("", "default"):
            d["quality"] = S["default_quality"]
        try:
            txt = core.build_stream_command(d, S, "STREAM_KEY")
        except Exception as e:
            txt = f"(lệnh không hợp lệ: {e})"
        self.cmd_lbl.configure(text=txt)

    # ---- danh sách ----
    def refresh_list(self):
        for w in self.list.inner.winfo_children():
            w.destroy()
        self.rows = {}
        groups = core.ordered_groups(self.app.cfg)
        n_on = sum(1 for g in groups if g.get("enabled", True))
        for i, g in enumerate(groups):
            if n_on < len(groups) and i in (0, n_on):
                head = f"ĐANG BẬT  •  {n_on}" if i == 0 and n_on else f"ĐÃ TẮT  •  {len(groups) - n_on}"
                mk_label(self.list.inner, head, bg=T["card"], fg=T["muted"], font=FONT_S).pack(
                    anchor="w", padx=12, pady=(8 if i else 2, 2))
            dot = "●" if g.get("enabled", True) else "○"
            lb = tk.Label(self.list.inner, text=f"{dot}   {g['name'] or '(chưa đặt tên)'}", font=FONT, anchor="w",
                          padx=12, pady=8, cursor="hand2", bg=T["card"], fg=T["text"])
            lb.pack(fill="x", pady=1, padx=(0, 8))
            gid = g["id"]
            lb.bind("<Button-1>", lambda e, gid=gid: self.select(gid))
            lb.bind("<Enter>", lambda e, gid=gid: self._row_color(gid, True))
            lb.bind("<Leave>", lambda e, gid=gid: self._row_color(gid, False))
            self.rows[gid] = lb
            self._row_color(gid, False)
        if self.sel is None and groups:
            self.select(groups[0]["id"])

    def _row_color(self, gid, hover):
        lb = self.rows.get(gid)
        if not lb:
            return
        if gid == self.sel:
            lb.configure(bg=T["soft"], fg=T["accent"])
        else:
            lb.configure(bg=T["hover"] if hover else T["card"], fg=T["text"])

    def cur(self):
        return next((g for g in self.app.cfg["groups"] if g["id"] == self.sel), None)

    def toggle_all(self):
        secs = [w for w in self.area.holder.winfo_children() if isinstance(w, Section)]
        want = not all(x.opened for x in secs)
        for x in secs:
            x.toggle(want)

    def dirty(self):
        g = self.cur()
        return bool(g) and (norm_group(self.form.get_all()) != norm_group(g)
                            or self.get_targets() != norm_targets(g.get("extra_targets")))

    def select(self, gid):
        if gid != self.sel and self.dirty():
            r = ask3(self.app, "Chưa lưu", "Nhóm hiện tại có thay đổi chưa lưu.", "Lưu rồi chuyển", "Bỏ thay đổi")
            if r is None:
                return
            if r and not self.save():
                return
        old, self.sel = self.sel, gid
        self.revert()
        for k in (old, gid):
            self._row_color(k, False)

    def revert(self):
        g = self.cur()
        if not g:
            return
        self.form.set_all(norm_group(g))
        self.apply_mode()
        self.set_targets(norm_targets(g.get("extra_targets")))
        self.title.configure(text=(g["name"] or "Nhóm mới"))
        self.tok_lbl.configure(text="")
        self.tt_lbl.configure(text="")
        self.update_preview()
        self.update_cmd_preview()

    def update_preview(self):
        d = self.form.get_all()
        S = self.app.cfg["settings"]
        try:
            t = core.render_template(d["title_template"], d["name"], core.parse_username(d["tiktok_username"]), S["date_format"])
        except Exception:
            t = "(mẫu không hợp lệ)"
        self.prev_lbl.configure(text=f"{t[:100]}    ({len(t)}/100 ký tự)")

    def flash(self, msg, color=GREEN):
        flash(self.toast, msg, color)

    def restart_cur(self):
        g = self.cur()
        if not g:
            return
        if not self.app.engine.is_running(g["id"]):
            self.flash("Nhóm này chưa chạy — bấm Chạy ở Bảng điều khiển", AMBER)
            return
        if self.dirty() and not self.save():
            return
        self.app.restart_group(g["id"], confirm=False)
        self.flash("Đang kill stream và chạy lại để áp dụng…", AMBER)

    # ---- thao tác ----
    def save(self):
        g = self.cur()
        if not g:
            return False
        d = norm_group(self.form.get_all())
        d["tiktok_username"] = core.parse_username(d["tiktok_username"])
        errs = []
        if not d["name"]:
            errs.append("Tên nhóm không được trống.")
        if not d["tiktok_username"]:
            errs.append("TikTok username không được trống.")
        yt = d["mode"] != "record"
        if yt and not d["token_file"]:
            errs.append("Chưa kết nối tài khoản YouTube (bấm “Thêm tài khoản…” hoặc chọn file token).")
        if d["ffmpeg_cmd"] and "{key}" not in d["ffmpeg_cmd"]:
            errs.append("Lệnh ffmpeg phải có {key} (stream key).")
        if "|" in d["streamlink_cmd"] or "|" in d["ffmpeg_cmd"]:
            errs.append("Không gõ dấu | — app tự nối lệnh streamlink với lệnh ffmpeg.")
        if d["live_plugin_dir"] and (core.has_cmd_unsafe(d["live_plugin_dir"])
                                     or not os.path.isdir(core.resolve_path(d["live_plugin_dir"]))):
            errs.append(f"Thư mục plugin LIVE riêng không tồn tại hoặc có ký tự & | < > ^ % \" : {d['live_plugin_dir']}")
        errs.extend(core.validate_group_times(d))
        for o in self.app.cfg["groups"]:
            if o is g:
                continue
            if d["name"] and o["name"].lower() == d["name"].lower():
                errs.append(f"Tên nhóm trùng với “{o['name']}”.")
        targets = self.get_targets() if yt else []
        main_stream = d["stream_name"] or d["name"]
        seen = {(os.path.normcase(os.path.abspath(core.resolve_path(d["token_file"]))) if d["token_file"] else "",
                 main_stream.lower()): 1}
        for i, t in enumerate(targets, start=2):
            tok = t["token_file"] or d["token_file"]
            sn = t["stream_name"] or d["name"]
            if not t["token_file"] and not t["stream_name"]:
                errs.append(f"Phiên {i}: cần chọn token kênh khác hoặc đặt tên stream key khác.")
                continue
            if "|" in t["token_file"] or "|" in t["stream_name"]:
                errs.append(f"Phiên {i}: không dùng dấu | trong token / tên stream key.")
            k = (os.path.normcase(os.path.abspath(core.resolve_path(tok))) if tok else "", sn.lower())
            if k in seen:
                errs.append(f"Phiên {i} trùng một phiên khác (cùng token và cùng tên stream key “{sn}”).")
            seen[k] = 1
        if errs:
            warn(self.app, "Không lưu được", "\n".join(errs))
            return False
        key_changed = (any(g.get(k) != d[k] for k in ("name", "tiktok_username", "cookies_file", "token_file", "stream_name",
                                                    "streamlink_cmd", "ffmpeg_cmd", "live_plugin_dir", "rollover_on",
                                                    "mode", "record_dir", "record_format", "record_segment"))
                       or norm_targets(g.get("extra_targets")) != targets)
        g.update(d)
        g["extra_targets"] = targets
        core.save_config(self.app.cfg)
        self.app.on_groups_changed()
        self.revert()
        if self.app.engine.is_running(g["id"]) and key_changed:
            self.flash("✓ Đã lưu — bấm “Kill & áp dụng” để nhóm đang chạy dùng cấu hình mới", AMBER)
        else:
            self.flash("✓ Đã lưu")
        return True

    def add_group(self):
        if self.dirty() and not self.save():
            return
        info = new_group_dialog(self.app)
        if not info:
            return
        g = core.make_group(title_template="《{date}》 {name}", quality="default", **info)
        self.app.cfg["groups"].append(g)
        core.save_config(self.app.cfg)
        self.sel = g["id"]
        self.app.on_groups_changed()
        self.revert()
        self.flash("✓ Đã thêm nhóm — chỉnh thêm nếu cần rồi bấm Chạy ở Bảng điều khiển", GREEN)

    def move_cur(self, delta):
        """Dời nhóm đang chọn lên/xuống trong danh sách (chỉ trong phần đang bật hoặc phần đã tắt)."""
        g = self.cur()
        if not g or not core.move_group(self.app.cfg, g["id"], delta):
            return
        core.save_config(self.app.cfg)
        self.refresh_list()
        self.app.dashboard.rebuild()

    def dup_group(self):
        g = self.cur()
        if not g:
            return
        c = copy.deepcopy(g)
        c["id"], c["name"] = core.new_id(), g["name"] + " (copy)"
        for t in c.get("extra_targets") or []:
            t["id"] = core.new_id()
        self.app.cfg["groups"].append(c)
        core.save_config(self.app.cfg)
        self.sel = c["id"]
        self.app.on_groups_changed()
        self.revert()
        self.flash("Đã nhân bản (giữ nguyên TikTok username) — chỉnh token / tên stream key rồi Lưu", AMBER)

    def del_group(self):
        g = self.cur()
        if not g:
            return
        if self.app.engine.is_running(g["id"]):
            warn(self.app, "Đang chạy", "Hãy dừng nhóm này trước khi xoá.")
            return
        if not ask2(self.app, "Xoá nhóm", f"Xoá nhóm “{g['name']}”?\n(Stream key / playlist trên YouTube không bị xoá)", "Xoá"):
            return
        self.app.cfg["groups"].remove(g)
        core.save_config(self.app.cfg)
        self.sel = None
        self.app.on_groups_changed()

    def add_account(self):
        """Kết nối tài khoản YouTube: đăng nhập Google (client gắn sẵn) / nhập file token."""
        name = (self.form.get_all().get("name") or "").strip() or "youtube"

        def done(rel):
            self.form.w["token_file"].var.set(rel)
            self.check_token()
        choose_account(self.app, name, done, lambda t, c: self.tok_lbl.configure(text=t, fg=c))

    def check_token(self):
        path = self.form.get_all()["token_file"]
        if not path:
            self.tok_lbl.configure(text="Chưa chọn file token.", fg=T["muted"])
            return
        self.tok_lbl.configure(text="Đang kiểm tra…", fg=T["muted"])

        def work():
            try:
                ch = core.test_token(path)
                self.app.post(lambda: self.tok_lbl.configure(text=f"✓ Token hợp lệ — kênh: {ch}", fg=GREEN))
            except Exception as e:
                msg = str(e)[:180]
                self.app.post(lambda: self.tok_lbl.configure(text=f"✗ {msg}", fg=RED))
        threading.Thread(target=work, daemon=True).start()

    def check_tiktok(self):
        user = core.parse_username(self.form.get_all()["tiktok_username"])
        if not user:
            self.tt_lbl.configure(text="Chưa nhập username.", fg=T["muted"])
            return
        self.tt_lbl.configure(text="Đang kiểm tra…", fg=T["muted"])
        def work():
            ok = core.check_tiktok_live(user)
            self.app.post(lambda: self.tt_lbl.configure(
                text="● Đang LIVE" if ok else "○ Chưa live",
                fg=RED if ok else T["muted"]))
        threading.Thread(target=work, daemon=True).start()


# ============================================================
# TRANG 3: CÀI ĐẶT
# ============================================================
SETTINGS_FORM = [
    ("Thư mục & đường dẫn", [
        ("auto_update_check", "Tự kiểm tra cập nhật khi mở app", "switch", None, "Chỉ báo có bản mới, không tự cài. Có nút “Kiểm tra cập nhật” ở Bảng điều khiển."),
        ("auto_update_tools", "Tự tải ffmpeg + streamlink mới nhất", "switch", None, "Mỗi lần mở app (và mỗi 24 giờ) tải ffmpeg + streamlink bản mới nhất vào bin/ và streamlink/ cạnh app. Live đang chạy không bị ngắt."),
        ("thumbnail_dir", "Thư mục thumbnail", "dir", None, "Ảnh đặt theo tên nhóm, ví dụ “Nhóm 1.jpg”. Đường dẫn tương đối tính từ thư mục chứa file exe."),
        ("live_plugin_dir", "Thư mục plugin LIVE", "dir", {"clear": True}, "Không bắt buộc — để trống nếu không dùng plugin (app sẽ không thêm --plugin-dir). Plugin streamlink dùng khi lấy luồng để đẩy lên YouTube."),
        ("streamlink_path", "streamlink", "file", None, "Để nguyên “streamlink” nếu đã có trong PATH hoặc đặt cạnh exe (thư mục streamlink\\\\bin)."),
        ("ffmpeg_path", "ffmpeg", "file", None, "Để nguyên “ffmpeg” nếu đã có trong PATH hoặc đặt cạnh exe (thư mục bin)."),
        ("state_file", "File trạng thái", "file", {"filter": JSON_FILTER, "rel": True},
         "Lưu broadcast/PID đang live để tự nối lại khi mở lại app. Có thể gõ tay tên file mới."),
    ]),
    ("Mặc định cho các nhóm", [
        ("default_privacy_on_create", "Riêng tư khi tạo live", "combo", PRIV_C, None),
        ("default_privacy_on_end", "Riêng tư khi hết live", "combo", PRIV_E, None),
        ("default_quality", "Chất lượng (streamlink)", "combo_edit", QUAL, None),
        ("default_resolution", "Độ phân giải key mới", "combo", RES, None),
        ("default_framerate", "FPS key mới", "combo", FPS, None),
        ("default_category", "Danh mục video", "combo", CAT, None),
        ("default_description", "Mô tả live mặc định", "text", None, "Biến: {date} {time} {name} {user} {hashtag}. Cũng dùng làm mô tả khi tạo playlist mới."),
        ("date_format", "Định dạng ngày {date}", "str", None, "Theo strftime: %d/%m/%Y → 26/11/2026 ; %Y-%m-%d → 2026-11-26"),
    ]),
    ("Thời gian & vòng lặp", [
        ("poll_interval", "Chu kỳ check TikTok (giây)", "int", None, "Khoảng chờ giữa 2 lần dò khi đang offline."),
        ("poll_jitter", "Ngẫu nhiên thêm tối đa (giây)", "int", None, "Cộng ngẫu nhiên 0..N giây để các nhóm không dò cùng lúc."),
        ("stagger_delay", "Giãn cách khởi động nhóm (giây)", "int", None, "Chỉ áp dụng khi bấm “Chạy tất cả”."),
        ("retry_interval", "Giãn cách retry khi stream rớt (giây)", "int", None, None),
        ("retry_count", "Số lần retry khi stream rớt", "int", None, "Hết số lần mà TikTok vẫn offline → end broadcast."),
    ]),
    ("Streaming nâng cao", [
        ("show_cmd", "Hiện cửa sổ CMD khi stream", "switch", None, "Tắt = chạy ngầm hoàn toàn."),
        ("rtmp_url", "RTMP ingest URL", "str", None, "Stream key được tự nối vào cuối."),
        ("max_thumbnail_mb", "Dung lượng thumbnail tối đa (MB)", "str", None, "Ảnh lớn hơn sẽ được nén tự động."),
        ("streamlink_cmd", "Lệnh streamlink (chung)", "text", {"height": 3},
         "Áp dụng cho mọi nhóm, nhóm có thể đặt lệnh riêng. " + VARS_HELP),
        ("ffmpeg_cmd", "Lệnh ffmpeg (chung)", "text", {"height": 4},
         "Phải có {key}. Hai lệnh được tự nối bằng dấu |, đừng gõ dấu | vào."),
    ]),
    ("Watermark logo khi stream", [
        ("watermark_enabled", "Bật watermark", "switch", None,
         "Chèn logo vào video đẩy lên YouTube. Phải mã hoá lại video nên tốn CPU hơn copy."),
        ("watermark_path", "File logo (PNG)", "file", {"filter": IMG_FILTER, "clear": True},
         "Nên là PNG nền trong suốt. Logo được thu nhỏ 1 lần rồi dùng lại, không scale mỗi khung hình."),
        ("watermark_width", "Rộng logo (px)", "int", None, "Video 1440p: 200–260 là vừa mắt."),
        ("watermark_margin", "Cách mép (px)", "int", None, "Khoảng trống từ logo tới mép video."),
        ("watermark_corner", "Góc đặt logo", "combo", WM_CORNERS, None),
        ("watermark_preset", "Preset x264", "combo", WM_PRESETS,
         "ultrafast = nhẹ CPU nhất. veryfast nét hơn nhưng tốn CPU hơn."),
        ("watermark_bitrate", "Bitrate video (kbps)", "int", None,
         "Preset càng nhẹ thì nên để bitrate càng cao để hình đỡ vỡ."),
    ]),
    ("Điều khiển từ xa qua Web (điện thoại)", [
        ("web_enabled", "Bật web điều khiển", "switch", None,
         "Mở trang web ngay trong app để xem trạng thái, chạy/dừng, sửa nhóm, xem nhật ký từ điện thoại. Cần mở cổng trên VPS (hoặc dùng Cloudflare Tunnel / Tailscale)."),
        ("web_host", "Địa chỉ lắng nghe", "combo", WEB_HOSTS,
         "“Mọi địa chỉ” để truy cập từ ngoài. Nếu dùng tunnel (Cloudflare/Tailscale) hãy chọn “Chỉ trên máy này” cho an toàn."),
        ("web_port", "Cổng (port)", "str", None, "Mặc định 8080. Truy cập: http://IP-VPS:cổng"),
        ("web_password", "Mật khẩu web", "str", None,
         "BẮT BUỘC. Để trống mà bật web thì app tự tạo mật khẩu ngẫu nhiên. Ai có mật khẩu là điều khiển được toàn bộ nhóm — đặt dài & khó đoán."),
    ]),
    ("Ứng dụng", [
        ("appearance", "Giao diện", "combo", APPEAR, None),
        ("auto_start", "Tự chạy tất cả khi mở app", "switch", None, "Hợp để đặt app vào Startup của Windows."),
    ]),
]
INT_KEYS = {"poll_interval": 1, "poll_jitter": 0, "stagger_delay": 0, "retry_interval": 1,
            "retry_count": 1, "web_port": 1,
            "watermark_width": 1, "watermark_margin": 0, "watermark_bitrate": 200}


class SettingsPage(tk.Frame):
    def __init__(self, parent, app):
        super().__init__(parent, bg=T["bg"])
        self.app = app
        top = tk.Frame(self, bg=T["bg"])
        top.pack(fill="x", pady=(0, 14))
        mk_label(top, "Cài đặt chung", font=FONT_T).pack(side="left")
        Btn(top, "Lưu cài đặt", self.save, "primary").pack(side="right")
        Btn(top, "Khôi phục mặc định", self.reset).pack(side="right", padx=(0, 8))
        Btn(top, "Mở thư mục app", lambda: os.startfile(core.app_dir()) if core.IS_WIN else None).pack(side="right", padx=(0, 8))
        self.toast = mk_label(top, "", font=FONT_B)
        self.toast.pack(side="right", padx=12)

        self.area = None
        sc = Scroll(self, on_width=lambda w: self.area and self.area.layout(w))
        sc.pack(fill="both", expand=True)
        self.area = CardArea(sc.inner)
        self.form = Form(self.area)
        for n, (title, fields) in enumerate(SETTINGS_FORM):
            self.form.section(title, fields, open_=n < 3)
        self.build_backup()
        self.form.set_all(app.cfg["settings"])
        sec = self.form.secs["ffmpeg_cmd"]
        holder = tk.Frame(sec, bg=T["card"])
        Btn(holder, "Khôi phục lệnh mặc định", self.restore_cmds).pack(side="left")
        sec.row("", holder)
        self.prev = tk.Label(sec, text="", bg=T["input"], fg=T["text"], font=("Consolas", 9), anchor="nw",
                             justify="left", wraplength=420, padx=10, pady=8, cursor="arrow")
        sec.row("Lệnh mẫu sẽ chạy", self.prev)
        sec.hints.append(self.prev)
        for k in ("streamlink_cmd", "ffmpeg_cmd"):
            self.form.w[k].bind("<KeyRelease>", lambda e: self.update_preview(), add="+")
        self.update_preview()

    def build_backup(self):
        """Mục Sao lưu: xuất / nhập nhóm, cài đặt, token, cookies, thumbnail, watermark ra 1 file .zip."""
        sec = self.form.section("Sao lưu và khôi phục", [], open_=False)
        av = ngdep_backup.available()
        self.bk_vars = {}
        box = tk.Frame(sec, bg=T["card"])
        for k, label in ngdep_backup.PARTS.items():
            var = tk.BooleanVar(value=av.get(k, 0) > 0)
            self.bk_vars[k] = var
            tk.Checkbutton(box, text=f"{label}  ({av.get(k, 0)} file)", variable=var, bg=T["card"], fg=T["text"],
                           activebackground=T["card"], selectcolor=T["card"], font=FONT_B, anchor="w").pack(fill="x")
        sec.row("Chọn phần", box, "File sao lưu chứa token YouTube và mật khẩu web, đừng gửi cho ai.")
        holder = tk.Frame(sec, bg=T["card"])
        Btn(holder, "Xuất ra file .zip", self.bk_export, "primary", small=True).pack(side="left")
        Btn(holder, "Nhập từ file .zip", self.bk_import, small=True).pack(side="left", padx=8)
        sec.row("", holder, "Nhập xong app tự khởi động lại, dữ liệu cũ được lưu vào thư mục backups.")

    def bk_parts(self):
        return [k for k, v in self.bk_vars.items() if v.get()]

    def bk_export(self):
        ps = self.bk_parts()
        if not ps:
            return self.flash("Chọn ít nhất 1 phần", AMBER)
        path = filedialog.asksaveasfilename(title="Lưu file sao lưu", defaultextension=".zip",
                                            initialfile="nekorecord-backup-" + time.strftime("%Y%m%d-%H%M%S") + ".zip",
                                            filetypes=[("Zip", "*.zip")])
        if not path:
            return
        try:
            done = ngdep_backup.export_zip(path, ps)
        except Exception as e:
            return dialog(self.app, "Xuất lỗi", str(e)[:200], ["Đóng"])
        self.flash("Đã xuất " + ", ".join(ngdep_backup.PARTS[p] for p in done))

    def bk_import(self):
        ps = self.bk_parts()
        if not ps:
            return self.flash("Chọn ít nhất 1 phần", AMBER)
        path = filedialog.askopenfilename(title="Chọn file sao lưu", filetypes=[("Zip", "*.zip")])
        if not path:
            return
        try:
            info = ngdep_backup.inspect(path)
        except ValueError as e:
            return dialog(self.app, "Không nhập được", str(e), ["Đóng"])
        have = [p for p in ps if p in info["parts"]]
        if not have:
            return dialog(self.app, "Không nhập được", "File này không có phần nào bạn đã chọn.", ["Đóng"])
        if not ask2(self.app, "Nhập file sao lưu?",
                    f"File tạo lúc {info.get('created')} (bản {info.get('version')}).\n\nGhi đè: "
                    + ", ".join(ngdep_backup.PARTS[p] for p in have)
                    + ".\nDữ liệu hiện tại được tự lưu vào thư mục backups trước.\nNhập xong app sẽ khởi động lại.", "Nhập", "Huỷ"):
            return
        try:
            ngdep_backup.import_zip(path, have)
        except Exception as e:
            return dialog(self.app, "Nhập lỗi", str(e)[:200], ["Đóng"])
        self.app.restart_app()

    def restore_cmds(self):
        self.form.acc["streamlink_cmd"][1](core.DEFAULT_SL)
        self.form.acc["ffmpeg_cmd"][1](core.DEFAULT_FF)
        self.update_preview()

    def update_preview(self):
        S = dict(self.app.cfg["settings"])
        try:
            S.update(self.form.get_all())
            g = core.make_group(name="NHOM MAU", tiktok_username="username", quality=S.get("default_quality", "best"))
            txt = core.build_stream_command(g, S, "STREAM_KEY")
        except Exception as e:
            txt = f"(lệnh không hợp lệ: {e})"
        self.prev.configure(text=txt)

    def flash(self, msg, color=GREEN):
        flash(self.toast, msg, color)

    def reset(self):
        if ask2(self.app, "Khôi phục", "Đưa toàn bộ ô nhập về giá trị mặc định?\n(Chưa lưu cho tới khi bạn bấm Lưu)", "Khôi phục"):
            self.form.set_all(core.DEFAULT_SETTINGS)

    def save(self):
        d = self.form.get_all()
        for k, mn in INT_KEYS.items():
            try:
                v = int(str(d[k]).strip())
                if v < mn:
                    raise ValueError
                d[k] = v
            except Exception:
                warn(self.app, "Giá trị không hợp lệ", f"“{k}” phải là số nguyên ≥ {mn}.")
                return
        try:
            d["max_thumbnail_mb"] = float(str(d["max_thumbnail_mb"]).replace(",", "."))
        except Exception:
            warn(self.app, "Giá trị không hợp lệ", "Dung lượng thumbnail phải là số.")
            return
        for k in ("streamlink_path", "ffmpeg_path", "rtmp_url", "date_format"):
            if not d[k]:
                warn(self.app, "Thiếu giá trị", f"Mục “{k}” không được để trống.")
                return
        d["streamlink_cmd"] = d["streamlink_cmd"] or core.DEFAULT_SL
        d["ffmpeg_cmd"] = d["ffmpeg_cmd"] or core.DEFAULT_FF
        if "{key}" not in d["ffmpeg_cmd"]:
            warn(self.app, "Lệnh không hợp lệ", "Lệnh ffmpeg phải có {key} (stream key).")
            return
        if "|" in d["streamlink_cmd"] or "|" in d["ffmpeg_cmd"]:
            warn(self.app, "Lệnh không hợp lệ", "Không gõ dấu | — app tự nối lệnh streamlink với lệnh ffmpeg.")
            return
        if d["web_port"] > 65535:
            warn(self.app, "Giá trị không hợp lệ", "Cổng web phải từ 1 đến 65535.")
            return
        d["web_password"] = str(d.get("web_password") or "").strip()
        gen = False
        if d.get("web_enabled") and not d["web_password"]:
            d["web_password"] = secrets.token_urlsafe(9)
            self.form.acc["web_password"][1](d["web_password"])
            gen = True
        self.app.cfg["settings"].update(d)
        core.save_config(self.app.cfg)
        self.app.groups.update_preview()
        self.app.groups.update_cmd_preview()
        web_msg = self.app.web_apply()
        msg = "✓ Đã lưu — áp dụng ngay cho các vòng lặp tiếp theo"
        if d.get("web_enabled"):
            msg = ("✓ Đã lưu — web đang chạy ở cổng %s" % d["web_port"]) if web_msg == "on" else ("⚠ Đã lưu, nhưng web chưa bật: " + web_msg)
            if gen and web_msg == "on":
                msg += f" — mật khẩu mới: {d['web_password']}"
        elif web_msg == "off":
            pass
        if not self.app.reapply_theme(msg):
            self.flash(msg)


# ============================================================
# TRANG 4: NHẬT KÝ
# ============================================================
LEVEL_COLOR = {"error": RED, "warn": AMBER, "ok": GREEN}


class LogPage(tk.Frame):
    MAX = 4000

    def __init__(self, parent, app):
        super().__init__(parent, bg=T["bg"])
        self.app, self.lines = app, 0
        top = tk.Frame(self, bg=T["bg"])
        top.pack(fill="x", pady=(0, 14))
        mk_label(top, "Nhật ký", font=FONT_T).pack(side="left")
        Btn(top, "Mở ngdep.log", lambda: os.startfile(core.LOG_FILE) if core.IS_WIN and os.path.isfile(core.LOG_FILE) else None).pack(side="right")
        Btn(top, "Lưu ra file", self.export).pack(side="right", padx=(0, 8))
        Btn(top, "Xoá", self.clear).pack(side="right", padx=(0, 8))
        self.auto = Toggle(top, T["bg"])
        self.auto.set(True)
        self.auto.pack(side="right", padx=(8, 14))
        mk_label(top, "Tự cuộn", fg=T["muted"]).pack(side="right")
        self.filter = Combo(top, [("Tất cả", "Tất cả")])
        self.filter.set("Tất cả")
        self.filter.configure(width=24)
        self.filter.bind("<<ComboboxSelected>>", lambda e: (self.filter.selection_clear(), self.render()))
        self.filter.pack(side="right", padx=(0, 16), ipady=3)

        wrap = tk.Frame(self, bg=T["bg"])
        wrap.pack(fill="both", expand=True)
        self.box = tk.Text(wrap, font=("Consolas", 9), wrap="none", bg=T["card"], fg=T["text"], bd=0,
                           highlightthickness=1, highlightbackground=T["border"], padx=12, pady=10,
                           insertwidth=0, selectbackground=T["accent"], selectforeground="#ffffff",
                           state="disabled", cursor="arrow")
        sy = ttk.Scrollbar(wrap, orient="vertical", command=self.box.yview, style="D.Vertical.TScrollbar")
        sx = ttk.Scrollbar(wrap, orient="horizontal", command=self.box.xview, style="D.Horizontal.TScrollbar")
        self.box.configure(yscrollcommand=sy.set, xscrollcommand=sx.set)
        sy.pack(side="right", fill="y")
        sx.pack(side="bottom", fill="x")
        self.box.pack(fill="both", expand=True)
        self.box.tag_configure("ts", foreground=T["muted"])
        self.box.tag_configure("tag", foreground=T["accent"])
        self.box.tag_configure("normal", foreground=T["text"])
        for k, c in LEVEL_COLOR.items():
            self.box.tag_configure(k, foreground=c)
        self.refresh_filter()
        self.render()

    def refresh_filter(self):
        cur = self.filter.get()
        names = ["Tất cả"] + [g["name"] for g in self.app.cfg["groups"]]
        self.filter.items = [(n, n) for n in names]
        self.filter.configure(values=names)
        self.filter.set(cur if cur in names else "Tất cả")

    def _match(self, e):
        f = self.filter.get()
        return f == "Tất cả" or e[1] == f

    def _put(self, e):
        ts, tag, msg, lvl = e
        self.box.insert("end", f"[{ts}] ", "ts", f"[{tag}] ", "tag", msg + "\n", lvl if lvl in LEVEL_COLOR else "normal")
        self.lines += 1

    def append_many(self, items):
        self.box.configure(state="normal")
        for e in items:
            self.app.log_entries.append(e)
            if self._match(e):
                self._put(e)
        if self.lines > self.MAX:
            self.box.delete("1.0", "501.0")
            self.lines -= 500
        self.box.configure(state="disabled")
        if len(self.app.log_entries) > self.MAX:
            del self.app.log_entries[:500]
        if self.auto.get():
            self.box.see("end")

    def render(self):
        self.box.configure(state="normal")
        self.box.delete("1.0", "end")
        self.lines = 0
        for e in self.app.log_entries[-self.MAX:]:
            if self._match(e):
                self._put(e)
        self.box.configure(state="disabled")
        self.box.see("end")

    def clear(self):
        self.app.log_entries.clear()
        self.render()

    def export(self):
        p = filedialog.asksaveasfilename(title="Lưu nhật ký", initialfile="nhat-ky.txt",
                                         defaultextension=".txt", filetypes=[("Text", "*.txt")])
        if p:
            with open(p, "w", encoding="utf-8") as f:
                f.writelines(f"[{e[0]}] [{e[1]}] {e[2]}\n" for e in self.app.log_entries if self._match(e))



# ============================================================
# TRANG 5: LOG STREAM (streamlink + ffmpeg của từng nhóm)
# ============================================================
class ProcLogPage(tk.Frame):
    MAX = core.PROC_LOG_MAX
    VIEWS = [("Cả hai (chia đôi)", "both"), ("Chỉ streamlink", "streamlink"), ("Chỉ ffmpeg", "ffmpeg")]
    TITLES = {"streamlink": "streamlink", "ffmpeg": "ffmpeg"}

    def __init__(self, parent, app):
        super().__init__(parent, bg=T["bg"])
        self.app = app
        self.seq = {k: 0 for k in core.PROC_KINDS}
        self.lines = {k: 0 for k in core.PROC_KINDS}
        self.boxes, self.panes = {}, {}
        self._info = None

        top = tk.Frame(self, bg=T["bg"])
        top.pack(fill="x", pady=(0, 10))
        mk_label(top, "Log stream", font=FONT_T).pack(side="left")
        Btn(top, "Lưu ra file", self.export).pack(side="right")
        Btn(top, "Xoá khung", self.clear).pack(side="right", padx=(0, 8))
        self.auto = Toggle(top, T["bg"])
        self.auto.set(True)
        self.auto.pack(side="right", padx=(8, 14))
        mk_label(top, "Tự cuộn", fg=T["muted"]).pack(side="right")

        bar = tk.Frame(self, bg=T["bg"])
        bar.pack(fill="x", pady=(0, 6))
        mk_label(bar, "Nhóm", fg=T["muted"]).pack(side="left")
        self.cb_group = Combo(bar, [("(chưa có nhóm)", "")])
        self.cb_group.configure(width=28)
        self.cb_group.pack(side="left", padx=(8, 18), ipady=3)
        self.cb_group.bind("<<ComboboxSelected>>", lambda e: self.select(self.cb_group.value()), add="+")
        mk_label(bar, "Hiển thị", fg=T["muted"]).pack(side="left")
        self.cb_view = Combo(bar, self.VIEWS)
        self.cb_view.configure(width=18)
        self.cb_view.setv("both")
        self.cb_view.pack(side="left", padx=(8, 0), ipady=3)
        self.cb_view.bind("<<ComboboxSelected>>", lambda e: self.layout_panes(), add="+")
        self.state_lb = mk_label(bar, "", font=FONT_B)
        self.state_lb.pack(side="right")

        self.info = mk_label(self, "", fg=T["muted"], font=FONT_S, anchor="w", justify="left")
        self.info.pack(fill="x", pady=(0, 8))
        self.info.bind("<Configure>", lambda e: self.info.configure(wraplength=max(300, e.width - 8)))

        self.holder = tk.Frame(self, bg=T["bg"])
        self.holder.pack(fill="both", expand=True)
        for k in core.PROC_KINDS:
            self._make_pane(k)
        self.layout_panes()
        self.refresh_groups()

    # ---- dựng khung ----
    def _make_pane(self, kind):
        pane = tk.Frame(self.holder, bg=T["bg"])
        head = tk.Frame(pane, bg=T["bg"])
        head.pack(fill="x", pady=(0, 4))
        tk.Frame(head, bg=T["accent"], width=4, height=14).pack(side="left")
        mk_label(head, self.TITLES[kind], font=FONT_B).pack(side="left", padx=(8, 0))
        cnt = mk_label(head, "", fg=T["muted"], font=FONT_S)
        cnt.pack(side="left", padx=(10, 0))
        wrap = tk.Frame(pane, bg=T["bg"])
        wrap.pack(fill="both", expand=True)
        box = tk.Text(wrap, font=("Consolas", 9), wrap="none", bg=T["card"], fg=T["text"], bd=0, height=6,
                      highlightthickness=1, highlightbackground=T["border"], padx=12, pady=8,
                      insertwidth=0, selectbackground=T["accent"], selectforeground="#ffffff",
                      state="disabled", cursor="arrow")
        sy = ttk.Scrollbar(wrap, orient="vertical", command=box.yview, style="D.Vertical.TScrollbar")
        sx = ttk.Scrollbar(wrap, orient="horizontal", command=box.xview, style="D.Horizontal.TScrollbar")
        box.configure(yscrollcommand=sy.set, xscrollcommand=sx.set)
        sy.pack(side="right", fill="y")
        sx.pack(side="bottom", fill="x")
        box.pack(fill="both", expand=True)
        box.tag_configure("ts", foreground=T["muted"])
        box.tag_configure("info", foreground=T["text"])
        for k, c in LEVEL_COLOR.items():
            box.tag_configure(k, foreground=c)
        self.panes[kind], self.boxes[kind] = pane, box
        pane._cnt = cnt

    def layout_panes(self):
        view = self.cb_view.value()
        for p in self.panes.values():
            p.pack_forget()
        for k in core.PROC_KINDS:
            if view in ("both", k):
                self.panes[k].pack(in_=self.holder, fill="both", expand=True, pady=(0, 8))

    # ---- chọn nhóm ----
    def refresh_groups(self):
        groups = core.ordered_groups(self.app.cfg)
        items = [(g["name"] or "(chưa đặt tên)", g["id"]) for g in groups] or [("(chưa có nhóm)", "")]
        self.cb_group.items = items
        self.cb_group.configure(values=[n for n, _ in items])
        ids = [v for _, v in items]
        cur = self.app.proc_gid
        if cur not in ids:
            run = [g["id"] for g in groups if self.app.engine.is_running(g["id"])]
            cur = run[0] if run else (ids[0] if ids and ids[0] else None)
            self.app.proc_gid = cur
            self._reset_view()
        self.cb_group.setv(cur or "")

    def select(self, gid):
        if not gid:
            return
        self.app.proc_gid = gid
        self.cb_group.setv(gid)
        self._reset_view()
        self.refresh()

    def _reset_view(self):
        for k, box in self.boxes.items():
            box.configure(state="normal")
            box.delete("1.0", "end")
            box.configure(state="disabled")
            self.seq[k], self.lines[k] = 0, 0
            self.panes[k]._cnt.configure(text="")

    # ---- cập nhật ----
    def _append(self, kind, items):
        box = self.boxes[kind]
        box.configure(state="normal")
        for _, ts, text, lvl in items:
            box.insert("end", f"[{ts}] ", "ts", text + "\n", lvl if lvl in LEVEL_COLOR else "info")
        self.lines[kind] += len(items)
        if self.lines[kind] > self.MAX:                                  # đầy 100 dòng -> xoá dòng đầu, nối tiếp dòng mới
            box.delete("1.0", f"{self.lines[kind] - self.MAX + 1}.0")
            self.lines[kind] = self.MAX
        box.configure(state="disabled")
        if self.auto.get():
            box.see("end")

    def refresh(self):
        gid, eng = self.app.proc_gid, self.app.engine
        S = self.app.cfg["settings"]
        if not gid or eng.group(gid) is None:
            self.state_lb.configure(text="")
            return
        for k in core.PROC_KINDS:
            r = eng.proc_log(gid, k, self.seq[k])
            if r["items"]:
                self._append(k, r["items"])
            self.seq[k] = r["last"]
            self.panes[k]._cnt.configure(text=f"{self.lines[k]}/{self.MAX} dòng")
        state = eng.state_of(gid)
        text, key = STATE_STYLE.get(state, STATE_STYLE[core.STATE_STOPPED])
        self.state_lb.configure(text=text if eng.is_running(gid) else "Đã dừng", fg=pastel(key)[1])
        if S.get("show_cmd"):
            info, col = ("Đang bật “Hiện cửa sổ CMD” (Cài đặt) nên log hiện trong cửa sổ CMD, không lấy vào đây được. "
                         "Tắt mục đó rồi “Kill & áp dụng” nhóm để xem log ở trang này."), AMBER
        else:
            info, col = ("Mỗi loại giữ tối đa 100 dòng gần nhất — đầy thì tự bỏ dòng cũ nhất rồi nối tiếp dòng mới. "
                         "Lệnh ffmpeg mặc định dùng -loglevel error nên chỉ hiện lỗi; muốn xem nhiều hơn hãy đổi sang "
                         "-loglevel warning (hoặc info) trong lệnh ffmpeg."), T["muted"]
        if (info, col) != self._info:
            self._info = (info, col)
            self.info.configure(text=info, fg=col)

    def clear(self):
        """Xoá khung hiển thị (log đã xoá sẽ không nạp lại)."""
        gid = self.app.proc_gid
        for k, box in self.boxes.items():
            box.configure(state="normal")
            box.delete("1.0", "end")
            box.configure(state="disabled")
            self.lines[k] = 0
            if gid:
                self.seq[k] = self.app.engine.proc_log(gid, k, 10 ** 12)["last"]
            self.panes[k]._cnt.configure(text="")

    def export(self):
        gid = self.app.proc_gid
        g = self.app.engine.group(gid) if gid else None
        if not g:
            return
        p = filedialog.asksaveasfilename(title="Lưu log stream", initialfile=f"log-stream-{g['name']}.txt",
                                         defaultextension=".txt", filetypes=[("Text", "*.txt")])
        if p:
            with open(p, "w", encoding="utf-8") as f:
                for k in core.PROC_KINDS:
                    f.write(f"===== {k} =====\n{self.app.engine.proc_log_text(gid, k)}\n")

# ============================================================
# TRANG 6: GIỚI THIỆU
# ============================================================
class AboutPage(tk.Frame):
    def __init__(self, parent, app):
        super().__init__(parent, bg=T["bg"])
        mk_label(self, "Giới thiệu", font=FONT_T).pack(anchor="w", pady=(0, 14))
        outer, card = jelly_card(self)
        outer.pack(fill="x")
        inner = tk.Frame(card, bg=T["card"])
        inner.pack(fill="x", padx=24, pady=22)
        self.logo = load_logo(96)
        if self.logo:
            tk.Label(inner, image=self.logo, bg=T["card"]).pack(anchor="w", pady=(0, 8))
        ver = "" if core.APP_VERSION == "dev" else f"  {core.APP_VERSION}"
        mk_label(inner, "NekoRecord" + ver, T["card"], T["accent"], FONT_LOGO).pack(anchor="w")
        mk_label(inner, "Tự động phát lại TikTok live lên YouTube", T["card"], T["muted"], FONT_S).pack(anchor="w", pady=(2, 18))
        mk_label(inner, "Nhà phát triển", T["card"], T["muted"], FONT_S).pack(anchor="w")
        mk_label(inner, core.DEV_INFO["name"], T["card"], T["text"], FONT_H2).pack(anchor="w", pady=(0, 12))
        row = tk.Frame(inner, bg=T["card"])
        row.pack(anchor="w")
        for label, url in core.DEV_INFO["links"]:
            Btn(row, label, lambda u=url: webbrowser.open(u)).pack(side="left", padx=(0, 8))


# ============================================================
# CỬA SỔ CHÍNH
# ============================================================
class App:
    NAV = ("🎛  Điều khiển", "💜  Nhóm", "📒  Nhật ký", "📺  Stream", "⚙  Cài đặt", "🐾  Giới thiệu")

    def __init__(self, root):
        self.root = root
        self.cfg = core.load_config()
        self.engine = core.Engine(self.cfg)
        self._ui_q = queue.Queue()
        self.log_entries = []
        self.proc_gid = None            # nhóm đang xem ở trang Log stream
        self._tick_n = 0
        self.page_idx = 0
        self.shell = None
        root.title("NekoRecord" + ("" if core.APP_VERSION == "dev" else f" {core.APP_VERSION}") + "  —  TikTok ➜ YouTube")
        sw, sh = root.winfo_screenwidth(), root.winfo_screenheight()
        w, h = min(1180, sw - 60), min(760, sh - 120)
        root.geometry(f"{w}x{h}+{max(0, (sw - w) // 2)}+{max(0, (sh - h) // 3)}")
        root.minsize(min(980, w), min(620, h))
        for ico in (core.resource_path("icon.ico"), os.path.join(core.app_dir(), "icon.ico")):
            if os.path.isfile(ico):
                try:
                    root.iconbitmap(ico)
                    break
                except Exception:
                    pass
        self._icon = load_logo(64)
        if self._icon:
            try:
                root.iconphoto(True, self._icon)
            except Exception:
                pass
        root.bind_all("<MouseWheel>", on_wheel)
        root.bind_class("TCombobox", "<MouseWheel>", lambda e: (on_wheel(e), "break")[1])
        root.protocol("WM_DELETE_WINDOW", self.on_close)
        root.bind("<Unmap>", lambda e: trim_memory() if e.widget is root and root.state() == "iconic" else None)
        self.web = ngdep_web.WebServer(self.engine, on_change=lambda: self.post(self.on_groups_changed),
                                       on_settings=lambda: self.post(self.on_settings_changed),
                                       restart_app=lambda: self.post(self.restart_app))
        self.web.start()
        self.build()
        root.after(120, self._poll)
        root.after(3000, self._trim_loop)
        self.upd = {"phase": "idle", "info": None, "err": None, "done": 0, "total": 0, "ready": None}
        ngdep_update.cleanup_old()
        if self.cfg["settings"].get("auto_update_check", True):
            root.after(4000, lambda: self.check_update(False))
        resume = core.pop_resume()
        if resume:
            root.after(1500, lambda: self.engine.resume_ids(resume))
        elif self.cfg["settings"].get("auto_start"):
            root.after(1500, self.start_all)

    # ---- dựng giao diện (gọi lại khi đổi Sáng/Tối) ----
    def build(self):
        dark = apply_theme(self.cfg["settings"].get("appearance", "light"))
        self.dark = dark
        r = self.root
        r.configure(bg=T["bg"])
        self._style()
        if self.shell is not None:
            self.shell.destroy()
        self.shell = tk.Frame(r, bg=T["bg"])
        self.shell.pack(fill="both", expand=True)

        side = tk.Frame(self.shell, bg=T["side"], width=232)
        side.pack(side="left", fill="y")
        side.pack_propagate(False)
        tk.Frame(self.shell, bg=T["border"], width=1).pack(side="left", fill="y")
        self.side_logo = load_logo(44)
        brand = tk.Frame(side, bg=T["side"])
        brand.pack(fill="x", padx=16, pady=(22, 20))
        if self.side_logo:
            tk.Label(brand, image=self.side_logo, bg=T["side"]).pack(side="left", padx=(0, 10))
        bt = tk.Frame(brand, bg=T["side"])
        bt.pack(side="left")
        mk_label(bt, "NekoRecord", T["side"], T["accent"], FONT_LOGO).pack(anchor="w")
        mk_label(bt, "TikTok ➜ YouTube", T["side"], T["muted"], FONT_S).pack(anchor="w")
        self.nav = []
        for i, text in enumerate(self.NAV):
            self.nav.append(self._nav_item(side, i, text))
        self.summary = mk_label(side, "", T["side"], T["muted"], FONT_S, justify="left")
        self.summary.pack(side="bottom", anchor="w", padx=20, pady=18)

        content = tk.Frame(self.shell, bg=T["bg"])
        content.pack(side="left", fill="both", expand=True)
        content.grid_rowconfigure(0, weight=1)
        content.grid_columnconfigure(0, weight=1)
        self.dashboard = DashboardPage(content, self)
        self.groups = GroupsPage(content, self)
        self.settings_page = SettingsPage(content, self)
        self.log_page = LogPage(content, self)
        self.proc_page = ProcLogPage(content, self)
        self.about_page = AboutPage(content, self)
        self.pages = (self.dashboard, self.groups, self.log_page, self.proc_page, self.settings_page, self.about_page)
        for p in self.pages:
            p.grid(row=0, column=0, sticky="nsew", padx=(26, 14), pady=(22, 16))
        self.show_page(self.page_idx)
        set_titlebar(r, dark)

    def _style(self):
        st = ttk.Style(self.root)
        try:
            st.theme_use("clam")
        except Exception:
            pass
        st.configure("D.TCombobox", fieldbackground=T["input"], background=T["input"], foreground=T["text"],
                     arrowcolor=T["muted"], bordercolor=T["border"], lightcolor=T["input"], darkcolor=T["input"],
                     selectbackground=T["input"], selectforeground=T["text"], padding=6, arrowsize=14)
        st.map("D.TCombobox", fieldbackground=[("readonly", T["input"])], foreground=[("readonly", T["text"])],
               bordercolor=[("focus", T["accent"])], background=[("active", T["hover"])])
        for orient, n in (("Vertical", "V"), ("Horizontal", "H")):
            name = f"D.{orient}.TScrollbar"
            st.layout(name, [(f"{orient}.Scrollbar.trough", {"sticky": "ns" if n == "V" else "ew", "children": [
                (f"{orient}.Scrollbar.thumb", {"expand": "1", "sticky": "nswe"})]})])
            st.configure(name, troughcolor=T["bg"], background=T["border"], bordercolor=T["bg"],
                         lightcolor=T["border"], darkcolor=T["border"], width=9, gripcount=0, relief="flat")
            st.map(name, background=[("active", T["muted"])])
        r = self.root
        r.option_add("*TCombobox*Listbox.background", T["input"])
        r.option_add("*TCombobox*Listbox.foreground", T["text"])
        r.option_add("*TCombobox*Listbox.selectBackground", T["accent"])
        r.option_add("*TCombobox*Listbox.selectForeground", "#ffffff")
        r.option_add("*TCombobox*Listbox.font", FONT)

    def _nav_item(self, parent, i, text):
        f = tk.Frame(parent, bg=T["side"], cursor="hand2")
        f.pack(fill="x", padx=12, pady=2)
        bar = tk.Frame(f, bg=T["side"], width=3)
        bar.pack(side="left", fill="y")
        lb = tk.Label(f, text=text, font=(FF, 11, "bold"), anchor="w", padx=14, pady=11, bg=T["side"],
                      fg=T["muted"], cursor="hand2")
        lb.pack(side="left", fill="x", expand=True)
        for w in (f, bar, lb):
            w.bind("<Button-1>", lambda e, k=i: self.show_page(k))
        return f, bar, lb

    def show_page(self, i):
        self.page_idx = i
        for k, p in enumerate(self.pages):
            if k == i:
                p.grid()
            else:
                p.grid_remove()
        if self.pages[i] is getattr(self, "proc_page", None):
            self.proc_page.refresh()
        for k, (f, bar, lb) in enumerate(self.nav):
            on = k == i
            bg = T["soft"] if on else T["side"]
            f.configure(bg=bg)
            lb.configure(bg=bg, fg=T["accent"] if on else T["muted"])
            bar.configure(bg=T["accent"] if on else T["side"])

    def reapply_theme(self, toast=None):
        """Trả True nếu đã dựng lại giao diện (đổi Sáng/Tối)."""
        want = apply_theme(self.cfg["settings"].get("appearance", "light"))
        if want == self.dark:
            return False

        def go():
            self.build()
            if toast:
                self.settings_page.flash(toast)
        self.root.after(30, go)
        return True

    def set_summary(self, n_run, n_live):
        self.summary.configure(text=f"🌿 Đang chạy: {n_run}\n🔴 Đang LIVE: {n_live}")

    # ---- luồng ngầm -> UI ----
    def post(self, fn):
        self._ui_q.put(fn)

    def _poll(self):
        try:
            while True:
                self._ui_q.get_nowait()()
        except queue.Empty:
            pass
        except Exception:
            pass
        items = []
        for _ in range(400):
            try:
                items.append(core.LOG_QUEUE.get_nowait())
            except queue.Empty:
                break
        if items:
            self.log_page.append_many(items)
        self._tick_n += 1
        minimized = False
        try:
            minimized = self.root.state() == "iconic"
        except Exception:
            pass
        if self._tick_n % (40 if minimized else 8) == 0:
            try:
                self.dashboard.update_view(self.engine.snapshot())
            except Exception:
                pass
            if self.pages[self.page_idx] is self.proc_page:      # chỉ đọc log khi đang mở trang Log stream
                try:
                    self.proc_page.refresh()
                except Exception:
                    pass
        self.root.after(120, self._poll)

    # ---- cập nhật ----
    def check_update(self, manual=False):
        if self.upd["phase"] in ("checking", "downloading"):
            return
        self.upd["phase"] = "checking"
        self.refresh_update_ui()

        def work():
            try:
                info, err = ngdep_update.check(), None
            except Exception as e:
                info, err = None, str(e)[:160]
            self.post(lambda: self._update_result(info, err, manual))
        threading.Thread(target=work, daemon=True).start()

    def _update_result(self, info, err, manual):
        self.upd["phase"], self.upd["err"] = "idle", err
        if info:
            self.upd["info"] = info
        self.refresh_update_ui()
        if manual:
            if err:
                dialog(self, "Cập nhật", f"Không kiểm tra được:\n{err}", ["Đóng"])
            elif info and not info["newer"]:
                dialog(self, "Cập nhật", "Bạn đang dùng bản mới nhất ✓" if not info["dev"] else
                       "Bản chạy từ mã nguồn (dev), không so sánh phiên bản.", ["Đóng"])

    def refresh_update_ui(self):
        d = getattr(self, "dashboard", None)
        if d is None or not hasattr(d, "ban"):
            return
        u, info = self.upd, self.upd.get("info")
        ph, newer = u["phase"], bool(info and info["newer"])
        if ph == "downloading":
            t = u["total"]
            txt = (f"Đang tải bản mới… {u['done'] / 1048576:.1f}/{t / 1048576:.1f} MB" if t
                   else f"Đang tải bản mới… {u['done'] / 1048576:.1f} MB")
        elif ph == "checking":
            txt = "Đang kiểm tra bản mới…"
        elif newer:
            txt = f"🎉 Có bản mới {info['tag']} — bạn đang dùng bản {info['current']}"
        else:
            txt = ""
        if txt:
            d.ban_lb.configure(text=txt)
            d.ban.pack(fill="x", pady=(0, 8), before=d.scroll)
            if ph == "downloading":
                d.ban_pb.pack(side="right", padx=4)
                d.ban_pb["value"] = (u["done"] * 100 / u["total"]) if u["total"] else 0
            else:
                d.ban_pb.pack_forget()
            d.ban_btn.configure(text="Cài bản đã tải" if (u.get("ready") and newer) else "Cập nhật ngay")
            if newer and ph == "idle":
                d.ban_btn.pack(side="right", padx=10, pady=6)
            else:
                d.ban_btn.pack_forget()
        else:
            d.ban.pack_forget()

    def install_update(self):
        info = self.upd.get("info")
        if not (info and info["newer"]) or self.upd["phase"] == "downloading":
            return
        if not ngdep_update.can_self_update():
            webbrowser.open(f"https://github.com/{ngdep_update.REPO}/releases/tag/{info['tag']}")
            return
        if self.upd.get("ready") and os.path.isfile(self.upd["ready"]):
            self._update_downloaded(self.upd["ready"])
            return
        dest = ngdep_update.frozen_exe() + ".new"
        self.upd.update(phase="downloading", done=0, total=info["size"], err=None, ready=None)
        self.refresh_update_ui()
        last = [0.0]

        def prog(dn, t):
            if time.time() - last[0] > 0.2 or dn == t:
                last[0] = time.time()
                self.post(lambda: (self.upd.update(done=dn, total=t or self.upd["total"]), self.refresh_update_ui()))

        def work():
            try:
                ngdep_update.download(info["url"], dest, prog)
                self.post(lambda: self._update_downloaded(dest))
            except Exception as e:
                msg_ = str(e)[:160]

                def fail():
                    self.upd.update(phase="idle", err=msg_)
                    self.refresh_update_ui()
                    dialog(self, "Cập nhật lỗi", msg_, ["Đóng"])
                self.post(fail)
        threading.Thread(target=work, daemon=True).start()

    def _update_downloaded(self, dest):
        self.upd.update(phase="idle", ready=dest)
        self.refresh_update_ui()
        info = self.upd.get("info") or {}
        live = self.engine.any_live()
        msg = (f"Đã tải xong {info.get('tag', 'bản mới')}.\n\nCập nhật luôn? App sẽ tự tắt, thay bản mới rồi tự mở lại.\n"
               + ("Nhóm đang LIVE: stream vẫn chạy ngầm, app mở lại sẽ tự nối." if live else
                  "Các nhóm đang theo dõi sẽ dừng giám sát trong lúc cập nhật."))
        msg = (f"Đã tải xong {info.get('tag', 'bản mới')}.\n\nApp sẽ tự tắt, thay bản mới rồi tự mở lại.\n\n"
               "• Giữ tiến trình: ffmpeg/streamlink đang live hoặc đang quay vẫn chạy tiếp, bản mới tự nối lại và chạy lại các nhóm đang chạy.\n"
               "• Dừng hết: tắt luôn các tiến trình đang chạy rồi mới cập nhật.")
        r = dialog(self, "Cập nhật NekoRecord", msg, ["Cập nhật, giữ tiến trình", "Cập nhật và dừng hết", "Để sau"],
                   ["primary", "ghost", "ghost"])
        if r not in (0, 1):
            return
        try:
            core.save_resume(self.engine.running_ids())
            self.engine.stop_all(r == 1)
            self.web.stop()
            ngdep_update.apply_and_restart(dest)
        except Exception as e:
            self.upd.update(phase="idle", err=str(e)[:160])
            self.refresh_update_ui()
            dialog(self, "Không thay được file", str(e)[:200], ["Đóng"])
            return
        self.root.destroy()

    def restart_app(self):
        """Mở lại chính app (sau khi nhập sao lưu): dừng giám sát nhưng giữ stream, không lưu đè cấu hình."""
        try:
            self.engine.stop_all(False)
            self.web.stop()
        except Exception:
            pass
        if core.IS_WIN:
            ngdep_update.restart_self()
        else:
            dialog(self, "Đã nhập xong", "Hãy mở lại app để áp dụng.", ["Đóng"])
        self.root.destroy()

    def _trim_loop(self):
        try:
            if self.root.state() == "iconic":      # chỉ dọn RAM khi thu nhỏ: dọn liên tục làm Win7 (RAM ít) giật, đơ
                trim_memory()
        except Exception:
            pass
        self.root.after(120000, self._trim_loop)

    # ---- đồng bộ khi nhóm đổi ----
    def on_groups_changed(self):
        self.dashboard.rebuild()
        self.groups.refresh_list()
        self.log_page.refresh_filter()
        self.proc_page.refresh_groups()

    def open_proc_log(self, gid):
        """Nhảy sang trang Log stream và chọn sẵn nhóm."""
        self.show_page(self.pages.index(self.proc_page))
        self.proc_page.select(gid)

    # ---- điều khiển engine ----
    def start_all(self):
        threading.Thread(target=self.engine.start_all, daemon=True).start()

    def ask_kill(self, gids, title):
        """None = huỷ; True = tắt luôn stream; False = chỉ dừng giám sát."""
        live = [g for g in gids if self.engine.is_running(g) and self.engine.state_of(g) == core.STATE_LIVE]
        if not live:
            return False
        return ask3(self, title,
                    "Đang có nhóm LIVE.\n\n"
                    "• Tắt luôn stream: ngắt luồng VÀ kết thúc live trên YouTube\n"
                    "   (đổi riêng tư theo cài đặt “khi hết live”).\n"
                    "• Chỉ dừng giám sát: luồng stream vẫn chạy ngầm.",
                    "Tắt luôn stream & kết thúc live", "Chỉ dừng giám sát")

    def stop_all(self):
        gids = [g["id"] for g in self.cfg["groups"] if self.engine.is_running(g["id"])]
        if not gids:
            return
        kill = self.ask_kill(gids, "Dừng tất cả")
        if kill is None:
            return
        threading.Thread(target=self.engine.stop_all, args=(kill,), daemon=True).start()

    def toggle_group(self, gid):
        if self.engine.is_running(gid):
            kill = self.ask_kill([gid], "Dừng nhóm")
            if kill is None:
                return
            threading.Thread(target=self.engine.stop_group, args=(gid, kill), daemon=True).start()
        else:
            if self.groups.sel == gid and self.groups.dirty():
                if ask2(self, "Chưa lưu", "Nhóm này có thay đổi chưa lưu. Lưu trước khi chạy?", "Lưu & chạy", "Chạy bản cũ"):
                    if not self.groups.save():
                        return
            self.engine.start_group(gid)

    def set_group_enabled(self, gid, on):
        """Bật/tắt nhóm ngay từ Bảng điều khiển. Nhóm tắt sẽ bị bỏ qua khi bấm Chạy tất cả
        (vẫn chạy riêng bằng nút Chạy). Không ảnh hưởng nhóm đang chạy."""
        g = self.engine.group(gid)
        if g is None:
            return
        g["enabled"] = bool(on)
        core.save_config(self.cfg)
        if self.groups.sel == gid:
            self.groups.form.acc["enabled"][1](bool(on))
        self.dashboard.rebuild()
        self.groups.refresh_list()

    def restart_group(self, gid, confirm=True):
        """Kill tiến trình stream hiện tại rồi chạy lại nhóm để áp dụng cấu hình mới.
        Broadcast YouTube được giữ nguyên, nhóm tự nối tiếp khi chạy lại."""
        eng = self.engine
        if not eng.is_running(gid):
            eng.start_group(gid)
            return
        g = eng.group(gid)
        name = g["name"] if g else "?"
        if confirm:
            live = eng.state_of(gid) == core.STATE_LIVE
            msg = ("Nhóm đang LIVE: stream sẽ ngắt vài giây rồi tự nối lại vào broadcast cũ "
                   "với cấu hình mới." if live else
                   "Nhóm sẽ được dừng và chạy lại với cấu hình mới.")
            if not ask2(self, "Kill & chạy lại", f"“{name}”\n\n{msg}", "Kill & chạy lại"):
                return

        eng.restart_group(gid)

    def on_settings_changed(self):
        """Cài đặt vừa được đổi từ web -> làm mới form trên desktop."""
        try:
            self.settings_page.form.set_all(self.cfg["settings"])
            self.settings_page.update_preview()
            self.groups.update_preview()
            self.groups.update_cmd_preview()
            self.reapply_theme()
        except Exception:
            pass

    def web_apply(self):
        """Bật / tắt / khởi động lại web theo Cài đặt. Trả 'on' | 'off' | thông báo lỗi."""
        try:
            return self.web.restart()
        except Exception as e:
            return str(e)

    def open_rec_dir(self, gid):
        g = self.engine.group(gid)
        d = g and core.record_dir(g)
        if not d:
            return
        try:
            core.open_folder(d)
        except Exception as e:
            dialog(self, "Thư mục quay", "Không mở được thư mục:\n%s" % e, ["Đóng"])

    def open_live(self, gid):
        s = self.engine.snapshot().get(gid, {})
        for bid in (s.get("bids") or ([s["bid"]] if s.get("bid") else [])):
            webbrowser.open(f"https://www.youtube.com/watch?v={bid}")

    def on_close(self):
        if self.engine.any_running():
            if self.engine.any_live():
                r = ask3(self, "Thoát",
                         "Đang có nhóm LIVE.\n\n"
                         "• Tắt stream & thoát: tắt luồng VÀ kết thúc live trên YouTube.\n"
                         "• Thoát, giữ stream: stream chạy ngầm, mở lại app sẽ tự nối.",
                         "Tắt stream & thoát", "Thoát, giữ stream", "Ở lại")
                if r is None:
                    return
                kill = bool(r)
            else:
                if not ask2(self, "Thoát", "Đang theo dõi TikTok. Thoát và dừng giám sát?", "Thoát", "Ở lại"):
                    return
                kill = False
            self.engine.stop_all(kill)
        self.web.stop()
        self.root.destroy()


def install_crash_log():
    """Ghi lỗi/đơ vào logs/crash.log để biết nguyên nhân khi app crash hoặc treo."""
    import traceback
    try:
        d = os.path.join(core.app_dir(), core.LOGS_DIR)
        os.makedirs(d, exist_ok=True)
        path = os.path.join(d, "crash.log")
        if os.path.isfile(path) and os.path.getsize(path) > 512 * 1024:
            os.remove(path)
        fh = open(path, "a", buffering=1, encoding="utf-8")
        fh.write("\n=== %s khởi động ===\n" % time.strftime("%Y-%m-%d %H:%M:%S"))
        import faulthandler
        faulthandler.enable(fh)
    except Exception:
        return None

    def hook(et, ev, tb):
        try:
            fh.write("".join(traceback.format_exception(et, ev, tb)) + "\n")
        except Exception:
            pass
    sys.excepthook = hook
    try:
        threading.excepthook = lambda a: hook(a.exc_type, a.exc_value, a.exc_traceback)
    except Exception:
        pass
    return hook


def main():
    if "--install-tools" in sys.argv:      # do bộ cài gọi: tải ffmpeg + streamlink, ghi tiến độ ra file, không mở cửa sổ
        import ngdep_tools
        return ngdep_tools.cli_install(sys.argv[sys.argv.index("--install-tools") + 1:][:1])
    set_dpi_aware()
    hook = install_crash_log()
    root = tk.Tk()
    if hook:
        root.report_callback_exception = lambda et, ev, tb: hook(et, ev, tb)
    App(root)
    root.mainloop()


if __name__ == "__main__":
    main()
