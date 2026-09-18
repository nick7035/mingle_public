package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 휴대폰 본인인증 시작 응답 (POST /api/auth/phone/start)
 *
 * code   : 사용자가 targetNumber로 그대로 문자 보내야 하는 인증문구
 * targetNumber : 문자를 보낼 옥토모 대표번호 (service.OctomoApiClient.RECEIVE_NUMBER)
 * expiresInSeconds : code가 유효한 시간 (지나면 /api/auth/phone/confirm이 실패한다)
 */
@Data
@AllArgsConstructor
public class PhoneVerifyStartResponse {

    private String code;
    private String targetNumber;
    private int expiresInSeconds;
}
