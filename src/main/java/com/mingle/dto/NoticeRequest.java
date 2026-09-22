package com.mingle.dto;

import lombok.Data;

/**
 * 관리자 공지사항 전체 발송 (POST /api/admin/notifications/broadcast)
 */
@Data
public class NoticeRequest {

    private String content;
}
