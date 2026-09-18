package com.mingle.controller.advice;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.mingle.dto.ErrorResponse;
import com.mingle.exception.LikeLimitExceededException;
import com.mingle.exception.MatchAlreadyCancelledException;
import com.mingle.exception.MatchNotFoundException;
import com.mingle.exception.SubscriptionRequiredException;
import com.mingle.exception.SuperLikeLimitExceededException;

/**
 * 서비스가 던지는 업무 예외 → HTTP 응답 (본문: ErrorResponse { "message": "..." })
 *
 * 모든 컨트롤러에 적용된다.
 * (업로드 용량 초과는 컨트롤러를 정하기 전에 일어나므로 전역 advice에서만 잡힌다)
 *
 * IllegalArgumentException 같은 일반 예외는 RestExceptionHandler가 REST 컨트롤러에만 적용한다.
 * STOMP 메시지 오류는 websocket.ChatMessageController가 따로 처리한다.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    /** 없는 매칭 / 참여자 아님 → 404 */
    @ExceptionHandler(MatchNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleMatchNotFound(MatchNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** 이미 취소(종료)된 매칭 → 409 */
    @ExceptionHandler(MatchAlreadyCancelledException.class)
    public ResponseEntity<ErrorResponse> handleMatchAlreadyCancelled(MatchAlreadyCancelledException e) {
        return error(HttpStatus.CONFLICT, e.getMessage());
    }

    /** 구독이 필요한 기능 → 403 (화면은 구독 화면으로 안내) */
    @ExceptionHandler(SubscriptionRequiredException.class)
    public ResponseEntity<ErrorResponse> handleSubscriptionRequired(SubscriptionRequiredException e) {
        return error(HttpStatus.FORBIDDEN, e.getMessage());
    }

    /** 좋아요 / 슈퍼 좋아요 소진 → 429 */
    @ExceptionHandler({ LikeLimitExceededException.class, SuperLikeLimitExceededException.class })
    public ResponseEntity<ErrorResponse> handleSwipeLimitExceeded(RuntimeException e) {
        return error(HttpStatus.TOO_MANY_REQUESTS, e.getMessage());
    }

    /** 로그인 실패 (이메일 / 비밀번호가 틀림, 로그인할 수 없는 계정) → 401 */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationFailed(AuthenticationException e) {
        return error(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    /** 업로드 용량 초과 (web.xml multipart-config 200MB) → 413 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        return error(HttpStatus.PAYLOAD_TOO_LARGE, "파일 용량이 너무 큽니다. (최대 200MB)");
    }

    static ResponseEntity<ErrorResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(message));
    }
}
