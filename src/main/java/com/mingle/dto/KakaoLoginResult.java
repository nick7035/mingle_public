package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 카카오 로그인 판정 결과 (AuthService.kakaoLogin)
 *
 * LOGIN       : 가입된 회원 → userId로 로그인
 * SIGNUP      : 처음 온 카카오 회원 → 프로필 입력 화면으로
 * DISABLED    : 정지되었거나 탈퇴 후 복구 기간이 지난 계정
 * EMAIL_TAKEN : 같은 이메일로 이미 일반 가입한 계정이 있음
 */
@Getter
@AllArgsConstructor
public class KakaoLoginResult {

    public enum Type { LOGIN, SIGNUP, DISABLED, EMAIL_TAKEN }

    private final Type type;
    private final int userId;   // LOGIN일 때만

    public static KakaoLoginResult login(int userId) {
        return new KakaoLoginResult(Type.LOGIN, userId);
    }

    public static KakaoLoginResult of(Type type) {
        return new KakaoLoginResult(type, 0);
    }
}
