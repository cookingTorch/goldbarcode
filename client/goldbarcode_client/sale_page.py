from PySide6.QtCore import Qt, Signal
from PySide6.QtWidgets import (QHBoxLayout, QHeaderView, QInputDialog, QLineEdit, QMessageBox, QPushButton,
                               QSpinBox, QTextEdit, QVBoxLayout, QWidget)

from .common import RIGHT, cell, guard, label, make_table, won


class SalePage(QWidget):
    sold = Signal()

    def __init__(self, api):
        super().__init__()
        self.setObjectName("page"); self.setAttribute(Qt.WA_StyledBackground, True)
        self.api = api
        self.cart = []  # {"item": dict, "qty": int, "price": int}

        self.scan = QLineEdit(); self.scan.setObjectName("scan")
        self.scan.setPlaceholderText("바코드를 스캔하거나 상품명을 입력 후 Enter")
        self.scan.returnPressed.connect(self.on_scan)
        self.table = make_table(["상품", "함량", "중량", "단가", "수량", "소계", ""], 0)
        self.table.horizontalHeader().setSectionResizeMode(4, QHeaderView.Fixed)
        self.table.horizontalHeader().setSectionResizeMode(6, QHeaderView.Fixed)
        self.table.cellDoubleClicked.connect(self.edit_price)
        self.table.setToolTip("단가 칸을 더블클릭하면 판매 단가를 조정할 수 있습니다")

        self.total = label(won(0), "total"); self.total.setAlignment(Qt.AlignRight)
        self.count = label("0개 품목", "caption"); self.count.setAlignment(Qt.AlignRight)
        self.notes = QTextEdit(); self.notes.setPlaceholderText("메모 (선택)"); self.notes.setFixedHeight(80)
        self.pay = QPushButton("결제 완료"); self.pay.setObjectName("primary"); self.pay.setEnabled(False)
        self.pay.clicked.connect(self.checkout)
        clear = QPushButton("비우기"); clear.setObjectName("danger"); clear.clicked.connect(self.clear)

        side = QWidget(); side.setObjectName("card"); side.setFixedWidth(320)
        sl = QVBoxLayout(side); sl.setContentsMargins(22, 22, 22, 22); sl.setSpacing(10)
        sl.addWidget(label("TOTAL", "caption")); sl.addWidget(self.total); sl.addWidget(self.count)
        sl.addStretch(); sl.addWidget(self.notes); sl.addWidget(self.pay); sl.addWidget(clear)

        left = QVBoxLayout(); left.setSpacing(14)
        left.addWidget(label("판매", "title")); left.addWidget(self.scan); left.addWidget(self.table, 1)
        root = QHBoxLayout(self); root.setContentsMargins(32, 28, 32, 28); root.setSpacing(24)
        root.addLayout(left, 1); root.addWidget(side)

    def focus_scan(self):
        self.scan.setFocus()

    # --- 장바구니 ---
    def on_scan(self):
        text = self.scan.text().strip()
        self.scan.clear()
        if not text:
            return
        item = guard(self, self.api.item_by_barcode, text)
        if item is None:
            found = guard(self, self.api.search_items, text)
            if not found:
                QMessageBox.information(self, "알림", f"'{text}' 에 해당하는 물품이 없습니다.")
                return
            if len(found) == 1:
                item = found[0]
            else:
                names = [f"{i['name']}  ({i['barcode'] or '바코드 없음'})" for i in found]
                pick, ok = QInputDialog.getItem(self, "물품 선택", "여러 물품이 검색되었습니다", names, 0, False)
                if not ok:
                    return
                item = found[names.index(pick)]
        self.add(item)

    def add(self, item):
        in_cart = sum(l["qty"] for l in self.cart if l["item"]["id"] == item["id"])
        if in_cart + 1 > item["stock_qty"]:
            QMessageBox.information(self, "재고 부족", f"{item['name']}\n현재 매장 재고가 {item['stock_qty']}개입니다.")
            self.focus_scan()
            return
        for line in self.cart:
            if line["item"]["id"] == item["id"]:
                line["qty"] += 1
                break
        else:
            self.cart.append({"item": item, "qty": 1, "price": item["price"]})
        self.render()

    def render(self):
        t = self.table
        t.clearContents()
        t.setRowCount(len(self.cart))
        t.setColumnWidth(4, 110); t.setColumnWidth(6, 76)
        for r, ln in enumerate(self.cart):
            it = ln["item"]
            t.setItem(r, 0, cell(it["name"]))
            t.setItem(r, 1, cell(f"{it['karat']}K", RIGHT))
            t.setItem(r, 2, cell(f"{float(it['weight_g']):g} g", RIGHT))
            t.setItem(r, 3, cell(won(ln["price"]), RIGHT))
            t.setCellWidget(r, 4, self.qty_widget(r, ln, it))
            t.setItem(r, 5, cell(won(ln["price"] * ln["qty"]), RIGHT))
            rm = QPushButton("삭제"); rm.setObjectName("danger")
            rm.clicked.connect(lambda _=False, row=r: self.remove(row))
            t.setCellWidget(r, 6, rm)
        total = sum(l["price"] * l["qty"] for l in self.cart)
        self.total.setText(won(total))
        self.count.setText(f"{len(self.cart)}개 품목 · {sum(l['qty'] for l in self.cart)}개")
        self.pay.setEnabled(bool(self.cart))
        self.focus_scan()

    def qty_widget(self, row, ln, it):
        w = QWidget(); h = QHBoxLayout(w); h.setContentsMargins(4, 0, 4, 0); h.setSpacing(6)
        minus = QPushButton("−"); plus = QPushButton("+")
        for b in (minus, plus):
            b.setObjectName("qtybtn")
        num = label(str(ln["qty"])); num.setAlignment(Qt.AlignCenter); num.setMinimumWidth(26)
        w.setToolTip(f"재고 {it['stock_qty']}개")

        def step(d):
            v = ln["qty"] + d
            if v < 1 or v > it["stock_qty"]:
                return
            num.setText(str(v)); self.set_qty(row, v)
        minus.clicked.connect(lambda: step(-1)); plus.clicked.connect(lambda: step(1))
        h.addWidget(minus); h.addWidget(num); h.addWidget(plus)
        return w

    def set_qty(self, row, v):
        self.cart[row]["qty"] = v
        self.table.item(row, 5).setText(won(self.cart[row]["price"] * v))
        total = sum(l["price"] * l["qty"] for l in self.cart)
        self.total.setText(won(total))
        self.count.setText(f"{len(self.cart)}개 품목 · {sum(l['qty'] for l in self.cart)}개")

    def remove(self, row):
        del self.cart[row]
        self.render()

    def edit_price(self, row, col):
        if col != 3 or row >= len(self.cart):
            return
        v, ok = QInputDialog.getInt(self, "단가 조정", "판매 단가(원)", self.cart[row]["price"], 0, 2_000_000_000, 1000)
        if ok:
            self.cart[row]["price"] = v
            self.render()

    def clear(self):
        self.cart.clear()
        self.notes.clear()
        self.render()

    def checkout(self):
        total = sum(l["price"] * l["qty"] for l in self.cart)
        if QMessageBox.question(self, "결제", f"{won(total)} 을(를) 결제 처리할까요?") != QMessageBox.Yes:
            return
        lines = [{"item_id": l["item"]["id"], "qty": l["qty"], "unit_price": l["price"]} for l in self.cart]
        sale = guard(self, self.api.create_sale, lines, self.notes.toPlainText())
        if sale:
            QMessageBox.information(self, "완료", f"판매가 완료되었습니다.\n영수증 번호 {sale['id']} · {won(sale['total'])}")
            self.clear()
            self.sold.emit()
