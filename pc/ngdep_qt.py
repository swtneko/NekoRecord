# -*- coding: utf-8 -*-
"""
NekoRecord — giao diện desktop PyQt5 + PyQt-Fluent-Widgets (Windows 10/11).
Chạy thử:  python ngdep_qt.py
Bản Tkinter cũ (ngdep_gui.py) vẫn giữ cho Windows 7/8.
"""

import copy
import html
import os
import queue
import secrets
import sys
import threading
import time
import webbrowser

from PyQt5.QtCore import Qt, QTimer, QSize, QUrl
from PyQt5.QtGui import QPainter, QPen, QColor, QIcon, QPixmap, QFont, QDesktopServices
from PyQt5.QtWidgets import (QApplication, QWidget, QVBoxLayout, QHBoxLayout, QStackedWidget, QFileDialog, QFrame,
                             QListWidgetItem, QSizePolicy)
from qfluentwidgets import (FluentWindow, NavigationItemPosition, FluentIcon as FIF, setTheme, Theme, setThemeColor,
                            PushButton, PrimaryPushButton, ToolButton, TransparentToolButton, LineEdit, PlainTextEdit,
                            ComboBox, CheckBox, SwitchButton, SegmentedWidget, SimpleCardWidget, SmoothScrollArea, BodyLabel,
                            CaptionLabel, StrongBodyLabel, SubtitleLabel, TitleLabel, InfoBar, InfoBarPosition,
                            MessageBoxBase, ListWidget, ProgressBar, IndeterminateProgressBar, HyperlinkButton, isDarkTheme, qconfig, setFont)

import ngdep_core as core
import ngdep_backup
import ngdep_sys
import ngdep_tools
import ngdep_update
import ngdep_web
from qt_forms import *  # noqa: F401,F403  (schema, FormBuilder, hộp thoại, màu)
from qt_forms import (GROUP_TABS, SETTINGS_TABS, TARGET_FIELDS, INT_KEYS, MODE_ITEMS, JSON_FILTER, VARS_HELP,
                      SectionCard, Card, DotPage, FormBuilder, PathEdit, MultiCombo, Badge, pal, muted_color, fade_in, norm_group,
                      scope_visible, CREAM, COCOA, ask2, ask3, warn, choose, GREEN, RED, AMBER)

STATE_STYLE = {
    core.STATE_STOPPED:  ("Đã dừng", "off"),
    core.STATE_STARTING: ("Đang khởi động", "bt"),
    core.STATE_OFFLINE:  ("Đang theo dõi", "tr"),
    core.STATE_LIVE:     ("● ĐANG LIVE", "pk"),
    core.STATE_ERROR:    ("Lỗi", "er"),
}
LEVEL_COLOR = {"error": RED, "warn": AMBER, "ok": GREEN}
CHEERS = ["Meo~ cố lên nha! 🐾", "Bé đang canh live giúp bạn nè 👀", "Nhớ uống nước nhé 💧",
          "Hôm nay live thật nhiều nha ✨", "Ăn nhẹ chút rồi làm tiếp nè 🍪", "Thả tim cho bạn nè 💖"]
ACCENT = "#7A58C9"


def mono_font(size=10):
    f = QFont("Consolas")
    f.setStyleHint(QFont.Monospace)
    f.setPointSize(size)
    return f


def trim_memory():
    if not core.IS_WIN:
        return
    try:
        import ctypes
        ctypes.windll.psapi.EmptyWorkingSet(ctypes.windll.kernel32.GetCurrentProcess())
    except Exception:
        pass


def toast(win, msg, kind="success"):
    fn = {"success": InfoBar.success, "warn": InfoBar.warning, "error": InfoBar.error, "info": InfoBar.info}[kind]
    fn("", msg, orient=Qt.Horizontal, isClosable=True, position=InfoBarPosition.TOP_RIGHT, duration=4000, parent=win)


def page_header(title, subtitle=None):
    box = QWidget()
    v = QVBoxLayout(box)
    v.setContentsMargins(0, 0, 0, 0)
    v.setSpacing(2)
    t = TitleLabel(title, box)
    v.addWidget(t)
    if subtitle:
        s = CaptionLabel(subtitle, box)
        s.setTextColor("#7C7488", "#B9B0C4")
        v.addWidget(s)
    return box


def scroll_of(container):
    sa = SmoothScrollArea()
    sa.setWidgetResizable(True)
    sa.setFrameShape(QFrame.NoFrame)
    sa.setStyleSheet("SmoothScrollArea{background:transparent;border:none;}")
    sa.viewport().setStyleSheet("background:transparent;")
    container.setStyleSheet("background:transparent;")
    sa.setWidget(container)
    return sa


class TabbedForm(QWidget):
    """Các tab (SegmentedWidget) + trang cuộn chứa các thẻ mục. Tab có thể ẩn/hiện động."""

    def __init__(self, parent=None):
        super().__init__(parent)
        v = QVBoxLayout(self)
        v.setContentsMargins(0, 0, 0, 0)
        v.setSpacing(10)
        self.pivot = SegmentedWidget(self)
        hb = QHBoxLayout()
        hb.addWidget(self.pivot)
        hb.addStretch(1)
        v.addLayout(hb)
        self.stack = QStackedWidget(self)
        v.addWidget(self.stack, 1)
        self.pages, self.titles, self.vis, self.cards = {}, {}, {}, {}
        self.order = []
        self.cur = None

    def add_tab(self, key, title):
        body = QWidget()
        vl = QVBoxLayout(body)
        vl.setContentsMargins(0, 4, 10, 16)
        vl.setSpacing(14)
        self.pages[key] = (scroll_of(body), vl)
        self.stack.addWidget(self.pages[key][0])
        self.titles[key] = title
        self.vis[key] = True
        self.order.append(key)
        self.cards[key] = []
        return vl

    def add_card(self, key, card):
        vl = self.pages[key][1]
        vl.addWidget(card)
        self.cards[key].append(card)

    def finish(self):
        for key in self.order:
            self.pages[key][1].addStretch(1)
        self.rebuild_pivot()

    def rebuild_pivot(self):
        if not self.pivot.items:
            for k in self.order:
                self.pivot.addItem(routeKey=k, text=self.titles[k], onClick=lambda _=False, k=k: self.show_tab(k))
        shown = [k for k in self.order if self.vis[k]]
        for k, it in self.pivot.items.items():
            it.setVisible(k in shown)
        if self.cur not in shown and shown:
            self.cur = shown[0]
        if self.cur:
            self.pivot.setCurrentItem(self.cur)
            self.stack.setCurrentWidget(self.pages[self.cur][0])

    def set_visible(self, key, on):
        if self.vis[key] != on:
            self.vis[key] = on
            self.rebuild_pivot()

    def show_tab(self, key, animate=True):
        self.cur = key
        self.stack.setCurrentWidget(self.pages[key][0])
        self.pivot.setCurrentItem(key)
        if animate:
            fade_in(self.pages[key][0], 0, 220)



# ============================================================
# CẬP NHẬT
# ============================================================
class UpdateBanner(Card):
    """Thanh báo có bản mới ở Bảng điều khiển."""

    def __init__(self, app):
        super().__init__()
        self.app = app
        h = QHBoxLayout(self)
        h.setContentsMargins(18, 10, 18, 10)
        h.setSpacing(12)
        self.lb = StrongBodyLabel("", self)
        h.addWidget(self.lb, 1)
        self.pb = ProgressBar(self)
        self.pb.setFixedWidth(180)
        self.pb.hide()
        h.addWidget(self.pb)
        self.btn = PrimaryPushButton("Cập nhật ngay", self, FIF.DOWNLOAD)
        self.btn.clicked.connect(app.install_update)
        h.addWidget(self.btn)
        self.hide()

    def paintEvent(self, e):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        bg, _, line = pal("tr")
        p.setBrush(QColor(bg))
        p.setPen(QPen(QColor(line), 1.6))
        p.drawRoundedRect(self.rect().adjusted(1, 1, -1, -1), 18, 18)


class ToolProgressCard(Card):
    """Thanh tiến trình khi app tải ffmpeg / streamlink bản mới (ẩn khi không có gì đang tải)."""

    def __init__(self):
        super().__init__()
        v = QVBoxLayout(self)
        v.setContentsMargins(18, 10, 18, 12)
        v.setSpacing(6)
        self.lb = StrongBodyLabel("", self)
        v.addWidget(self.lb)
        self.pb = ProgressBar(self)
        self.pb.setRange(0, 1000)
        v.addWidget(self.pb)
        self.ind = IndeterminateProgressBar(self)
        v.addWidget(self.ind)
        self.sub = CaptionLabel("", self)
        self.sub.setTextColor("#7C7488", "#B9B0C4")
        v.addWidget(self.sub)
        self.hide()

    def paintEvent(self, e):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        bg, _, line = pal("mt")
        p.setBrush(QColor(bg))
        p.setPen(QPen(QColor(line), 1.6))
        p.drawRoundedRect(self.rect().adjusted(1, 1, -1, -1), 18, 18)

    def refresh(self):
        t = ngdep_tools.progress()
        if not t["active"] and not t["err"]:
            if self.isVisible():
                self.hide()
            return
        if not self.isVisible():
            self.show()
        mb = lambda b: f"{b / 1048576:.1f}"
        if t["active"]:
            known = t["phase"] == "download" and t["total"] > 0
            pct = min(100.0, t["done"] * 100 / t["total"]) if known else 0
            self.lb.setText(f"⬇ {t['msg'] or 'Đang tải công cụ'}" + (f" — {pct:.0f}%" if known else "…"))
            self.pb.setVisible(known)
            self.ind.setVisible(not known)
            if known:
                self.pb.setValue(int(pct * 10))
            self.sub.setText((f"{mb(t['done'])} / {mb(t['total'])} MB" if known else
                              f"{mb(t['done'])} MB" if t["phase"] == "download" else "Gần xong, đợi xíu nhé"))
        else:
            self.lb.setText("⚠ " + t["err"])
            self.pb.hide()
            self.ind.hide()
            self.sub.setText("Sẽ tự thử lại lần sau, hoặc xem tab Nhật ký.")


