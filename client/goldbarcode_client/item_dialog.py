import secrets

from PySide6.QtCore import Qt
from PySide6.QtGui import QGuiApplication, QPixmap
from PySide6.QtWidgets import (QDialog, QDoubleSpinBox, QFileDialog, QFormLayout, QHBoxLayout,
                               QLabel, QLineEdit, QMessageBox, QPushButton, QSpinBox,
                               QTextEdit, QVBoxLayout)

from .api import ApiError
from .common import label


def new_barcode() -> str:
    return "GB" + "".join(secrets.choice("0123456789") for _ in range(8))


class ItemDialog(QDialog):
    """물품 등록/수정. item 이 None 이면 신규."""

    def __init__(self, api, item=None, parent=None):
        super().__init__(parent)
        self.api, self.item, self.result_item = api, item, None
        self._png = b""
        self.setWindowTitle("물품 수정" if item else "물품 등록")
        self.setMinimumWidth(560)

        self.name = QLineEdit()
        self.price = QSpinBox(); self.price.setRange(0, 2_000_000_000); self.price.setSingleStep(1000)
        self.price.setSuffix(" 원"); self.price.setGroupSeparatorShown(True)
        self.weight = QDoubleSpinBox(); self.weight.setDecimals(3); self.weight.setRange(0, 100000)
        self.weight.setSuffix(" g")
        self.karat = QSpinBox(); self.karat.setRange(0, 24); self.karat.setValue(24); self.karat.setSuffix(" K")
        self.stock = QSpinBox(); self.stock.setRange(0, 1_000_000); self.stock.setSuffix(" 개")
        self.barcode = QLineEdit(); self.barcode.setPlaceholderText("비워두면 바코드 없음")
        gen = QPushButton("자동 생성"); gen.clicked.connect(lambda: self.barcode.setText(new_barcode()))
        prev = QPushButton("미리보기"); prev.clicked.connect(self.preview)
        brow = QHBoxLayout(); brow.addWidget(self.barcode, 1); brow.addWidget(gen); brow.addWidget(prev)
        self.notes = QTextEdit(); self.notes.setFixedHeight(70)

        for sb in (self.price, self.weight, self.karat, self.stock):
            sb.setButtonSymbols(QSpinBox.NoButtons)
        form = QFormLayout(); form.setSpacing(12); form.setLabelAlignment(Qt.AlignRight)
        for t, w in (("상품명", self.name), ("판매가", self.price), ("중량", self.weight),
                     ("함량", self.karat), ("재고", self.stock)):
            form.addRow(t, w)
        form.addRow("바코드", brow)
        form.addRow("메모", self.notes)

        self.img = QLabel(); self.img.setAlignment(Qt.AlignCenter); self.img.setMinimumHeight(110)
        self.save_png = QPushButton("PNG 저장"); self.copy_png = QPushButton("이미지 복사")
        self.save_png.clicked.connect(self.save_image); self.copy_png.clicked.connect(self.copy_image)
        self.save_png.setEnabled(False); self.copy_png.setEnabled(False)
        irow = QHBoxLayout(); irow.addStretch(); irow.addWidget(self.save_png); irow.addWidget(self.copy_png)

        ok = QPushButton("저장"); ok.setObjectName("primary"); ok.clicked.connect(self.submit)
        cancel = QPushButton("취소"); cancel.clicked.connect(self.reject)
        brow2 = QHBoxLayout(); brow2.addStretch(); brow2.addWidget(cancel); brow2.addWidget(ok)

        lay = QVBoxLayout(self); lay.setContentsMargins(28, 24, 28, 24); lay.setSpacing(14)
        lay.addWidget(label(self.windowTitle(), "title")); lay.addLayout(form)
        lay.addWidget(self.img); lay.addLayout(irow); lay.addLayout(brow2)

        if item:
            self.stock.setEnabled(False)
            self.stock.setToolTip("재고는 물품 화면의 [재고 조정]에서 매장별로 바꿉니다")
        else:
            self.stock.setToolTip("현재 선택된 매장의 초기 재고")
        if item:
            self.name.setText(item["name"]); self.price.setValue(item["price"])
            self.weight.setValue(float(item["weight_g"])); self.karat.setValue(item["karat"])
            self.stock.setValue(item["stock_qty"]); self.barcode.setText(item["barcode"] or "")
            self.notes.setPlainText(item["notes"])
            if item["barcode"]:
                self.preview()

    def preview(self):
        code = self.barcode.text().strip()
        if not code:
            return
        try:
            self._png = self.api.barcode_png(code)
        except ApiError as e:
            QMessageBox.warning(self, "알림", str(e)); return
        pm = QPixmap(); pm.loadFromData(self._png)
        self.img.setPixmap(pm.scaledToHeight(110, Qt.SmoothTransformation))
        self.save_png.setEnabled(True); self.copy_png.setEnabled(True)

    def save_image(self):
        name = (self.barcode.text().strip() or "barcode") + ".png"
        path, _ = QFileDialog.getSaveFileName(self, "바코드 이미지 저장", name, "PNG (*.png)")
        if path:
            with open(path, "wb") as f:
                f.write(self._png)

    def copy_image(self):
        pm = QPixmap(); pm.loadFromData(self._png)
        QGuiApplication.clipboard().setPixmap(pm)

    def submit(self):
        if not self.name.text().strip():
            QMessageBox.warning(self, "알림", "상품명을 입력해 주세요."); return
        data = {"name": self.name.text(), "price": self.price.value(),
                "weight_g": f"{self.weight.value():.3f}", "karat": self.karat.value(),
                "barcode": self.barcode.text(), "notes": self.notes.toPlainText(),
                "stock_qty": self.stock.value()}
        try:
            self.result_item = (self.api.update_item(self.item["id"], data) if self.item
                                else self.api.create_item(data))
        except ApiError as e:
            QMessageBox.warning(self, "알림", str(e)); return
        self.accept()
