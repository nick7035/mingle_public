package com.mingle.restcontroller;

import java.util.Collections;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.SwipeLimitsResponse;
import com.mingle.dto.SwipeRequest;
import com.mingle.dto.SwipeResult;
import com.mingle.exception.LikeLimitExceededException;
import com.mingle.exception.SuperLikeLimitExceededException;
import com.mingle.security.LoginUserId;
import com.mingle.service.SwipeService;

import lombok.extern.log4j.Log4j;

/**
 * 스와이프
 * 403(구독 필요)은 controller.advice.SubscriptionExceptionHandler가 응답한다.
 */
@RestController
@RequestMapping("/api/swipes")
@Log4j
public class SwipeRestController {

    @Autowired
    private SwipeService swipeService;

    // 스와이프 { targetId, action, message? }
    // 200 "MATCHED"(매칭 성사) 또는 "OK" / 400 잘못된 요청 / 403 메시지는 플래티넘만 / 429 좋아요 또는 슈퍼 좋아요 소진
    @PostMapping
    public ResponseEntity<String> swipe(
            @RequestBody SwipeRequest request,
            @LoginUserId int userId) {

        SwipeResult result = swipeService.swipe(userId, request);

        log.info("SWIPE " + request.getAction() + " : " + userId + " -> " + request.getTargetId() + " = " + result);

        return ResponseEntity.ok(result == SwipeResult.MATCHED ? "MATCHED" : "OK");
    }

    // 되돌리기 { targetId } (골드 이상, 방금 넘긴 카드만)
    // 204 / 400 되돌릴 수 없는 카드 / 403 구독 필요
    @PostMapping("/rewind")
    public ResponseEntity<Void> rewind(
            @RequestBody SwipeRequest request,
            @LoginUserId int userId) {

        swipeService.rewind(userId, request.getTargetId());

        return ResponseEntity.noContent().build();
    }

    // 내 등급 혜택 + 남은 좋아요 / 슈퍼 좋아요 (추천 카드 화면)
    @GetMapping("/limits")
    public ResponseEntity<SwipeLimitsResponse> getLimits(
            @LoginUserId int userId) {

        return ResponseEntity.ok(swipeService.getLimits(userId));
    }


    /** 잘못된 스와이프 요청 (없는 대상, 자기 자신, 되돌릴 수 없는 카드 등) */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidSwipe(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
    }

    /** 좋아요 소진 (무료 회원, 12시간마다 충전) */
    @ExceptionHandler(LikeLimitExceededException.class)
    public ResponseEntity<Map<String, String>> handleLikeLimitExceeded(LikeLimitExceededException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(errorBody(e.getMessage()));
    }

    /** 슈퍼 좋아요 소진 (7일마다 충전) */
    @ExceptionHandler(SuperLikeLimitExceededException.class)
    public ResponseEntity<Map<String, String>> handleSuperLikeLimitExceeded(SuperLikeLimitExceededException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(errorBody(e.getMessage()));
    }

    private Map<String, String> errorBody(String message) {
        return Collections.singletonMap("message", message);
    }
}