class BackupCard(Card):
    """Cài đặt → Sao lưu: xuất / nhập nhóm, cài đặt, token, cookies, thumbnail, watermark ra 1 file .zip."""

    def __init__(self, app):
        super().__init__()
        self.app = app
        v = QVBoxLayout(self)
        v.setContentsMargins(22, 16, 22, 18)
        v.setSpacing(8)
        v.addWidget(SubtitleLabel("Xuất / nhập dữ liệu", self))
        hint = CaptionLabel("Chọn phần cần làm việc rồi bấm Xuất hoặc Nhập. Đổi máy chỉ cần xuất ở máy cũ, nhập ở máy mới. "
                            "File chứa token YouTube và mật khẩu web, đừng gửi cho ai.", self)
        hint.setWordWrap(True)
        hint.setTextColor("#7C7488", "#B9B0C4")
        v.addWidget(hint)
        self.boxes = {}
        av = ngdep_backup.available()
        for k, label in ngdep_backup.PARTS.items():
            cb = CheckBox(f"{label}  ({av.get(k, 0)} file)", self)
            cb.setChecked(av.get(k, 0) > 0)
            self.boxes[k] = cb
            v.addWidget(cb)
        row = QHBoxLayout()
        b1 = PrimaryPushButton("Xuất ra file .zip", self, FIF.SAVE)
        b1.clicked.connect(self.export)
        b2 = PushButton("Nhập từ file .zip", self, FIF.FOLDER)
        b2.clicked.connect(self.do_import)
        b3 = PushButton("Mở thư mục sao lưu tự động", self, FIF.FOLDER)
        b3.clicked.connect(lambda: (os.makedirs(os.path.join(core.app_dir(), "backups"), exist_ok=True),
                                    QDesktopServices.openUrl(QUrl.fromLocalFile(os.path.join(core.app_dir(), "backups")))))
        for b in (b1, b2, b3):
            row.addWidget(b)
        row.addStretch(1)
        v.addLayout(row)

    def parts(self):
        return [k for k, cb in self.boxes.items() if cb.isChecked()]

    def export(self):
        ps = self.parts()
        if not ps:
            return toast(self.app, "Chọn ít nhất 1 phần", "warn")
        path, _ = QFileDialog.getSaveFileName(self.app, "Lưu file sao lưu",
                                              "nekorecord-backup-" + time.strftime("%Y%m%d-%H%M%S") + ".zip", "Zip (*.zip)")
        if not path:
            return
        try:
            done = ngdep_backup.export_zip(path, ps)
        except Exception as e:
            return warn(self.app, "Xuất lỗi", str(e)[:200])
        toast(self.app, "Đã xuất " + ", ".join(ngdep_backup.PARTS[p] for p in done), "success")

    def do_import(self):
        ps = self.parts()
        if not ps:
            return toast(self.app, "Chọn ít nhất 1 phần", "warn")
        path, _ = QFileDialog.getOpenFileName(self.app, "Chọn file sao lưu", "", "Zip (*.zip)")
        if not path:
            return
        try:
            info = ngdep_backup.inspect(path)
        except ValueError as e:
            return warn(self.app, "Không nhập được", str(e))
        have = [p for p in ps if p in info["parts"]]
        if not have:
            return warn(self.app, "Không nhập được", "File này không có phần nào bạn đã chọn.")
        if not ask2(self.app, "Nhập file sao lưu?",
                    f"File tạo lúc {info.get('created')} (bản {info.get('version')}).\n\nGhi đè: "
                    + ", ".join(ngdep_backup.PARTS[p] for p in have)
                    + ".\nDữ liệu hiện tại được tự lưu vào thư mục backups trước.\nNhập xong app sẽ khởi động lại (stream đang chạy vẫn được giữ).",
                    "Nhập", "Huỷ"):
            return
        try:
            ngdep_backup.import_zip(path, have)
        except Exception as e:
            return warn(self.app, "Nhập lỗi", str(e)[:200])
        self.app.restart_app()


class UpdateCard(Card):
    """Thẻ chi tiết trong Cài đặt → Cập nhật."""

    def __init__(self, app):
        super().__init__()
        self.app = app
        v = QVBoxLayout(self)
        v.setContentsMargins(22, 16, 22, 18)
        v.setSpacing(6)
        v.addWidget(SubtitleLabel("Phiên bản", self))
        self.cur = BodyLabel("", self)
        v.addWidget(self.cur)
        self.st = StrongBodyLabel("", self)
        v.addWidget(self.st)
        self.pb = ProgressBar(self)
        self.pb.hide()
        v.addWidget(self.pb)
        row = QHBoxLayout()
        self.b_check = PushButton("Kiểm tra cập nhật", self, FIF.SYNC)
        self.b_check.clicked.connect(lambda: app.check_update(True))
        self.b_inst = PrimaryPushButton("Tải và cài bản mới", self, FIF.DOWNLOAD)
        self.b_inst.clicked.connect(app.install_update)
        self.b_inst.hide()
        self.b_page = PushButton("Mở trang phát hành", self, FIF.LINK)
        self.b_page.clicked.connect(lambda: webbrowser.open(f"https://github.com/{ngdep_update.REPO}/releases"))
        for b in (self.b_check, self.b_inst, self.b_page):
            row.addWidget(b)
        row.addStretch(1)
        v.addLayout(row)
        self.notes_t = StrongBodyLabel("Nội dung bản mới", self)
        self.notes_t.hide()
        v.addWidget(self.notes_t)
        self.notes = PlainTextEdit(self)
        self.notes.setReadOnly(True)
        self.notes.setFixedHeight(150)
        self.notes.hide()
        v.addWidget(self.notes)
        self.hint = CaptionLabel("", self)
        self.hint.setWordWrap(True)
        self.hint.setTextColor("#7C7488", "#B9B0C4")
        v.addWidget(self.hint)


# ============================================================
# TRANG 1: BẢNG ĐIỀU KHIỂN
# ============================================================
class GroupCardW(Card):
    def __init__(self, app, g, index=0):
        super().__init__()
        self.app, self.g, self.gid = app, g, g["id"]
        self.enabled = g.get("enabled", True)
        self._state = self._running = self._live = None
        root = QHBoxLayout(self)
        root.setContentsMargins(0, 0, 0, 0)
        root.setSpacing(0)
        self.bar = QFrame(self)
        self.bar.setFixedWidth(5)
        self.bar.setStyleSheet("background:transparent;border-top-left-radius:16px;border-bottom-left-radius:16px;")
        root.addWidget(self.bar)
        body = QVBoxLayout()
        body.setContentsMargins(18, 14, 18, 14)
        body.setSpacing(6)
        root.addLayout(body, 1)

        head = QHBoxLayout()
        head.setSpacing(12)
        self.av = BodyLabel((g["name"][:1] or "?").upper(), self)
        self.av.setFixedSize(44, 44)
        self.av.setAlignment(Qt.AlignCenter)
        head.addWidget(self.av)
        col = QVBoxLayout()
        col.setSpacing(1)
        self.name_lb = StrongBodyLabel(g["name"] or "(chưa đặt tên)", self)
        col.addWidget(self.name_lb)
        self.sub_lb = CaptionLabel(self._subtitle(), self)
        self.sub_lb.setWordWrap(True)
        self.sub_lb.setTextColor("#7C7488", "#B9B0C4")
        col.addWidget(self.sub_lb)
        head.addLayout(col, 1)
        self.mode_badge = Badge(self._mode_text(), "tr", self)
        head.addWidget(self.mode_badge)
        self.badge = Badge("Đã dừng", "off", self)
        head.addWidget(self.badge)
        body.addLayout(head)

        self.timer = StrongBodyLabel("", self)
        self.timer.setTextColor("#D94E67", "#FFB4C2")
        self.timer.hide()
        body.addWidget(self.timer)
        self.detail = CaptionLabel("", self)
        self.detail.setWordWrap(True)
        self.detail.setTextColor("#7C7488", "#B9B0C4")
        self.detail.hide()
        body.addWidget(self.detail)

        acts = QHBoxLayout()
        acts.setSpacing(8)
        self.b_toggle = PrimaryPushButton("Chạy", self, FIF.PLAY)
        self.b_toggle.setFixedWidth(110)
        self.b_toggle.clicked.connect(lambda: app.toggle_group(self.gid))
        acts.addWidget(self.b_toggle)
        self.b_restart = PushButton("Kill && áp dụng", self, FIF.SYNC)
        self.b_restart.clicked.connect(lambda: app.restart_group(self.gid))
        self.b_restart.setEnabled(False)
        acts.addWidget(self.b_restart)
        b_log = PushButton("Log", self, FIF.COMMAND_PROMPT)
        b_log.clicked.connect(lambda: app.open_proc_log(self.gid))
        acts.addWidget(b_log)
        self.b_link = PushButton("Xem live", self, FIF.LINK)
        self.b_link.clicked.connect(lambda: app.open_live(self.gid))
        self.b_link.setEnabled(False)
        acts.addWidget(self.b_link)
        if core.uses_record(g):
            b_dir = PushButton("Thư mục quay", self, FIF.FOLDER)
            b_dir.clicked.connect(lambda: app.open_rec_dir(self.gid))
            acts.addWidget(b_dir)
        acts.addStretch(1)
        acts.addWidget(CaptionLabel("Bật nhóm", self))
        self.sw = SwitchButton(self)
        self.sw.setOnText("")
        self.sw.setOffText("")
        self.sw.setChecked(self.enabled)
        self.sw.checkedChanged.connect(lambda v: app.set_group_enabled(self.gid, v))
        acts.addWidget(self.sw)
        body.addLayout(acts)
        self._restyle_avatar("off")

    def _mode_text(self):
        return {"record": "Quay file", "youtube": "Live YouTube", "both": "YouTube + Quay file"}[core.group_mode(self.g)]

    def _subtitle(self):
        g = self.g
        mode = core.group_mode(g)
        bits = [f"@{g['tiktok_username']}"]
        if mode != "record":
            bits.append(os.path.basename(g.get("token_file") or "chưa có token"))
            n_ex = len(g.get("extra_targets") or [])
            if n_ex:
                bits.append(f"{n_ex + 1} phiên live")
            if g.get("rollover_on"):
                bits.append(f"chuyển phiên sau {g.get('rollover_after')}")
        if mode != "youtube":
            S = self.app.cfg["settings"]
            fmt = g.get("record_format")
            if fmt not in core.RECORD_FORMATS:
                fmt = S.get("default_record_format") or "mkv"
            bits.append(f".{fmt} → {core.record_dir(g)}")
        if g.get("schedule_on"):
            bits.append(f"hẹn giờ {core.schedule_label(g)}")
        if not self.enabled:
            bits.append("đang ngủ")
        return "  ·  ".join(bits)

    def _restyle_avatar(self, key):
        bg, fg, line = pal(key)
        self.av.setStyleSheet(f"background:{bg};color:{fg};border:2px solid {line};border-radius:22px;"
                              f"font-size:16px;font-weight:700;")

    def update_view(self, s, running):
        state = s.get("state", core.STATE_STOPPED)
        live = state == core.STATE_LIVE and running
        if live != self._live:
            self._live = live
            self.bar.setStyleSheet(("background:#FF7AB6;" if live else "background:transparent;")
                                   + "border-top-left-radius:16px;border-bottom-left-radius:16px;")
        shown = (state, running if not self.enabled else None)
        if shown != self._state:
            text, key = STATE_STYLE.get(state, STATE_STYLE[core.STATE_STOPPED])
            if not self.enabled and state == core.STATE_STOPPED and not running:
                text, key = "Đã tắt", "off"
            self.badge.set(text, key)
            self._restyle_avatar(key)
            self._state = shown
        timer = ""
        if live and s.get("since"):
            el = int(time.time() - s["since"])
            timer = f"Đã phát {el // 3600:d}:{el % 3600 // 60:02d}:{el % 60:02d}"
            if s.get("roll_at"):
                timer += f"   ·   chuyển phiên lúc {time.strftime('%H:%M:%S', time.localtime(s['roll_at']))}"
        if self.timer.text() != timer:
            self.timer.setText(timer)
            self.timer.setVisible(bool(timer))
        detail = s.get("msg", "")
        if self.detail.text() != detail:
            self.detail.setText(detail)
            self.detail.setVisible(bool(detail))
        if running != self._running:
            self.b_toggle.setText("Dừng" if running else "Chạy")
            self.b_toggle.setIcon(FIF.PAUSE if running else FIF.PLAY)
            self._running = running
        self.b_link.setEnabled(bool(s.get("bid") or s.get("bids")) and running)
        if self.b_restart.isEnabled() != running:
            self.b_restart.setEnabled(running)


