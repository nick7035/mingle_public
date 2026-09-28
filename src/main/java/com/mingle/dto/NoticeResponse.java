package com.mingle.dto;

import java.util.Date;

import lombok.Data;

/**
 * 공지사항 (mingle_notices)
 * 관리자 목록 / 작성 결과, 회원이 알림에서 눌렀을 때 팝업 (GET /api/notices/{id})
 */
@Data
public class NoticeResponse {

    private int id;
    private String title;
    private String content;
    private int sentCount;      // 발송한 회원 수 (관리자 화면에서만 쓴다)
    private Date createdAt;
}
