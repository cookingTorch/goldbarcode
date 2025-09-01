package com.goldbarcode.server.domain;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/* 판매 도메인 */
@Getter
@Setter
@NoArgsConstructor
public class Sale {
	private Long id;
	private BigDecimal totalAmount;
	private String notes;
	private LocalDateTime createdAt;
}