class Gauge(QWidget):
    """Đồng hồ tròn: số % ở giữa, vòng quanh biểu thị mức dùng; cao quá thì đổi đỏ."""
    def __init__(self, parent=None):
        super().__init__(parent)
        self.title, self.pct, self.sub = "", 0.0, ""
        self.setMinimumSize(150, 170)
        self.setSizePolicy(QSizePolicy.Expanding, QSizePolicy.Fixed)
        self.setFixedHeight(170)

    def setData(self, title, pct, sub):
        pct = max(0.0, min(100.0, float(pct or 0)))
        if (title, round(pct), sub) != (self.title, round(self.pct), self.sub):
            self.title, self.pct, self.sub = title, pct, sub
            self.update()

    def paintEvent(self, _):
        from PyQt5.QtGui import QPainter, QPen, QColor, QFont
        from PyQt5.QtCore import QRectF
        dark = isDarkTheme()
        lvl = ngdep_sys.gauge_level(self.pct)
        col = QColor(["#7A58C9", "#F0A020", "#E5484D"][lvl])
        track = QColor("#3A3446" if dark else "#E9E4F2")
        ink = QColor("#F2EEF8" if dark else "#3B2F4A")
        muted = QColor("#B9B0C4" if dark else "#7C7488")
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        w = self.width()
        d = 92
        r = QRectF((w - d) / 2, 8, d, d)
        pen = QPen(track, 10)
        p.setPen(pen)
        p.drawArc(r, 0, 360 * 16)
        pen = QPen(col, 10)
        pen.setCapStyle(Qt.RoundCap)
        p.setPen(pen)
        p.drawArc(r, 90 * 16, int(-self.pct * 3.6 * 16))
        f = QFont(self.font())
        f.setPixelSize(20)
        f.setBold(True)
        p.setFont(f)
        p.setPen(col if lvl == 2 else ink)
        p.drawText(r, Qt.AlignCenter, f"{self.pct:.0f}%")
        f.setPixelSize(13)
        p.setFont(f)
        p.setPen(ink)
        p.drawText(QRectF(0, 104, w, 20), Qt.AlignCenter, self.title)
        f.setBold(False)
        f.setPixelSize(11)
        p.setFont(f)
        p.setPen(muted)
        p.drawText(QRectF(4, 124, w - 8, 24), Qt.AlignHCenter | Qt.AlignTop | Qt.TextWordWrap, self.sub)


class DashboardPage(DotPage):
    def __init__(self, app):
        super().__init__()
        self.setObjectName("dashboard")
        self.app, self.cards = app, {}
        v = QVBoxLayout(self)
        v.setContentsMargins(30, 20, 20, 12)
        v.setSpacing(12)
        top = QHBoxLayout()
        top.addWidget(page_header("Bảng điều khiển"))
        top.addStretch(1)
        self.n_run = Badge("Đang chạy: 0", "mt")
        self.n_live = Badge("LIVE: 0", "pk")
        top.addWidget(self.n_run)
        top.addWidget(self.n_live)
        top.addSpacing(10)
        b1 = PrimaryPushButton("Chạy tất cả", self, FIF.PLAY)
        b1.clicked.connect(app.start_all)
        b2 = PushButton("Dừng tất cả", self, FIF.PAUSE)
        b2.clicked.connect(app.stop_all)
        top.addWidget(b1)
        top.addWidget(b2)
        bu = PushButton("Kiểm tra cập nhật", self, FIF.UPDATE)
        bu.clicked.connect(lambda: app.check_update(True))
        top.addWidget(bu)
        v.addLayout(top)
        self.banner = UpdateBanner(app)
        v.addWidget(self.banner)
        self.tool_card = ToolProgressCard()
        v.addWidget(self.tool_card)
        self.say = CaptionLabel("", self)
        self.say.setTextColor("#7C7488", "#B9B0C4")
        v.addWidget(self.say)
        self.sys_cfg = CaptionLabel("", self)
        self.sys_cfg.setTextColor("#7C7488", "#B9B0C4")
        self.sys_cfg.setWordWrap(True)
        v.addWidget(self.sys_cfg)
        self.gauge_row = QHBoxLayout()
        self.gauge_row.setSpacing(10)
        self.gauges = [Gauge(self) for _ in range(4)]
        for g in self.gauges:
            self.gauge_row.addWidget(g)
        self.sys_disk = CaptionLabel("", self)
        self.sys_disk.setTextColor("#7C7488", "#B9B0C4")
        v.addLayout(self.gauge_row)
        v.addWidget(self.sys_disk)
        self.holder = QWidget()
        self.lay = QVBoxLayout(self.holder)
        self.lay.setContentsMargins(0, 4, 10, 16)
        self.lay.setSpacing(12)
        v.addWidget(scroll_of(self.holder), 1)
        self.rebuild()

    def rebuild(self):
        while self.lay.count():
            it = self.lay.takeAt(0)
            if it.widget():
                it.widget().deleteLater()
        self.cards = {}
        groups = core.ordered_groups(self.app.cfg)
        for i, g in enumerate(groups):
            c = GroupCardW(self.app, g, i)
            self.lay.addWidget(c)
            self.cards[g["id"]] = c
            fade_in(c, 60 * min(i, 8))
        if not groups:
            self.lay.addWidget(BodyLabel("Chưa có nhóm nào — vào tab “Nhóm” để thêm."))
        self.lay.addStretch(1)
        self.update_view(self.app.engine.snapshot())

    def update_view(self, snap):
        eng = self.app.engine
        n_run = n_live = 0
        for gid, c in self.cards.items():
            s = snap.get(gid, {})
            running = eng.is_running(gid)
            n_run += running
            n_live += (s.get("state") == core.STATE_LIVE and running)
            c.update_view(s, running)
        self.tool_card.refresh()
        self.n_run.set(f"Đang chạy: {n_run}", "mt")
        self.n_live.set(f"LIVE: {n_live}", "pk" if n_live else "off")
        if any(snap.get(g, {}).get("state") == core.STATE_ERROR and eng.is_running(g) for g in self.cards):
            msg = "Có bé gặp lỗi rồi, mình xem nhật ký nha 🥺"
        elif n_live:
            msg = f"Có {n_live} nhóm đang LIVE rực rỡ nè 🎉"
        elif n_run:
            msg = "Hệ thống đang chạy ngoan ngoãn nè ✨"
        else:
            msg = "Chưa nhóm nào chạy, bấm “Chạy tất cả” nhé 🌼"
        if self.say.text() != msg:
            self.say.setText(msg)
        try:
            st = ngdep_sys.stats(os.path.join(core.app_dir(), core.REC_DIR))
            cfg = ngdep_sys.line_config(st)
            if self.sys_cfg.text() != cfg:
                self.sys_cfg.setText(cfg)
            gs = ngdep_sys.gauges(st)
            for g, d in zip(self.gauges, gs):
                g.setData(d["title"], d["pct"], d["sub"])
                g.setVisible(True)
            for g in self.gauges[len(gs):]:
                g.setVisible(False)
            self.sys_disk.setText(ngdep_sys.line_disk(st) if gs else "Chưa đọc được CPU/RAM (thiếu thư viện psutil).")
        except Exception:
            pass


# ============================================================
# TRANG 2: NHÓM
# ============================================================
class TargetCard(Card):
    """1 phiên live thêm = 1 token + cài đặt YouTube riêng."""

    def __init__(self, page, data):
        super().__init__()
        self.tid = data.get("id") or core.new_id()
        self.page = page
        v = QVBoxLayout(self)
        v.setContentsMargins(18, 12, 18, 14)
        head = QHBoxLayout()
        self.title = StrongBodyLabel("", self)
        head.addWidget(self.title)
        head.addStretch(1)
        rm = PushButton("Xoá phiên", self, FIF.DELETE)
        rm.clicked.connect(lambda: page.remove_target(self))
        head.addWidget(rm)
        v.addLayout(head)
        self.inner = SectionCard("", self)
        self.inner.title.hide()
        self.inner.setStyleSheet("background:transparent;")
        self.form = FormBuilder(page.mark_dirty)
        for f in TARGET_FIELDS:
            self.form.add_field(self.inner, *f)
        v.addWidget(self.inner)
        self.form.set_all({**data, **{k: data.get(k) or "default" for k in core.TARGET_SENTINEL}})

    def get(self):
        d = {"id": self.tid}
        for k, v in self.form.get_all().items():
            d[k] = v
        for k in core.TARGET_SENTINEL:
            d[k] = d.get(k) or "default"
        return d


