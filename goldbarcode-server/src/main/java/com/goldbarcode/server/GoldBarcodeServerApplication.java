package com.goldbarcode.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/* 서버 애플리케이션 진입점 */
@SpringBootApplication
public class GoldBarcodeServerApplication {

	/* 애플리케이션 실행 */
	public static void main(String[] args) {
		SpringApplication.run(GoldBarcodeServerApplication.class, args);
	}
}
