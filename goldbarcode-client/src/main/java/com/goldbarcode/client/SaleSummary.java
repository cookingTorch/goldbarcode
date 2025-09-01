package com.goldbarcode.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 판매 이력 요약 DTO
 */
public class SaleSummary {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	public Long id;
	public BigDecimal totalAmount;
	public Integer itemCount;
	public LocalDateTime createdAt;
}