class GroupsPage(DotPage):
    def __init__(self, app):
        super().__init__()
        self.setObjectName("groups")
        self.app, self.sel, self._loading = app, None, False
        root = QHBoxLayout(self)
        root.setContentsMargins(30, 20, 20, 12)
        root.setSpacing(16)

        # --- danh sách bên trái ---
        left = Card(self)
        left.setFixedWidth(250)
        lv = QVBoxLayout(left)
        lv.setContentsMargins(12, 14, 12, 12)
        lv.setSpacing(8)
        lv.addWidget(StrongBodyLabel("Danh sách nhóm", left))
        self.listw = ListWidget(left)
        self.listw.currentRowChanged.connect(self._on_row)
        lv.addWidget(self.listw, 1)
        b = PrimaryPushButton("Thêm nhóm", left, FIF.ADD)
        b.clicked.connect(self.add_group)
        lv.addWidget(b)
        r2 = QHBoxLayout()
        bd = PushButton("Nhân bản", left, FIF.COPY)
        bd.clicked.connect(self.dup_group)
        bx = PushButton("Xoá", left, FIF.DELETE)
        bx.clicked.connect(self.del_group)
        r2.addWidget(bd)
        r2.addWidget(bx)
        lv.addLayout(r2)
        r3 = QHBoxLayout()
        bu = PushButton("Lên", left, FIF.UP)
        bu.clicked.connect(lambda: self.move_cur(-1))
        bw = PushButton("Xuống", left, FIF.DOWN)
        bw.clicked.connect(lambda: self.move_cur(1))
        r3.addWidget(bu)
        r3.addWidget(bw)
        lv.addLayout(r3)
        root.addWidget(left)

        # --- bên phải: đầu trang + chế độ + tab ---
        right = QVBoxLayout()
        right.setSpacing(10)
        root.addLayout(right, 1)
        top = QHBoxLayout()
        self.title = TitleLabel("Chỉnh sửa nhóm", self)
        top.addWidget(self.title)
        top.addStretch(1)
        self.b_restart = PushButton("Kill && áp dụng", self, FIF.SYNC)
        self.b_restart.clicked.connect(self.restart_cur)
        self.b_revert = PushButton("Hoàn tác", self, FIF.HISTORY)
        self.b_revert.clicked.connect(self.revert)
        self.b_save = PrimaryPushButton("Lưu", self, FIF.SAVE)
        self.b_save.clicked.connect(self.save)
        for b in (self.b_restart, self.b_revert, self.b_save):
            top.addWidget(b)
        right.addLayout(top)

        mrow = QHBoxLayout()
        mrow.addWidget(StrongBodyLabel("Chế độ", self))
        self.mode_seg = SegmentedWidget(self)
        for key, text, _ in MODE_ITEMS:
            self.mode_seg.addItem(routeKey=key, text=text, onClick=lambda _=False, k=key: self.set_mode(k))
        mrow.addWidget(self.mode_seg)
        self.mode_hint = CaptionLabel("", self)
        self.mode_hint.setTextColor("#7C7488", "#B9B0C4")
        mrow.addWidget(self.mode_hint, 1)
        right.addLayout(mrow)

        self.tabs = TabbedForm(self)
        right.addWidget(self.tabs, 1)
        self.form = FormBuilder(self.mark_dirty)
        self.target_cards = []
        for tid, title, scope, sections in GROUP_TABS:
            self.tabs.add_tab(tid, title)
            for sec_title, fields in sections:
                card = SectionCard(sec_title)
                for f in fields:
                    self.form.add_field(card, *f)
                self.tabs.add_card(tid, card)
                if sec_title == "Stream key YouTube":
                    self._targets_card()
        self.tabs.finish()
        self._extras()
        self.mode = "youtube"
        self.refresh_list()

    # ---- thẻ phiên live thêm ----
    def _targets_card(self):
        self.tg_card = SectionCard("Phiên live thêm (nhiều kênh / nhiều stream key)")
        hint = CaptionLabel("Dùng chung 1 luồng streamlink, đẩy sang nhiều kênh hoặc nhiều stream key. "
                            "Mỗi phiên có token và cài đặt YouTube riêng; ô trống = theo nhóm.", self.tg_card)
        hint.setWordWrap(True)
        hint.setTextColor("#7C7488", "#B9B0C4")
        self.tg_card.vl.addWidget(hint)
        self.tg_box = QVBoxLayout()
        self.tg_box.setSpacing(10)
        self.tg_card.vl.addLayout(self.tg_box)
        add = PushButton("Thêm phiên live", self.tg_card, FIF.ADD)
        add.clicked.connect(self.add_target)
        self.tg_card.vl.addWidget(add, 0, Qt.AlignLeft)
        self.tabs.add_card("youtube", self.tg_card)

    def set_targets(self, lst):
        for c in self.target_cards:
            c.deleteLater()
        self.target_cards = []
        for t in lst:
            self._add_target_card(t)
        self._renumber()

    def _add_target_card(self, data):
        c = TargetCard(self, data)
        self.tg_box.addWidget(c)
        self.target_cards.append(c)

    def _renumber(self):
        for i, c in enumerate(self.target_cards, start=2):
            c.title.setText(f"Phiên {i}")

    def add_target(self):
        self._add_target_card({"id": core.new_id()})
        self._renumber()
        self.mark_dirty()

    def remove_target(self, c):
        self.target_cards.remove(c)
        c.deleteLater()
        self._renumber()
        self.mark_dirty()

    def get_targets(self):
        return core.clean_targets([c.get() for c in self.target_cards])

    # ---- tiện ích riêng từng ô ----
    def _extras(self):
        f = self.form
        tok = f.w["token_file"]
        tok.add_button("Kiểm tra", self.check_token, FIF.ACCEPT)
        tok.add_button("Thêm tài khoản…", self.add_account, FIF.PEOPLE)
        self.tok_lbl = CaptionLabel("", self)
        f.rows["token_file"].layout().addWidget(self.tok_lbl)
        self.prev_lbl = CaptionLabel("", self)
        self.prev_lbl.setTextColor(ACCENT, "#B79CF2")
        f.rows["title_template"].layout().addWidget(self.prev_lbl)
        hb = QHBoxLayout()
        b = PushButton("Kiểm tra TikTok có đang live không", self, FIF.VIDEO)
        b.clicked.connect(self.check_tiktok)
        hb.addWidget(b)
        self.tt_lbl = CaptionLabel("", self)
        hb.addWidget(self.tt_lbl)
        hb.addStretch(1)
        f.rows["tiktok_username"].layout().addLayout(hb)
        for k in ("title_template", "name", "tiktok_username"):
            f.w[k].textChanged.connect(self.update_preview)
        # xem trước lệnh + nút trợ giúp ở tab Nâng cao
        adv = f.rows["ffmpeg_cmd"].layout()
        hb2 = QHBoxLayout()
        b1 = PushButton("Lấy lệnh chung làm mẫu", self)
        b1.clicked.connect(self.fill_from_global)
        b2 = PushButton("Xoá (dùng lệnh chung)", self)
        b2.clicked.connect(self.clear_cmds)
        hb2.addWidget(b1)
        hb2.addWidget(b2)
        hb2.addStretch(1)
        adv.addLayout(hb2)
        self.cmd_lbl = CaptionLabel("", self)
        self.cmd_lbl.setWordWrap(True)
        self.cmd_lbl.setFont(mono_font(9))
        self.cmd_lbl.setTextInteractionFlags(Qt.TextSelectableByMouse)
        adv.addWidget(StrongBodyLabel("Lệnh sẽ chạy"))
        adv.addWidget(self.cmd_lbl)
        for k in ("streamlink_cmd", "ffmpeg_cmd", "quality", "tiktok_username", "live_plugin_dir"):
            w = f.w[k]
            sig = w.textChanged if hasattr(w, "textChanged") else w.line.textChanged
            sig.connect(self.update_cmd_preview)

    def fill_from_global(self):
        S = self.app.cfg["settings"]
        self.form.setters["streamlink_cmd"](S.get("streamlink_cmd") or core.DEFAULT_SL)
        self.form.setters["ffmpeg_cmd"](S.get("ffmpeg_cmd") or core.DEFAULT_FF)

    def clear_cmds(self):
        self.form.setters["streamlink_cmd"]("")
        self.form.setters["ffmpeg_cmd"]("")

    def update_cmd_preview(self, *_):
        d = norm_group(self.form.get_all())
        d["mode"] = self.mode
        S = self.app.cfg["settings"]
        d["tiktok_username"] = core.parse_username(d["tiktok_username"]) or "username"
        if d["quality"] in ("", "default"):
            d["quality"] = S["default_quality"]
        if d["record_format"] not in core.RECORD_FORMATS:
            d["record_format"] = S.get("default_record_format") or "mkv"
        try:
            txt = core.build_stream_command(d, S, "STREAM_KEY")
        except Exception as e:
            txt = f"(lệnh không hợp lệ: {e})"
        self.cmd_lbl.setText(txt)

    def update_preview(self, *_):
        d = self.form.get_all()
        S = self.app.cfg["settings"]
        try:
            t = core.render_template(d["title_template"], d["name"], core.parse_username(d["tiktok_username"]), S["date_format"])
        except Exception:
            t = "(mẫu không hợp lệ)"
        self.prev_lbl.setText(f"Xem trước: {t[:100]}    ({len(t)}/100 ký tự)")

    # ---- chế độ ----
    def set_mode(self, m, mark=True):
        if m == self.mode and not mark:
            pass
        self.mode = m
        self.mode_seg.setCurrentItem(m)
        self.mode_hint.setText({m_[0]: m_[2] for m_ in MODE_ITEMS}[m])
        for tid, title, scope, _ in GROUP_TABS:
            self.tabs.set_visible(tid, scope_visible(scope, m))
        if mark:
            self.mark_dirty()
        self.update_cmd_preview()

    # ---- danh sách ----
    def refresh_list(self):
        self._loading = True
        self.listw.clear()
        self._ids = []
        for g in core.ordered_groups(self.app.cfg):
            dot = "●" if g.get("enabled", True) else "○"
            it = QListWidgetItem(f"{dot}   {g['name'] or '(chưa đặt tên)'}")
            self.listw.addItem(it)
            self._ids.append(g["id"])
        self._loading = False
        if self.sel not in self._ids:
            self.sel = self._ids[0] if self._ids else None
            if self.sel:
                self.revert()
        if self.sel in self._ids:
            self._loading = True
            self.listw.setCurrentRow(self._ids.index(self.sel))
            self._loading = False

    def _on_row(self, row):
        if self._loading or row < 0 or row >= len(self._ids):
            return
        gid = self._ids[row]
        if gid != self.sel:
            self.select(gid)

    def cur(self):
        return next((g for g in self.app.cfg["groups"] if g["id"] == self.sel), None)

    def mark_dirty(self, *_):
        pass

    def dirty(self):
        g = self.cur()
        if not g or self._loading:
            return False
        d = norm_group(self.form.get_all())
        d["mode"] = self.mode
        return d != norm_group(g) or self.get_targets() != core.clean_targets(g.get("extra_targets"))

    def select(self, gid):
        if gid != self.sel and self.dirty():
            r = ask3(self.app, "Chưa lưu", "Nhóm hiện tại có thay đổi chưa lưu.", "Lưu rồi chuyển", "Bỏ thay đổi")
            if r is None:
                self._reselect()
                return
            if r and not self.save():
                self._reselect()
                return
        self.sel = gid
        self.revert()
        self._reselect()

    def _reselect(self):
        if self.sel in getattr(self, "_ids", []):
            self._loading = True
            self.listw.setCurrentRow(self._ids.index(self.sel))
            self._loading = False

    def revert(self):
        g = self.cur()
        if not g:
            return
        self._loading = True
        try:
            self.form.set_all(norm_group(g))
            self.set_targets(core.clean_targets(g.get("extra_targets")))
            self.set_mode(core.group_mode(g), mark=False)
            self.title.setText(g["name"] or "Nhóm mới")
            self.tok_lbl.setText("")
            self.tt_lbl.setText("")
            self.update_preview()
        finally:
            self._loading = False
        self.update_cmd_preview()
        fade_in(self.tabs, 0, 260)

    def restart_cur(self):
        g = self.cur()
        if not g:
            return
        if not self.app.engine.is_running(g["id"]):
            toast(self.app, "Nhóm này chưa chạy — bấm Chạy ở Bảng điều khiển", "warn")
            return
        if self.dirty() and not self.save():
            return
        self.app.restart_group(g["id"], confirm=False)
        toast(self.app, "Đang kill stream và chạy lại để áp dụng…", "warn")

    # ---- lưu ----
    def save(self):
        g = self.cur()
        if not g:
            return False
        d = norm_group(self.form.get_all())
        d["mode"] = self.mode
        d["tiktok_username"] = core.parse_username(d["tiktok_username"])
        errs = []
        if not d["name"]:
            errs.append("Tên nhóm không được trống.")
        if not d["tiktok_username"]:
            errs.append("TikTok username không được trống.")
        yt = d["mode"] != "record"
        rec = d["mode"] != "youtube"
        if yt and not d["token_file"]:
            errs.append("Chưa kết nối tài khoản YouTube (tab YouTube → “Thêm tài khoản…” hoặc chọn file token).")
        if yt and d["ffmpeg_cmd"] and "{key}" not in d["ffmpeg_cmd"]:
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
                       or core.clean_targets(g.get("extra_targets")) != targets)
        g.update(d)
        g["extra_targets"] = targets
        core.sync_mode(g)
        core.save_config(self.app.cfg)
        self.app.on_groups_changed()
        self.revert()
        if self.app.engine.is_running(g["id"]) and key_changed:
            toast(self.app, "Đã lưu — bấm “Kill & áp dụng” để nhóm đang chạy dùng cấu hình mới", "warn")
        else:
            toast(self.app, "Đã lưu")
        return True

    # ---- thao tác ----
    def add_group(self):
        if self.dirty() and not self.save():
            return
        info = NewGroupDialog.ask(self.app)
        if not info:
            return
        g = core.make_group(title_template="《{date}》 {name}", quality="default", **info)
        self.app.cfg["groups"].append(g)
        core.save_config(self.app.cfg)
        self.sel = g["id"]
        self.app.on_groups_changed()
        self.revert()
        toast(self.app, "Đã thêm nhóm — chỉnh thêm nếu cần rồi bấm Chạy ở Bảng điều khiển")

    def move_cur(self, delta):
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
        toast(self.app, "Đã nhân bản (giữ nguyên TikTok username) — chỉnh token / tên stream key rồi Lưu", "warn")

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
        name = (self.form.get_all().get("name") or "").strip() or "youtube"

        def done(rel):
            self.form.setters["token_file"](rel)
            self.check_token()
        choose_account(self.app, name, done, lambda t, c: self._tok_status(t, c))

    def _tok_status(self, text, color=None):
        self.tok_lbl.setText(text)
        self.tok_lbl.setStyleSheet(f"color:{color};" if color else "")

    def check_token(self):
        path = self.form.get_all()["token_file"]
        if not path:
            self._tok_status("Chưa chọn file token.")
            return
        self._tok_status("Đang kiểm tra…")

        def work():
            try:
                ch = core.test_token(path)
                self.app.post(lambda: self._tok_status(f"✓ Token hợp lệ — kênh: {ch}", GREEN))
            except Exception as e:
                msg = str(e)[:180]
                self.app.post(lambda: self._tok_status(f"✗ {msg}", RED))
        threading.Thread(target=work, daemon=True).start()

    def check_tiktok(self):
        user = core.parse_username(self.form.get_all()["tiktok_username"])
        if not user:
            self.tt_lbl.setText("Chưa nhập username.")
            return
        self.tt_lbl.setText("Đang kiểm tra…")
        self.tt_lbl.setStyleSheet("")

        def work():
            ok = core.check_tiktok_live(user)

            def show():
                self.tt_lbl.setText("● Đang LIVE" if ok else "○ Chưa live")
                self.tt_lbl.setStyleSheet(f"color:{RED};" if ok else "")
            self.app.post(show)
        threading.Thread(target=work, daemon=True).start()


