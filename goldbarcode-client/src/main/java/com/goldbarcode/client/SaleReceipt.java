package com.goldbarcode.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 판매 영수증 DTO
 */
public class SaleReceipt {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	public Long saleId;
	public BigDecimal totalAmount;
	public LocalDateTime createdAt;
	public List<SaleReceiptLine> lines;
}
