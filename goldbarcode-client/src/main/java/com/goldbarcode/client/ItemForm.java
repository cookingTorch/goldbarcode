package com.goldbarcode.client;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

/**
 * 아이템 등록 수정 폼
 */
public class ItemForm extends GridPane {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	private final Api api;

	public final TextField name    = new TextField();
	public final TextField price   = new TextField();
	public final TextField weight  = new TextField();
	public final TextField karat   = new TextField();
	public final TextField barcode = new TextField();
	public final TextField notes   = new TextField();
	public final Spinner<Integer> stock = FormUtils.editableIntSpinner(0, 1_000_000, 0);
	public final Label msg = new Label();

	// ---------------------------------------------------------------------
	// Ctor
	// ---------------------------------------------------------------------

	/**
	 * 폼 초기화 및 UI 구성
	 * @param api API 인스턴스
	 */
	public ItemForm(Api api) {
		this.api = api;

		setHgap(8);
		setVgap(8);
		setPadding(new Insets(16));
		int r = 0;

		add(new Label("이름"), 0, r); add(name, 1, r++);
		add(new Label("가격"), 0, r); add(price, 1, r++);
		add(new Label("K"), 0, r); add(karat, 1, r++);
		add(new Label("금(g)"), 0, r); add(weight, 1, r++);

		Button btnPreview = new Button("미리보기");
		javafx.scene.layout.HBox barcodeRow = new javafx.scene.layout.HBox(8, barcode, btnPreview);
		barcode.setMaxWidth(Double.MAX_VALUE);
		javafx.scene.layout.HBox.setHgrow(barcode, javafx.scene.layout.Priority.ALWAYS);
		add(new Label("바코드"), 0, r);
		add(barcodeRow, 1, r++);

		add(new Label("비고"), 0, r); add(notes, 1, r++);
		add(new Label("재고"), 0, r); add(stock, 1, r++);

		add(msg, 1, r);

		btnPreview.setOnAction(e -> previewBarcode());
	}

	// ---------------------------------------------------------------------
	// Actions
	// ---------------------------------------------------------------------

	/**
	 * 바코드 미리보기 열기 우클릭 복사 저장 지원
	 */
	private void previewBarcode() {
		try {
			String code = barcode.getText().trim();
			if (code.isEmpty()) { msg.setText("바코드를 입력해 주세요."); return; }
			byte[] png = api.code128Png(code, 400, 140);
			javafx.scene.image.Image img = new javafx.scene.image.Image(new java.io.ByteArrayInputStream(png));
			javafx.scene.image.ImageView iv = new javafx.scene.image.ImageView(img);

			ContextMenu cm = new ContextMenu();

			MenuItem miCopyImage = new MenuItem("이미지 복사");
			miCopyImage.setOnAction(ev2 -> {
				javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent();
				cc.putImage(img);
				javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
			});

			MenuItem miCopyText = new MenuItem("바코드 텍스트 복사");
			miCopyText.setOnAction(ev2 -> {
				javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent();
				cc.putString(code);
				javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
			});

			MenuItem miSave = new MenuItem("이미지 저장(PNG)...");
			miSave.setOnAction(ev2 -> {
				javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
				fc.setTitle("바코드 이미지 저장");
				fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PNG 파일 (*.png)", "*.png"));
				fc.setInitialFileName(code + ".png");
				java.io.File f = fc.showSaveDialog(iv.getScene()==null ? null : iv.getScene().getWindow());
				if (f != null) {
					try (java.io.FileOutputStream out = new java.io.FileOutputStream(f)) {
						out.write(png);
					} catch (Exception ex) {
						new Alert(Alert.AlertType.ERROR, "저장 실패: " + ex.getMessage()).showAndWait();
					}
				}
			});

			cm.getItems().setAll(miCopyImage, miCopyText, new SeparatorMenuItem(), miSave);
			iv.setOnContextMenuRequested(ev -> cm.show(iv, ev.getScreenX(), ev.getScreenY()));

			iv.setPreserveRatio(true); iv.setFitWidth(360);

			javafx.scene.layout.VBox root = new javafx.scene.layout.VBox(10, new Label("미리보기"), iv);
			root.setPadding(new javafx.geometry.Insets(16));
			javafx.stage.Stage dlg = new javafx.stage.Stage();
			dlg.initModality(javafx.stage.Modality.APPLICATION_MODAL);
			dlg.setTitle("바코드 미리보기");
			dlg.setScene(new javafx.scene.Scene(root, 420, 240));
			dlg.showAndWait();
		} catch (Exception ex) {
			msg.setText("미리보기 실패: " + ex.getMessage());
		}
	}

	// ---------------------------------------------------------------------
	// Mappers
	// ---------------------------------------------------------------------

	/**
	 * 기존 아이템 값으로 폼 채우기
	 * @param item 기존 아이템
	 */
	public void fillFrom(Item item) {
		if (item == null) return;
		name.setText(n(item.name));
		price.setText(item.price == null ? "" : item.price.toPlainString());
		weight.setText(item.goldWeightGram == null ? "" : item.goldWeightGram.toPlainString());
		karat.setText(item.karatK == null ? "" : String.valueOf(item.karatK));
		barcode.setText(n(item.barcode));
		notes.setText(n(item.notes));
		stock.getValueFactory().setValue(item.stockQty == null ? 0 : item.stockQty);
	}

	/**
	 * 폼 입력을 ItemCreate로 변환
	 * @return ItemCreate 객체
	 */
	public ItemCreate toCreate() {
		ItemCreate c = new ItemCreate();
		c.name = trimOrNull(name.getText());
		String p = trim(price.getText());
		String w = trim(weight.getText());
		String k = trim(karat.getText());
		c.price = p.isEmpty() ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(p);
		c.goldWeightGram = w.isEmpty() ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(w);
		c.karatK = k.isEmpty() ? 0 : Integer.parseInt(k);
		String bc = trim(barcode.getText());
		c.barcode = bc.isEmpty() ? null : bc;
		c.notes = trim(notes.getText());
		return c;
	}

	/**
	 * 폼 입력을 ItemUpdate로 변환
	 * @return ItemUpdate 객체
	 */
	public ItemUpdate toUpdate() {
		ItemUpdate u = new ItemUpdate();
		u.name = trimOrNull(name.getText());
		String p = trim(price.getText());
		String w = trim(weight.getText());
		String k = trim(karat.getText());
		u.price = p.isEmpty() ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(p);
		u.goldWeightGram = w.isEmpty() ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(w);
		u.karatK = k.isEmpty() ? 0 : Integer.parseInt(k);
		String bc = trim(barcode.getText());
		u.barcode = bc.isEmpty() ? null : bc;
		u.notes = trim(notes.getText());
		return u;
	}

	/**
	 * 폼에 입력된 목표 재고 조회
	 * @return 목표 재고 수량
	 */
	public int desiredStock() {
		return stock.getValue();
	}

	/**
	 * 바코드 필드를 사전 입력
	 * @param code 바코드 텍스트
	 */
	public void prefillBarcode(String code) {
		barcode.setText(code == null ? "" : code);
		barcode.requestFocus();
		barcode.positionCaret(barcode.getText().length());
	}

	// ---------------------------------------------------------------------
	// Helpers
	// ---------------------------------------------------------------------

	private static String trim(String s) {
		return s == null ? "" : s.trim();
	}

	private static String trimOrNull(String s) {
		String t = trim(s);
		return t.isEmpty() ? null : t;
	}

	private static String n(String s) {
		return s == null ? "" : s;
	}
}