# ============================================================
# HỘP THOẠI: TÀI KHOẢN YOUTUBE + THÊM NHÓM
# ============================================================
def unique_token_name(name):
    folder = os.path.join(core.app_dir(), core.TOKEN_DIR)
    taken = {os.path.splitext(n)[0] for n in os.listdir(folder)} if os.path.isdir(folder) else set()
    name = (name or "").strip() or "youtube"
    base, k = name, 2
    while core._safe_filename(name) in taken:
        name, k = f"{base}_{k}", k + 1
    return name


def choose_account(app, name_hint, on_done, on_status=None):
    """Chọn cách có token YouTube: đăng nhập Google (client gắn sẵn) / nhập file token."""
    builtin = core.has_builtin_login()
    labels, acts = [], []
    if builtin:
        labels.append("Đăng nhập Google")
        acts.append("builtin")
    labels += ["Nhập file token…"]
    acts += ["token"]
    text = (("• Đăng nhập Google: mở trình duyệt, đăng nhập đúng kênh — nhanh nhất.\n" if builtin else
             "• Bản app này chưa có đăng nhập Google sẵn, hãy nhập file token.\n")
            + "• Nhập file token: chọn file token.json có sẵn, ví dụ file đã dùng ở app Android.")
    r = choose(app, "Kết nối tài khoản YouTube", text, labels)
    act = acts[r] if r is not None else None
    if act is None:
        return
    src = None
    if act == "token":
        src, _ = QFileDialog.getOpenFileName(app, "Chọn file token (.json)",
                                             "", JSON_FILTER)
        if not src:
            return
    nm = unique_token_name(name_hint)
    if on_status:
        on_status("Đang mở trình duyệt… hãy đăng nhập và cho phép quyền (tối đa 5 phút)." if act != "token"
                  else "Đang nhập token…", None)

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


class NewGroupDialog(MessageBoxBase):
    def __init__(self, app):
        super().__init__(app)
        self.app_, self.token = app, ""
        self.viewLayout.addWidget(SubtitleLabel("Thêm nhóm mới", self))
        c = CaptionLabel("Mỗi nhóm = 1 tài khoản TikTok. Chọn xem nhóm sẽ làm gì với buổi live.", self)
        c.setTextColor("#7C7488", "#B9B0C4")
        self.viewLayout.addWidget(c)
        self.v_name = LineEdit(self)
        self.v_user = LineEdit(self)
        self.v_user.setPlaceholderText("ví dụ new.world.019 (dán cả link cũng được)")
        for lab, w in (("Tên nhóm", self.v_name), ("TikTok username", self.v_user)):
            self.viewLayout.addWidget(StrongBodyLabel(lab, self))
            self.viewLayout.addWidget(w)
        self.viewLayout.addWidget(StrongBodyLabel("Chế độ", self))
        self.seg = SegmentedWidget(self)
        for key, text, _ in MODE_ITEMS:
            self.seg.addItem(routeKey=key, text=text, onClick=lambda _=False, k=key: self.set_mode(k))
        self.viewLayout.addWidget(self.seg)
        self.mode_hint = CaptionLabel("", self)
        self.viewLayout.addWidget(self.mode_hint)

        self.rec_box = QWidget(self)
        rv = QVBoxLayout(self.rec_box)
        rv.setContentsMargins(0, 4, 0, 0)
        rv.addWidget(StrongBodyLabel("Thư mục lưu video", self.rec_box))
        self.rec_dir = PathEdit("dir", None, False, True, None, self.rec_box)
        rv.addWidget(self.rec_dir)
        h = CaptionLabel("Để trống = thư mục recordings\\<tên nhóm> cạnh file exe.", self.rec_box)
        h.setTextColor("#7C7488", "#B9B0C4")
        rv.addWidget(h)
        self.viewLayout.addWidget(self.rec_box)

        self.yt_box = QWidget(self)
        yv = QVBoxLayout(self.yt_box)
        yv.setContentsMargins(0, 4, 0, 0)
        yv.addWidget(StrongBodyLabel("Tài khoản YouTube", self.yt_box))
        row = QHBoxLayout()
        b = PushButton("Kết nối…", self.yt_box, FIF.PEOPLE)
        b.clicked.connect(self.connect_account)
        row.addWidget(b)
        self.tok_lb = CaptionLabel("Chưa kết nối (có thể làm sau trong tab YouTube của nhóm).", self.yt_box)
        self.tok_lb.setWordWrap(True)
        row.addWidget(self.tok_lb, 1)
        yv.addLayout(row)
        self.viewLayout.addWidget(self.yt_box)

        self.err = CaptionLabel("", self)
        self.err.setStyleSheet(f"color:{RED};")
        self.err.setWordWrap(True)
        self.viewLayout.addWidget(self.err)
        self.yesButton.setText("Tạo nhóm")
        self.cancelButton.setText("Huỷ")
        self.widget.setMinimumWidth(500)
        self.mode = "youtube"
        self.set_mode("youtube")

    def set_mode(self, m):
        self.mode = m
        self.seg.setCurrentItem(m)
        self.mode_hint.setText({k: d for k, _, d in MODE_ITEMS}[m])
        self.rec_box.setVisible(m in ("record", "both"))
        self.yt_box.setVisible(m in ("youtube", "both"))

    def connect_account(self):
        def status(t, c):
            self.tok_lb.setText(t)
            self.tok_lb.setStyleSheet(f"color:{c};" if c else "")

        def done(rel):
            self.token = rel
            status(f"✓ Đã kết nối: {rel}", GREEN)
        choose_account(self.app_, self.v_name.text().strip() or "youtube", done, status)

    def validate(self):
        name, user = self.v_name.text().strip(), core.parse_username(self.v_user.text())
        if not name:
            self.err.setText("Tên nhóm không được trống.")
            return False
        if any(g["name"].lower() == name.lower() for g in self.app_.cfg["groups"]):
            self.err.setText(f"Đã có nhóm tên “{name}”.")
            return False
        if not user:
            self.err.setText("TikTok username không được trống.")
            return False
        rd = self.rec_dir.text() if self.mode != "youtube" else ""
        if rd and (core.has_cmd_unsafe(rd) or any(ch in rd for ch in "|[]'")):
            self.err.setText("Đường dẫn thư mục có ký tự không hợp lệ (& | < > ^ % \" [ ] ').")
            return False
        self.result = {"name": name, "tiktok_username": user, "mode": self.mode, "record_dir": rd,
                       "token_file": self.token if self.mode != "record" else ""}
        return True

    @classmethod
    def ask(cls, app):
        d = cls(app)
        d.result = None
        return d.result if d.exec_() and d.result else None


