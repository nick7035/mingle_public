package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 로그인한 나 { userId, email, admin } (GET /api/auth/me)
 * 화면이 관리자 메뉴를 보여 줄지 고를 때 쓴다 (실제 권한 확인은 서버가 한다)
 */
@Data
@AllArgsConstructor
public class MeResponse {

    private int userId;
    private String email;
    private boolean admin;
}
