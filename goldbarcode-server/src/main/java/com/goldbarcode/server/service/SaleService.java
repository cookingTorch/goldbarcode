package com.goldbarcode.server.service;

import com.goldbarcode.server.domain.Sale;
import com.goldbarcode.server.domain.SaleItem;
import com.goldbarcode.server.dto.sale.SaleCreate;
import com.goldbarcode.server.dto.sale.SaleReceipt;
import com.goldbarcode.server.dto.sale.SaleReceiptLine;
import com.goldbarcode.server.dto.sale.SaleSummary;
import com.goldbarcode.server.mapper.SaleMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/* 판매 서비스 */
@Service
public class SaleService {

	private final SaleMapper mapper;

	public SaleService(SaleMapper mapper) {
		this.mapper = mapper;
	}

	/* 판매 생성 */
	@Transactional
	public SaleReceipt createSale(SaleCreate req) {
		if (req.getItems() == null || req.getItems().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "아이템이 비었습니다");
		}

		Sale s = new Sale();
		s.setNotes(req.getNotes());
		mapper.insertSale(s);
		Long saleId = s.getId();

		BigDecimal total = BigDecimal.ZERO;

		for (SaleCreate.Line l : req.getItems()) {
			if (l.getQty() == null || l.getQty() <= 0) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "수량은 1 이상이어야 합니다");
			}
			int ok = mapper.decreaseStockIfEnough(l.getItemId(), l.getQty());
			if (ok == 0) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "재고 부족: itemId=" + l.getItemId());
			}

			BigDecimal lineTotal = l.getUnitPrice().multiply(BigDecimal.valueOf(l.getQty()));
			total = total.add(lineTotal);

			mapper.insertSaleItem(new SaleItem(saleId, l.getItemId(), l.getQty(), l.getUnitPrice(), lineTotal));
			mapper.insertMovement(l.getItemId(), -l.getQty(), "SALE", "SALE", saleId);
		}

		mapper.updateSaleTotal(saleId, total);

		Sale header = mapper.findSale(saleId);
		List<SaleReceiptLine> lines = new ArrayList<>(mapper.findReceiptLines(saleId));
		return new SaleReceipt(saleId, header.getTotalAmount(), header.getCreatedAt(), lines);
	}

	/* 판매 목록 조회 */
	public List<SaleSummary> list(LocalDate from, LocalDate to) {
		return mapper.listSales(from, to);
	}

	/* 영수증 조회 */
	public SaleReceipt getReceipt(Long id) {
		Sale header = mapper.findSale(id);
		if (header == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "영수증이 없습니다: id=" + id);
		}
		List<SaleReceiptLine> lines = mapper.findReceiptLines(id);
		return new SaleReceipt(header.getId(), header.getTotalAmount(), header.getCreatedAt(), lines);
	}
}