# ============================================================
# TRANG 3: NHẬT KÝ
# ============================================================
class LogPage(DotPage):
    MAX = 4000

    def __init__(self, app):
        super().__init__()
        self.setObjectName("logs")
        self.app = app
        v = QVBoxLayout(self)
        v.setContentsMargins(30, 20, 20, 12)
        v.setSpacing(10)
        top = QHBoxLayout()
        top.addWidget(page_header("Nhật ký"))
        top.addStretch(1)
        self.filter = MultiCombo([("Tất cả", "")])
        self.filter.currentIndexChanged.connect(lambda *_: self.render())
        top.addWidget(self.filter)
        top.addWidget(CaptionLabel("Tự cuộn"))
        self.auto = SwitchButton()
        self.auto.setOnText("")
        self.auto.setOffText("")
        self.auto.setChecked(True)
        top.addWidget(self.auto)
        for text, icon, cb in (("Xoá", FIF.DELETE, self.clear), ("Lưu ra file", FIF.SAVE, self.export),
                               ("Mở ngdep.log", FIF.DOCUMENT, self.open_file)):
            b = PushButton(text, self, icon)
            b.clicked.connect(cb)
            top.addWidget(b)
        v.addLayout(top)
        self.box = PlainTextEdit(self)
        self.box.setReadOnly(True)
        self.box.setMaximumBlockCount(self.MAX)
        self.box.setLineWrapMode(PlainTextEdit.NoWrap)
        self.box.setFont(mono_font())
        v.addWidget(self.box, 1)
        self.refresh_filter()

    def refresh_filter(self):
        cur = self.filter.value()
        opts = [("Tất cả", "")] + [(g["name"], g["name"]) for g in self.app.cfg["groups"]]
        self.filter.blockSignals(True)
        self.filter.clear()
        self.filter.vals = []
        for l, val in opts:
            self.filter.addItem(l)
            self.filter.vals.append(val)
        self.filter.setv(cur)
        self.filter.blockSignals(False)

    def _match(self, e):
        f = self.filter.value()
        return not f or e[1] == f

    def _html(self, e):
        ts, tag, msg, lvl = e
        col = LEVEL_COLOR.get(lvl)
        m = html.escape(msg)
        if col:
            m = f'<span style="color:{col}">{m}</span>'
        return (f'<span style="color:{muted_color()}">[{ts}]</span> '
                f'<span style="color:{ACCENT if not isDarkTheme() else "#B79CF2"}">[{html.escape(tag)}]</span> {m}')

    def append_many(self, items):
        for e in items:
            self.app.log_entries.append(e)
            if self._match(e):
                self.box.appendHtml(self._html(e))
        if len(self.app.log_entries) > self.MAX:
            del self.app.log_entries[:500]
        if self.auto.isChecked():
            sb = self.box.verticalScrollBar()
            sb.setValue(sb.maximum())

    def render(self):
        self.box.clear()
        for e in self.app.log_entries[-self.MAX:]:
            if self._match(e):
                self.box.appendHtml(self._html(e))

    def clear(self):
        self.app.log_entries.clear()
        self.box.clear()

    def export(self):
        p, _ = QFileDialog.getSaveFileName(self, "Lưu nhật ký", "nekorecord-log.txt", "Text (*.txt)")
        if p:
            with open(p, "w", encoding="utf-8") as f:
                for ts, tag, msg, lvl in self.app.log_entries:
                    f.write(f"[{ts}] [{tag}] {msg}\n")

    def open_file(self):
        if os.path.isfile(core.LOG_FILE):
            QDesktopServices.openUrl(QUrl.fromLocalFile(core.LOG_FILE))


# ============================================================
# TRANG 4: LOG STREAM (streamlink / ffmpeg)
# ============================================================
class ProcLogPage(DotPage):
    MAX = core.PROC_LOG_MAX
    VIEWS = [("Cả hai (chia đôi)", "both"), ("Chỉ streamlink", "streamlink"), ("Chỉ ffmpeg", "ffmpeg")]

    def __init__(self, app):
        super().__init__()
        self.setObjectName("proclogs")
        self.app = app
        self.seq = {k: 0 for k in core.PROC_KINDS}
        self.lines = {k: 0 for k in core.PROC_KINDS}
        self.boxes, self.panes, self.cnts = {}, {}, {}
        self._info = None
        v = QVBoxLayout(self)
        v.setContentsMargins(30, 20, 20, 12)
        v.setSpacing(10)
        top = QHBoxLayout()
        top.addWidget(page_header("Log stream", "Đầu ra của streamlink và ffmpeg theo từng nhóm"))
        top.addStretch(1)
        top.addWidget(CaptionLabel("Tự cuộn"))
        self.auto = SwitchButton()
        self.auto.setOnText("")
        self.auto.setOffText("")
        self.auto.setChecked(True)
        top.addWidget(self.auto)
        b1 = PushButton("Xoá khung", self, FIF.DELETE)
        b1.clicked.connect(self.clear)
        b2 = PushButton("Lưu ra file", self, FIF.SAVE)
        b2.clicked.connect(self.export)
        top.addWidget(b1)
        top.addWidget(b2)
        v.addLayout(top)
        bar = QHBoxLayout()
        bar.addWidget(CaptionLabel("Nhóm"))
        self.cb_group = MultiCombo([("(chưa có nhóm)", "")])
        self.cb_group.currentIndexChanged.connect(lambda *_: self.select(self.cb_group.value()))
        bar.addWidget(self.cb_group)
        bar.addSpacing(12)
        bar.addWidget(CaptionLabel("Hiển thị"))
        self.cb_view = MultiCombo(self.VIEWS)
        self.cb_view.currentIndexChanged.connect(lambda *_: self.layout_panes())
        bar.addWidget(self.cb_view)
        bar.addStretch(1)
        self.state_lb = Badge("", "off")
        bar.addWidget(self.state_lb)
        v.addLayout(bar)
        self.info = CaptionLabel("", self)
        self.info.setWordWrap(True)
        self.info.setTextColor("#7C7488", "#B9B0C4")
        v.addWidget(self.info)
        self.holder = QVBoxLayout()
        self.holder.setSpacing(8)
        v.addLayout(self.holder, 1)
        for k in core.PROC_KINDS:
            self._make_pane(k)
        self.layout_panes()
        self.refresh_groups()

    def _make_pane(self, kind):
        pane = QWidget(self)
        pv = QVBoxLayout(pane)
        pv.setContentsMargins(0, 0, 0, 0)
        pv.setSpacing(4)
        head = QHBoxLayout()
        head.addWidget(StrongBodyLabel(kind, pane))
        cnt = CaptionLabel("", pane)
        head.addWidget(cnt)
        head.addStretch(1)
        pv.addLayout(head)
        box = PlainTextEdit(pane)
        box.setReadOnly(True)
        box.setMaximumBlockCount(self.MAX)
        box.setLineWrapMode(PlainTextEdit.NoWrap)
        box.setFont(mono_font())
        pv.addWidget(box, 1)
        self.holder.addWidget(pane, 1)
        self.panes[kind], self.boxes[kind], self.cnts[kind] = pane, box, cnt

    def layout_panes(self):
        view = self.cb_view.value()
        for k, p in self.panes.items():
            p.setVisible(view in ("both", k))

    def refresh_groups(self):
        groups = core.ordered_groups(self.app.cfg)
        items = [(g["name"] or "(chưa đặt tên)", g["id"]) for g in groups] or [("(chưa có nhóm)", "")]
        self.cb_group.blockSignals(True)
        self.cb_group.clear()
        self.cb_group.vals = []
        for l, val in items:
            self.cb_group.addItem(l)
            self.cb_group.vals.append(val)
        ids = [val for _, val in items]
        cur = self.app.proc_gid
        if cur not in ids:
            run = [g["id"] for g in groups if self.app.engine.is_running(g["id"])]
            cur = run[0] if run else (ids[0] if ids and ids[0] else None)
            self.app.proc_gid = cur
            self._reset_view()
        self.cb_group.setv(cur or "")
        self.cb_group.blockSignals(False)

    def select(self, gid):
        if not gid:
            return
        self.app.proc_gid = gid
        self.cb_group.blockSignals(True)
        self.cb_group.setv(gid)
        self.cb_group.blockSignals(False)
        self._reset_view()
        self.refresh()

    def _reset_view(self):
        for k, box in self.boxes.items():
            box.clear()
            self.seq[k], self.lines[k] = 0, 0
            self.cnts[k].setText("")

    def _append(self, kind, items):
        box = self.boxes[kind]
        for _, ts, text, lvl in items:
            col = LEVEL_COLOR.get(lvl)
            t = html.escape(text)
            if col:
                t = f'<span style="color:{col}">{t}</span>'
            box.appendHtml(f'<span style="color:{muted_color()}">[{ts}]</span> {t}')
        self.lines[kind] = min(self.MAX, self.lines[kind] + len(items))
        if self.auto.isChecked():
            sb = box.verticalScrollBar()
            sb.setValue(sb.maximum())

    def refresh(self):
        gid, eng = self.app.proc_gid, self.app.engine
        S = self.app.cfg["settings"]
        if not gid or eng.group(gid) is None:
            self.state_lb.set("", "off")
            return
        for k in core.PROC_KINDS:
            r = eng.proc_log(gid, k, self.seq[k])
            if r["items"]:
                self._append(k, r["items"])
            self.seq[k] = r["last"]
            self.cnts[k].setText(f"{self.lines[k]}/{self.MAX} dòng")
        state = eng.state_of(gid)
        text, key = STATE_STYLE.get(state, STATE_STYLE[core.STATE_STOPPED])
        self.state_lb.set(text if eng.is_running(gid) else "Đã dừng", key if eng.is_running(gid) else "off")
        if S.get("show_cmd"):
            info = ("Đang bật “Hiện cửa sổ CMD” (Cài đặt) nên log hiện trong cửa sổ CMD, không lấy vào đây được. "
                    "Tắt mục đó rồi “Kill & áp dụng” nhóm để xem log ở trang này.")
        else:
            info = ("Mỗi loại giữ tối đa 100 dòng gần nhất. Lệnh ffmpeg mặc định dùng -loglevel error nên chỉ hiện lỗi; "
                    "muốn xem nhiều hơn hãy đổi sang -loglevel warning (hoặc info).")
        if info != self._info:
            self._info = info
            self.info.setText(info)

    def clear(self):
        gid = self.app.proc_gid
        for k, box in self.boxes.items():
            box.clear()
            self.lines[k] = 0
            if gid:
                self.seq[k] = self.app.engine.proc_log(gid, k, 10 ** 12)["last"]
            self.cnts[k].setText("")

    def export(self):
        gid = self.app.proc_gid
        g = self.app.engine.group(gid) if gid else None
        if not g:
            return
        p, _ = QFileDialog.getSaveFileName(self, "Lưu log stream", f"log-stream-{g['name']}.txt", "Text (*.txt)")
        if p:
            with open(p, "w", encoding="utf-8") as f:
                for k in core.PROC_KINDS:
                    f.write(f"===== {k} =====\n{self.app.engine.proc_log_text(gid, k)}\n")


