package com.goldbarcode.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 아이템 DTO
 */
public class Item {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	public Long id;
	public String name;
	public BigDecimal price;
	public BigDecimal goldWeightGram;
	public Integer karatK;
	public String barcode;
	public String notes;
	public LocalDateTime createdAt;
	public LocalDateTime updatedAt;
	public Integer stockQty;
}
