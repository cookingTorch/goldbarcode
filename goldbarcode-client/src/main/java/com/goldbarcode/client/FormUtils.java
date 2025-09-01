package com.goldbarcode.client;

import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * 폼 유틸리티
 */
public final class FormUtils {

	// ---------------------------------------------------------------------
	// Ctor
	// ---------------------------------------------------------------------
	private FormUtils() {}

	// ---------------------------------------------------------------------
	// Spinner helpers
	// ---------------------------------------------------------------------

	/**
	 * 정수 스피너 생성 편집 가능
	 * @param min 최소값
	 * @param max 최대값
	 * @param initial 초기값
	 * @return 정수 스피너
	 */
	public static Spinner<Integer> editableIntSpinner(int min, int max, int initial) {
		Spinner<Integer> s = new Spinner<>(
				new SpinnerValueFactory.IntegerSpinnerValueFactory(min, max, initial, 1)
		);
		s.setEditable(true);

		TextFormatter<String> tf = new TextFormatter<>(change ->
				change.getControlNewText().matches("\\d*") ? change : null
		);
		s.getEditor().setTextFormatter(tf);
		s.getEditor().setText(String.valueOf(initial));
		s.getEditor().setOnAction(e -> commitEditor(s));
		s.focusedProperty().addListener((obs, oldV, newV) -> { if (!newV) commitEditor(s); });
		return s;
	}

	/**
	 * 스피너 에디터 값 커밋 및 범위 보정
	 * @param spinner 대상 스피너
	 */
	public static void commitEditor(Spinner<Integer> spinner) {
		if (!spinner.isEditable()) return;
		String text = spinner.getEditor().getText();
		SpinnerValueFactory<Integer> vf = spinner.getValueFactory();
		if (!(vf instanceof SpinnerValueFactory.IntegerSpinnerValueFactory ivf)) return;
		try {
			int v = text.isEmpty() ? ivf.getMin() : Integer.parseInt(text);
			if (v < ivf.getMin()) v = ivf.getMin();
			if (v > ivf.getMax()) v = ivf.getMax();
			vf.setValue(v);
			spinner.getEditor().setText(String.valueOf(v));
		} catch (NumberFormatException ex) {
			spinner.getEditor().setText(String.valueOf(spinner.getValue()));
		}
	}

	// ---------------------------------------------------------------------
	// Item form modal openers
	// ---------------------------------------------------------------------

	/**
	 * 통합 폼 모달 열기 등록 수정 겸용 프리필 바코드 없음
	 * @param api API 인스턴스
	 * @param title 모달 제목
	 * @param primaryText 기본 버튼 텍스트
	 * @param existing 수정 대상 아이템 null이면 등록
	 * @param afterSaved 저장 후 콜백
	 */
	public static void openItemFormModal(
			Api api,
			String title,
			String primaryText,
			Item existing,
			Runnable afterSaved
	) {
		openItemFormModal(api, title, primaryText, existing, null, afterSaved);
	}

	/**
	 * 통합 폼 모달 열기 등록 수정 겸용 프리필 바코드 포함
	 * @param api API 인스턴스
	 * @param title 모달 제목
	 * @param primaryText 기본 버튼 텍스트
	 * @param existing 수정 대상 아이템 null이면 등록
	 * @param prefillBarcode 사전 입력할 바코드
	 * @param afterSaved 저장 후 콜백
	 */
	public static void openItemFormModal(
			Api api,
			String title,
			String primaryText,
			Item existing,
			String prefillBarcode,
			Runnable afterSaved
	) {
		ItemForm form = new ItemForm(api);
		if (existing != null) form.fillFrom(existing);
		if (prefillBarcode != null && !prefillBarcode.isBlank()) form.prefillBarcode(prefillBarcode);

		Button btnPrimary = new Button(primaryText);
		Button btnCancel  = new Button("취소");
		HBox buttons = new HBox(8, btnPrimary, btnCancel);

		VBox root = new VBox(12, form, buttons);
		root.setPadding(new javafx.geometry.Insets(12));

		Stage dlg = new Stage();
		dlg.initModality(Modality.APPLICATION_MODAL);
		dlg.setTitle(title);
		dlg.setScene(new Scene(root, 520, 460));

		// 저장/추가 액션
		btnPrimary.setOnAction(e -> {
			try {
				if (existing == null) {
					// 등록
					ItemCreate c = form.toCreate();
					Item created = api.create(c);
					int desired = form.desiredStock();
					if (desired != 0) api.adjustStock(created.id, desired);
					if (afterSaved != null) afterSaved.run();
					dlg.close();
				} else {
					// 수정
					commitEditor(form.stock);
					ItemUpdate u = form.toUpdate();
					api.update(existing.id, u);

					int current = existing.stockQty == null ? 0 : existing.stockQty;
					int desired = form.desiredStock();
					int delta = desired - current;
					if (delta != 0) api.adjustStock(existing.id, delta);

					if (afterSaved != null) afterSaved.run();
					dlg.close();
				}
			} catch (Exception ex) {
				form.msg.setText((existing == null ? "등록" : "저장") + " 실패: " + ex.getMessage());
			}
		});

		btnCancel.setOnAction(e -> dlg.close());
		dlg.showAndWait();
	}

	// ---------------------------------------------------------------------
	// Parsers
	// ---------------------------------------------------------------------

	/**
	 * 문자열을 BigDecimal 또는 null로 변환
	 * @param s 입력 문자열
	 * @return BigDecimal 또는 null
	 */
	public static java.math.BigDecimal bigDecimalOrNull(String s) {
		if (s == null) return null;
		String t = s.trim();
		return t.isEmpty() ? null : new java.math.BigDecimal(t);
	}

	/**
	 * 문자열을 Integer 또는 null로 변환
	 * @param s 입력 문자열
	 * @return Integer 또는 null
	 */
	public static Integer integerOrNull(String s) {
		if (s == null) return null;
		String t = s.trim();
		return t.isEmpty() ? null : Integer.valueOf(t);
	}

	/**
	 * 비어 있으면 null 아닌 경우 trim 결과 반환
	 * @param s 입력 문자열
	 * @return 문자열 또는 null
	 */
	public static String emptyToNull(String s) {
		if (s == null) return null;
		String t = s.trim();
		return t.isEmpty() ? null : t;
	}
}
