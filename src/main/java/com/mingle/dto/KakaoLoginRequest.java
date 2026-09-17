package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 카카오 로그인 요청 (POST /api/auth/kakao/login, 카카오 JS SDK가 발급한 액세스 토큰) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KakaoLoginRequest {

    private String accessToken;
}
