package com.goldbarcode.server.web;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.EnumMap;
import java.util.Map;

/* 바코드 이미지 API */
@RestController
@RequestMapping("/api/barcodes")
public class BarcodeController {

	/* Code 128 PNG 생성 */
	@GetMapping(value = "/code128", produces = MediaType.IMAGE_PNG_VALUE)
	public ResponseEntity<byte[]> code128(
			@RequestParam(name = "text") String text,
			@RequestParam(name = "width", defaultValue = "600") int width,
			@RequestParam(name = "height", defaultValue = "200") int height,
			@RequestParam(name = "margin", defaultValue = "10") int margin,
			@RequestParam(name = "showText", defaultValue = "true") boolean showText,
			@RequestParam(name = "fontSize", defaultValue = "18") int fontSize,
			@RequestParam(name = "textMargin", defaultValue = "6") int textMargin
	) {
		if (text == null || text.trim().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "text 파라미터가 필요합니다");
		}

		width = clamp(width, 100, 4000);
		height = clamp(height, 60, 2000);
		margin = clamp(margin, 0, 50);

		try {
			Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
			hints.put(EncodeHintType.MARGIN, margin);

			Code128Writer writer = new Code128Writer();
			BitMatrix matrix = writer.encode(text, BarcodeFormat.CODE_128, width, height, hints);
			BufferedImage img = MatrixToImageWriter.toBufferedImage(matrix);

			if (showText) {
				fontSize = clamp(fontSize, 8, 64);
				textMargin = clamp(textMargin, 0, 40);

				java.awt.Font font = new java.awt.Font("SansSerif", java.awt.Font.PLAIN, fontSize);

				BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
				java.awt.Graphics2D gProbe = probe.createGraphics();
				gProbe.setFont(font);
				java.awt.FontMetrics fmProbe = gProbe.getFontMetrics();
				int textWidth = fmProbe.stringWidth(text);
				int textHeight = fmProbe.getAscent() + fmProbe.getDescent();
				gProbe.dispose();

				int barcodeW = img.getWidth();
				int barcodeH = img.getHeight();
				int finalW = Math.max(barcodeW, textWidth + 8);
				int finalH = barcodeH + textMargin + textHeight;

				BufferedImage labeled = new BufferedImage(finalW, finalH, BufferedImage.TYPE_INT_RGB);
				java.awt.Graphics2D g2 = labeled.createGraphics();
				try {
					g2.setColor(java.awt.Color.WHITE);
					g2.fillRect(0, 0, finalW, finalH);

					int barcodeX = (finalW - barcodeW) / 2;
					g2.drawImage(img, barcodeX, 0, null);

					g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
					g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
					g2.setColor(java.awt.Color.BLACK);
					g2.setFont(font);

					java.awt.FontMetrics fm = g2.getFontMetrics();
					int baselineY = barcodeH + textMargin + fm.getAscent();
					int textX = (finalW - fm.stringWidth(text)) / 2;
					g2.drawString(text, textX, baselineY);
				} finally {
					g2.dispose();
				}

				img = labeled;
			}

			byte[] png = toPng(img);

			HttpHeaders headers = new HttpHeaders();
			headers.setCacheControl(CacheControl.noCache());
			headers.setContentType(MediaType.IMAGE_PNG);

			return ResponseEntity.ok().headers(headers).body(png);
		} catch (Exception e) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "바코드 생성 실패", e);
		}
	}

	/* 정수 클램프 */
	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(max, v));
	}

	/* BufferedImage 를 PNG 바이트로 변환 */
	private static byte[] toPng(BufferedImage img) throws Exception {
		try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
			ImageIO.write(img, "png", baos);
			return baos.toByteArray();
		}
	}
}
