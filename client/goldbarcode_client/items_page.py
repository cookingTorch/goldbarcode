from PySide6.QtCore import Qt, QTimer
from PySide6.QtWidgets import (QHBoxLayout, QInputDialog, QLineEdit, QMessageBox, QPushButton,
                               QVBoxLayout, QWidget)

from .common import RIGHT, cell, guard, label, make_table, won
from .item_dialog import ItemDialog


class ItemsPage(QWidget):
    def __init__(self, api):
        super().__init__()
        self.setObjectName("page"); self.setAttribute(Qt.WA_StyledBackground, True)
        self.api = api
        self.items = []

        self.q = QLineEdit(); self.q.setPlaceholderText("상품명 또는 바코드 검색")
        self.timer = QTimer(self, singleShot=True, interval=250)
        self.timer.timeout.connect(self.refresh)
        self.q.textChanged.connect(lambda: self.timer.start())
        self.table = make_table(["상품", "함량", "중량", "판매가", "내 매장 재고", "바코드"], 0)
        self.table.doubleClicked.connect(self.edit)

        new = QPushButton("+ 물품 등록"); new.setObjectName("primary"); new.clicked.connect(self.create)
        edit = QPushButton("수정"); edit.clicked.connect(self.edit)
        stock = QPushButton("재고 조정"); stock.clicked.connect(self.adjust)
        dele = QPushButton("삭제"); dele.setObjectName("danger"); dele.clicked.connect(self.delete)
        bar = QHBoxLayout(); bar.setSpacing(10)
        bar.addWidget(self.q, 1); bar.addWidget(stock)
        if api.is_admin:  # 상품 정보(공통)는 관리자만 등록/수정/삭제
            bar.addWidget(edit); bar.addWidget(dele); bar.addWidget(new)
        else:
            self.table.doubleClicked.disconnect()

        lay = QVBoxLayout(self); lay.setContentsMargins(32, 28, 32, 28); lay.setSpacing(14)
        lay.addWidget(label("물품", "title")); lay.addLayout(bar); lay.addWidget(self.table, 1)

    def refresh(self):
        items = guard(self, self.api.search_items, self.q.text())
        if items is None:
            return
        self.items = items
        t = self.table
        t.setRowCount(len(items))
        for r, i in enumerate(items):
            t.setItem(r, 0, cell(i["name"]))
            t.setItem(r, 1, cell(f"{i['karat']}K", RIGHT))
            t.setItem(r, 2, cell(f"{float(i['weight_g']):g} g", RIGHT))
            t.setItem(r, 3, cell(won(i["price"]), RIGHT))
            t.setItem(r, 4, cell(i["stock_qty"], RIGHT))
            t.setItem(r, 5, cell(i["barcode"] or "—"))

    def current(self):
        r = self.table.currentRow()
        return self.items[r] if 0 <= r < len(self.items) else None

    def create(self):
        if ItemDialog(self.api, None, self).exec():
            self.refresh()

    def edit(self, *_):
        it = self.current()
        if it and ItemDialog(self.api, it, self).exec():
            self.refresh()

    def adjust(self):
        it = self.current()
        if not it:
            return
        delta, ok = QInputDialog.getInt(self, "재고 조정", f"{it['name']}\n현재 재고 {it['stock_qty']}개\n증감 수량 (감소는 음수)",
                                        0, -1_000_000, 1_000_000)
        if ok and delta and guard(self, self.api.adjust_stock, it["id"], delta):
            self.refresh()

    def delete(self):
        it = self.current()
        if not it:
            return
        if QMessageBox.question(self, "삭제", f"'{it['name']}' 을(를) 삭제할까요?\n(판매 이력은 유지됩니다)") != QMessageBox.Yes:
            return
        try:
            self.api.delete_item(it["id"])
        except Exception as e:
            QMessageBox.warning(self, "알림", str(e)); return
        self.refresh()
