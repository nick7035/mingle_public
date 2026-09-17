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
    private String kakaoId;        // 카카오 로그인 연동 (없으면 null)
    private String email;
    private String passwordHash;   // BCrypt 해시 (mingle_users.password_hash, 카카오 전용 계정은 임의 값)
    private String phone;
    private String status;
    private Date lastLoginAt;
    private Date createdAt;
    private Date updatedAt;
}
