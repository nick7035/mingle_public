package com.mingle.service;

import com.mingle.dto.PageResponse;
import com.mingle.dto.ReportProcessRequest;
import com.mingle.dto.ReportRequest;
import com.mingle.dto.ReportResponse;

/**
 * 회원 신고
 *
 * 회원 : 신고하기 (채팅 나가기 옆 / 스와이프 프로필 오른쪽 위)
 * 관리자 : 신고 목록 / 처리 (처리하면 신고한 회원에게 알림, 필요하면 신고당한 회원을 정지)
 */
public interface ReportService {

    /** 정지 기간 최대값 (일, 이보다 길게 막으려면 영구 정지) */
    int MAX_BAN_DAYS = 365;

    /*
       신고하기 (종류는 부른 메서드로 정해지고, 신고당한 회원은 서버가 대상에서 찾는다)
       잘못된 사유 / 자기 자신 / 이미 신고한 대상 / 없는 대상이면 IllegalArgumentException
    */

    /** 회원 신고 (스와이프 카드) → USER, 회원당 한 번 */
    void reportUser(int reporterId, int targetUserId, ReportRequest request);

    /** 채팅 신고 → MESSAGE, 회원당 한 번, 신고와 함께 상대를 차단한다 (참여자가 아니면 MatchNotFoundException 등) */
    void reportChat(int reporterId, int matchId, ReportRequest request);

    /** 피드 글 신고 → FEED, 글마다 한 번 */
    void reportFeed(int reporterId, int feedId, ReportRequest request);

    /** 댓글 신고 → COMMENT, 댓글마다 한 번 (신고 내용 앞에 댓글 앞부분을 남긴다) */
    void reportComment(int reporterId, int commentId, ReportRequest request);

    /**
     * 관리자 목록 (대기 중 먼저)
     * @param status PENDING / RESOLVED / REJECTED, null이면 전체
     */
    PageResponse<ReportResponse> getReports(String status, String severity, int page);

    /** 처리 (다시 처리하면 상태만 바뀐다), 없는 신고거나 상태가 잘못됐으면 IllegalArgumentException */
    void processReport(int reportId, ReportProcessRequest request);

    /** 정지 후 3개월간 추가 위반이 없는 회원의 누적 정지일을 초기화한다. */
    int resetExpiredModerationHistory();
}
