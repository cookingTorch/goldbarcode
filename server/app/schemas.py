from datetime import datetime
from decimal import Decimal
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field, field_validator


# ---------- 인증/매장/직원 ----------
class LoginIn(BaseModel):
    username: str
    password: str


class StoreIn(BaseModel):
    name: str = Field(min_length=1, max_length=100)
    active: bool = True

    @field_validator("name")
    @classmethod
    def _strip(cls, v: str) -> str:
        return v.strip()


class StoreOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: int
    name: str
    active: bool


class UserOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: int
    username: str
    display_name: str
    role: str
    store_id: int | None
    store_name: str | None = None
    active: bool


class LoginOut(BaseModel):
    token: str
    user: UserOut


class UserCreate(BaseModel):
    username: str = Field(min_length=3, max_length=50, pattern=r"^[A-Za-z0-9_.-]+$")
    password: str = Field(min_length=8, max_length=100)
    display_name: str = Field("", max_length=100)
    role: Literal["admin", "staff"] = "staff"
    store_id: int | None = None


class UserUpdate(BaseModel):
    display_name: str | None = Field(None, max_length=100)
    password: str | None = Field(None, min_length=8, max_length=100)
    role: Literal["admin", "staff"] | None = None
    store_id: int | None = None
    clear_store: bool = False
    active: bool | None = None


class PasswordChange(BaseModel):
    old_password: str
    new_password: str = Field(min_length=8, max_length=100)


# ---------- 물품 ----------
class ItemIn(BaseModel):
    name: str = Field(min_length=1, max_length=200)
    price: int = Field(0, ge=0)
    weight_g: Decimal = Field(Decimal("0"), ge=0, max_digits=10, decimal_places=3)
    karat: int = Field(24, ge=0, le=24)
    barcode: str | None = Field(None, max_length=64)
    notes: str = ""
    stock_qty: int = Field(0, ge=0)  # 신규 등록 시 현재 매장의 초기 재고. 수정 시에는 무시

    @field_validator("name", "notes")
    @classmethod
    def _strip(cls, v: str) -> str:
        return v.strip()

    @field_validator("barcode")
    @classmethod
    def _blank_to_none(cls, v: str | None) -> str | None:
        v = (v or "").strip()
        return v or None


class ItemOut(BaseModel):
    id: int
    name: str
    price: int
    weight_g: Decimal
    karat: int
    barcode: str | None
    notes: str
    stock_qty: int  # 조회 대상 매장의 재고(매장 미지정이면 전 매장 합계)
    created_at: datetime
    updated_at: datetime


# ---------- 판매 ----------
class SaleLineIn(BaseModel):
    item_id: int
    qty: int = Field(gt=0)
    unit_price: int | None = Field(None, ge=0)  # 비우면 물품 현재가


class SaleIn(BaseModel):
    lines: list[SaleLineIn] = Field(min_length=1)
    notes: str = ""


class SaleLineOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: int
    item_id: int | None
    item_name: str
    barcode: str | None
    qty: int
    unit_price: int


class SaleOut(BaseModel):
    id: int
    store_id: int
    store_name: str
    seller: str
    sold_at: datetime
    total: int
    notes: str
    lines: list[SaleLineOut]


class SaleSummary(BaseModel):
    id: int
    store_id: int
    store_name: str
    sold_at: datetime
    total: int
    line_count: int
    first_item: str
