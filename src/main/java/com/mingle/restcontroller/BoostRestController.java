package com.mingle.restcontroller;

import java.util.Collections;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.BoostStatusResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.BoostService;

/**
 * 부스트
 * 403(구독 필요)은 controller.advice.SubscriptionExceptionHandler가 응답한다.
 */
@RestController
@RequestMapping("/api/boosts")
public class BoostRestController {

    @Autowired
    private BoostService boostService;


    // 내 부스트 상태
    @GetMapping("/me")
    public ResponseEntity<BoostStatusResponse> getStatus(
            @LoginUserId int userId) {

        return ResponseEntity.ok(boostService.getStatus(userId));
    }


    // 부스트 시작 (200 상태 / 403 구독 필요 / 409 이미 부스트 중이거나 남은 횟수 없음)
    @PostMapping
    public ResponseEntity<BoostStatusResponse> startBoost(
            @LoginUserId int userId) {

        return ResponseEntity.ok(boostService.startBoost(userId));
    }


    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleBoostUnavailable(IllegalStateException e) {

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Collections.singletonMap("message", e.getMessage()));
    }
}
