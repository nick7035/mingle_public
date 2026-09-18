package com.mingle.restcontroller;

import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.KakaoProfile;
import com.mingle.dto.LoginRequest;
import com.mingle.dto.LoginResponse;
import com.mingle.dto.MeResponse;
import com.mingle.dto.PasswordFindRequest;
import com.mingle.dto.PasswordFindResponse;
import com.mingle.dto.SignupRequest;
import com.mingle.security.CustomUserDetailService;
import com.mingle.security.LoginSessions;
import com.mingle.security.LoginUser;
import com.mingle.service.AuthService;

import lombok.extern.log4j.Log4j;

/**
 * 인증 API (로그인 없이 호출 가능, security-context.xml)
 * - 이메일 로그인 / 로그아웃 (세션), 로그인한 나
 * - 회원가입 / 카카오 가입
 * - 비밀번호 찾기 (임시 비밀번호 발급)
 * - 닉네임 중복 확인 (가입 / 프로필 수정 화면)
 */
@RestController
@RequestMapping("/api/auth")
@Log4j
public class AuthRestController {

    @Autowired
    private AuthService authService;

    @Autowired
    private CustomUserDetailService userDetailService;

    // 이메일 로그인 { email, password } → { userId, restored } (세션 로그인)
    // restored면 화면은 /profile(복구 안내), 아니면 /users/list로 이동
    // 틀리면 401 { message } (controller.advice.ApiExceptionHandler)
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        int userId = authService.authenticate(request);

        boolean restored = LoginSessions.completeLogin(
                httpRequest, httpResponse, userDetailService.loadUserById(userId), authService);

        log.info("로그인 성공 - userId: " + userId);

        return ResponseEntity.ok(new LoginResponse(userId, restored));
    }

    // 로그인한 나 → { userId, email, admin } / 로그인하지 않았으면 401
    @GetMapping("/me")
    public ResponseEntity<MeResponse> me() {

        LoginUser loginUser = loginUser();

        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        boolean admin = loginUser.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));

        return ResponseEntity.ok(new MeResponse(loginUser.getUserId(), loginUser.getUsername(), admin));
    }

    // 로그아웃 (세션을 끝낸다) → 204, 로그인하지 않았어도 204
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {

        LoginSessions.logout(request);

        return ResponseEntity.noContent().build();
    }

    // 닉네임 중복 확인 { available, message }
    // 로그인한 상태(프로필 수정)면 지금 내 닉네임은 쓸 수 있다고 본다
    // 형식이 잘못되면 400 { message } (controller.advice.RestExceptionHandler)
    @GetMapping("/nickname-check")
    public ResponseEntity<Map<String, Object>> checkNickname(@RequestParam String nickname) {

        boolean available = authService.isNicknameAvailable(nickname, loginUserId());

        Map<String, Object> body = new HashMap<>();
        body.put("available", available);
        body.put("message", available ? "사용할 수 있는 닉네임이에요." : "이미 사용 중인 닉네임이에요.");

        return ResponseEntity.ok(body);
    }

    // 회원가입 → 201 (화면은 /login?signup으로 이동)
    // 사진은 미리 /api/uploads/temp에 올리고 임시 파일명만 tempFileNames로 보낸다
    // 잘못된 입력이나 중복이면 400 { message }
    @PostMapping("/signup")
    public ResponseEntity<Void> signup(@RequestBody SignupRequest request) {

        authService.signup(request);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // 카카오 가입 (카카오 정보는 로그인 콜백에서 세션에 넣어 둔 것) → 201, 바로 로그인된다
    // 세션에 카카오 정보가 없거나 입력이 잘못되면 400 { message }
    @PostMapping("/signup/kakao")
    public ResponseEntity<Void> signupWithKakao(
            @RequestBody SignupRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        HttpSession session = httpRequest.getSession();

        int userId = authService.signupWithKakao(
                (KakaoProfile) session.getAttribute(LoginSessions.KAKAO_PENDING_PROFILE), request);

        session.removeAttribute(LoginSessions.KAKAO_PENDING_PROFILE);

        LoginSessions.completeLogin(httpRequest, httpResponse, userDetailService.loadUserById(userId), authService);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // 비밀번호 찾기 { email, nickname } → { tempPassword }
    // 저장된 비밀번호는 BCrypt 해시라 되돌릴 수 없어 임시 비밀번호를 새로 발급한다 (화면에 한 번만 보여 줌)
    // 일치하는 회원이 없으면 400 { message }
    @PostMapping("/password/temp")
    public ResponseEntity<PasswordFindResponse> issueTempPassword(@RequestBody PasswordFindRequest request) {

        return ResponseEntity.ok(new PasswordFindResponse(authService.findPassword(request)));
    }

    /** 로그인하지 않았으면 null (가입 화면) */
    private Integer loginUserId() {

        LoginUser loginUser = loginUser();

        return (loginUser == null) ? null : loginUser.getUserId();
    }

    private LoginUser loginUser() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        return (authentication != null && authentication.getPrincipal() instanceof LoginUser)
                ? (LoginUser) authentication.getPrincipal()
                : null;
    }
}
