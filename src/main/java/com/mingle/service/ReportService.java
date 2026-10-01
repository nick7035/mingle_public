package com.mingle.service;

import com.mingle.dto.PageResponse;
import com.mingle.dto.ReportChatResponse;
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

    /**
     * 피드에서 바로 정지할 때 (AdminUserService.banUser)
     * 신고 처리와 같은 규칙으로 누적 정지일을 반영해 정지하고 (누적 50일이면 영구),
     * 그 글 / 댓글에 들어와 있던 대기 중 신고도 함께 해결 처리한다.
     * 글 / 댓글을 "관리자에 의해 삭제"로 바꾸는 것은 호출하는 쪽에서 한다.
     *
     * @param contentType FEED / COMMENT
     */
    /**
     * 채팅 신고의 대화 기록 (관리자 열람, 읽기 전용)
     * before가 0이면 최근 메시지부터, 아니면 그 메시지보다 이전 것을 받는다
     * 채팅 신고가 아니거나 채팅방을 찾을 수 없으면 IllegalArgumentException
     */
    ReportChatResponse getReportChat(int adminId, int reportId, int before);

    void banForContent(int userId, Integer banDays, String banReason, String contentType, int contentId);

    /** 정지 후 3개월간 추가 위반이 없는 회원의 누적 정지일을 초기화한다. */
    int resetExpiredModerationHistory();
}
