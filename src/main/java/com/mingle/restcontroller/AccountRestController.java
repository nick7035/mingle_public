package com.mingle.restcontroller;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.PasswordChangeRequest;
import com.mingle.security.LoginSessions;
import com.mingle.security.LoginUserId;
import com.mingle.service.AccountService;

/**
 * 계정 관리 (내 프로필 화면 아래쪽)
 *
 * PUT    /api/account/password → 비밀번호 변경
 * PUT    /api/account/pause    → 휴면
 * DELETE /api/account/pause    → 휴면 해제
 * DELETE /api/account          → 탈퇴 후 로그아웃 (7일 안에 다시 로그인하면 복구)
 *
 * 잘못된 입력이면 400 { message } (controller.advice.RestExceptionHandler)
 */
@RestController
@RequestMapping("/api/account")
public class AccountRestController {

    @Autowired
    private AccountService accountService;


    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(
            @RequestBody PasswordChangeRequest request,
            @LoginUserId int userId) {

        accountService.changePassword(userId,
                request.getCurrentPassword(), request.getNewPassword(), request.getNewPasswordConfirm());

        return ResponseEntity.noContent().build();
    }


    @PutMapping("/pause")
    public ResponseEntity<Void> pause(@LoginUserId int userId) {

        accountService.pause(userId);

        return ResponseEntity.noContent().build();
    }


    @DeleteMapping("/pause")
    public ResponseEntity<Void> unpause(@LoginUserId int userId) {

        accountService.unpause(userId);

        return ResponseEntity.noContent().build();
    }


    @DeleteMapping
    public ResponseEntity<Void> withdraw(@LoginUserId int userId, HttpServletRequest request) {

        accountService.withdraw(userId);

        LoginSessions.logout(request);

        return ResponseEntity.noContent().build();
    }
}
