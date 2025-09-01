package com.goldbarcode.client;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * 판매 장바구니 화면
 */
public class CartPane extends VBox {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	private final Api api;
	private final TextField scan = new TextField();
	private final TableView<CartLine> table = new TableView<>();
	private final ObservableList<CartLine> lines = FXCollections.observableArrayList();
	private final Label totalLbl = new Label("0");
	private final NumberFormat money = NumberFormat.getNumberInstance(Locale.KOREA);

	// ---------------------------------------------------------------------
	// Ctor
	// ---------------------------------------------------------------------
	public CartPane(Api api) {
		this.api = api;

		setPadding(new Insets(16));
		setSpacing(10);

		Label title = new Label("판매");
		title.setStyle("-fx-font-size:18px; -fx-font-weight:bold;");

		scan.setPromptText("바코드를 스캔하세요 (Enter)");
		scan.setOnAction(e -> onScan());
		scan.requestFocus();

		// 테이블 컬럼
		TableColumn<CartLine, String> c1 = new TableColumn<>("이름");
		c1.setCellValueFactory(v -> new javafx.beans.property.SimpleStringProperty(v.getValue().item.name));

		TableColumn<CartLine, String> c2 = new TableColumn<>("바코드");
		c2.setCellValueFactory(v -> new javafx.beans.property.SimpleStringProperty(v.getValue().item.barcode));

		TableColumn<CartLine, String> c3 = new TableColumn<>("수량");
		c3.setCellFactory(col -> new TableCell<>() {
			final Button minus = new Button("-");
			final Label q = new Label();
			final Button plus = new Button("+");
			final HBox box = new HBox(6, minus, q, plus);
			{ box.setAlignment(Pos.CENTER); }
			@Override protected void updateItem(String s, boolean empty) {
				super.updateItem(s, empty);
				if (empty) { setGraphic(null); return; }
				CartLine line = getTableView().getItems().get(getIndex());
				q.setText(String.valueOf(line.qty));
				minus.setOnAction(e -> { if (line.qty > 1) { line.qty--; refreshLine(line); }});
				plus.setOnAction(e -> { line.qty++; refreshLine(line); });
				setGraphic(box);
			}
		});
		c3.setCellValueFactory(v -> new javafx.beans.property.SimpleStringProperty(String.valueOf(v.getValue().qty)));

		TableColumn<CartLine, String> c4 = new TableColumn<>("단가");
		c4.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(money.format(v.getValue().unitPrice()))
		);

		TableColumn<CartLine, String> c5 = new TableColumn<>("합계");
		c5.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(money.format(v.getValue().lineTotal()))
		);

		TableColumn<CartLine, Void> c6 = new TableColumn<>("삭제");
		c6.setCellFactory(col -> new TableCell<>() {
			final Button del = new Button("X");
			@Override protected void updateItem(Void v, boolean empty) {
				super.updateItem(v, empty);
				if (empty) { setGraphic(null); return; }
				del.setOnAction(e -> {
					CartLine line = getTableView().getItems().get(getIndex());
					lines.remove(line);
					refreshTotal();
				});
				setGraphic(del);
			}
		});

		table.getColumns().addAll(c1, c2, c3, c4, c5, c6);
		table.setItems(lines);
		table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

		// 하단 버튼
		Button clear = new Button("비우기");
		clear.setOnAction(e -> { lines.clear(); refreshTotal(); });

		Button pay = new Button("결제");
		pay.setDefaultButton(true);
		pay.setOnAction(e -> doPay());

		Region spacer = new Region();
		HBox.setHgrow(spacer, Priority.ALWAYS);
		HBox bottom = new HBox(10, new Label("총액"), totalLbl, spacer, clear, pay);
		bottom.setAlignment(Pos.CENTER_LEFT);

		getChildren().addAll(title, scan, table, bottom);
	}

	// ---------------------------------------------------------------------
	// Actions
	// ---------------------------------------------------------------------

	/**
	 * 스캔 입력 처리
	 */
	private void onScan() {
		String code = scan.getText() == null ? "" : scan.getText().replaceAll("\\p{C}", "").trim();
		if (code.isEmpty()) return;
		try {
			Item item = api.getByBarcode(code);
			if (item == null) {
				new Alert(Alert.AlertType.WARNING, "미등록 바코드: " + code).showAndWait();
			} else {
				addOrInc(item);
			}
		} catch (Exception ex) {
			new Alert(Alert.AlertType.ERROR, "조회 실패: " + ex.getMessage()).showAndWait();
		} finally {
			scan.clear();
			scan.requestFocus();
			scan.deselect();
			scan.positionCaret(scan.getText().length());
		}
	}

	/**
	 * 동일 품목 수량 증가 또는 신규 라인 추가
	 * @param item 스캔된 아이템
	 */
	private void addOrInc(Item item) {
		for (CartLine l : lines) {
			if (l.item.id.equals(item.id)) {
				l.qty++;
				refreshLine(l);
				return;
			}
		}
		lines.add(new CartLine(item));
		refreshTotal();
	}

	/**
	 * 라인 리프레시 후 총액 갱신
	 * @param l 대상 라인
	 */
	private void refreshLine(CartLine l) {
		table.refresh();
		refreshTotal();
	}

	/**
	 * 총액 갱신
	 */
	private void refreshTotal() {
		BigDecimal total = BigDecimal.ZERO;
		for (CartLine l : lines) total = total.add(l.lineTotal());
		totalLbl.setText(NumberFormat.getNumberInstance(Locale.KOREA).format(total));
	}

	/**
	 * 결제 처리
	 */
	private void doPay() {
		if (lines.isEmpty()) return;
		try {
			SaleCreate req = new SaleCreate();
			for (CartLine l : lines) {
				SaleCreate.Line line = new SaleCreate.Line();
				line.itemId = l.item.id;
				line.qty = l.qty;
				line.unitPrice = l.item.price;
				req.items.add(line);
			}
			SaleReceipt r = api.createSale(req);
			new Alert(
					Alert.AlertType.INFORMATION,
					"결제 완료\n영수증: " + r.saleId + "\n총액: " +
							NumberFormat.getNumberInstance(Locale.KOREA).format(r.totalAmount)
			).showAndWait();
			lines.clear();
			refreshTotal();
			scan.requestFocus();
		} catch (Exception ex) {
			new Alert(Alert.AlertType.ERROR, "결제 실패: " + ex.getMessage()).showAndWait();
		}
	}

	// ---------------------------------------------------------------------
	// Focus helpers
	// ---------------------------------------------------------------------

	/**
	 * 전역 키 훅에서 사용할 스캔 입력창 조회
	 * @return 스캔 입력 TextField
	 */
	public TextField getScanInput() {
		return scan;
	}

	/**
	 * 외부에서 탭 전환 시 호출하여 입력창 포커스 강제
	 */
	public void requestScanFocus() {
		javafx.application.Platform.runLater(() -> {
			scan.requestFocus();
			scan.deselect();
			scan.positionCaret(scan.getText().length());
		});
	}
}
