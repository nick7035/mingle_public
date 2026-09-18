package com.mingle.security;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

/**
 * 로그인이 필요할 때의 응답 (security-context.xml의 entry-point-ref)
 *
 * /api/**  → 401 { "message": "로그인이 필요합니다." }
 *            (화면의 fetch가 로그인 화면 HTML을 받지 않게)
 * 그 밖의 화면 → 지금처럼 /login 으로 이동
 */
public class ApiAwareAuthenticationEntryPoint extends LoginUrlAuthenticationEntryPoint {

    public ApiAwareAuthenticationEntryPoint(String loginFormUrl) {
        super(loginFormUrl);
    }

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException, ServletException {

        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"로그인이 필요합니다.\"}");
            return;
        }

        super.commence(request, response, authException);
    }
}
