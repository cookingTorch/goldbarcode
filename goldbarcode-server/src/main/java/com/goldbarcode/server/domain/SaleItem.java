package com.goldbarcode.server.domain;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

/* 판매 품목 도메인 */
@Getter
@Setter
@NoArgsConstructor
public class SaleItem {
	private Long id;
	private Long saleId;
	private Long itemId;
	private Integer qty;
	private BigDecimal unitPrice;
	private BigDecimal lineTotal;

	public SaleItem(Long saleId, Long itemId, Integer qty, BigDecimal unitPrice, BigDecimal lineTotal) {
		this.saleId = saleId;
		this.itemId = itemId;
		this.qty = qty;
		this.unitPrice = unitPrice;
		this.lineTotal = lineTotal;
	}
}
