package com.mingle.dto;

import lombok.Data;

/**
 * 신고 본문 (네 신고 주소 공통)
 *   POST /api/users/{userId}/reports
 *   POST /api/chats/{matchId}/reports
 *   POST /api/feeds/{feedId}/reports
 *   POST /api/comments/{commentId}/reports
 *
 * 무엇을 / 누구를 신고하는지는 주소로 정해지므로 사유와 내용만 받는다.
 */
@Data
public class ReportRequest {

    private String reason;   // type.ReportReason
    private String detail;   // 선택
    private Integer matchId;
    private Integer feedId;   // 피드 글 신고(reportType 2)일 때만, 글 번호
}
