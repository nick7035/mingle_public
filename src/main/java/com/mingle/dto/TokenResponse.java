package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 토큰 발급 응답 { accessToken, tokenType, expiresIn, userId }
 * 이후 요청에 Authorization: Bearer {accessToken} 헤더를 붙인다.
 */
@Data
@AllArgsConstructor
public class TokenResponse {

    private String accessToken;
    private String tokenType;   // "Bearer"
    private long expiresIn;     // 초
    private int userId;
}
