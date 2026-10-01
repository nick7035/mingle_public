package com.mingle.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.CommentResponse;
import com.mingle.dto.FeedResponse;
import com.mingle.dto.PageResponse;
import com.mingle.dto.ReportModerationHistory;
import com.mingle.dto.ReportProcessRequest;
import com.mingle.dto.ReportRequest;
import com.mingle.dto.ReportResponse;
import com.mingle.mapper.FeedMapper;
import com.mingle.mapper.MatchMapper;
import com.mingle.mapper.ReportMapper;
import com.mingle.mapper.UserMapper;
import com.mingle.type.ReportReason;
import com.mingle.type.ReportSeverity;

import lombok.extern.log4j.Log4j;

@Log4j
@Service
public class ReportServiceImpl implements ReportService {

    /** mingle_reports.reason_detail VARCHAR2(500 CHAR) */
    private static final int MAX_DETAIL_LENGTH = 500;

    /** mingle_reports.target_type (신고가 접수된 경로) */
    private static final String TARGET_USER = "USER";
    private static final String TARGET_MESSAGE = "MESSAGE";
    private static final String TARGET_FEED = "FEED";
    private static final String TARGET_COMMENT = "COMMENT";

    /** 댓글 신고 시 신고 내용 앞에 남기는 댓글 앞부분 길이 */
    private static final int COMMENT_EXCERPT_LENGTH = 40;

    /** 관리자 목록 한 페이지 */
    private static final int ADMIN_PAGE_SIZE = 20;

    /** 누적 정지 기간이 이 값 이상이면 영구 정지한다. */
    private static final int PERMANENT_BAN_THRESHOLD_DAYS = 50;

    @Autowired
    private ReportMapper reportMapper;

    /** 신고한 피드 글 / 댓글이 신고당한 회원의 것인지 확인 */
    @Autowired
    private FeedMapper feedMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserService userService;

     /** 신고와 함께 차단 처리 */
    @Autowired
    private BlockService blockService;

    /** 처리 결과 알림 */
    @Autowired
    private NotificationService notificationService;

    /** 채팅 신고 : 참여자 확인 / 상대 찾기 */
    @Autowired
    private MatchService matchService;

    @Autowired
    private MatchMapper matchMapper;


    /* ================================================================
       신고하기 (주소가 곧 신고 종류, 신고당한 회원은 서버가 대상에서 찾는다)
       ================================================================ */

    @Override
    @Transactional
    public void reportUser(int reporterId, int targetUserId, ReportRequest request) {

        if (userService.getUser(targetUserId) == null) {
            throw new IllegalArgumentException("신고할 회원을 찾을 수 없습니다.");
        }

        saveReport(reporterId, targetUserId, TARGET_USER, null, request, null);
    }

    @Override
    @Transactional
    public void reportChat(int reporterId, int matchId, ReportRequest request) {

        // 참여 중이거나 상대가 먼저 나간 채팅방만 (아니면 MatchNotFoundException / MatchAlreadyCancelledException)
        matchService.checkReadableParticipant(matchId, reporterId);

        int partnerId = matchMapper.selectPartnerId(matchId, reporterId);

        // mingle_reports에는 match_id 컬럼이 없어서, 어느 매칭에서 신고했는지를 내용 앞에 남겨 둔다
        saveReport(reporterId, partnerId, TARGET_MESSAGE, null, request, "매칭 #" + matchId + "에서 신고");

        // 채팅에서 신고하면 그 상대를 바로 차단한다 (화면은 채팅방을 읽기 전용으로 바꾼다)
        blockService.blockUser(reporterId, partnerId);
    }

    @Override
    @Transactional
    public void reportFeed(int reporterId, int feedId, ReportRequest request) {

        FeedResponse feed = feedMapper.selectFeed(reporterId, feedId);

        if (feed == null) {
            throw new IllegalArgumentException("신고할 글을 찾을 수 없습니다.");
        }

        saveReport(reporterId, feed.getUserId(), TARGET_FEED, feedId, request, null);
    }

    @Override
    @Transactional
    public void reportComment(int reporterId, int commentId, ReportRequest request) {

        CommentResponse comment = feedMapper.selectComment(commentId);

        if (comment == null || comment.isDeleted()) {
            throw new IllegalArgumentException("신고할 댓글을 찾을 수 없습니다.");
        }

        // 댓글이 나중에 수정 / 삭제돼도 관리자가 무슨 내용이었는지 알 수 있게 앞부분을 남겨 둔다
        String content = comment.getContent();
        String excerpt = (content.length() > COMMENT_EXCERPT_LENGTH)
                ? content.substring(0, COMMENT_EXCERPT_LENGTH) + "…"
                : content;

        saveReport(reporterId, comment.getUserId(), TARGET_COMMENT, commentId, request, "댓글 \"" + excerpt + "\"");
    }


