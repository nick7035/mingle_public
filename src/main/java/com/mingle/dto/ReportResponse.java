package com.mingle.dto;

import java.util.Date;

import com.mingle.type.ReportReason;
import com.mingle.type.ReportSeverity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 신고 (회원이 보낸 신고 / 관리자 목록·상세에서 함께 쓴다)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReportResponse {

    private int id;

    private int reporterId;
    private String reporterNickname;

    private int targetUserId;
    private String targetNickname;
    private String targetType;
    private Integer targetContentId;  // 피드 글 / 댓글 신고일 때 그 글 / 댓글 id

    // 피드 글 / 댓글 신고의 바로가기 / 미리보기 (회원 / 채팅 신고는 모두 null)
    private Integer targetFeedId;        // 이동할 글 id (댓글이면 댓글이 달린 글, 글이 지워졌으면 null)
    private String targetContentState;   // VISIBLE / ADMIN_DELETED / DELETED
    private String targetPreview;        // 글 제목 + 내용 또는 댓글 내용 (삭제됐어도 원본, 행이 지워졌으면 신고 당시 복사본)
    private String targetFeedTitle;      // 댓글 신고일 때 댓글이 달린 글 제목

    // 채팅 신고의 채팅방 (관리자 채팅 기록 열람, 매칭을 찾을 수 없으면 모두 null)
    private Integer targetMatchId;
    private String targetMatchStatus;    // ACTIVE / CANCELLED / DESTROYED
    private Date targetMatchedAt;
    private Integer targetMessageCount;
    private int warningCount;
    private int totalSuspensionDays;
    private String targetStatus;
    private Date targetSuspendedUntil;

    private String reason;    // type.ReportReason
    private String detail;

    private String status;    // PENDING / RESOLVED / REJECTED

    private Date createdAt;
    private Date processedAt;

    /** 사유 이름 (화면 표시용) */
    public String getReasonName() {

        ReportReason reportReason = ReportReason.of(this.reason);

        return (reportReason == null) ? this.reason : reportReason.getDisplayName();
    }

    public ReportSeverity getSeverity() {
        return ReportReason.severityOf(reason);
    }

    public String getSeverityName() {
        return getSeverity().getDisplayName();
    }

    public String getSeverityGuidance() {
        return getSeverity().getGuidance();
    }

    public boolean isTargetPermanentlyBanned() {
        return "BANNED".equals(targetStatus) && targetSuspendedUntil == null;
    }

    public boolean isPending() {
        return "PENDING".equals(status);
    }

    public boolean isResolved() {
        return "RESOLVED".equals(status);
    }

    public boolean isRejected() {
        return "REJECTED".equals(status);
    }
}
