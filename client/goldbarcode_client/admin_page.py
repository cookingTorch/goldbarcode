from PySide6.QtCore import Qt
from PySide6.QtWidgets import (QHBoxLayout, QInputDialog, QLineEdit, QMessageBox, QPushButton,
                               QVBoxLayout, QWidget)

from .common import cell, guard, label, make_table
from .dialogs import UserDialog


class AdminPage(QWidget):
    """매장/직원 관리 (관리자 전용)."""

    stores_changed = None  # MainWindow 가 콜백을 지정한다

    def __init__(self, api):
        super().__init__()
        self.setObjectName("page"); self.setAttribute(Qt.WA_StyledBackground, True)
        self.api = api
        self.stores, self.users = [], []

        self.st = make_table(["매장", "상태"], 0); self.st.setMaximumHeight(210)
        add_s = QPushButton("+ 매장 추가"); add_s.setObjectName("primary"); add_s.clicked.connect(self.add_store)
        ren = QPushButton("이름 변경"); ren.clicked.connect(self.rename_store)
        tog_s = QPushButton("사용 중지/재개"); tog_s.clicked.connect(self.toggle_store)

        self.ut = make_table(["아이디", "이름", "권한", "소속 매장", "상태"], 1)
        add_u = QPushButton("+ 직원 추가"); add_u.setObjectName("primary"); add_u.clicked.connect(self.add_user)
        reset = QPushButton("비밀번호 초기화"); reset.clicked.connect(self.reset_pw)
        mv = QPushButton("소속 변경"); mv.clicked.connect(self.move_user)
        tog_u = QPushButton("사용 중지/재개"); tog_u.clicked.connect(self.toggle_user)

        def bar(*ws):
            b = QHBoxLayout(); b.setSpacing(10)
            for w in ws:
                b.addWidget(w)
            b.addStretch()
            return b

        lay = QVBoxLayout(self); lay.setContentsMargins(32, 28, 32, 28); lay.setSpacing(12)
        lay.addWidget(label("관리", "title"))
        lay.addWidget(label("매장", "caption")); lay.addLayout(bar(add_s, ren, tog_s)); lay.addWidget(self.st)
        lay.addSpacing(8)
        lay.addWidget(label("직원", "caption")); lay.addLayout(bar(add_u, reset, mv, tog_u)); lay.addWidget(self.ut, 1)

    def refresh(self):
        stores, users = guard(self, self.api.stores), guard(self, self.api.users)
        if stores is None or users is None:
            return
        self.stores, self.users = stores, users
        self.st.setRowCount(len(stores))
        for r, s in enumerate(stores):
            self.st.setItem(r, 0, cell(s["name"])); self.st.setItem(r, 1, cell("사용 중" if s["active"] else "중지"))
        self.ut.setRowCount(len(users))
        for r, u in enumerate(users):
            self.ut.setItem(r, 0, cell(u["username"])); self.ut.setItem(r, 1, cell(u["display_name"]))
            self.ut.setItem(r, 2, cell("관리자" if u["role"] == "admin" else "직원"))
            self.ut.setItem(r, 3, cell(u["store_name"] or "—")); self.ut.setItem(r, 4, cell("사용 중" if u["active"] else "중지"))

    def _sel(self, table, rows):
        r = table.currentRow()
        return rows[r] if 0 <= r < len(rows) else None

    def _stores_done(self):
        self.refresh()
        if self.stores_changed:
            self.stores_changed()

    # 매장
    def add_store(self):
        name, ok = QInputDialog.getText(self, "매장 추가", "매장 이름")
        if ok and name.strip() and guard(self, self.api.create_store, name.strip()):
            self._stores_done()

    def rename_store(self):
        s = self._sel(self.st, self.stores)
        if not s:
            return
        name, ok = QInputDialog.getText(self, "이름 변경", "매장 이름", QLineEdit.Normal, s["name"])
        if ok and name.strip() and guard(self, self.api.update_store, s["id"], name.strip(), s["active"]):
            self._stores_done()

    def toggle_store(self):
        s = self._sel(self.st, self.stores)
        if s and guard(self, self.api.update_store, s["id"], s["name"], not s["active"]):
            self._stores_done()

    # 직원
    def add_user(self):
        if not self.stores:
            QMessageBox.information(self, "알림", "먼저 매장을 추가해 주세요."); return
        if UserDialog(self.api, self.stores, self).exec():
            self.refresh()

    def reset_pw(self):
        u = self._sel(self.ut, self.users)
        if not u:
            return
        pw, ok = QInputDialog.getText(self, "비밀번호 초기화", f"{u['username']} 의 새 비밀번호 (8자 이상)", QLineEdit.Password)
        if ok and guard(self, self.api.update_user, u["id"], {"password": pw}):
            QMessageBox.information(self, "완료", "비밀번호를 변경했습니다. 해당 직원은 다시 로그인해야 합니다.")

    def move_user(self):
        u = self._sel(self.ut, self.users)
        if not u:
            return
        active = [s for s in self.stores if s["active"]]
        names = [s["name"] for s in active]
        pick, ok = QInputDialog.getItem(self, "소속 변경", f"{u['username']} 의 소속 매장", names, 0, False)
        if ok and guard(self, self.api.update_user, u["id"], {"store_id": active[names.index(pick)]["id"]}):
            self.refresh()

    def toggle_user(self):
        u = self._sel(self.ut, self.users)
        if u and guard(self, self.api.update_user, u["id"], {"active": not u["active"]}):
            self.refresh()
