package com.goldbarcode.server.web;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/* 전역 예외 처리 */
@ControllerAdvice
public class GlobalExceptionHandler {

	/* 잘못된 요청을 400으로 변환 */
	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
		return ResponseEntity
				.badRequest()
				.body(Map.of("message", e.getMessage()));
	}

	/* 중복 키를 409로 변환 */
	@ExceptionHandler(DuplicateKeyException.class)
	public ResponseEntity<Map<String, String>> conflict(DuplicateKeyException e) {
		return ResponseEntity
				.status(HttpStatus.CONFLICT)
				.body(Map.of("message", "이미 사용 중인 바코드입니다"));
	}
}
