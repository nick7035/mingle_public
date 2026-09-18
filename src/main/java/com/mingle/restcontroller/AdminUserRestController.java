package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.AdminUserResponse;
import com.mingle.dto.PageResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.AdminUserService;

/**
 * 관리자 회원 관리 (/api/admin/** 는 security-context.xml에서 ROLE_ADMIN만)
 *
 * GET    /api/admin/users?keyword=&page=  회원 목록 / 검색 (이메일, 닉네임)
 * DELETE /api/admin/users/{userId}        완전 삭제 (되돌릴 수 없음) → 지운 회원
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

    @DeleteMapping("/{userId:\\d+}")
    public ResponseEntity<AdminUserResponse> deleteUser(
            @PathVariable int userId,
            @LoginUserId int adminId) {

        return ResponseEntity.ok(adminUserService.deleteUser(adminId, userId));
    }
}
