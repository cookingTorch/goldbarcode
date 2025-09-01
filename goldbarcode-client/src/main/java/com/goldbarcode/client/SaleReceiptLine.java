package com.goldbarcode.client;

import java.math.BigDecimal;

/**
 * 판매 영수증 라인 DTO
 */
public class SaleReceiptLine {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	public String name;
	public String barcode;
	public Integer qty;
	public BigDecimal unitPrice;
	public BigDecimal lineTotal;
}
