package com.goldbarcode.client;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 판매 생성 요청 DTO
 */
public class SaleCreate {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	public List<Line> items = new ArrayList<>();
	public String notes;

	// ---------------------------------------------------------------------
	// Nested types
	// ---------------------------------------------------------------------
	public static class Line {
		public Long itemId;
		public Integer qty;
		public BigDecimal unitPrice;
	}
}
