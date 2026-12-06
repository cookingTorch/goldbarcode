"""서버 통신. 서버 주소/아이디는 QSettings(레지스트리)에 저장하고, 비밀번호와 토큰은 저장하지 않는다."""
import httpx
from PySide6.QtCore import QObject, QSettings, Signal

DEFAULT_URL = "http://127.0.0.1:8080"


class ApiError(Exception):
    pass


class Api(QObject):
    auth_lost = Signal()  # 세션 만료/강제 로그아웃

    def __init__(self):
        super().__init__()
        self.settings = QSettings("GoldBarcode", "Client")
        self.token = ""
        self.user = None       # 로그인한 사용자 dict
        self.store_id = None   # 관리자가 선택한 매장(직원은 서버가 자기 매장으로 고정)
        self._build()

    @property
    def url(self) -> str:
        return self.settings.value("server_url", DEFAULT_URL)

    @property
    def last_username(self) -> str:
        return self.settings.value("username", "")

    @property
    def is_admin(self) -> bool:
        return bool(self.user and self.user["role"] == "admin")

    def set_url(self, url: str):
        url = url.strip().rstrip("/") or DEFAULT_URL
        if "://" not in url:
            url = "http://" + url
        self.settings.setValue("server_url", url)
        self._build()

    def _build(self):
        headers = {"Authorization": f"Bearer {self.token}"} if self.token else {}
        self.http = httpx.Client(base_url=self.url, headers=headers, timeout=10.0)

    def _call(self, method: str, path: str, **kw):
        try:
            r = self.http.request(method, path, **kw)
        except httpx.HTTPError:
            raise ApiError(f"서버에 연결할 수 없습니다.\n주소를 확인해 주세요: {self.url}")
        if r.status_code >= 400:
            try:
                detail = r.json().get("detail")
            except ValueError:
                detail = None
            if isinstance(detail, list):  # 입력값 검증 오류
                detail = "입력값이 올바르지 않습니다"
            if r.status_code == 401 and path != "/api/auth/login":
                self.token, self.user = "", None
                self._build()
                self.auth_lost.emit()
                raise ApiError("로그인이 만료되었습니다. 다시 로그인해 주세요.")
            raise ApiError(detail or f"요청 실패 ({r.status_code})")
        return r

    def _json(self, method, path, **kw):
        r = self._call(method, path, **kw)
        return r.json() if r.content else None

    def _sp(self, **extra):
        """매장 지정 파라미터(관리자용)."""
        p = dict(extra)
        if self.store_id is not None:
            p["store_id"] = self.store_id
        return p

    # 인증
    def login(self, username: str, password: str):
        d = self._json("POST", "/api/auth/login", json={"username": username.strip(), "password": password})
        self.token, self.user = d["token"], d["user"]
        self.settings.setValue("username", username.strip())
        self._build()

    def logout(self):
        try:
            if self.token:
                self._call("POST", "/api/auth/logout")
        except ApiError:
            pass
        self.token, self.user, self.store_id = "", None, None
        self._build()

    def change_password(self, old, new):
        self._call("POST", "/api/auth/password", json={"old_password": old, "new_password": new})

    # 매장/직원
    def stores(self):
        return self._json("GET", "/api/stores")

    def create_store(self, name):
        return self._json("POST", "/api/stores", json={"name": name})

    def update_store(self, store_id, name, active):
        return self._json("PUT", f"/api/stores/{store_id}", json={"name": name, "active": active})

    def users(self):
        return self._json("GET", "/api/users")

    def create_user(self, d):
        return self._json("POST", "/api/users", json=d)

    def update_user(self, user_id, d):
        return self._json("PUT", f"/api/users/{user_id}", json=d)

    # 물품
    def search_items(self, q=""):
        return self._json("GET", "/api/items", params=self._sp(q=q))

    def item_by_barcode(self, code):
        try:
            return self._json("GET", f"/api/items/barcode/{code}", params=self._sp())
        except ApiError as e:
            if "등록되지 않은" in str(e):
                return None
            raise

    def create_item(self, d):
        return self._json("POST", "/api/items", json=d, params=self._sp())

    def update_item(self, item_id, d):
        return self._json("PUT", f"/api/items/{item_id}", json=d, params=self._sp())

    def delete_item(self, item_id):
        self._call("DELETE", f"/api/items/{item_id}")

    def adjust_stock(self, item_id, delta):
        return self._json("POST", f"/api/items/{item_id}/stock", params=self._sp(delta=delta))

    # 판매
    def create_sale(self, lines, notes=""):
        return self._json("POST", "/api/sales", json={"lines": lines, "notes": notes}, params=self._sp())

    def list_sales(self, d_from, d_to, store_id=None):
        """store_id 가 None 이면 관리자는 전체 매장(직원은 서버가 자기 매장으로 제한)."""
        p = {"from": d_from, "to": d_to}
        if store_id is not None:
            p["store_id"] = store_id
        return self._json("GET", "/api/sales", params=p)

    def get_sale(self, sale_id):
        return self._json("GET", f"/api/sales/{sale_id}")

    def today(self):
        return self._json("GET", "/api/stats/today", params=self._sp())

    def barcode_png(self, text) -> bytes:
        return self._call("GET", "/api/barcodes/code128", params={"text": text}).content
