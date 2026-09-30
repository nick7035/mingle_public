package com.mingle.dto;

import lombok.Data;

/**
 * 회원 신고 (POST /api/reports)
 * matchId는 채팅에서 신고했을 때만 (스와이프 카드 / 상세 프로필에서는 null)
 */
@Data
public class ReportRequest {

    private int targetUserId;
    private int reportType;
    private Integer contentId;  // 피드 글 / 댓글 신고일 때 그 글 / 댓글 id (회원 / 채팅 신고는 null)
    private String reason;   // type.ReportReason
    private String detail;   // 선택
    private Integer matchId;
}
