package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 비밀번호 찾기 응답 { tempPassword }
 * 새로 발급한 임시 비밀번호 (화면에 한 번만 보여 주고 로그인 후 바꾸게 안내한다)
 */
@Data
@AllArgsConstructor
public class PasswordFindResponse {

    private String tempPassword;
}