# ============================================================
# TRANG 5: CÀI ĐẶT
# ============================================================
class SettingsPage(DotPage):
    def __init__(self, app):
        super().__init__()
        self.setObjectName("settings")
        self.app = app
        v = QVBoxLayout(self)
        v.setContentsMargins(30, 20, 20, 12)
        v.setSpacing(10)
        top = QHBoxLayout()
        top.addWidget(page_header("Cài đặt chung"))
        top.addStretch(1)
        b0 = PushButton("Mở thư mục app", self, FIF.FOLDER)
        b0.clicked.connect(lambda: QDesktopServices.openUrl(QUrl.fromLocalFile(core.app_dir())))
        b1 = PushButton("Khôi phục mặc định", self, FIF.HISTORY)
        b1.clicked.connect(self.reset)
        b2 = PrimaryPushButton("Lưu cài đặt", self, FIF.SAVE)
        b2.clicked.connect(self.save)
        for b in (b0, b1, b2):
            top.addWidget(b)
        v.addLayout(top)
        self.tabs = TabbedForm(self)
        v.addWidget(self.tabs, 1)
        self.form = FormBuilder()
        for tid, title, sections in SETTINGS_TABS:
            self.tabs.add_tab(tid, title)
            if tid == "update":
                self.upd_card = UpdateCard(app)
                self.tabs.add_card(tid, self.upd_card)
            if tid == "backup":
                self.tabs.add_card(tid, BackupCard(app))
            for sec_title, fields in sections:
                card = SectionCard(sec_title)
                for f in fields:
                    self.form.add_field(card, *f)
                self.tabs.add_card(tid, card)
        self.tabs.finish()
        self.form.set_all(app.cfg["settings"])
        adv = self.form.rows["ffmpeg_cmd"].layout()
        hb = QHBoxLayout()
        b = PushButton("Khôi phục lệnh mặc định", self)
        b.clicked.connect(self.restore_cmds)
        hb.addWidget(b)
        hb.addStretch(1)
        adv.addLayout(hb)
        adv.addWidget(StrongBodyLabel("Lệnh mẫu sẽ chạy"))
        self.prev = CaptionLabel("", self)
        self.prev.setWordWrap(True)
        self.prev.setFont(mono_font(9))
        self.prev.setTextInteractionFlags(Qt.TextSelectableByMouse)
        adv.addWidget(self.prev)
        for k in ("streamlink_cmd", "ffmpeg_cmd"):
            self.form.w[k].textChanged.connect(self.update_preview)
        self.update_preview()

    def restore_cmds(self):
        self.form.setters["streamlink_cmd"](core.DEFAULT_SL)
        self.form.setters["ffmpeg_cmd"](core.DEFAULT_FF)

    def update_preview(self, *_):
        S = dict(self.app.cfg["settings"])
        try:
            S.update(self.form.get_all())
            g = core.make_group(name="NHOM MAU", tiktok_username="username", quality=S.get("default_quality", "best"))
            txt = core.build_stream_command(g, S, "STREAM_KEY")
        except Exception as e:
            txt = f"(lệnh không hợp lệ: {e})"
        self.prev.setText(txt)

    def reset(self):
        if ask2(self.app, "Khôi phục", "Đưa toàn bộ ô nhập về giá trị mặc định?\n(Chưa lưu cho tới khi bạn bấm Lưu)", "Khôi phục"):
            self.form.set_all(core.DEFAULT_SETTINGS)

    def save(self):
        d = self.form.get_all()
        for k, mn in INT_KEYS.items():
            try:
                val = int(str(d[k]).strip())
                if val < mn:
                    raise ValueError
                d[k] = val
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
            self.form.setters["web_password"](d["web_password"])
            gen = True
        old_theme = self.app.cfg["settings"].get("appearance")
        self.app.cfg["settings"].update(d)
        core.save_config(self.app.cfg)
        self.app.groups.update_preview()
        self.app.groups.update_cmd_preview()
        self.app.dashboard.rebuild()
        web_msg = self.app.web_apply()
        msg, kind = "Đã lưu — áp dụng ngay cho các vòng lặp tiếp theo", "success"
        if d.get("web_enabled"):
            if web_msg == "on":
                msg = "Đã lưu — web đang chạy ở cổng %s" % d["web_port"]
                if gen:
                    msg += f" — mật khẩu mới: {d['web_password']}"
            else:
                msg, kind = "Đã lưu, nhưng web chưa bật: " + str(web_msg), "warn"
        if d.get("appearance") != old_theme:
            self.app.apply_theme()
        toast(self.app, msg, kind)


# ============================================================
# TRANG 6: GIỚI THIỆU
# ============================================================
class AboutPage(DotPage):
    def __init__(self, app):
        super().__init__()
        self.setObjectName("about")
        v = QVBoxLayout(self)
        v.setContentsMargins(30, 20, 20, 12)
        v.setSpacing(12)
        v.addWidget(page_header("Giới thiệu"))
        card = Card(self)
        cv = QVBoxLayout(card)
        cv.setContentsMargins(28, 24, 28, 24)
        cv.setSpacing(6)
        lg = QPixmap(core.resource_path("logo.png"))
        if not lg.isNull():
            lb = BodyLabel(card)
            lb.setPixmap(lg.scaled(96, 96, Qt.KeepAspectRatio, Qt.SmoothTransformation))
            cv.addWidget(lb)
        ver = "" if core.APP_VERSION == "dev" else f"  {core.APP_VERSION}"
        cv.addWidget(TitleLabel("NekoRecord" + ver, card))
        sub = CaptionLabel("Tự động ghi và phát lại TikTok live — lưu về ổ cứng và/hoặc đẩy lên YouTube", card)
        sub.setTextColor("#7C7488", "#B9B0C4")
        cv.addWidget(sub)
        cv.addSpacing(14)
        cv.addWidget(CaptionLabel("Nhà phát triển", card))
        cv.addWidget(SubtitleLabel(core.DEV_INFO["name"], card))
        row = QHBoxLayout()
        for label, url in core.DEV_INFO["links"]:
            b = PushButton(label, card, FIF.LINK)
            b.clicked.connect(lambda _=False, u=url: webbrowser.open(u))
            row.addWidget(b)
        row.addStretch(1)
        cv.addLayout(row)
        v.addWidget(card)
        v.addStretch(1)


