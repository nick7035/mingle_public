package com.mingle.dto;

import lombok.Data;

/**
 * 관리자 공지사항 작성 + 전체 발송 (POST /api/admin/notices)
 * 길이 제한은 service.NoticeService.MAX_TITLE_LENGTH / MAX_CONTENT_LENGTH
 */
@Data
public class NoticeRequest {

    private String title;
    private String content;
}
