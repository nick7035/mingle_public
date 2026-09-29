package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 테이블 현황 한 줄 (GET /api/admin/cleanup/tables)
 */
@Data
@AllArgsConstructor
public class CleanupTableResponse {

    private String group;    // 회원 / 매칭 · 채팅 / 피드 · 모임 / 운영 · 결제
    private String table;
    private int rows;
}