# ============================================================
# CỬA SỔ CHÍNH
# ============================================================
class App(FluentWindow):
    def __init__(self):
        cfg = core.load_config()
        self._set_theme_from(cfg)          # đặt theme TRƯỚC khi dựng cửa sổ để thanh tiêu đề lấy đúng màu
        super().__init__()
        self.cfg = cfg
        self.engine = core.Engine(self.cfg)
        self._ui_q = queue.Queue()
        self.log_entries = []
        self.proc_gid = None
        self._tick_n = 0
        self._force_close = False
        self.upd = {"phase": "idle", "info": None, "done": 0, "total": 0, "err": None, "ready": None}
        self.fix_titlebar()
        self.setCustomBackgroundColor(QColor(CREAM['bg']), QColor(COCOA['bg']))
        self.setWindowTitle("NekoRecord" + ("" if core.APP_VERSION == "dev" else f" {core.APP_VERSION}"))
        for ico in (core.resource_path("icon.ico"), os.path.join(core.app_dir(), "icon.ico"), core.resource_path("logo.png")):
            if os.path.isfile(ico):
                self.setWindowIcon(QIcon(ico))
                break
        scr = QApplication.primaryScreen().availableGeometry()
        w, h = min(1240, scr.width() - 60), min(800, scr.height() - 80)
        self.resize(w, h)
        self.setMinimumSize(min(980, w), min(620, h))
        self.move(scr.x() + (scr.width() - w) // 2, scr.y() + max(0, (scr.height() - h) // 3))
        self.navigationInterface.setExpandWidth(210)

        self.web = ngdep_web.WebServer(self.engine, on_change=lambda: self.post(self.on_groups_changed),
                                       on_settings=lambda: self.post(self.on_settings_changed),
                                       restart_app=lambda: self.post(self.restart_app))
        self.web.start()

        self.dashboard = DashboardPage(self)
        self.groups = GroupsPage(self)
        self.log_page = LogPage(self)
        self.proc_page = ProcLogPage(self)
        self.settings_page = SettingsPage(self)
        self.about_page = AboutPage(self)
        self.addSubInterface(self.dashboard, FIF.HOME, "Điều khiển")
        self.addSubInterface(self.groups, FIF.PEOPLE, "Nhóm")
        self.addSubInterface(self.log_page, FIF.DOCUMENT, "Nhật ký")
        self.addSubInterface(self.proc_page, FIF.COMMAND_PROMPT, "Log stream")
        self.addSubInterface(self.settings_page, FIF.SETTING, "Cài đặt", NavigationItemPosition.BOTTOM)
        self.addSubInterface(self.about_page, FIF.INFO, "Giới thiệu", NavigationItemPosition.BOTTOM)
        self.stackedWidget.currentChanged.connect(self._page_changed)

        QTimer.singleShot(400, self.fix_titlebar)
        self.timer = QTimer(self)
        self.timer.timeout.connect(self._poll)
        self.timer.start(120)
        self.trim_timer = QTimer(self)
        self.trim_timer.timeout.connect(trim_memory)
        self.trim_timer.start(30000)
        qconfig.themeChanged.connect(lambda *_: QTimer.singleShot(50, self._theme_changed))
        ngdep_update.cleanup_old()
        self.refresh_update_ui()
        if self.cfg["settings"].get("auto_update_check", True):
            QTimer.singleShot(3000, lambda: self.check_update(False))
        resume = core.pop_resume()
        if resume:
            QTimer.singleShot(1500, lambda: self.engine.resume_ids(resume))
        elif self.cfg["settings"].get("auto_start"):
            QTimer.singleShot(1500, self.start_all)

    @staticmethod
    def _set_theme_from(cfg):
        mode = cfg["settings"].get("appearance", "light")
        setTheme(Theme.AUTO if mode == "system" else (Theme.LIGHT if mode == "light" else Theme.DARK))
        setThemeColor(ACCENT)

    def apply_theme(self, rebuild=True):
        self._set_theme_from(self.cfg)
        self.fix_titlebar()

    def fix_titlebar(self):
        """3 nút thu nhỏ / phóng to / đóng: đặt màu tường minh theo sáng/tối (tránh bị chìm trong chế độ tối)."""
        try:
            dark = isDarkTheme()
            fg = QColor("#F5E9E1" if dark else "#4B3B31")
            hov = QColor(255, 255, 255, 30) if dark else QColor(0, 0, 0, 22)
            prs = QColor(255, 255, 255, 18) if dark else QColor(0, 0, 0, 12)
            clear = QColor(0, 0, 0, 0)
            tb = self.titleBar
            for b in (tb.minBtn, tb.maxBtn):
                b.setNormalColor(fg)
                b.setHoverColor(fg)
                b.setPressedColor(fg)
                b.setNormalBackgroundColor(clear)
                b.setHoverBackgroundColor(hov)
                b.setPressedBackgroundColor(prs)
            c = tb.closeBtn
            c.setNormalColor(fg)
            c.setHoverColor(QColor("#FFFFFF"))
            c.setPressedColor(QColor("#FFFFFF"))
            c.setNormalBackgroundColor(clear)
            c.setHoverBackgroundColor(QColor(232, 17, 35))
            c.setPressedBackgroundColor(QColor(241, 112, 122))
            for b in (tb.minBtn, tb.maxBtn, c):
                b.update()
        except Exception:
            pass

    def _theme_changed(self):
        self.fix_titlebar()
        try:
            self.dashboard.rebuild()
        except Exception:
            pass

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
        self.upd["phase"] = "idle"
        self.upd["err"] = err
        if info:
            self.upd["info"] = info
            if info["newer"]:
                toast(self, f"Có bản mới {info['tag']} — bấm “Cập nhật ngay” ở Bảng điều khiển", "info")
            elif manual:
                toast(self, "Bạn đang dùng bản mới nhất" if not info["dev"] else
                      "Bản chạy từ mã nguồn (dev) nên không so sánh phiên bản", "success")
        elif manual:
            toast(self, f"Không kiểm tra được: {err}", "warn")
        self.refresh_update_ui()

    def refresh_update_ui(self):
        u, info = self.upd, self.upd.get("info")
        ph = u["phase"]
        newer = bool(info and info["newer"])
        ver = "dev" if core.APP_VERSION == "dev" else core.APP_VERSION
        card, ban = self.settings_page.upd_card, self.dashboard.banner
        card.cur.setText(f"Đang dùng: {ver}   ·   file: {ngdep_update.wanted_asset()}")
        if ph == "checking":
            st = "Đang kiểm tra…"
        elif ph == "downloading":
            d, t = u["done"], u["total"]
            st = f"Đang tải… {d / 1048576:.1f}/{t / 1048576:.1f} MB" if t else f"Đang tải… {d / 1048576:.1f} MB"
        elif u.get("err") and not info:
            st = f"Không kiểm tra được: {u['err']}"
        elif newer:
            st = f"Có bản mới: {info['tag']} (bạn đang dùng bản {info['current']})"
        elif info:
            st = "Bạn đang dùng bản mới nhất ✓" if not info["dev"] else f"Bản dev — bản mới nhất trên GitHub: {info['tag']}"
        else:
            st = "Chưa kiểm tra"
        card.st.setText(st)
        busy = ph in ("checking", "downloading")
        card.b_check.setEnabled(not busy)
        card.b_inst.setVisible(newer)
        card.b_inst.setEnabled(not busy)
        ready = bool(u.get("ready")) and newer
        card.b_inst.setText("Cài bản đã tải" if ready else ("Tải bản mới" if ngdep_update.can_self_update() else "Mở trang tải về"))
        card.pb.setVisible(ph == "downloading")
        card.notes_t.setVisible(newer)
        card.notes.setVisible(newer)
        if newer:
            card.notes.setPlainText(info.get("notes", ""))
        card.hint.setText("Bấm “Tải bản mới”: app tải ngay trong này, xong sẽ hỏi có cập nhật luôn không. Đồng ý thì app tự tắt, thay bản mới và mở lại; nhóm đang LIVE vẫn chạy ngầm và tự nối."
                          if ngdep_update.can_self_update() else
                          "Chỉ bản .exe đóng gói sẵn trên Windows mới tự cập nhật; bản khác sẽ mở trang tải về.")
        if ph == "downloading" and u["total"]:
            card.pb.setValue(int(u["done"] * 100 / u["total"]))
            ban.pb.setValue(int(u["done"] * 100 / u["total"]))
        ban.pb.setVisible(ph == "downloading")
        ban.btn.setEnabled(not busy)
        ban.btn.setText("Cài bản đã tải" if ready else "Cập nhật ngay")
        ban.setVisible(newer or ph == "downloading")
        if newer or ph == "downloading":
            ban.lb.setText(st if ph == "downloading" else f"🎉 Có bản mới {info['tag']} — bạn đang dùng bản {info['current']}")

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
        exe = ngdep_update.frozen_exe()
        dest = exe + ".new"
        self.upd.update(phase="downloading", done=0, total=info["size"], err=None, ready=None)
        self.refresh_update_ui()
        last = [0.0]

        def prog(d, t):
            if time.time() - last[0] > 0.15 or d == t:
                last[0] = time.time()
                self.post(lambda: (self.upd.update(done=d, total=t or self.upd["total"]), self.refresh_update_ui()))

        def work():
            try:
                ngdep_update.download(info["url"], dest, prog)
                self.post(lambda: self._update_downloaded(dest))
            except Exception as e:
                msg_ = str(e)[:160]

                def fail():
                    self.upd.update(phase="idle", err=msg_)
                    toast(self, f"Cập nhật lỗi: {msg_}", "error")
                    self.refresh_update_ui()
                self.post(fail)
        threading.Thread(target=work, daemon=True).start()

    def _update_downloaded(self, dest):
        """Tải xong -> hỏi có cập nhật luôn không. Đồng ý: đóng app, thay file, tự mở lại bản mới."""
        self.upd.update(phase="idle", ready=dest)
        self.refresh_update_ui()
        info = self.upd.get("info") or {}
        live = self.engine.any_live()
        msg = (f"Đã tải xong {info.get('tag', 'bản mới')}.\n\nCập nhật luôn? App sẽ tự tắt, thay bản mới rồi tự mở lại.\n"
               + ("Nhóm đang LIVE: stream vẫn chạy ngầm, app mở lại sẽ tự nối." if live else
                  "Các nhóm đang theo dõi sẽ dừng giám sát trong lúc cập nhật."))
        msg = (f"Đã tải xong {info.get('tag', 'bản mới')}.\n\nApp sẽ tự tắt, thay bản mới rồi tự mở lại.\n\n"
               "• Giữ tiến trình: ffmpeg/streamlink đang live hoặc đang quay vẫn chạy tiếp, bản mới tự nối lại và chạy lại các nhóm đang chạy (không mất đoạn nào).\n"
               "• Dừng hết: tắt luôn các tiến trình đang chạy rồi mới cập nhật.")
        r = choose(self, "Cập nhật NekoRecord", msg, ["Cập nhật, giữ tiến trình", "Cập nhật và dừng hết"], "Để sau")
        if r is None:
            toast(self, "Đã lưu bản mới — bấm “Cài bản đã tải” khi nào bạn muốn", "info")
            return
        try:
            core.save_resume(self.engine.running_ids())
            self.engine.stop_all(r == 1)
            self.web.stop()
            self._force_close = True
            ngdep_update.apply_and_restart(dest)
        except Exception as e:
            self._force_close = False
            self.upd.update(phase="idle", err=str(e)[:160])
            toast(self, f"Không thay được file: {e}", "error")
            self.refresh_update_ui()
            return
        QApplication.quit()

    def _page_changed(self, _):
        w = self.stackedWidget.currentWidget()
        if w is self.proc_page:
            self.proc_page.refresh()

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
        if self._tick_n % 8 == 0:
            try:
                self.dashboard.update_view(self.engine.snapshot())
            except Exception:
                pass
            if self.stackedWidget.currentWidget() is self.proc_page:
                try:
                    self.proc_page.refresh()
                except Exception:
                    pass

    # ---- đồng bộ khi nhóm đổi ----
    def on_groups_changed(self):
        self.dashboard.rebuild()
        self.groups.refresh_list()
        self.log_page.refresh_filter()
        self.proc_page.refresh_groups()

    def open_proc_log(self, gid):
        self.switchTo(self.proc_page)
        self.proc_page.select(gid)

    # ---- điều khiển engine ----
    def start_all(self):
        threading.Thread(target=self.engine.start_all, daemon=True).start()

    def ask_kill(self, gids, title):
        live = [g for g in gids if self.engine.is_running(g) and self.engine.state_of(g) == core.STATE_LIVE]
        if not live:
            return False
        return ask3(self, title,
                    "Đang có nhóm LIVE.\n\n"
                    "• Tắt luôn stream: ngắt luồng VÀ kết thúc live trên YouTube (đổi riêng tư theo cài đặt “khi hết live”).\n"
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
        g = self.engine.group(gid)
        if g is None:
            return
        g["enabled"] = bool(on)
        core.save_config(self.cfg)
        if self.groups.sel == gid:
            self.groups.form.setters["enabled"](bool(on))
        self.groups.refresh_list()

    def restart_group(self, gid, confirm=True):
        eng = self.engine
        if not eng.is_running(gid):
            eng.start_group(gid)
            return
        g = eng.group(gid)
        name = g["name"] if g else "?"
        if confirm:
            live = eng.state_of(gid) == core.STATE_LIVE
            msg = ("Nhóm đang LIVE: stream sẽ ngắt vài giây rồi tự nối lại vào broadcast cũ với cấu hình mới." if live
                   else "Nhóm sẽ được dừng và chạy lại với cấu hình mới.")
            if not ask2(self, "Kill & chạy lại", f"“{name}”\n\n{msg}", "Kill & chạy lại"):
                return
        eng.restart_group(gid)

    def on_settings_changed(self):
        try:
            self.settings_page.form.set_all(self.cfg["settings"])
            self.settings_page.update_preview()
            self.groups.update_preview()
            self.groups.update_cmd_preview()
            self.apply_theme()
        except Exception:
            pass

    def web_apply(self):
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
            toast(self, "Không mở được thư mục: %s" % e, "error")

    def open_live(self, gid):
        s = self.engine.snapshot().get(gid, {})
        for bid in (s.get("bids") or ([s["bid"]] if s.get("bid") else [])):
            webbrowser.open(f"https://www.youtube.com/watch?v={bid}")

    def restart_app(self):
        """Mở lại chính app (sau khi nhập sao lưu): dừng giám sát nhưng giữ stream, không lưu đè cấu hình."""
        try:
            self.engine.stop_all(False)
            self.web.stop()
        except Exception:
            pass
        if not core.IS_WIN:
            warn(self, "Đã nhập xong", "Hãy mở lại app để áp dụng.")
        else:
            ngdep_update.restart_self()
        self._force_close = True
        QApplication.quit()

    def closeEvent(self, e):
        if self._force_close:
            e.accept()
            return
        if self.engine.any_running():
            if self.engine.any_live():
                r = ask3(self, "Thoát",
                         "Đang có nhóm LIVE.\n\n"
                         "• Tắt stream & thoát: tắt luồng VÀ kết thúc live trên YouTube.\n"
                         "• Thoát, giữ stream: stream chạy ngầm, mở lại app sẽ tự nối.",
                         "Tắt stream & thoát", "Thoát, giữ stream", "Ở lại")
                if r is None:
                    e.ignore()
                    return
                kill = bool(r)
            else:
                if not ask2(self, "Thoát", "Đang theo dõi TikTok. Thoát và dừng giám sát?", "Thoát", "Ở lại"):
                    e.ignore()
                    return
                kill = False
            self.engine.stop_all(kill)
        self.web.stop()
        e.accept()


def main():
    if "--install-tools" in sys.argv:      # do bộ cài gọi: tải ffmpeg + streamlink, ghi tiến độ ra file, không mở cửa sổ
        import ngdep_tools
        return ngdep_tools.cli_install(sys.argv[sys.argv.index("--install-tools") + 1:][:1])
    if core.IS_WIN:
        try:
            import ctypes
            ctypes.windll.shell32.SetCurrentProcessExplicitAppUserModelID("NekoArchive.NekoRecord")
        except Exception:
            pass
    QApplication.setAttribute(Qt.AA_EnableHighDpiScaling, True)
    QApplication.setAttribute(Qt.AA_UseHighDpiPixmaps, True)
    try:
        QApplication.setHighDpiScaleFactorRoundingPolicy(Qt.HighDpiScaleFactorRoundingPolicy.PassThrough)
    except Exception:
        pass
    app = QApplication(sys.argv)
    from PyQt5.QtGui import QFontDatabase
    fams = set(QFontDatabase().families())
    pick = next((n for n in ("Nunito", "Quicksand", "Segoe UI Variable", "Segoe UI") if n in fams), None)
    f = QFont(pick, 10) if pick else app.font()
    app.setFont(f)
    win = App()
    win.show()
    sys.exit(app.exec_())


if __name__ == "__main__":
    main()
