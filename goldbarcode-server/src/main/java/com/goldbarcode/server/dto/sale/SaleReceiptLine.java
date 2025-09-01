package com.goldbarcode.server.dto.sale;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/* 판매 영수증 품목 DTO */
@Getter
@Setter
@NoArgsConstructor
public class SaleReceiptLine {
	private String name;
	private String barcode;
	private Integer qty;
	private BigDecimal unitPrice;
	private BigDecimal lineTotal;
}
