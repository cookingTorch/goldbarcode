package com.goldbarcode.server.web;

import com.goldbarcode.server.domain.Item;
import com.goldbarcode.server.dto.ItemRequests;
import com.goldbarcode.server.dto.ItemResponse;
import com.goldbarcode.server.service.ItemService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/* 물품 API */
@RestController
@RequestMapping("/api/items")
public class ItemController {

	private final ItemService service;

	public ItemController(ItemService service) { this.service = service; }

	/* 아이템 단건 조회 */
	@GetMapping("/{id}")
	public ResponseEntity<ItemResponse> get(@PathVariable Long id) {
		Item i = service.getById(id);
		return (i == null) ? ResponseEntity.notFound().build() : ResponseEntity.ok(toRes(i));
	}

	/* 바코드로 조회 */
	@GetMapping("/barcode/{barcode}")
	public ResponseEntity<ItemResponse> getByBarcode(@PathVariable("barcode") String barcode) {
		Item i = service.getByBarcode(barcode);
		return (i == null) ? ResponseEntity.notFound().build() : ResponseEntity.ok(toRes(i));
	}

	/* 아이템 검색 */
	@GetMapping
	public List<ItemResponse> search(@RequestParam(value = "q", required = false) String q) {
		return service.search(q).stream().map(this::toRes).collect(Collectors.toList());
	}

	/* 아이템 등록 */
	@PostMapping
	public ResponseEntity<ItemResponse> create(@Validated @RequestBody ItemRequests.Create req) {
		Item i = fromCreate(req);
		service.create(i);
		return ResponseEntity.ok(toRes(i));
	}

	/* 재고 증감 */
	@PostMapping("/{id}/stock")
	public ResponseEntity<ItemResponse> adjustStock(@PathVariable("id") Long id,
													@RequestParam("delta") int delta) {
		Item cur = service.getById(id);
		if (cur == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "물품이 없습니다: id=" + id);

		int now = (cur.getStockQty() == null) ? 0 : cur.getStockQty();
		if (now + delta < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "재고는 음수가 될 수 없습니다");

		Item after = service.adjustStock(id, delta);
		return ResponseEntity.ok(toRes(after));
	}

	/* 아이템 수정 */
	@PutMapping("/{id}")
	public ResponseEntity<ItemResponse> update(@PathVariable("id") Long id,
											   @Validated @RequestBody ItemRequests.Update req) {
		Item exist = service.getById(id);
		if (exist == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "물품이 없습니다: id=" + id);

		String newBarcode = emptyToNull(req.barcode);
		String oldBarcode = exist.getBarcode();

		// 바코드가 변경되며 새 값이 비어있지 않을 때만 중복 검사
		if (!Objects.equals(oldBarcode, newBarcode) && newBarcode != null) {
			Item dup = service.getByBarcode(newBarcode);
			if (dup != null) throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용 중인 바코드입니다: " + newBarcode);
		}

		Item i = fromUpdate(id, req);
		service.update(i);

		Item after = service.getById(id);
		return ResponseEntity.ok(toRes(after));
	}

	/* 아이템 삭제 */
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		return service.delete(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
	}

	/* DTO → 엔티티 변환 공통 */
	private Item mapToItem(String name,
						   java.math.BigDecimal price,
						   java.math.BigDecimal goldWeightGram,
						   Integer karatK,
						   String barcode,
						   String notes) {
		Item i = new Item();
		i.setName(name == null ? "" : name.trim());
		i.setPrice(nz(price));
		i.setGoldWeightGram(nz(goldWeightGram));
		i.setKaratK(Math.max(0, Math.min(24, ni(karatK))));
		i.setBarcode(emptyToNull(barcode));
		i.setNotes(ns(notes));
		return i;
	}

	/* 생성 DTO → 엔티티 */
	private Item fromCreate(ItemRequests.Create r) {
		return mapToItem(r.name, r.price, r.goldWeightGram, r.karatK, r.barcode, r.notes);
	}

	/* 수정 DTO → 엔티티 */
	private Item fromUpdate(Long id, ItemRequests.Update r) {
		Item i = mapToItem(r.name, r.price, r.goldWeightGram, r.karatK, r.barcode, r.notes);
		i.setId(id);
		return i;
	}

	/* 엔티티 → 응답 DTO */
	private ItemResponse toRes(Item i) {
		ItemResponse r = new ItemResponse();
		r.id = i.getId();
		r.name = i.getName();
		r.price = i.getPrice();
		r.goldWeightGram = i.getGoldWeightGram();
		r.karatK = i.getKaratK();
		r.barcode = i.getBarcode();
		r.notes = i.getNotes();
		r.createdAt = i.getCreatedAt();
		r.updatedAt = i.getUpdatedAt();
		r.stockQty = i.getStockQty();
		return r;
	}

	/* 유틸 */
	private static java.math.BigDecimal nz(java.math.BigDecimal v) { return (v == null) ? java.math.BigDecimal.ZERO : v; }
	private static Integer ni(Integer v) { return (v == null) ? 0 : v; }
	private static String ns(String s) { return (s == null) ? "" : s.trim(); }
	private static String emptyToNull(String s) { return (s == null || s.trim().isEmpty()) ? null : s.trim(); }
}