    /**
     * 신고 저장 (네 경로 공통)
     *
     * 중복 기준 : 신고한 사람 + 신고당한 회원 + 종류 + 글 / 댓글 id
     *            (회원 / 채팅은 회원당 한 번, 피드 글 / 댓글은 글 / 댓글마다 한 번)
     * @param contentId 피드 글 / 댓글 id (회원 / 채팅은 null)
     * @param note      신고 내용 앞에 붙일 설명 (없으면 null)
     */
    private void saveReport(int reporterId, int targetUserId, String targetType, Integer contentId,
                            ReportRequest request, String note) {

        if (request == null || ReportReason.of(request.getReason()) == null) {
            throw new IllegalArgumentException("신고 사유를 골라 주세요.");
        }

        if (targetUserId == reporterId) {
            throw new IllegalArgumentException("자기 자신은 신고할 수 없습니다.");
        }

        if (reportMapper.countDuplicate(reporterId, targetUserId, targetType, contentId) > 0) {
            throw new IllegalArgumentException(duplicateMessage(targetType));
        }

        String detail = (request.getDetail() == null) ? "" : request.getDetail().trim();

        if (detail.length() > MAX_DETAIL_LENGTH) {
            throw new IllegalArgumentException("신고 내용은 " + MAX_DETAIL_LENGTH + "자까지 쓸 수 있습니다.");
        }

        if (note != null) {

            detail = note + (detail.isEmpty() ? "" : " · " + detail);

            if (detail.length() > MAX_DETAIL_LENGTH) {
                detail = detail.substring(0, MAX_DETAIL_LENGTH);
            }
        }

        reportMapper.insertReport(reporterId, targetUserId, targetType, contentId,
                request.getReason(), detail.isEmpty() ? null : detail);

        log.info("신고 등록 - reporterId: " + reporterId + ", targetUserId: " + targetUserId
                + ", type: " + targetType + (contentId == null ? "" : " #" + contentId)
                + ", reason: " + request.getReason());
    }

    private String duplicateMessage(String targetType) {

        switch (targetType) {
            case TARGET_FEED:
                return "이미 신고한 글입니다.";
            case TARGET_COMMENT:
                return "이미 신고한 댓글입니다.";
            default:
                return "이미 신고한 회원입니다.";
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReportResponse> getReports(String status, String severity, int page) {

        String validStatus = ("PENDING".equals(status) || "RESOLVED".equals(status) || "REJECTED".equals(status))
                ? status : null;
        ReportSeverity reportSeverity = ReportSeverity.of(severity);
        String validSeverity = reportSeverity == null ? null : reportSeverity.name();

        int offset = PageResponse.toOffset(page, ADMIN_PAGE_SIZE);

        return PageResponse.of(
                reportMapper.selectReports(validStatus, validSeverity, offset, ADMIN_PAGE_SIZE),
                Math.max(page, 1),
                ADMIN_PAGE_SIZE,
                reportMapper.countReports(validStatus, validSeverity));
    }

    @Override
    @Transactional
    public void processReport(int reportId, ReportProcessRequest request) {

        if (request == null || !("RESOLVED".equals(request.getStatus()) || "REJECTED".equals(request.getStatus()))) {
            throw new IllegalArgumentException("신고 처리 상태가 올바르지 않습니다.");
        }

        ReportResponse report = reportMapper.selectReport(reportId);

        if (report == null) {
            throw new IllegalArgumentException("신고를 찾을 수 없습니다.");
        }

        Integer banDays = request.getBanDays();

        if (banDays != null && (banDays < 1 || banDays > MAX_BAN_DAYS)) {
            throw new IllegalArgumentException("정지 기간은 1일 ~ " + MAX_BAN_DAYS + "일 또는 영구 정지만 고를 수 있습니다.");
        }

        // 처음 처리할 때만 누적 경고/정지 이력을 갱신한다.
        if (report.isPending() && "RESOLVED".equals(request.getStatus())) {
            ReportModerationHistory history = userMapper
                    .selectReportModerationHistoryForUpdate(report.getTargetUserId());

            if (history == null) {
                throw new IllegalArgumentException("신고 대상 회원을 찾을 수 없습니다.");
            }

            int addedSuspensionDays = request.isBanTarget() && banDays != null ? banDays : 0;
            boolean thresholdReached = request.isBanTarget()
                    && (banDays == null
                    || history.getSuspensionDays() + banDays >= PERMANENT_BAN_THRESHOLD_DAYS);

                userMapper.incrementReportModerationHistory(report.getTargetUserId(), addedSuspensionDays,
                    request.isBanTarget() ? 1 : 0);

            // 기간이 있으면 만료 후 풀리고, 누적 50일 도달 또는 수동 영구 선택은 만료일 없이 정지한다.
            if (request.isBanTarget()) {
                userMapper.banUser(report.getTargetUserId(), thresholdReached ? null : banDays,
                        report.getReasonName());
            }
        }

        reportMapper.updateReportStatus(reportId, request.getStatus());

        // 처음 처리될 때만 알린다 (다시 처리할 때마다 알림이 가지 않게)
        if ("PENDING".equals(report.getStatus())) {

            String message = "RESOLVED".equals(request.getStatus())
                    ? "신고하신 내용을 확인했습니다. 조치를 완료했어요."
                    : "신고하신 내용을 확인했지만, 별도 조치는 없었어요.";

            notificationService.notifySystem(report.getReporterId(), message, null);
        }

        log.info("신고 처리 - reportId: " + reportId + ", status: " + request.getStatus()
                + ", banTarget: " + request.isBanTarget()
                + (request.isBanTarget() ? ", banDays: " + (banDays == null ? "영구" : banDays) : ""));
    }

    @Override
    @Transactional
    public int resetExpiredModerationHistory() {
        return userMapper.resetExpiredReportModerationHistory();
    }
}
