package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.SwipeLimitsResponse;
import com.mingle.dto.SwipeRequest;
import com.mingle.dto.SwipeResponse;
import com.mingle.dto.SwipeResult;
import com.mingle.security.LoginUserId;
import com.mingle.service.SwipeService;

import lombok.extern.log4j.Log4j;

/**
 * 스와이프
 * 실패 응답(400 / 403 / 409 / 429)은 controller.advice.ApiExceptionHandler · RestExceptionHandler가 만든다.
 */
@RestController
@RequestMapping("/api/swipes")
@Log4j
public class SwipeRestController {

    @Autowired
    private SwipeService swipeService;

    // 스와이프 { targetId, action, message? }
    // 200 { result, matched } / 400 잘못된 요청 / 403 메시지는 플래티넘만 / 429 좋아요 또는 슈퍼 좋아요 소진
    @PostMapping
    public ResponseEntity<SwipeResponse> swipe(
            @RequestBody SwipeRequest request,
            @LoginUserId int userId) {

        SwipeResult result = swipeService.swipe(userId, request);

        log.info("SWIPE " + request.getAction() + " : " + userId + " -> " + request.getTargetId() + " = " + result);

        return ResponseEntity.ok(SwipeResponse.of(result));
    }

    // 되돌리기 = 그 회원에게 한 스와이프 지우기 (골드 이상, 방금 넘긴 카드만)
    // 204 / 400 되돌릴 수 없는 카드 / 403 구독 필요
    @DeleteMapping("/{targetId:\\d+}")
    public ResponseEntity<Void> rewind(
            @PathVariable int targetId,
            @LoginUserId int userId) {

        swipeService.rewind(userId, targetId);

        return ResponseEntity.noContent().build();
    }

    // 내 등급 혜택 + 남은 좋아요 / 슈퍼 좋아요 (추천 카드 화면)
    @GetMapping("/limits")
    public ResponseEntity<SwipeLimitsResponse> getLimits(
            @LoginUserId int userId) {

        return ResponseEntity.ok(swipeService.getLimits(userId));
    }
}
