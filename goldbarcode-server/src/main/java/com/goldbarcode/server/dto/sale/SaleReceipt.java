package com.goldbarcode.server.dto.sale;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/* 판매 영수증 DTO */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SaleReceipt {
	private Long saleId;
	private BigDecimal totalAmount;
	private LocalDateTime createdAt;
	private List<SaleReceiptLine> lines;
}
