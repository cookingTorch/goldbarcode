package com.goldbarcode.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/**
 * 서버 REST API 클라이언트
 */
public class Api {

	// ---------------------------------------------------------------------
	// Fields
	// ---------------------------------------------------------------------
	private final String base;
	final HttpClient http = HttpClient.newHttpClient();
	final ObjectMapper om = new ObjectMapper()
			.registerModule(new JavaTimeModule())
			.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

	public Api(String base) {
		this.base = base;
	}

	// ---------------------------------------------------------------------
	// Items
	// ---------------------------------------------------------------------

	/**
	 * 아이템 목록 조회
	 * @param q 검색어 이름 또는 바코드 일부 null 또는 공백이면 전체 조회
	 * @return 아이템 리스트
	 * @throws IOException HTTP 오류 또는 역직렬화 실패
	 * @throws InterruptedException HTTP 호출 중 인터럽트
	 */
	public List<Item> search(String q) throws IOException, InterruptedException {
		String url = base + "/api/items" + ((q == null || q.isBlank())
				? ""
				: ("?q=" + URLEncoder.encode(q, StandardCharsets.UTF_8)));
		HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(url))
				.GET()
				.header("Accept", "application/json")
				.build();
		HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (res.statusCode() != 200) throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
		return om.readValue(res.body(), new TypeReference<List<Item>>() {});
	}

	/**
	 * 바코드로 아이템 단건 조회
	 * 404 응답 시 null 반환
	 * @param barcode 바코드 원문
	 * @return 아이템 또는 null
	 * @throws IOException HTTP 오류 또는 역직렬화 실패
	 * @throws InterruptedException HTTP 호출 중 인터럽트
	 */
	public Item getByBarcode(String barcode) throws IOException, InterruptedException {
		String seg = URLEncoder.encode(barcode, StandardCharsets.UTF_8);
		HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(base + "/api/items/barcode/" + seg))
				.GET()
				.build();
		HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (res.statusCode() == 404) return null;
		if (res.statusCode() != 200) throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
		return om.readValue(res.body(), Item.class);
	}

	/**
	 * 아이템 등록
	 * @param c 등록 요청 바디
	 * @return 생성된 아이템
	 * @throws IOException HTTP 오류 또는 역직렬화 실패
	 * @throws InterruptedException HTTP 호출 중 인터럽트
	 */
	public Item create(ItemCreate c) throws IOException, InterruptedException {
		HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(base + "/api/items"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(om.writeValueAsString(c), StandardCharsets.UTF_8))
				.build();
		HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (res.statusCode() != 200 && res.statusCode() != 201)
			throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
		return om.readValue(res.body(), Item.class);
	}

	/**
	 * 아이템 수정
	 * @param id 아이템 ID
	 * @param u 수정 요청 바디
	 * @return 수정 후 아이템
	 * @throws IOException HTTP 오류 또는 역직렬화 실패
	 * @throws InterruptedException HTTP 호출 중 인터럽트
	 */
	public Item update(long id, ItemUpdate u) throws IOException, InterruptedException {
		HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(base + "/api/items/" + id))
				.header("Content-Type", "application/json")
				.PUT(HttpRequest.BodyPublishers.ofString(om.writeValueAsString(u), StandardCharsets.UTF_8))
				.build();
		HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (res.statusCode() != 200) throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
		return om.readValue(res.body(), Item.class);
	}

	/**
	 * 재고 증감
	 * 양수는 증가 음수는 감소
	 * @param id 아이템 ID
	 * @param delta 증감 수량
	 * @return 변경 후 아이템
	 * @throws IOException HTTP 오류 또는 역직렬화 실패
	 * @throws InterruptedException HTTP 호출 중 인터럽트
	 */
	public Item adjustStock(long id, int delta) throws IOException, InterruptedException {
		HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(base + "/api/items/" + id + "/stock?delta=" + delta))
				.POST(HttpRequest.BodyPublishers.noBody())
				.build();
		HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (res.statusCode() != 200) throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
		return om.readValue(res.body(), Item.class);
	}

	// ---------------------------------------------------------------------
	// Sales
	// ---------------------------------------------------------------------

	/**
	 * 판매 생성
	 * @param reqBody 판매 생성 요청 바디
	 * @return 판매 영수증
	 * @throws IOException HTTP 오류 또는 역직렬화 실패
	 * @throws InterruptedException HTTP 호출 중 인터럽트
	 */
	public SaleReceipt createSale(SaleCreate reqBody) throws IOException, InterruptedException {
		HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(base + "/api/sales"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(om.writeValueAsString(reqBody), StandardCharsets.UTF_8))
				.build();
		HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (res.statusCode() != 200) throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
		return om.readValue(res.body(), SaleReceipt.class);
	}

	/**
	 * 판매 이력 조회
	 * @param from 시작일 포함 null 이면 제한 없음
	 * @param to 종료일 포함 null 이면 제한 없음
	 * @return 판매 요약 리스트
	 * @throws IOException HTTP 오류 또는 역직렬화 실패
	 * @throws InterruptedException HTTP 호출 중 인터럽트
	 */
	public List<SaleSummary> listSales(LocalDate from, LocalDate to) throws IOException, InterruptedException {
		StringBuilder sb = new StringBuilder(base).append("/api/sales");
		String sep = "?";
		if (from != null) { sb.append(sep).append("from=").append(from); sep = "&"; }
		if (to != null)   { sb.append(sep).append("to=").append(to); }
		HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(sb.toString()))
				.GET()
				.build();
		HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (res.statusCode() != 200) throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
		return om.readValue(res.body(), new TypeReference<List<SaleSummary>>() {});
	}

	/**
	 * 판매 영수증 단건 조회
	 * @param id 판매 ID
	 * @return 영수증
	 * @throws IOException HTTP 오류 또는 역직렬화 실패
	 * @throws InterruptedException HTTP 호출 중 인터럽트
	 */
	public SaleReceipt getSaleReceipt(long id) throws IOException, InterruptedException {
		HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(base + "/api/sales/" + id))
				.GET()
				.build();
		HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (res.statusCode() != 200) throw new IOException("HTTP " + res.statusCode() + ": " + res.body());
		return om.readValue(res.body(), SaleReceipt.class);
	}

	// ---------------------------------------------------------------------
	// Barcodes
	// ---------------------------------------------------------------------

	/**
	 * Code 128 바코드 PNG 생성
	 * @param text 바코드 텍스트
	 * @param w 이미지 가로 px
	 * @param h 이미지 세로 px
	 * @return PNG 바이트 배열
	 * @throws IOException HTTP 오류
	 * @throws InterruptedException HTTP 호출 중 인터럽트
	 */
	public byte[] code128Png(String text, int w, int h)
			throws IOException, InterruptedException {
		URI uri = URI.create(
				base + "/api/barcodes/code128?text="
						+ URLEncoder.encode(text, StandardCharsets.UTF_8)
						+ "&width=" + w
						+ "&height=" + h
		);
		HttpRequest req = HttpRequest.newBuilder().uri(uri).GET().build();
		HttpResponse<byte[]> res = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
		if (res.statusCode() != 200) throw new IOException("HTTP " + res.statusCode());
		return res.body();
	}
}
