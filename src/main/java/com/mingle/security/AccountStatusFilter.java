package com.mingle.security;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.filter.OncePerRequestFilter;

import lombok.extern.log4j.Log4j;

/**
 * 로그인해 있는 동안 정지 / 탈퇴된 회원을 바로 로그아웃시킨다 (security-context.xml의 custom-filter)
 *
 * 세션의 userId로 AccountStatusGuard에 물어보고, 더 활동할 수 없으면
 *   - 세션을 끊고
 *   - /api/** 는 401 { message, code: "ACCOUNT_DISABLED" } (common.js가 로그인 화면으로 보낸다)
 *   - 화면은 /login?disabled 로 보낸다 ("정지되었거나 ... 로그인할 수 없는 계정입니다.")
 * 로그인하지 않은 요청과 정적 파일(/resources/**)은 그냥 통과시킨다.
 */
@Log4j
public class AccountStatusFilter extends OncePerRequestFilter {

    @Autowired
    private AccountStatusGuard accountStatusGuard;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith(request.getContextPath() + "/resources/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        Object userId = (session == null) ? null : session.getAttribute(LoginSessions.USER_ID);

        if (!(userId instanceof Integer) || accountStatusGuard.canAct((Integer) userId)) {
            chain.doFilter(request, response);
            return;
        }

        log.info("정지 / 탈퇴 계정 세션 종료 - userId: " + userId + ", uri: " + request.getRequestURI());

        LoginSessions.logout(request);

        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(
                    "{\"message\":\"정지되었거나 이용할 수 없는 계정이라 로그아웃되었습니다.\",\"code\":\"ACCOUNT_DISABLED\"}");
            return;
        }

        response.sendRedirect(request.getContextPath() + "/login?disabled");
    }
}
