package com.mingle.vo;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserVO {

    private int id;
    private String kakaoId;        // 카카오로 가입한 회원만 (mingle_users.kakao_id)
    private String email;
    private String passwordHash;   // BCrypt 해시 (mingle_users.password_hash)
    private String phone;
    private String status;         // type.AccountStatus
    private Date lastLoginAt;
    private Date withdrawnAt;      // 탈퇴한 시각 (7일 안에 로그인하면 복구)
    private Date suspendedUntil;   // 정지(BANNED) 풀리는 시각 (null이면 영구 정지)
    private String suspendedReason; // 정지 사유 (신고 처리로 정지했을 때 신고 사유, 로그인 시 안내)
    private Date createdAt;
    private Date updatedAt;
}
