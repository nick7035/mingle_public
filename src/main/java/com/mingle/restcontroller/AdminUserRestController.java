package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.AdminBanRequest;
import com.mingle.dto.AdminUserResponse;
import com.mingle.dto.PageResponse;
import com.mingle.dto.SwipeResetResponse;
import com.mingle.dto.TestSwipeResetResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.AdminUserService;

/**
 * 관리자 회원 관리 (/api/admin/** 는 security-context.xml에서 ROLE_ADMIN만)
 *
 * GET    /api/admin/users?keyword=&page=  회원 목록 / 검색 (이메일, 닉네임)
 * DELETE /api/admin/users/{userId}        완전 삭제 (되돌릴 수 없음) → 지운 회원
 *
 * 스와이프 초기화 (테스트용, 매칭된 두 사람의 스와이프는 남긴다)
 * GET    /api/admin/users/{userId}/swipes                      → { sent, received } 지금 수
 * DELETE /api/admin/users/{userId}/swipes?sent=&received=      → { sent, received } 지운 수
 * GET    /api/admin/users/test-swipes                          → { users, swipes } 테스트 계정(@mingle.test) 전체
 * DELETE /api/admin/users/test-swipes                          → { users, swipes } 지운 수
 *
 * 자기 자신 / 다른 관리자 / 없는 회원이면 400 { message } (controller.advice.RestExceptionHandler)
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserRestController {

    @Autowired
    private AdminUserService adminUserService;


    @GetMapping
    public ResponseEntity<PageResponse<AdminUserResponse>> getUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page) {

        return ResponseEntity.ok(adminUserService.getUsers(keyword, page));
    }

    @PutMapping("/{userId:\\d+}/status")
    public ResponseEntity<AdminUserResponse> updateUserStatus(
            @PathVariable int userId,
            @RequestParam String status,
            @LoginUserId int adminId) {

        return ResponseEntity.ok(adminUserService.updateUserStatus(adminId, userId, status));
    }

    @PostMapping("/ban")
    public ResponseEntity<AdminUserResponse> banUser(
            @RequestBody AdminBanRequest request,
            @LoginUserId int adminId) {

        return ResponseEntity.ok(adminUserService.banUser(
                adminId, request.getUserId(), request.getBanReason(), request.getBanDuration(),
                request.getFeedId(), request.getCommentId()));
    }

    @DeleteMapping("/{userId:\\d+}")
    public ResponseEntity<AdminUserResponse> deleteUser(
            @PathVariable int userId,
            @LoginUserId int adminId) {

        return ResponseEntity.ok(adminUserService.deleteUser(adminId, userId));
    }


    /* ---------------- 스와이프 초기화 (테스트용) ---------------- */

    @GetMapping("/{userId:\\d+}/swipes")
    public ResponseEntity<SwipeResetResponse> getSwipeCounts(@PathVariable int userId) {

        return ResponseEntity.ok(adminUserService.getSwipeCounts(userId));
    }

    @DeleteMapping("/{userId:\\d+}/swipes")
    public ResponseEntity<SwipeResetResponse> resetSwipes(
            @PathVariable int userId,
            @RequestParam(defaultValue = "true") boolean sent,
            @RequestParam(defaultValue = "false") boolean received) {

        return ResponseEntity.ok(adminUserService.resetSwipes(userId, sent, received));
    }

    @GetMapping("/test-swipes")
    public ResponseEntity<TestSwipeResetResponse> getTestSwipeCounts() {

        return ResponseEntity.ok(adminUserService.getTestSwipeCounts());
    }

    @DeleteMapping("/test-swipes")
    public ResponseEntity<TestSwipeResetResponse> resetTestSwipes() {

        return ResponseEntity.ok(adminUserService.resetTestSwipes());
    }
}
