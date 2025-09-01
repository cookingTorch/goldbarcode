package com.goldbarcode.server.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/* 물품 응답 DTO */
public class ItemResponse {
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
