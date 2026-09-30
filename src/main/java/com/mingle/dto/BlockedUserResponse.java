package com.mingle.dto;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 차단한 회원 한 명 (GET /api/blocks) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BlockedUserResponse {

    private int userId;
    private String nickname;
    private String photoUrl;
    private Date blockedAt;
}