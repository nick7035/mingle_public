package com.mingle.security;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.SessionFlashMapManager;

import com.mingle.service.AuthService;

/**
 * 로그인 세션 공통 처리
 *
 * 이 프로젝트는 REST 컨트롤러, JSP, WebSocket 핸드셰이크가 모두
 * 세션의 "userId"를 보고 동작하므로 로그인하면 여기에 회원 ID를 넣는다.
 */
public final class LoginSessions {

    /** 세션에 담는 회원 ID (websocket.LoginHandshakeInterceptor와 같은 키) */
    public static final String USER_ID = "userId";

    /** 프로필 입력을 기다리는 카카오 회원 정보 (카카오 로그인 콜백 → 카카오 가입) */
    public static final String KAKAO_PENDING_PROFILE = "kakaoPendingProfile";

    /** 복구 안내 플래시 속성 (user/profile.jsp) */
    public static final String RESTORED = "restored";

    private LoginSessions() {
    }

    /**
     * 세션 로그인 (비밀번호 확인은 호출한 쪽에서 끝낸 뒤)
     * Spring Security가 요청마다 세션에서 꺼내 쓰도록 SecurityContext를 세션에 저장한다.
     */
    private static void login(HttpServletRequest request, LoginUser loginUser) {

        // 로그인 전에 쓰던 세션 ID를 그대로 쓰지 않는다 (세션 고정 공격 방지)
        request.getSession();
        request.changeSessionId();

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        HttpSession session = request.getSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        session.setAttribute(USER_ID, loginUser.getUserId());
    }

    /**
     * 로그인 완료 (이메일 로그인 / 카카오 로그인 / 카카오 가입 공통)
     * 세션 로그인 → 마지막 접속 기록 / 휴면·탈퇴 복구 → 복구되었으면 프로필 화면 안내 문구 준비
     *
     * @return 휴면 / 탈퇴에서 복구되었으면 true (화면은 /profile로 보낸다)
     */
    public static boolean completeLogin(HttpServletRequest request, HttpServletResponse response,
                                        LoginUser loginUser, AuthService authService) {

        login(request, loginUser);

        boolean restored = authService.onLoginSuccess(loginUser.getUserId());

        if (restored) {
            flashRestored(request, response);
        }

        return restored;
    }

    /**
     * 휴면 / 탈퇴에서 복구되었다는 안내를 프로필 화면에 한 번만 보여 준다 (플래시 속성 "restored")
     * REST 응답은 리다이렉트가 아니라 FlashMapManager로 직접 저장한다.
     */
    private static void flashRestored(HttpServletRequest request, HttpServletResponse response) {

        FlashMap flashMap = new FlashMap();
        flashMap.put(RESTORED, true);
        flashMap.setTargetRequestPath(request.getContextPath() + "/profile");

        new SessionFlashMapManager().saveOutputFlashMap(flashMap, request, response);
    }

    /** 로그아웃 (로그아웃 API / 회원 탈퇴 직후) */
    public static void logout(HttpServletRequest request) {

        SecurityContextHolder.clearContext();

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }
    }
}
