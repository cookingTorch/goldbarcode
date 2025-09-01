package com.goldbarcode.client;

import java.math.BigDecimal;

/**
 * 아이템 생성 요청 DTO
 */
public class ItemCreate {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	public String name;
	public BigDecimal price;
	public BigDecimal goldWeightGram;
	public Integer karatK;
	public String barcode;
	public String notes;
}
