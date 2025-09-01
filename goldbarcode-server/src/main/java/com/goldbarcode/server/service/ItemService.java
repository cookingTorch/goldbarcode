package com.goldbarcode.server.service;

import com.goldbarcode.server.domain.Item;
import com.goldbarcode.server.mapper.ItemMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/* 물품 서비스 */
@Service
@Transactional
public class ItemService {

	/* 의존성 주입 */
	private final ItemMapper mapper;

	public ItemService(ItemMapper mapper) {
		this.mapper = mapper;
	}

	/* ID로 조회 */
	public Item getById(Long id) {
		return mapper.findById(id);
	}

	/* 바코드로 조회 */
	public Item getByBarcode(String barcode) {
		return mapper.findByBarcode(barcode);
	}

	/* 검색 */
	public List<Item> search(String q) {
		return mapper.search(q);
	}

	/* 등록 */
	public Item create(Item item) {
		mapper.insert(item);
		return item;
	}

	/* 수정 */
	public boolean update(Item item) {
		return mapper.update(item) > 0;
	}

	/* 삭제 */
	public boolean delete(Long id) {
		return mapper.delete(id) > 0;
	}

	/* 재고 증감 후 현재 상태 반환 */
	public Item adjustStock(Long id, int delta) {
		int rows = mapper.adjustStock(id, delta);
		if (rows == 0) {
			throw new IllegalArgumentException("재고 변경 실패(존재하지 않거나 음수가 됨)");
		}
		return mapper.findById(id);
	}
}
