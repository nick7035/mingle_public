package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 휴대폰 본인인증 시작 / 확인 요청 (POST /api/auth/phone/start, /api/auth/phone/confirm)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PhoneVerifyRequest {

    private String phone;
}
