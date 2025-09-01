package com.goldbarcode.server.mapper;

import com.goldbarcode.server.domain.Sale;
import com.goldbarcode.server.domain.SaleItem;
import com.goldbarcode.server.dto.sale.SaleReceiptLine;
import com.goldbarcode.server.dto.sale.SaleSummary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/* 판매 매퍼 인터페이스 */
@Mapper
public interface SaleMapper {

	/* 판매 등록 */
	int insertSale(Sale sale);

	/* 판매 품목 등록 */
	void insertSaleItem(SaleItem line);

	/* 재고 차감 시도 성공 시 1 실패 시 0 */
	int decreaseStockIfEnough(@Param("itemId") Long itemId, @Param("qty") int qty);

	/* 재고 변동 이력 기록 */
	void insertMovement(@Param("itemId") Long itemId,
						@Param("delta") int delta,
						@Param("reason") String reason,
						@Param("refType") String refType,
						@Param("refId") Long refId);

	/* 판매 총액 갱신 */
	void updateSaleTotal(@Param("id") Long id, @Param("total") BigDecimal total);

	/* 판매 기본정보 조회 */
	Sale findSale(@Param("id") Long id);

	/* 영수증 품목 조회 */
	List<SaleReceiptLine> findReceiptLines(@Param("saleId") Long saleId);

	/* 판매 목록 조회 기간 필터 가능 */
	List<SaleSummary> listSales(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
