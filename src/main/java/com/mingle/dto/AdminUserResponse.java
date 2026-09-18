package com.mingle.dto;

import java.util.Date;

import lombok.Data;

/**
 * 관리자 회원 목록 한 줄 (GET /api/admin/users)
 */
@Data
public class AdminUserResponse {

    private int userId;
    private String email;
    private String nickname;
    private String status;       // type.AccountStatus
    private boolean kakao;       // 카카오로 가입
    private boolean admin;       // ADMIN 권한
    private Date lastLoginAt;
    private Date createdAt;
}
