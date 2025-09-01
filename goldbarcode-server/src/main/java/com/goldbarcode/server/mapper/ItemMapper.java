package com.goldbarcode.server.mapper;

import com.goldbarcode.server.domain.Item;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/* 물품 매퍼 인터페이스 */
@Mapper
public interface ItemMapper {

	/* ID로 조회 */
	Item findById(@Param("id") Long id);

	/* 바코드로 조회 */
	Item findByBarcode(@Param("barcode") String barcode);

	/* 검색 */
	List<Item> search(@Param("q") String q);

	/* 등록 */
	void insert(Item item);

	/* 수정 */
	int update(Item item);

	/* 삭제 */
	int delete(@Param("id") Long id);

	/* 재고 증감 */
	int adjustStock(@Param("id") Long id, @Param("delta") int delta);
}
