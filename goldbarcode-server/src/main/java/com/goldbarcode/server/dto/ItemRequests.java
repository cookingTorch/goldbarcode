package com.goldbarcode.server.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/* 물품 생성/수정 요청 DTO */
public class ItemRequests {

	/* 물품 생성 요청 */
	public static class Create {
		@NotBlank
		public String name;

		@DecimalMin(value = "0.0")
		public BigDecimal price;

		@DecimalMin(value = "0.0")
		public BigDecimal goldWeightGram;

		@Min(0) @Max(24)
		public Integer karatK;

		public String barcode;

		public String notes;
	}

	/* 물품 수정 요청 */
	public static class Update {
		@NotBlank
		public String name;

		@DecimalMin(value = "0.0")
		public BigDecimal price;

		@DecimalMin(value = "0.0")
		public BigDecimal goldWeightGram;

		@Min(0) @Max(24)
		public Integer karatK;

		public String barcode;

		public String notes;
	}
}
