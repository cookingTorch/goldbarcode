package com.goldbarcode.server.domain;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/* 물품 도메인 */
@Getter
@Setter
@NoArgsConstructor
public class Item {
	private Long id;
	private String name;
	private BigDecimal price;
	private BigDecimal goldWeightGram;
	private Integer karatK;
	private String barcode;
	private String notes;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
	private Integer stockQty;
}
