from PySide6.QtCore import Qt
from PySide6.QtWidgets import (QComboBox, QDialog, QFormLayout, QHBoxLayout, QLineEdit, QMessageBox,
                               QPushButton, QVBoxLayout)

from .api import ApiError
from .common import label


def _buttons(dlg, ok_text="확인"):
    ok = QPushButton(ok_text); ok.setObjectName("primary"); ok.setDefault(True)
    cancel = QPushButton("취소"); cancel.clicked.connect(dlg.reject)
    row = QHBoxLayout(); row.addStretch(); row.addWidget(cancel); row.addWidget(ok)
    return ok, row


def _pw(placeholder=""):
    e = QLineEdit(); e.setEchoMode(QLineEdit.Password); e.setPlaceholderText(placeholder)
    return e


class LoginDialog(QDialog):
    def __init__(self, api, parent=None):
        super().__init__(parent)
        self.api = api
        self.setWindowTitle("GOLD BARCODE 로그인"); self.setMinimumWidth(440)
        self.url = QLineEdit(api.url)
        self.user = QLineEdit(api.last_username); self.user.setPlaceholderText("아이디")
        self.pw = _pw("비밀번호")
        self.err = label("", "caption"); self.err.setStyleSheet("color:#c0594f"); self.err.setWordWrap(True)
        form = QFormLayout(); form.setSpacing(12)
        form.addRow("서버", self.url); form.addRow("아이디", self.user); form.addRow("비밀번호", self.pw)
        ok, row = _buttons(self, "로그인"); ok.clicked.connect(self.submit)
        brand = label("GOLD BARCODE", "title")
        lay = QVBoxLayout(self); lay.setContentsMargins(32, 28, 32, 24); lay.setSpacing(16)
        lay.addWidget(brand); lay.addWidget(label("JEWELRY POS", "caption")); lay.addLayout(form)
        lay.addWidget(self.err); lay.addLayout(row)
        (self.pw if self.user.text() else self.user).setFocus()

    def submit(self):
        self.err.setText("")
        if not self.user.text().strip() or not self.pw.text():
            self.err.setText("아이디와 비밀번호를 입력해 주세요."); return
        self.api.set_url(self.url.text())
        try:
            self.api.login(self.user.text(), self.pw.text())
        except ApiError as e:
            self.err.setText(str(e)); self.pw.clear(); self.pw.setFocus(); return
        self.accept()


class PasswordDialog(QDialog):
    def __init__(self, api, parent=None):
        super().__init__(parent)
        self.api = api
        self.setWindowTitle("비밀번호 변경"); self.setMinimumWidth(400)
        self.old, self.new, self.new2 = _pw(), _pw("8자 이상"), _pw()
        form = QFormLayout(); form.setSpacing(12)
        form.addRow("현재 비밀번호", self.old); form.addRow("새 비밀번호", self.new); form.addRow("새 비밀번호 확인", self.new2)
        ok, row = _buttons(self, "변경"); ok.clicked.connect(self.submit)
        lay = QVBoxLayout(self); lay.setContentsMargins(28, 24, 28, 24); lay.setSpacing(16)
        lay.addWidget(label("비밀번호 변경", "title")); lay.addLayout(form); lay.addLayout(row)

    def submit(self):
        if len(self.new.text()) < 8:
            QMessageBox.warning(self, "알림", "새 비밀번호는 8자 이상이어야 합니다."); return
        if self.new.text() != self.new2.text():
            QMessageBox.warning(self, "알림", "새 비밀번호 확인이 일치하지 않습니다."); return
        try:
            self.api.change_password(self.old.text(), self.new.text())
        except ApiError as e:
            QMessageBox.warning(self, "알림", str(e)); return
        QMessageBox.information(self, "완료", "비밀번호가 변경되었습니다.")
        self.accept()


class UserDialog(QDialog):
    """직원 추가."""

    def __init__(self, api, stores, parent=None):
        super().__init__(parent)
        self.api = api
        self.setWindowTitle("직원 추가"); self.setMinimumWidth(420)
        self.username = QLineEdit(); self.username.setPlaceholderText("영문/숫자 3자 이상")
        self.display = QLineEdit(); self.pw = _pw("8자 이상")
        self.role = QComboBox(); self.role.addItem("직원", "staff"); self.role.addItem("관리자(본사)", "admin")
        self.store = QComboBox(); self.store.addItem("(소속 없음)", None)
        for s in stores:
            if s["active"]:
                self.store.addItem(s["name"], s["id"])
        form = QFormLayout(); form.setSpacing(12)
        for t, w in (("아이디", self.username), ("이름", self.display), ("비밀번호", self.pw),
                     ("권한", self.role), ("소속 매장", self.store)):
            form.addRow(t, w)
        ok, row = _buttons(self, "추가"); ok.clicked.connect(self.submit)
        lay = QVBoxLayout(self); lay.setContentsMargins(28, 24, 28, 24); lay.setSpacing(16)
        lay.addWidget(label("직원 추가", "title")); lay.addLayout(form); lay.addLayout(row)

    def submit(self):
        try:
            self.api.create_user({"username": self.username.text().strip(), "display_name": self.display.text(),
                                  "password": self.pw.text(), "role": self.role.currentData(),
                                  "store_id": self.store.currentData()})
        except ApiError as e:
            QMessageBox.warning(self, "알림", str(e)); return
        self.accept()
