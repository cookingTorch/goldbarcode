package com.goldbarcode.server.web;

import com.goldbarcode.server.dto.sale.SaleCreate;
import com.goldbarcode.server.dto.sale.SaleReceipt;
import com.goldbarcode.server.dto.sale.SaleSummary;
import com.goldbarcode.server.service.SaleService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/* 판매 API */
@RestController
@RequestMapping("/api/sales")
public class SaleController {

	private final SaleService service;

	public SaleController(SaleService service) { this.service = service; }

	/* 판매 생성 */
	@PostMapping
	public ResponseEntity<SaleReceipt> create(@RequestBody @Validated SaleCreate req) {
		return ResponseEntity.ok(service.createSale(req));
	}

	/* 판매 이력 목록 조회 */
	@GetMapping
	public List<SaleSummary> list(
			@RequestParam(name = "from", required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(name = "to", required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
	) {
		return service.list(from, to);
	}

	/* 영수증 상세 조회 */
	@GetMapping("/{id}")
	public SaleReceipt get(@PathVariable("id") Long id) {
		return service.getReceipt(id);
	}
}
