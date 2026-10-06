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
import com.mingle.dto.PhoneVerifyRequest;
import com.mingle.dto.PhoneVerifyStartResponse;
import com.mingle.dto.SignupRequest;
import com.mingle.security.CustomUserDetailService;
import com.mingle.security.LoginSessions;
import com.mingle.security.LoginUser;
import com.mingle.service.AuthService;
import com.mingle.service.PhoneVerificationService;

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

    @Autowired
    private PhoneVerificationService phoneVerificationService;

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
    // 휴대폰 본인인증(POST /api/auth/phone/start, /confirm)을 먼저 마쳐야 한다
    // 잘못된 입력, 인증 안 됨, 중복이면 400 { message }
    @PostMapping("/signup")
    public ResponseEntity<Void> signup(
            @RequestBody SignupRequest request,
            HttpServletRequest httpRequest) {

        HttpSession session = httpRequest.getSession();

        phoneVerificationService.requireVerified(request.getPhone(), session);

        authService.signup(request);

        phoneVerificationService.consumeVerified(session);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // 카카오 가입 (카카오 정보는 로그인 콜백에서 세션에 넣어 둔 것) → 201, 바로 로그인된다
    // 마찬가지로 휴대폰 본인인증을 먼저 마쳐야 한다
    // 세션에 카카오 정보가 없거나 입력이 잘못되면 400 { message }
    @PostMapping("/signup/kakao")
    public ResponseEntity<Void> signupWithKakao(
            @RequestBody SignupRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        HttpSession session = httpRequest.getSession();

        phoneVerificationService.requireVerified(request.getPhone(), session);

        int userId = authService.signupWithKakao(
                (KakaoProfile) session.getAttribute(LoginSessions.KAKAO_PENDING_PROFILE), request);

        phoneVerificationService.consumeVerified(session);

        session.removeAttribute(LoginSessions.KAKAO_PENDING_PROFILE);

        LoginSessions.completeLogin(httpRequest, httpResponse, userDetailService.loadUserById(userId), authService);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // 휴대폰 본인인증 시작 { phone } → { code, targetNumber, expiresInSeconds }
    // code를 화면에 보여 주면 사용자가 자기 휴대폰으로 그 문자를 targetNumber로 직접 보낸다 (옥토모 MO 방식)
    @PostMapping("/phone/start")
    public ResponseEntity<PhoneVerifyStartResponse> startPhoneVerify(
            @RequestBody PhoneVerifyRequest request,
            HttpServletRequest httpRequest) {

        PhoneVerificationService.PendingVerification pending =
                phoneVerificationService.start(request.getPhone(), httpRequest.getSession());

        return ResponseEntity.ok(new PhoneVerifyStartResponse(
                pending.getCode(), pending.getTargetNumber(), pending.getExpiresInSeconds()));
    }

    // 휴대폰 본인인증 확인 { phone } → 204 (옥토모에 문자 수신 여부를 조회한다)
    // 아직 안 왔거나 시간이 지났으면 400 { message }
    @PostMapping("/phone/confirm")
    public ResponseEntity<Void> confirmPhoneVerify(
            @RequestBody PhoneVerifyRequest request,
            HttpServletRequest httpRequest) {

        phoneVerificationService.confirm(request.getPhone(), httpRequest.getSession());

        return ResponseEntity.noContent().build();
    }

    // 비밀번호 찾기 { email, phone } → { tempPassword }
    // phone은 이 세션에서 휴대폰 본인인증(/phone/start → /phone/confirm)을 마친 번호여야 한다
    // 저장된 비밀번호는 BCrypt 해시라 되돌릴 수 없어 임시 비밀번호를 새로 발급한다 (화면에 한 번만 보여 줌)
    // 인증하지 않았거나 이메일 + 번호가 맞는 회원이 없으면 400 { message }
    @PostMapping("/password/temp")
    public ResponseEntity<PasswordFindResponse> issueTempPassword(
            @RequestBody PasswordFindRequest request,
            HttpSession session) {

        if (request == null) {
            throw new IllegalArgumentException("정보를 입력해 주세요.");
        }

        phoneVerificationService.requireVerified(request.getPhone(), session);

        String tempPassword = authService.findPassword(request);

        // 같은 인증으로 다시 발급받지 못하게 (발급에 성공했을 때만 지운다)
        phoneVerificationService.consumeVerified(session);

        return ResponseEntity.ok(new PasswordFindResponse(tempPassword));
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
