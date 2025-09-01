package com.goldbarcode.client;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * 물품 검색 및 목록 화면
 */
public class SearchPane extends VBox {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	private final Api api;
	private final TableView<Item> table = new TableView<>();
	private final TextField q = new TextField();
	private final NumberFormat money = NumberFormat.getNumberInstance(Locale.KOREA);
	private final NumberFormat grams = NumberFormat.getNumberInstance(Locale.KOREA);

	// ---------------------------------------------------------------------
	// Ctor
	// ---------------------------------------------------------------------

	/**
	 * 물품 검색 및 목록 화면 초기화
	 */
	public SearchPane(Api api, java.util.function.Consumer<Item> onEdit) {
		this.api = api;

		setPadding(new Insets(16));
		setSpacing(10);

		// 포맷터 구성
		money.setMaximumFractionDigits(0);
		money.setMinimumFractionDigits(0);
		grams.setMaximumFractionDigits(3);
		grams.setMinimumFractionDigits(0);

		// 상단 검색바
		q.setPromptText("이름/바코드 검색");
		Button btn = new Button("검색");

		Region spacer = new Region();
		HBox.setHgrow(spacer, Priority.ALWAYS);

		Button btnAdd = new Button("물품 추가");

		HBox top = new HBox(8, q, btn, spacer, btnAdd);
		HBox.setHgrow(q, Priority.ALWAYS);

		// 테이블 컬럼
		TableColumn<Item, String> c1 = new TableColumn<>("이름");
		c1.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(v.getValue().name)
		);

		TableColumn<Item, String> c2 = new TableColumn<>("가격");
		c2.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(
						v.getValue().price == null ? "" : money.format(v.getValue().price)
				)
		);

		TableColumn<Item, String> c3 = new TableColumn<>("K");
		c3.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(
						v.getValue().karatK == null ? "" : String.valueOf(v.getValue().karatK)
				)
		);

		TableColumn<Item, String> c4 = new TableColumn<>("금(g)");
		c4.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(
						v.getValue().goldWeightGram == null ? "" : grams.format(v.getValue().goldWeightGram)
				)
		);

		TableColumn<Item, String> c5 = new TableColumn<>("바코드");
		c5.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(v.getValue().barcode)
		);

		TableColumn<Item, String> c6 = new TableColumn<>("재고");
		c6.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(
						String.valueOf(v.getValue().stockQty == null ? 0 : v.getValue().stockQty)
				)
		);

		TableColumn<Item, String> c7 = new TableColumn<>("비고");
		c7.setCellValueFactory(v ->
				new javafx.beans.property.SimpleStringProperty(
						v.getValue().notes == null ? "" : v.getValue().notes
				)
		);

		table.getColumns().addAll(c1, c2, c3, c4, c5, c6, c7);
		table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
		table.setPlaceholder(new Label("검색 결과가 없습니다"));

		// 더블클릭 시 수정 모달
		table.setRowFactory(tv -> {
			TableRow<Item> row = new TableRow<>();
			row.setOnMouseClicked(ev -> {
				if (ev.getClickCount() == 2 && !row.isEmpty()) {
					onEdit.accept(row.getItem());
				}
			});
			return row;
		});

		// 액션
		btn.setOnAction(e -> reload(q.getText().trim()));
		q.setOnAction(e -> reload(q.getText().trim()));
		btnAdd.setOnAction(e -> openRegisterDialog(null));

		getChildren().addAll(top, table);

		reload("");
	}

	// ---------------------------------------------------------------------
	// Actions
	// ---------------------------------------------------------------------

	/**
	 * 검색어로 목록 재조회
	 */
	private void reload(String query) {
		try {
			List<Item> list = api.search(query);
			ObservableList<Item> obs = FXCollections.observableArrayList(list);
			table.setItems(obs);
		} catch (Exception ex) {
			new Alert(Alert.AlertType.ERROR, "조회 실패: " + ex.getMessage()).showAndWait();
		}
	}

	/**
	 * 현재 검색어로 재조회
	 */
	public void reloadCurrent() {
		reload(q.getText().trim());
	}

	/**
	 * 등록 모달 열기 후 닫히면 재조회
	 */
	public void openRegisterDialog(String prefillBarcode) {
		try {
			FormUtils.openItemFormModal(
					api,
					"물품 등록",
					"등록",
					null,
					prefillBarcode,
					() -> reload(q.getText().trim())
			);
		} catch (Exception ex) {
			new Alert(Alert.AlertType.ERROR, "등록 창 열기 실패: " + ex.getMessage()).showAndWait();
		}
	}
}
