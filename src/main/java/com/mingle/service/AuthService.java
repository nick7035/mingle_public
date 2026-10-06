package com.mingle.service;

import com.mingle.dto.KakaoLoginResult;
import com.mingle.dto.KakaoProfile;
import com.mingle.dto.LoginRequest;
import com.mingle.dto.PasswordFindRequest;
import com.mingle.dto.SignupRequest;

/**
 * 인증 (이메일 로그인 확인 / 회원가입 / 카카오 로그인 / 비밀번호 찾기 / 로그인 후 처리)
 *
 * 세션에 로그인 상태를 넣고 빼는 것(로그인 / 로그아웃)은 security.LoginSessions가 한다.
 */
public interface AuthService {

    /**
     * 회원가입 (회원 → 권한 → 프로필 → 관심사 → 사진을 한 트랜잭션)
     * 사진은 미리 temp에 올려 둔 임시 파일명으로 받는다 (SignupRequest.tempFileNames)
     * 잘못된 입력이나 중복이면 IllegalArgumentException
     *
     * @return 새로 만들어진 회원 ID
     */
    int signup(SignupRequest request);

    /**
     * 카카오 로그인 판정
     * 가입된 카카오 회원이면 로그인할 수 있는지 확인하고, 처음이면 가입이 필요하다고 알려 준다.
     */
    KakaoLoginResult kakaoLogin(KakaoProfile kakao);

    /**
     * 카카오 가입 (카카오에서 받은 정보 + 화면에서 입력한 프로필)
     * 이메일 / 비밀번호는 입력받지 않는다 (비밀번호는 알 수 없는 임의 값으로 저장).
     *
     * @return 새로 만들어진 회원 ID
     */
    int signupWithKakao(KakaoProfile kakao, SignupRequest request);

    /**
     * 로그인 성공 직후 (이메일 / 카카오 공통)
     * 마지막 접속 시각을 남기고, 휴면이나 복구 기간 안의 탈퇴 계정이면 다시 ACTIVE로 돌린다.
     *
     * @return 휴면 / 탈퇴에서 복구되었으면 true
     */
    boolean onLoginSuccess(int userId);

    /**
     * 이메일 / 비밀번호 확인 (POST /api/auth/login)
     * 이메일 / 비밀번호가 틀리면 BadCredentialsException (401),
     * 정지되었거나 복구 기간이 지난 탈퇴 계정이면 DisabledException (401)
     *
     * @return 확인된 회원 ID (로그인 처리는 호출한 쪽에서 한다)
     */
    int authenticate(LoginRequest request);

    /**
     * 비밀번호 찾기 (이메일 + 휴대폰 본인인증으로 확인 후 임시 비밀번호 발급)
     * 휴대폰 인증 여부는 호출하는 쪽(AuthRestController)이 먼저 확인한다
     * 일치하는 회원이 없으면 IllegalArgumentException (카카오 계정은 대상이 아니다)
     *
     * @return 발급된 임시 비밀번호 (화면에 한 번만 보여 준다)
     */
    String findPassword(PasswordFindRequest request);

    /**
     * 닉네임을 쓸 수 있는지 (가입 / 프로필 수정 화면의 중복 확인 버튼)
     *
     * @param myUserId 로그인한 회원이면 그 ID (자기 닉네임은 쓸 수 있다), 아니면 null
     */
    boolean isNicknameAvailable(String nickname, Integer myUserId);
}
