package com.goldbarcode.client;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;

/**
 * 메인 애플리케이션
 */
public class MainApp extends Application {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	private final Api api = new Api(
			System.getProperty("gold.api",
					System.getenv().getOrDefault("GOLD_API", "http://localhost:8080"))
	);
	private Stage primary;
	private TabPane tabs;

	// ---------------------------------------------------------------------
	// Lifecycle
	// ---------------------------------------------------------------------
	@Override
	public void start(Stage stage) {
		this.primary = stage;

		tabs = new TabPane();

		Tab tabCart = new Tab("판매");
		Tab tabScan = new Tab("스캔");
		Tab tabHistory = new Tab("판매 이력");
		Tab tabSearch = new Tab("물품 목록");
		for (Tab t : new Tab[] { tabScan, tabCart, tabHistory, tabSearch }) {
			t.setClosable(false);
		}

		java.util.function.Consumer<Item> onEdit = this::openEditor;

		SearchPane searchPane = new SearchPane(api, onEdit);
		tabSearch.setContent(searchPane);

		ScanPane scanPane = new ScanPane(
				api,
				code -> searchPane.openRegisterDialog(code),
				this::openEditor
		);
		tabScan.setContent(scanPane);

		CartPane cartPane = new CartPane(api);
		tabCart.setContent(cartPane);

		tabHistory.setContent(new SalesHistoryPane(api));

		tabs.getTabs().addAll(tabCart, tabScan, tabHistory, tabSearch);

		tabs.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
			if (newTab == tabCart) {
				cartPane.requestScanFocus();
			} else if (newTab == tabScan) {
				scanPane.requestScanFocus();
			}
		});

		Scene scene = new Scene(tabs, 1080, 720);
		installScannerGlobalHook(scene, tabs, tabCart, tabScan, cartPane, scanPane);

		stage.setTitle("goldbarcode");
		stage.setScene(scene);

		tabs.getSelectionModel().select(tabCart);

		javafx.application.Platform.runLater(() -> {
			var sel = tabs.getSelectionModel().getSelectedItem();
			if (sel == tabCart) {
				cartPane.requestScanFocus();
			} else if (sel == tabScan) {
				scanPane.requestScanFocus();
			}
		});

		stage.show();
	}

	// ---------------------------------------------------------------------
	// Actions
	// ---------------------------------------------------------------------

	/**
	 * 물품 수정 모달 열기
	 * @param item 대상 아이템
	 */
	private void openEditor(Item item) {
		FormUtils.openItemFormModal(
				api,
				"물품 수정 — ID " + item.id,
				"저장",
				item,
				null
		);
	}

	/**
	 * 스캐너 전역 키 입력 훅 설치
	 */
	private void installScannerGlobalHook(
			Scene scene,
			TabPane tabs,
			Tab tabCart,
			Tab tabScan,
			CartPane cartPane,
			ScanPane scanPane
	) {
		scene.addEventFilter(KeyEvent.KEY_TYPED, e -> {
			var current = tabs.getSelectionModel().getSelectedItem();
			if (!(current == tabCart || current == tabScan)) return;

			var focus = scene.getFocusOwner();
			if (focus instanceof TextInputControl) return;

			String ch = e.getCharacter();
			if (ch == null || ch.isEmpty()) return;
			char c = ch.charAt(0);
			if (c == '\r' || c == '\n' || Character.isISOControl(c)) return;

			TextField target = (current == tabCart ? cartPane.getScanInput() : scanPane.getScanInput());

			if (focus != target) {
				target.requestFocus();
				javafx.application.Platform.runLater(() -> {
					target.deselect();
					target.positionCaret(target.getText().length());
				});
			}

			target.appendText(ch);
			e.consume();
		});

		scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
			var current = tabs.getSelectionModel().getSelectedItem();
			if (!(current == tabCart || current == tabScan)) return;

			var focus = scene.getFocusOwner();
			if (focus instanceof TextInputControl) return;

			if (e.getCode() == KeyCode.ENTER) {
				TextField target = (current == tabCart ? cartPane.getScanInput() : scanPane.getScanInput());
				target.requestFocus();
				target.deselect();
				target.positionCaret(target.getText().length());
				target.fireEvent(new javafx.event.ActionEvent());
				e.consume();
			}
		});
	}

	// ---------------------------------------------------------------------
	// Main
	// ---------------------------------------------------------------------
	public static void main(String[] args) {
		launch(args);
	}
}
