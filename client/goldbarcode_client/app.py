import sys

from PySide6.QtCore import Qt, QTimer, Signal
from PySide6.QtWidgets import (QApplication, QButtonGroup, QComboBox, QHBoxLayout, QMainWindow,
                               QPushButton, QStackedWidget, QVBoxLayout, QWidget)

from . import theme
from .admin_page import AdminPage
from .api import Api, ApiError
from .common import label, won
from .dialogs import LoginDialog, PasswordDialog
from .history_page import HistoryPage
from .items_page import ItemsPage
from .sale_page import SalePage


class MainWindow(QMainWindow):
    logged_out = Signal()

    def __init__(self, api):
        super().__init__()
        self.api = api
        self._leaving = False
        self.setWindowTitle("GOLD BARCODE")
        self.resize(1280, 800)

        self.sale = SalePage(api); self.items = ItemsPage(api); self.hist = HistoryPage(api)
        pages = [("판매", self.sale), ("물품", self.items), ("판매 이력", self.hist)]
        self.admin = None
        if api.is_admin:
            self.admin = AdminPage(api); self.admin.stores_changed = self.load_stores
            pages.append(("관리", self.admin))
        self.stack = QStackedWidget()
        for _, p in pages:
            self.stack.addWidget(p)

        user = api.user
        side = QWidget(); side.setObjectName("sidebar"); side.setFixedWidth(220)
        sl = QVBoxLayout(side); sl.setContentsMargins(0, 28, 0, 20); sl.setSpacing(2)
        brand = label("GOLD BARCODE", "brand"); brand.setContentsMargins(22, 0, 0, 0)
        sub = label("JEWELRY POS", "brandSub"); sub.setContentsMargins(24, 0, 0, 18)
        sl.addWidget(brand); sl.addWidget(sub)

        who = label(user["display_name"] or user["username"], "stat"); who.setContentsMargins(24, 0, 0, 0)
        sl.addWidget(who)
        self.store_combo = None
        if api.is_admin:
            self.store_combo = QComboBox(); self.store_combo.setContentsMargins(0, 0, 0, 0)
            self.store_combo.currentIndexChanged.connect(self.on_store)
            wrap = QWidget(); wl = QHBoxLayout(wrap); wl.setContentsMargins(20, 4, 20, 14); wl.addWidget(self.store_combo)
            sl.addWidget(wrap)
        else:
            st = label(user["store_name"] or "", "caption"); st.setContentsMargins(24, 0, 0, 14)
            sl.addWidget(st)

        self.group = QButtonGroup(self); self.group.setExclusive(True)
        for i, (name, _) in enumerate(pages):
            b = QPushButton(name); b.setObjectName("navbtn"); b.setCheckable(True)
            b.setCursor(Qt.PointingHandCursor)
            self.group.addButton(b, i); sl.addWidget(b)
        self.group.idClicked.connect(self.go)
        sl.addStretch()

        self.today = label("", "stat"); self.today.setContentsMargins(24, 0, 0, 0)
        self.conn = label("", "caption"); self.conn.setContentsMargins(24, 0, 0, 8)
        cap = label("TODAY", "caption"); cap.setContentsMargins(24, 0, 0, 0)
        pw = QPushButton("비밀번호 변경"); pw.setObjectName("navbtn"); pw.clicked.connect(self.change_pw)
        out = QPushButton("로그아웃"); out.setObjectName("navbtn"); out.clicked.connect(self.logout)
        for w in (cap, self.today, self.conn, pw, out):
            sl.addWidget(w)

        central = QWidget(); root = QHBoxLayout(central); root.setContentsMargins(0, 0, 0, 0); root.setSpacing(0)
        root.addWidget(side); root.addWidget(self.stack, 1)
        self.setCentralWidget(central)

        self.sale.sold.connect(self.update_stats)
        # 세션 만료: 진행 중인 요청/대화상자가 끝난 뒤(큐 연결) 로그인 화면으로 돌아간다
        api.auth_lost.connect(self._finish, Qt.QueuedConnection)
        self.load_stores()
        self.group.button(0).setChecked(True)
        self.go(0)
        self.timer = QTimer(self, interval=30000); self.timer.timeout.connect(self.update_stats); self.timer.start()

    # --- 매장 선택(관리자) ---
    def load_stores(self):
        if not self.store_combo:
            return
        try:
            stores = [s for s in self.api.stores() if s["active"]]
        except ApiError:
            return
        self.store_combo.blockSignals(True)
        self.store_combo.clear()
        for s in stores:
            self.store_combo.addItem(s["name"], s["id"])
        keep = self.store_combo.findData(self.api.store_id)
        self.store_combo.setCurrentIndex(keep if keep >= 0 else 0)
        self.store_combo.blockSignals(False)
        self.api.store_id = self.store_combo.currentData()
        self.update_stats()

    def on_store(self):
        self.api.store_id = self.store_combo.currentData()
        self.go(self.stack.currentIndex(), store_changed=True)

    # --- 화면 ---
    def go(self, i, store_changed=False):
        self.stack.setCurrentIndex(i)
        page = self.stack.currentWidget()
        if page is self.sale:
            if store_changed:
                self.sale.clear()  # 다른 매장 재고 기준이므로 장바구니 초기화
            else:
                self.sale.focus_scan()
        elif page is self.items:
            self.items.refresh()
        elif page is self.hist:
            self.hist.refresh()
        elif page is self.admin:
            self.admin.refresh()
        self.update_stats()

    def update_stats(self):
        if self.api.is_admin and self.api.store_id is None:
            self.today.setText("—"); self.conn.setText("매장을 선택하세요"); return
        try:
            s = self.api.today()
            self.today.setText(won(s["total"]))
            self.conn.setText(f"오늘 {s['count']}건 · 연결됨")
        except ApiError:
            self.today.setText("—"); self.conn.setText("서버 연결 안 됨")

    # --- 계정 ---
    def change_pw(self):
        PasswordDialog(self.api, self).exec()

    def logout(self):
        self.api.logout()
        self._finish()

    def _finish(self):
        if not self._leaving:
            self._leaving = True
            self.logged_out.emit()

    def closeEvent(self, e):
        if not self._leaving:
            QApplication.quit()
        super().closeEvent(e)


class Controller:
    def __init__(self, app, api):
        self.app, self.api, self.win = app, api, None

    def start(self):
        if LoginDialog(self.api).exec() != LoginDialog.Accepted:
            self.app.quit(); return
        self.win = MainWindow(self.api)
        self.win.logged_out.connect(self.relogin)
        self.win.show()

    def relogin(self):
        old, self.win = self.win, None
        old.hide()
        self._old = old  # 시그널을 보낸 창을 즉시 파괴하지 않도록 참조를 유지한다
        # 시그널 처리가 끝난 뒤 로그인 화면을 띄운다(타이머 객체를 보관해야 확실히 호출된다)
        self._timer = QTimer(self.app)
        self._timer.setSingleShot(True)
        self._timer.timeout.connect(self.start)
        self._timer.start(0)


def main():
    app = QApplication(sys.argv)
    app.setStyleSheet(theme.QSS)
    app.setQuitOnLastWindowClosed(False)  # 로그아웃 중 창이 잠시 없어도 종료되지 않게
    api = Api()
    ctl = Controller(app, api)
    QTimer.singleShot(0, ctl.start)
    sys.exit(app.exec())
