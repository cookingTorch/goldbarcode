package com.goldbarcode.client;

import java.math.BigDecimal;

/**
 * 장바구니 라인
 */
public class CartLine {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	public Item item;
	public int qty;

	public CartLine(Item item) {
		this.item = item;
		this.qty = 1;
	}

	// ---------------------------------------------------------------------
	// Methods
	// ---------------------------------------------------------------------

	/**
	 * 단가 조회
	 * @return 아이템 단가
	 */
	public BigDecimal unitPrice() {
		return item.price;
	}

	/**
	 * 합계 금액 계산
	 * @return 단가 × 수량
	 */
	public BigDecimal lineTotal() {
		return item.price.multiply(BigDecimal.valueOf(qty));
	}
}
