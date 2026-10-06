package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 비밀번호 찾기 요청 (POST /api/auth/password/temp)
 *
 * 저장된 비밀번호는 BCrypt 해시라 원래 값을 되돌릴 수 없다.
 * 그래서 이메일 + 휴대폰 본인인증으로 본인을 확인한 뒤 임시 비밀번호를 새로 발급한다.
 * phone은 같은 세션에서 /api/auth/phone/confirm으로 인증을 마친 번호여야 한다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PasswordFindRequest {

    private String email;
    private String phone;
}
