package com.mingle.dto;

import lombok.Data;

/**
 * 비밀번호 변경 요청 (PUT /api/account/password)
 */
@Data
public class PasswordChangeRequest {

    private String currentPassword;
    private String newPassword;
    private String newPasswordConfirm;
}
