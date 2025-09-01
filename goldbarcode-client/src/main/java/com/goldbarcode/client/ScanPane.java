package com.goldbarcode.client;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 스캔 화면
 */
public class ScanPane extends VBox {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	private final Api api;
	private final Consumer<String> onNotFound;
	private final TextField tf = new TextField();
	private final VBox card = new VBox(8);
	private final Consumer<Item> onEdit;

	private final NumberFormat money = NumberFormat.getNumberInstance(Locale.KOREA);
	private final NumberFormat grams = NumberFormat.getNumberInstance(Locale.KOREA);

	// ---------------------------------------------------------------------
	// Ctor
	// ---------------------------------------------------------------------
	public ScanPane(Api api) {
		this(api, null, null);
	}

	/**
	 * 스캔 화면 초기화
	 */
	public ScanPane(Api api, Consumer<String> onNotFound, Consumer<Item> onEdit) {
		this.api = api;
		this.onNotFound = onNotFound;
		this.onEdit = onEdit;

		grams.setMaximumFractionDigits(3);
		grams.setMinimumFractionDigits(0);

		setPadding(new Insets(16));
		setSpacing(12);

		Label title = new Label("스캔");
		title.setFont(Font.font(18));

		tf.setPromptText("여기에 바코드를 스캔하세요 (스캐너가 Enter 전송하도록 설정)");
		tf.setOnAction(e -> handleScan());

		card.setPadding(new Insets(16));
		card.setAlignment(Pos.CENTER_LEFT);
		card.setStyle("-fx-background-color: -fx-control-inner-background; -fx-background-radius: 12; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 12, 0, 0, 3);");
		card.getChildren().add(new Label("결과가 여기에 표시됩니다."));

		getChildren().addAll(title, tf, card);

		javafx.application.Platform.runLater(tf::requestFocus);
		javafx.application.Platform.runLater(() -> {
			tf.deselect();
			tf.positionCaret(tf.getText().length());
		});
	}

	// ---------------------------------------------------------------------
	// Actions
	// ---------------------------------------------------------------------

	/**
	 * 바코드 입력 처리
	 */
	private void handleScan() {
		String raw = tf.getText();
		String code = raw == null ? "" : raw.replaceAll("\\p{C}", "").trim();
		if (code.isEmpty()) return;

		try {
			Item item = api.getByBarcode(code);
			if (item == null) {
				renderNotFound(code);
			} else {
				renderItem(item);
			}
		} catch (Exception ex) {
			renderError("조회 실패: " + ex.getMessage());
		} finally {
			tf.clear();
			tf.requestFocus();
			tf.deselect();
			tf.positionCaret(tf.getText().length());
		}
	}

	/**
	 * 스캔 입력창 포커스 요청
	 */
	public void requestScanFocus() {
		javafx.application.Platform.runLater(() -> {
			tf.requestFocus();
			tf.deselect();
			tf.positionCaret(tf.getText().length());
		});
	}

	/**
	 * 전역 키 훅용 스캔 입력창 반환
	 */
	public TextField getScanInput() {
		return tf;
	}

	/**
	 * 조회 결과 카드 렌더링
	 */
	private void renderItem(Item i) {
		Button cancel = new Button("판매 취소");
		Button sell = new Button("판매");
		Region spacerTop = new Region();
		HBox header = new HBox(10, cancel, spacerTop, sell);
		HBox.setHgrow(spacerTop, Priority.ALWAYS);

		cancel.setOnAction(e -> adjust(i, +1));
		sell.setOnAction(e -> adjust(i, -1));

		Button edit = new Button("수정");
		edit.setOnAction(e -> {
			if (onEdit != null) onEdit.accept(i);
		});
		Region spacerBottom = new Region();
		HBox bottom = new HBox(10, spacerBottom, edit);
		HBox.setHgrow(spacerBottom, Priority.ALWAYS);

		card.getChildren().setAll(
				header,
				buildRow("이름", i.name),
				buildRow("가격", i.price == null ? "" : money.format(i.price)),
				buildRow("K", i.karatK == null ? "" : String.valueOf(i.karatK)),
				buildRow("금(g)", i.goldWeightGram == null ? "" : grams.format(i.goldWeightGram)),
				buildRow("순금(g)", formatPureGold(i)),
				buildRow("바코드", i.barcode),
				buildRow("재고", String.valueOf(i.stockQty == null ? 0 : i.stockQty)),
				buildRow("비고", i.notes == null ? "" : i.notes),
				bottom
		);
	}

	/**
	 * 재고 증감 실행
	 */
	private void adjust(Item i, int delta) {
		try {
			Item after = api.adjustStock(i.id, delta);
			renderItem(after);
		} catch (Exception ex) {
			renderError("재고 변경 실패: " + ex.getMessage());
		}
	}

	/**
	 * 미등록 안내 카드 렌더링
	 */
	private void renderNotFound(String code) {
		Label msg = new Label("등록된 물품 없음: " + code);
		msg.setStyle("-fx-text-fill: -fx-text-base-color; -fx-font-size: 14px;");

		Button go = new Button("등록 화면으로 이동");
		go.setOnAction(e -> {
			if (onNotFound != null) onNotFound.accept(code);
		});

		VBox box = new VBox(10, msg, go);
		box.setAlignment(Pos.CENTER_LEFT);
		card.getChildren().setAll(box);
	}

	/**
	 * 에러 메시지 표시
	 */
	private void renderError(String m) {
		Label msg = new Label(m);
		msg.setStyle("-fx-text-fill: #B00020; -fx-font-weight: bold;");
		card.getChildren().setAll(msg);
	}

	// ---------------------------------------------------------------------
	// UI helpers
	// ---------------------------------------------------------------------

	/**
	 * 카드 행 생성
	 */
	private HBox buildRow(String label, String value) {
		Label l = new Label(label);
		l.setStyle("-fx-text-fill: -fx-text-base-color; -fx-opacity: 0.7;");
		Label v = new Label(value == null ? "" : value);
		v.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
		Region spacer = new Region();
		HBox.setHgrow(spacer, Priority.ALWAYS);
		HBox row = new HBox(12, l, spacer, v);
		row.setAlignment(Pos.CENTER_LEFT);
		return row;
	}

	// ---------------------------------------------------------------------
	// Helpers
	// ---------------------------------------------------------------------

	/**
	 * 순금 중량 포맷
	 */
	private String formatPureGold(Item i) {
		java.math.BigDecimal w = (i.goldWeightGram == null) ? java.math.BigDecimal.ZERO : i.goldWeightGram;
		int kRaw = (i.karatK == null) ? 0 : i.karatK;
		int k = Math.max(0, Math.min(24, kRaw));

		java.math.BigDecimal result = w
				.multiply(java.math.BigDecimal.valueOf(k))
				.divide(java.math.BigDecimal.valueOf(24), 3, java.math.RoundingMode.HALF_UP);

		return grams.format(result.doubleValue());
	}
}
