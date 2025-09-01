package com.goldbarcode.server.dto.sale;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/* 판매 요약 DTO */
@Getter
@Setter
@NoArgsConstructor
public class SaleSummary {
	private Long id;
	private BigDecimal totalAmount;
	private Integer itemCount;
	private LocalDateTime createdAt;
}
