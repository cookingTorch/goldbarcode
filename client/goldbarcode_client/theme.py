"""차콜 + 샴페인 골드 테마."""
BG = "#0f0f11"
PANEL = "#17171a"
RAISED = "#1f1f23"
LINE = "#2c2a26"
GOLD = "#c9a24b"
GOLD_LIGHT = "#e8cf8c"
GOLD_DARK = "#8f6f2a"
TEXT = "#ece7da"
MUTED = "#8d8779"
DANGER = "#c0594f"

SERIF = '"Georgia", "Malgun Gothic", serif'  # 영문/숫자는 Georgia, 한글은 맑은 고딕으로 대체
SANS = '"Malgun Gothic", "Segoe UI", sans-serif'

QSS = f"""
* {{ font-family: {SANS}; font-size: 14px; color: {TEXT}; outline: 0; }}
QMainWindow, QDialog, QWidget#page {{ background: {BG}; }}
QWidget {{ background: transparent; }}
QDialog, QMessageBox, QInputDialog {{ background: {BG}; }}

#sidebar {{ background: {PANEL}; border-right: 1px solid {LINE}; }}
#brand {{ font-family: {SERIF}; font-size: 19px; letter-spacing: 2px; color: {GOLD_LIGHT}; }}
#brandSub {{ color: {MUTED}; font-size: 11px; letter-spacing: 2px; }}
#navbtn {{ text-align: left; padding: 13px 22px; border: none; border-left: 3px solid transparent;
          color: {MUTED}; background: transparent; font-size: 15px; }}
#navbtn:hover {{ color: {TEXT}; background: {RAISED}; }}
#navbtn:checked {{ color: {GOLD_LIGHT}; border-left: 3px solid {GOLD}; background: {RAISED}; }}

#title {{ font-family: {SERIF}; font-size: 26px; color: {GOLD_LIGHT}; }}
#caption {{ color: {MUTED}; font-size: 12px; letter-spacing: 1px; }}
#card {{ background: {PANEL}; border: 1px solid {LINE}; border-radius: 10px; }}
#total {{ font-family: {SERIF}; font-size: 40px; color: {GOLD_LIGHT}; }}
#stat {{ font-family: {SERIF}; font-size: 20px; color: {GOLD}; }}

QLineEdit, QSpinBox, QDoubleSpinBox, QDateEdit, QTextEdit, QPlainTextEdit {{
  background: {RAISED}; border: 1px solid {LINE}; border-radius: 6px; padding: 8px 10px;
  selection-background-color: {GOLD_DARK}; selection-color: {TEXT}; }}
QLineEdit:focus, QSpinBox:focus, QDoubleSpinBox:focus, QDateEdit:focus, QTextEdit:focus {{ border: 1px solid {GOLD}; }}
#scan {{ font-size: 18px; padding: 12px 14px; border: 1px solid {GOLD_DARK}; }}

QComboBox {{ background: {RAISED}; border: 1px solid {LINE}; border-radius: 6px; padding: 8px 12px; }}
QComboBox:focus, QComboBox:on {{ border: 1px solid {GOLD}; }}
QComboBox QAbstractItemView {{ background: {RAISED}; border: 1px solid {GOLD_DARK}; padding: 4px; outline: 0;
  selection-background-color: #2e2819; selection-color: {GOLD_LIGHT}; }}
QPushButton {{ background: {RAISED}; border: 1px solid {LINE}; border-radius: 6px; padding: 9px 18px; }}
QPushButton:hover {{ border-color: {GOLD_DARK}; color: {GOLD_LIGHT}; }}
QPushButton:disabled {{ color: {MUTED}; }}
QPushButton#primary {{ background: qlineargradient(x1:0,y1:0,x2:0,y2:1, stop:0 {GOLD_LIGHT}, stop:1 {GOLD});
  color: #1a1408; border: none; font-weight: bold; padding: 12px 22px; }}
QPushButton#primary:hover {{ background: qlineargradient(x1:0,y1:0,x2:0,y2:1, stop:0 #f3dd9f, stop:1 {GOLD_LIGHT}); color: #1a1408; }}
QPushButton#primary:disabled {{ background: {RAISED}; color: {MUTED}; }}
QPushButton#danger:hover {{ border-color: {DANGER}; color: {DANGER}; }}

QTableWidget, QTableView {{ background: {PANEL}; alternate-background-color: #1b1b1e; border: 1px solid {LINE};
  border-radius: 8px; gridline-color: transparent; selection-background-color: #2e2819; selection-color: {GOLD_LIGHT}; }}
QTableWidget::item {{ padding: 6px 8px; border: none; border-bottom: 1px solid {LINE}; }}
QTableWidget::item:focus, QTableWidget::item:selected, QTableWidget::item:selected:active, QTableWidget::item:selected:!active, QTableWidget::item:hover {{
  border: none; border-bottom: 1px solid {LINE}; outline: none; }}
QTableWidget::item:selected {{ background: #2e2819; color: {GOLD_LIGHT}; }}
#qtybtn {{ padding: 0; min-width: 28px; max-width: 28px; min-height: 28px; max-height: 28px; font-size: 16px; }}
QHeaderView {{ background: transparent; }}
QHeaderView::section {{ background: {PANEL}; color: {GOLD}; border: none; border-bottom: 1px solid {GOLD_DARK};
  padding: 10px 8px; font-size: 12px; letter-spacing: 1px; }}
QTableCornerButton::section {{ background: {PANEL}; border: none; }}

QTextBrowser {{ background: {PANEL}; border: 1px solid {LINE}; border-radius: 8px; padding: 10px; }}
QScrollBar:vertical {{ background: transparent; width: 10px; }}
QScrollBar::handle:vertical {{ background: {LINE}; border-radius: 5px; min-height: 30px; }}
QScrollBar::handle:vertical:hover {{ background: {GOLD_DARK}; }}
QScrollBar::add-line, QScrollBar::sub-line {{ height: 0; width: 0; }}
QScrollBar:horizontal {{ height: 10px; background: transparent; }}
QScrollBar::handle:horizontal {{ background: {LINE}; border-radius: 5px; }}
QToolTip {{ background: {RAISED}; color: {TEXT}; border: 1px solid {GOLD_DARK}; }}
QMenu {{ background: {RAISED}; border: 1px solid {LINE}; }}
QMenu::item {{ padding: 8px 24px; }}
QMenu::item:selected {{ background: #2e2819; color: {GOLD_LIGHT}; }}
QCalendarWidget QWidget {{ background: {PANEL}; }}
"""
