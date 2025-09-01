package com.goldbarcode.client;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * 판매 이력 화면
 */
public class SalesHistoryPane extends VBox {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	private final Api api;
	private final DatePicker from = new DatePicker(LocalDate.now().minusDays(30));
	private final DatePicker to   = new DatePicker(LocalDate.now());
	private final TableView<SaleSummary> table = new TableView<>();
	private final ObservableList<SaleSummary> rows = FXCollections.observableArrayList();
	private final NumberFormat money = NumberFormat.getNumberInstance(Locale.KOREA);

	// ---------------------------------------------------------------------
	// Ctor
	// ---------------------------------------------------------------------
	public SalesHistoryPane(Api api) {
		this.api = api;

		setPadding(new Insets(16));
		setSpacing(10);

		Label title = new Label("판매 이력");
		title.setStyle("-fx-font-size:18px; -fx-font-weight:bold;");

		Button search = new Button("조회");
		HBox top = new HBox(8, new Label("기간"), from, new Label("~"), to, search);
		top.setAlignment(Pos.CENTER_LEFT);

		TableColumn<SaleSummary, String> c1 = new TableColumn<>("영수증");
		c1.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(String.valueOf(v.getValue().id))
		);

		TableColumn<SaleSummary, String> c2 = new TableColumn<>("일시");
		c2.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(
						v.getValue().createdAt == null ? "" : v.getValue().createdAt.toString()
				)
		);

		TableColumn<SaleSummary, String> c3 = new TableColumn<>("품목수");
		c3.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(
						String.valueOf(v.getValue().itemCount == null ? 0 : v.getValue().itemCount)
				)
		);

		TableColumn<SaleSummary, String> c4 = new TableColumn<>("총액");
		c4.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(
						v.getValue().totalAmount == null ? "" : money.format(v.getValue().totalAmount)
				)
		);

		table.getColumns().addAll(c1, c2, c3, c4);
		table.setItems(rows);
		table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

		table.setRowFactory(tv -> {
			TableRow<SaleSummary> row = new TableRow<>();
			row.setOnMouseClicked(ev -> {
				if (ev.getClickCount() == 2 && !row.isEmpty()) {
					openReceipt(row.getItem().id);
				}
			});
			return row;
		});

		search.setOnAction(e -> reload());

		getChildren().addAll(title, top, table);
		reload();
	}

	// ---------------------------------------------------------------------
	// Actions
	// ---------------------------------------------------------------------

	/**
	 * 판매 이력 재조회
	 */
	private void reload() {
		try {
			List<SaleSummary> list = api.listSales(from.getValue(), to.getValue());
			rows.setAll(list);
		} catch (Exception ex) {
			new Alert(Alert.AlertType.ERROR, "이력 조회 실패: " + ex.getMessage()).showAndWait();
		}
	}

	/**
	 * 영수증 모달 열기
	 * @param saleId 영수증 ID
	 */
	private void openReceipt(Long saleId) {
		try {
			SaleReceipt r = api.getSaleReceipt(saleId);

			StringBuilder sb = new StringBuilder();
			sb.append("영수증: ").append(r.saleId).append("\n");
			sb.append("일시: ").append(r.createdAt).append("\n");
			sb.append("총액: ").append(money.format(r.totalAmount)).append("\n\n");

			if (r.lines != null) {
				for (SaleReceiptLine l : r.lines) {
					sb.append(l.name)
							.append(" (").append(l.barcode).append(")  x").append(l.qty)
							.append("  @").append(money.format(l.unitPrice))
							.append("  = ").append(money.format(l.lineTotal))
							.append("\n");
				}
			}

			TextArea ta = new TextArea(sb.toString());
			ta.setEditable(false);
			ta.setPrefSize(520, 360);

			Stage dlg = new Stage();
			dlg.initModality(Modality.APPLICATION_MODAL);
			dlg.setTitle("영수증 상세");
			dlg.setScene(new Scene(new VBox(ta), 540, 380));
			dlg.showAndWait();
		} catch (Exception ex) {
			new Alert(Alert.AlertType.ERROR, "영수증 조회 실패: " + ex.getMessage()).showAndWait();
		}
	}
}
