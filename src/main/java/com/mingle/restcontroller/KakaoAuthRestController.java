package com.mingle.restcontroller;

import java.util.Collections;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.controller.AuthController;
import com.mingle.dto.KakaoLoginRequest;
import com.mingle.dto.KakaoLoginResult;
import com.mingle.mapper.UserMapper;
import com.mingle.security.CustomLoginSuccessHandler;
import com.mingle.security.LoginUser;
import com.mingle.service.AuthService;

import lombok.extern.log4j.Log4j;

/**
 * 카카오 로그인
 *
 * 이미 연동된 회원이면 여기서 직접 로그인시킨다 (폼 로그인과 같은 세션 방식).
 * 처음 로그인하는 회원이면 세션에 카카오 정보만 잠깐 담아 두고 /kakao/complete로 보낸다.
 * (security-context.xml에서 /api/auth/kakao/login은 permitAll)
 */
@RestController
@RequestMapping("/api/auth/kakao")
@Log4j
public class KakaoAuthRestController {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    @Qualifier("customUserDetailService")
    private UserDetailsService userDetailsService;

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> kakaoLogin(
            @RequestBody KakaoLoginRequest request,
            HttpServletRequest httpRequest) {

        KakaoLoginResult result = authService.kakaoLogin(request.getAccessToken());
        HttpSession session = httpRequest.getSession();

        if (result.isNewUser()) {
            // 회원가입이 아직 안 끝났다 - /kakao/complete에서 프로필을 완성해야 계정이 만들어진다
            session.setAttribute(AuthController.PENDING_KAKAO_ID, result.getKakaoId());
            session.setAttribute(AuthController.PENDING_KAKAO_EMAIL, result.getKakaoEmail());

            return ResponseEntity.ok(Collections.singletonMap("isNewUser", true));
        }

        loginAs(result.getUserId(), session);

        log.info("카카오 로그인 - userId: " + result.getUserId());

        return ResponseEntity.ok(Collections.singletonMap("isNewUser", false));
    }

    /** 폼 로그인 성공 시 security.CustomLoginSuccessHandler가 하는 일과 같다 (세션 방식이라 직접 채운다) */
    private void loginAs(int userId, HttpSession session) {

        String email = userMapper.selectUserById(userId).getEmail();
        LoginUser loginUser = (LoginUser) userDetailsService.loadUserByUsername(email);

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);

        session.setAttribute(CustomLoginSuccessHandler.USER_ID, userId);
        userMapper.updateLastLoginAt(userId);
    }

    /** 인증 실패 / 정지된 계정 / 잘못된 토큰 */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidKakaoLogin(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Collections.singletonMap("message", e.getMessage()));
    }
}
