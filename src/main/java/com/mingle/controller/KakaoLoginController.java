package com.mingle.controller;

import java.util.UUID;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.mingle.dto.KakaoLoginResult;
import com.mingle.dto.KakaoProfile;
import com.mingle.security.CustomUserDetailService;
import com.mingle.security.LoginSessions;
import com.mingle.service.AuthService;
import com.mingle.service.KakaoApiClient;

import lombok.extern.log4j.Log4j;

/**
 * 카카오 로그인 (인가 코드 방식)
 *
 * GET  /login/kakao          → 카카오 로그인 화면으로
 * GET  /login/kakao/callback → 카카오가 code를 붙여 돌려보냄
 *        가입된 회원  : 바로 로그인
 *        처음 온 회원 : 카카오 정보를 세션에만 두고 /signup/kakao 로 (프로필을 입력해야 계정이 생긴다)
 * GET  /signup/kakao         → 프로필 입력 화면
 * POST /api/auth/signup/kakao → 계정 + 프로필 생성 후 로그인 (restcontroller.AuthRestController)
 */
@Controller
@Log4j
public class KakaoLoginController {

    /** 카카오에 보낸 state (돌아왔을 때 같은 브라우저의 요청인지 확인, CSRF 방지) */
    private static final String STATE = "kakaoOAuthState";

    /** 카카오에 보낸 redirect_uri (토큰 요청에 같은 값을 다시 보내야 한다) */
    private static final String REDIRECT_URI = "kakaoOAuthRedirectUri";

    @Autowired
    private KakaoApiClient kakaoApiClient;

    @Autowired
    private AuthService authService;


    /** 비밀번호 없이 로그인 사용자 정보를 만든다 (security-context.xml의 빈) */
    @Autowired
    private CustomUserDetailService userDetailService;


    @GetMapping("/login/kakao")
    public String redirectToKakao(HttpServletRequest request) {

        HttpSession session = request.getSession();

        String state = UUID.randomUUID().toString();
        session.setAttribute(STATE, state);

        // 지금 접속한 주소(포트 / contextPath 포함) 기준으로 돌아올 주소를 만든다
        // 토큰을 받을 때도 똑같은 값을 보내야 해서 세션에 둔다
        String redirectUri = kakaoApiClient.resolveRedirectUri(
                ServletUriComponentsBuilder.fromContextPath(request)
                        .path("/login/kakao/callback")
                        .toUriString());

        session.setAttribute(REDIRECT_URI, redirectUri);

        return "redirect:" + kakaoApiClient.authorizeUrl(state, redirectUri);
    }


    @GetMapping("/login/kakao/callback")
    public String callback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error,
            HttpServletRequest request,
            HttpServletResponse response) {

        HttpSession session = request.getSession();

        Object savedState = session.getAttribute(STATE);
        Object redirectUri = session.getAttribute(REDIRECT_URI);
        session.removeAttribute(STATE);
        session.removeAttribute(REDIRECT_URI);

        // 사용자가 동의 화면에서 취소했거나, 우리가 보낸 요청이 아닌 경우
        if (error != null || code == null || savedState == null || !savedState.equals(state)
                || redirectUri == null) {
            return "redirect:/login?kakaoError";
        }

        KakaoProfile kakao;

        try {
            kakao = kakaoApiClient.requestProfile(code, (String) redirectUri);

        } catch (IllegalStateException e) {
            return "redirect:/login?kakaoError";
        }

        KakaoLoginResult result = authService.kakaoLogin(kakao);

        switch (result.getType()) {

        case LOGIN:
            return login(request, response, result.getUserId());

        case SIGNUP:
            session.setAttribute(LoginSessions.KAKAO_PENDING_PROFILE, kakao);
            return "redirect:/signup/kakao";

        case EMAIL_TAKEN:
            return "redirect:/login?kakaoEmailTaken";

        default:
            return "redirect:/login?disabled";
        }
    }


    /** 프로필 입력 화면 (가입은 화면에서 POST /api/auth/signup/kakao, restcontroller.AuthRestController) */
    @GetMapping("/signup/kakao")
    public String signupPage(HttpSession session) {

        if (session.getAttribute(LoginSessions.KAKAO_PENDING_PROFILE) == null) {
            return "redirect:/login";
        }

        return "kakaoSignup";
    }


    /** 세션 로그인 + 마지막 접속 기록 / 휴면·탈퇴 복구 (복구되었으면 프로필에서 안내) */
    private String login(HttpServletRequest request, HttpServletResponse response, int userId) {

        boolean restored = LoginSessions.completeLogin(
                request, response, userDetailService.loadUserById(userId), authService);

        log.info("카카오 로그인 성공 - userId: " + userId);

        return restored ? "redirect:/profile" : "redirect:/users/list";
    }
}
