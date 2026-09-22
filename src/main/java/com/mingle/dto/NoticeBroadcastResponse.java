package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 공지사항 전체 발송 결과 (POST /api/admin/notifications/broadcast)
 */
@Data
@AllArgsConstructor
public class NoticeBroadcastResponse {

    private int sentCount;
}
