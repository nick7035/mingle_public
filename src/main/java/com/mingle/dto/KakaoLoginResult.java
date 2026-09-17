package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 카카오 로그인 결과 (AuthService.kakaoLogin)
 *
 * 이미 연동된 회원이면 userId가 채워진다 (컨트롤러가 세션에 로그인시킨다).
 * 처음 로그인하는 카카오 회원이면 userId는 null이고, kakaoId / kakaoEmail로
 * 프로필 완성 화면(/kakao/complete)에서 가입을 마무리한다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KakaoLoginResult {

    private boolean newUser;
    private Integer userId;      // newUser == false일 때만 값이 있음
    private String kakaoId;
    private String kakaoEmail;   // 카카오가 이메일 동의를 안 받았으면 null
}
