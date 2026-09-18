package com.mingle.controller.advice;

import java.io.UncheckedIOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.mingle.dto.ErrorResponse;

import lombok.extern.log4j.Log4j;

/**
 * REST 컨트롤러(@RestController)의 일반 예외 → HTTP 응답
 *
 * 서비스는 사용자에게 보여 줄 문구를 담아 예외를 던진다.
 * JSP 화면 컨트롤러는 에러 페이지를 따로 쓰므로 여기서 JSON으로 바꾸지 않는다.
 */
@RestControllerAdvice(annotations = RestController.class)
@Log4j
public class RestExceptionHandler {

    /** 잘못된 요청 (입력값, 없는 대상, 남의 글 등) → 400 */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(IllegalArgumentException e) {
        return ApiExceptionHandler.error(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /** 지금 상태에서는 할 수 없음 (이미 부스트 중 등) → 409 */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleConflict(IllegalStateException e) {
        return ApiExceptionHandler.error(HttpStatus.CONFLICT, e.getMessage());
    }

    /** 파일 저장 실패 → 500 (내부 경로는 로그에만 남긴다) */
    @ExceptionHandler(UncheckedIOException.class)
    public ResponseEntity<ErrorResponse> handleFileSaveFailure(UncheckedIOException e) {

        log.error("파일 저장 실패", e);

        return ApiExceptionHandler.error(HttpStatus.INTERNAL_SERVER_ERROR, "파일 저장에 실패했습니다.");
    }
}
