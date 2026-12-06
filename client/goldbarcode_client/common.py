from PySide6.QtCore import Qt
from PySide6.QtWidgets import (QAbstractItemView, QHeaderView, QLabel, QMessageBox,
                               QTableWidget, QTableWidgetItem)

from .api import ApiError


def won(n) -> str:
    return f"{int(n):,}원"


def grams(v) -> str:
    return f"{float(v):g} g"


def label(text, name=None) -> QLabel:
    lb = QLabel(text)
    if name:
        lb.setObjectName(name)
    return lb


def make_table(headers, stretch_col=0) -> QTableWidget:
    t = QTableWidget(0, len(headers))
    t.setHorizontalHeaderLabels(headers)
    t.verticalHeader().setVisible(False)
    t.verticalHeader().setDefaultSectionSize(44)
    t.setEditTriggers(QAbstractItemView.NoEditTriggers)
    t.setSelectionBehavior(QAbstractItemView.SelectRows)
    t.setSelectionMode(QAbstractItemView.SingleSelection)
    t.setAlternatingRowColors(True)
    t.setShowGrid(False)
    t.setFocusPolicy(Qt.NoFocus)
    h = t.horizontalHeader()
    h.setSectionResizeMode(QHeaderView.ResizeToContents)
    h.setSectionResizeMode(stretch_col, QHeaderView.Stretch)
    h.setHighlightSections(False)
    return t


def cell(text, align=Qt.AlignLeft, data=None) -> QTableWidgetItem:
    it = QTableWidgetItem(str(text))
    it.setTextAlignment(align | Qt.AlignVCenter)
    if data is not None:
        it.setData(Qt.UserRole, data)
    return it


RIGHT = Qt.AlignRight


def guard(parent, fn, *args, **kw):
    """API 호출을 감싸 오류를 대화상자로 보여주고 None 을 돌려준다."""
    try:
        return fn(*args, **kw)
    except ApiError as e:
        QMessageBox.warning(parent, "알림", str(e))
        return None
