package com.goldbarcode.server.dto.sale;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/* 판매 생성 요청 DTO */
@Getter
@Setter
@NoArgsConstructor
public class SaleCreate {

	private List<Line> items;
	private String notes;

	/* 판매 품목 요청 DTO */
	@Getter
	@Setter
	@NoArgsConstructor
	public static class Line {
		private Long itemId;
		private Integer qty;
		private BigDecimal unitPrice;
	}
}
