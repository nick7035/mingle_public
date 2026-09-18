package com.mingle.dto;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 카카오 사용자 정보 (GET https://kapi.kakao.com/v2/user/me 중 필요한 값)
 *
 * 처음 로그인한 회원은 프로필 입력을 마칠 때까지 세션에 보관한다 (그래서 Serializable).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KakaoProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 카카오 회원 번호 (mingle_users.kakao_id) */
    private String kakaoId;

    /** 카카오 계정 이메일 (동의하지 않았으면 null) */
    private String email;
}
