from html import escape

from PySide6.QtCore import QDate, Qt
from PySide6.QtWidgets import (QComboBox, QDateEdit, QHBoxLayout, QPushButton, QTextBrowser, QVBoxLayout, QWidget)

from . import theme
from .common import RIGHT, cell, guard, label, make_table, won


class HistoryPage(QWidget):
    def __init__(self, api):
        super().__init__()
        self.setObjectName("page"); self.setAttribute(Qt.WA_StyledBackground, True)
        self.api = api
        self.sales = []

        self.d_from = QDateEdit(QDate.currentDate().addDays(-6)); self.d_to = QDateEdit(QDate.currentDate())
        for d in (self.d_from, self.d_to):
            d.setCalendarPopup(True); d.setDisplayFormat("yyyy-MM-dd")
        go = QPushButton("조회"); go.setObjectName("primary"); go.clicked.connect(self.refresh)
        today = QPushButton("오늘"); today.clicked.connect(self.set_today)
        self.store = QComboBox()  # 관리자만: 전체 매장 / 특정 매장
        self.store.setVisible(api.is_admin); self.store.setMinimumWidth(150)
        self.sum = label("", "caption")
        bar = QHBoxLayout(); bar.setSpacing(10)
        for w in (label("기간", "caption"), self.d_from, label("~", "caption"), self.d_to, today, self.store, go):
            bar.addWidget(w)
        bar.addStretch(); bar.addWidget(self.sum)

        self.table = make_table(["번호", "일시", "매장", "품목", "합계"], 3)
        self.table.itemSelectionChanged.connect(self.show_receipt)
        self.view = QTextBrowser(); self.view.setFixedWidth(340)

        row = QHBoxLayout(); row.setSpacing(18); row.addWidget(self.table, 1); row.addWidget(self.view)
        lay = QVBoxLayout(self); lay.setContentsMargins(32, 28, 32, 28); lay.setSpacing(14)
        lay.addWidget(label("판매 이력", "title")); lay.addLayout(bar); lay.addLayout(row, 1)

    def set_today(self):
        self.d_from.setDate(QDate.currentDate()); self.d_to.setDate(QDate.currentDate()); self.refresh()

    def _load_store_filter(self):
        stores = guard(self, self.api.stores)
        if stores is None:
            return
        keep = self.store.currentData()
        self.store.clear()
        self.store.addItem("전체 매장", None)
        for s in stores:
            self.store.addItem(s["name"], s["id"])
        i = self.store.findData(keep)
        self.store.setCurrentIndex(max(i, 0))

    def refresh(self):
        if self.api.is_admin and self.store.count() == 0:
            self._load_store_filter()
        sid = self.store.currentData() if self.api.is_admin else None
        s = guard(self, self.api.list_sales, self.d_from.date().toString(Qt.ISODate),
                  self.d_to.date().toString(Qt.ISODate), sid)
        if s is None:
            return
        self.sales = s
        t = self.table
        t.setRowCount(len(s))
        for r, x in enumerate(s):
            more = f" 외 {x['line_count'] - 1}건" if x["line_count"] > 1 else ""
            t.setItem(r, 0, cell(f"#{x['id']}"))
            t.setItem(r, 1, cell(x["sold_at"].replace("T", " ")[:16]))
            t.setItem(r, 2, cell(x["store_name"]))
            t.setItem(r, 3, cell(x["first_item"] + more))
            t.setItem(r, 4, cell(won(x["total"]), RIGHT))
        self.sum.setText(f"{len(s)}건 · 합계 {won(sum(x['total'] for x in s))}")
        self.view.setHtml("")

    def show_receipt(self):
        r = self.table.currentRow()
        if not (0 <= r < len(self.sales)):
            return
        sale = guard(self, self.api.get_sale, self.sales[r]["id"])
        if not sale:
            return
        rows = "".join(
            f"<tr><td>{escape(l['item_name'])}<br><span style='color:{theme.MUTED}'>{l['qty']} × {won(l['unit_price'])}</span></td>"
            f"<td align='right'>{won(l['qty'] * l['unit_price'])}</td></tr>" for l in sale["lines"])
        memo = f"<p style='color:{theme.MUTED}'>메모: {escape(sale['notes'])}</p>" if sale["notes"] else ""
        seller = f" · {escape(sale['seller'])}" if sale["seller"] else ""
        self.view.setHtml(
            f"<h3 style='color:{theme.GOLD_LIGHT}'>영수증 #{sale['id']}</h3>"
            f"<p style='color:{theme.MUTED}'>{escape(sale['store_name'])}{seller}<br>{sale['sold_at'].replace('T', ' ')[:16]}</p>"
            f"<table width='100%' cellpadding='6'>{rows}</table><hr>"
            f"<h2 align='right' style='color:{theme.GOLD_LIGHT}'>{won(sale['total'])}</h2>{memo}")
