package com.mingle.dto;

import lombok.Data;

/** 관리자 피드 제재 요청 */
@Data
public class AdminBanRequest {

    private int userId;
    private String banReason;
    private Integer banDuration;
    private Integer feedId;
    private Integer commentId;
}