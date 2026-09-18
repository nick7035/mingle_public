package com.mingle.security;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authorization: Bearer {토큰} 헤더로 로그인 (security-context.xml의 custom-filter)
 *
 * 헤더가 없으면 아무것도 하지 않는다 → 화면(JSP)은 지금처럼 세션 로그인으로 동작한다.
 * 토큰이 유효하면 이 요청에만 로그인 정보를 넣어 @LoginUserId 등이 그대로 동작한다.
 * 정지 / 복구 기간이 지난 탈퇴 계정은 토큰이 남아 있어도 인증하지 않는다.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private CustomUserDetailService userDetailService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith(BEARER)
                && SecurityContextHolder.getContext().getAuthentication() == null) {

            Integer userId = jwtProvider.getUserId(header.substring(BEARER.length()).trim());

            if (userId != null) {
                authenticate(userId);
            }
        }

        chain.doFilter(request, response);
    }

    private void authenticate(int userId) {

        try {
            LoginUser loginUser = userDetailService.loadUserById(userId);

            if (loginUser.isEnabled()) {
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities()));
            }

        } catch (RuntimeException e) {
            // 삭제된 회원 등 → 인증하지 않고 넘긴다 (필요하면 Security가 401)
            SecurityContextHolder.clearContext();
        }
    }
}
