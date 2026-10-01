package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.ChatMessageResponse;
import com.mingle.dto.CommentResponse;
import com.mingle.dto.FeedResponse;
import com.mingle.dto.PageResponse;
import com.mingle.dto.ReportChatResponse;
import com.mingle.dto.ReportModerationHistory;
import com.mingle.dto.ReportProcessRequest;
import com.mingle.dto.ReportRequest;
import com.mingle.dto.ReportResponse;
import com.mingle.mapper.ChatMessageMapper;
import com.mingle.mapper.FeedMapper;
import com.mingle.mapper.MatchMapper;
import com.mingle.mapper.ReportMapper;
import com.mingle.mapper.UserMapper;
import com.mingle.type.ReportReason;
import com.mingle.type.ReportSeverity;
import com.mingle.util.TransactionUtils;

import com.mingle.dto.FeedResponse;
import com.mingle.mapper.FeedMapper;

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

    /** mingle_reports.target_snapshot VARCHAR2(1000 CHAR) : 신고 당시 글 / 댓글 원본 */
    private static final int MAX_SNAPSHOT_LENGTH = 1000;

    /** 관리자 목록 한 페이지 */
    private static final int ADMIN_PAGE_SIZE = 20;

    /** mingle_reports.title VARCHAR2(100), content VARCHAR2(1000)은 바이트 기준이라 한글이 3바이트여도 넘지 않게 자른다 */
    private static final int SNAPSHOT_TITLE_LENGTH = 30;
    private static final int SNAPSHOT_CONTENT_LENGTH = 300;

    /** 누적 정지 기간이 이 값 이상이면 영구 정지한다. */
    private static final int PERMANENT_BAN_THRESHOLD_DAYS = 50;

    /** 관리자 채팅 기록 열람 한 번에 받는 메시지 수 */
    private static final int REPORT_CHAT_PAGE_SIZE = 50;

    /** 해결 처리 알림 (신고한 회원에게) */
    private static final String RESOLVED_MESSAGE = "신고하신 내용을 확인했습니다. 조치를 완료했어요.";

    @Autowired
    private ReportMapper reportMapper;

    /** 신고한 피드 글 / 댓글이 신고당한 회원의 것인지 확인 */
    @Autowired
    private FeedMapper feedMapper;

    @Autowired
    private UserMapper userMapper;

    /** 채팅 신고의 채팅방 확인 / 관리자 대화 기록 열람 */
    @Autowired
    private MatchMapper matchMapper;

    @Autowired
    private ChatMessageMapper chatMessageMapper;

    @Autowired
    private UserService userService;

     /** 신고와 함께 차단 처리 */
    @Autowired
    private BlockService blockService;

    /** 처리 결과 알림 */
    @Autowired
    private NotificationService notificationService;


    
    @Autowired
    private FeedMapper feedMapper;

    @Override
    @Transactional
    public void createReport(int reporterId, ReportRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("신고 내용을 입력해 주세요.");
        }

        // 피드 글 신고(reportType 2)는 회원 신고와 검증이 달라 따로 처리한다
        if (request.getReportType() == 2) {
            createFeedReport(reporterId, request);
            return;
        }

        int targetUserId = request.getTargetUserId();

        if (targetUserId == reporterId) {
            throw new IllegalArgumentException("자기 자신은 신고할 수 없습니다.");
        }

    /** 채팅 신고 : 참여자 확인 / 상대 찾기 */
    @Autowired
    private MatchService matchService;

    /** 정지와 함께 관리자 삭제한 피드 사진 정리 */
    @Autowired
    private FileStorageService fileStorageService;


    /* ================================================================
       신고하기 (주소가 곧 신고 종류, 신고당한 회원은 서버가 대상에서 찾는다)
       ================================================================ */

    @Override
    @Transactional
    public void reportUser(int reporterId, int targetUserId, ReportRequest request) {


        if (userService.getUser(targetUserId) == null) {
            throw new IllegalArgumentException("신고할 회원을 찾을 수 없습니다.");
        }

        saveReport(reporterId, targetUserId, TARGET_USER, null, request, null, null);
    }

    @Override
    @Transactional
    public void reportChat(int reporterId, int matchId, ReportRequest request) {

        // 참여 중이거나 상대가 먼저 나간 채팅방만 (아니면 MatchNotFoundException / MatchAlreadyCancelledException)
        matchService.checkReadableParticipant(matchId, reporterId);

        int partnerId = matchMapper.selectPartnerId(matchId, reporterId);

        // 채팅방 id를 target_content_id에 남긴다 (관리자가 신고 화면에서 대화 기록을 열어 본다)
        // 채팅방마다 한 번 신고할 수 있다
        saveReport(reporterId, partnerId, TARGET_MESSAGE, matchId, request, "매칭 #" + matchId + "에서 신고", null);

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
        if (feed.isAdminDeleted()) {
            throw new IllegalArgumentException("이미 관리자가 삭제한 글입니다.");
        }

        // 작성자가 글을 지우면 행이 사라지므로 신고 당시의 제목 + 내용을 남겨 둔다
        String snapshot = feed.getTitle()
                + (feed.getContent() == null || feed.getContent().isEmpty() ? "" : "\n" + feed.getContent());

        saveReport(reporterId, feed.getUserId(), TARGET_FEED, feedId, request, null, snapshot);
    }

    @Override
    @Transactional
    public void reportComment(int reporterId, int commentId, ReportRequest request) {

        CommentResponse comment = feedMapper.selectComment(commentId);

        if (comment == null || comment.isDeleted()) {
            throw new IllegalArgumentException("신고할 댓글을 찾을 수 없습니다.");
        }

        // 댓글이 나중에 수정 / 삭제돼도 관리자가 신고 당시 내용을 볼 수 있게 남겨 둔다
        saveReport(reporterId, comment.getUserId(), TARGET_COMMENT, commentId, request, null, comment.getContent());
    }


    /**
     * 신고 저장 (네 경로 공통)
     *
     * 중복 기준 : 신고한 사람 + 신고당한 회원 + 종류 + 대상 id
     *            (회원은 회원당 한 번, 채팅은 채팅방마다, 피드 글 / 댓글은 글 / 댓글마다 한 번)
     * @param contentId 채팅방 / 피드 글 / 댓글 id (회원 신고는 null)
     * @param note      신고 내용 앞에 붙일 설명 (없으면 null)
     * @param snapshot  신고 당시 글 / 댓글 원본 (원본이 지워져도 관리자가 본다, 없으면 null)
     */
    private void saveReport(int reporterId, int targetUserId, String targetType, Integer contentId,
                            ReportRequest request, String note, String snapshot) {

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

        // 동시에 두 번 눌러 countDuplicate를 같이 통과한 경우 UK_REPORTS에 걸린다
        try {
            reportMapper.insertReport(reporterId, targetUserId, targetType, contentId,
                    request.getReason(), detail.isEmpty() ? null : detail, truncate(snapshot, MAX_SNAPSHOT_LENGTH));
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException(duplicateMessage(targetType));
        }

        log.info("신고 등록 - reporterId: " + reporterId + ", targetUserId: " + targetUserId
                + ", type: " + targetType + (contentId == null ? "" : " #" + contentId)
                + ", reason: " + request.getReason());
    }

     /** 피드 글 신고: target_id는 글쓴이 회원 ID(관리자 목록·처리가 회원으로 본다), 
      * 글 번호는 reason_detail 앞머리에 남기고, 신고한 글은 신고한 사람의 피드에서도 숨긴다 */
    private void createFeedReport(int reporterId, ReportRequest request) {

        Integer feedId = request.getFeedId();

        if (feedId == null || feedId <= 0) {
            throw new IllegalArgumentException("신고할 글을 찾을 수 없습니다.");
        }

        if (ReportReason.of(request.getReason()) == null) {
            throw new IllegalArgumentException("신고 사유를 골라 주세요.");
        }

        FeedResponse feed = feedMapper.selectFeed(reporterId, feedId);

        if (feed == null) {
            throw new IllegalArgumentException("신고할 글을 찾을 수 없습니다.");
        }

        if (feed.getUserId() == reporterId) {
            throw new IllegalArgumentException("내 글은 신고할 수 없습니다.");
        }

        if (reportMapper.countFeedReport(reporterId, feedId) > 0) {
            throw new IllegalArgumentException("이미 신고한 글입니다.");
        }

            String detail = (request.getDetail() == null) ? "" : request.getDetail().trim();

        if (detail.length() > MAX_DETAIL_LENGTH) {
            throw new IllegalArgumentException("신고 내용은 " + MAX_DETAIL_LENGTH + "자까지 쓸 수 있습니다.");
        }

        // mingle_reports에는 글 번호 컬럼이 없어서, 어느 글인지를 내용 앞에 남겨 둔다 (중복 신고 확인에도 쓴다)
        detail = "피드 #" + feedId + "에서 신고" + (detail.isEmpty() ? "" : " · " + detail);

        if (detail.length() > MAX_DETAIL_LENGTH) {
            detail = detail.substring(0, MAX_DETAIL_LENGTH);
        }

        // target_id는 글쓴이 (관리자 목록·처리가 target_id를 회원으로 본다)
        reportMapper.insertFeedReport(
                reporterId,
                feed.getUserId(),
                request.getReason(),
                detail,
                cut(feed.getTitle(), SNAPSHOT_TITLE_LENGTH),
                cut(feed.getContent(), SNAPSHOT_CONTENT_LENGTH));

        // 신고한 글은 신고한 사람의 피드에서도 숨긴다 (1단계에서 만든 관심없음과 같은 저장소)
        feedMapper.insertFeedHidden(reporterId, feedId);

        log.info("피드 신고 등록 - reporterId: " + reporterId + ", feedId: " + feedId
                + ", reason: " + request.getReason());
    }

    private String cut(String text, int max) {

        if (text == null) {
            return null;
        }
        return (text.length() <= max) ? text : text.substring(0, max);
    private String truncate(String text, int maxLength) {
        return (text == null || text.length() <= maxLength) ? text : text.substring(0, maxLength);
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

        // 피드 글 / 댓글 신고로 정ㅇ지하면 그 글 / 댓글도 피드에서 정지할 때처럼 "관리자에 의해 삭제"로 바꾼다
        boolean banForContent = report.isPending() && "RESOLVED".equals(request.getStatus())
                && request.isBanTarget() && isContentReport(report);

        // 처음 처리할 때만 누적 경고/정지 이력을 갱신한다.
        if (report.isPending() && "RESOLVED".equals(request.getStatus())) {

            applyModeration(report.getTargetUserId(), request.isBanTarget(), banDays, report.getReasonName());

            if (banForContent) {
                hideContent(report.getTargetType(), report.getTargetContentId(), report.getTargetUserId());
            }
        }

        reportMapper.updateReportStatus(reportId, request.getStatus());

        // 처음 처리될 때만 알린다 (다시 처리할 때마다 알림이 가지 않게)
        if ("PENDING".equals(report.getStatus())) {

            String message = "RESOLVED".equals(request.getStatus())
                    ? RESOLVED_MESSAGE        // 피드 글 / 댓글 신고로 정지하면 그 글 / 댓글도 피드에서 정지할 때처럼 "관리자에 의해 삭제"로 바꾼다

                    : "신고하신 내용을 확인했지만, 별도 조치는 없었어요.";

            notificationService.notifySystem(report.getReporterId(), message, null);
        }

        // 같은 글 / 댓글에 들어온 다른 대기 중 신고도 이미 조치가 끝났으므로 함께 해결 처리한다
        if (banForContent) {
            resolveContentReports(report.getTargetType(), report.getTargetContentId());
        }

        log.info("신고 처리 - reportId: " + reportId + ", status: " + request.getStatus()
                + ", banTarget: " + request.isBanTarget()
                + (request.isBanTarget() ? ", banDays: " + (banDays == null ? "영구" : banDays) : ""));
    }

    @Override
    @Transactional(readOnly = true)
    public ReportChatResponse getReportChat(int adminId, int reportId, int before) {

        ReportResponse report = reportMapper.selectReport(reportId);

        if (report == null || !"MESSAGE".equals(report.getTargetType()) || report.getTargetMatchId() == null) {
            throw new IllegalArgumentException("채팅 기록을 볼 수 있는 신고가 아닙니다.");
        }

        int matchId = report.getTargetMatchId();

        // 한 개 더 받아 보고 넘치면 이전 메시지가 더 있는 것 (오래된 순이라 맨 앞이 남는 한 개)
        List<ChatMessageResponse> messages = chatMessageMapper.selectMessages(
                matchId, Math.max(before, 0), REPORT_CHAT_PAGE_SIZE + 1);

        boolean hasMore = messages.size() > REPORT_CHAT_PAGE_SIZE;

        if (hasMore) {
            messages.remove(0);
        }

        // 남의 대화를 보는 기능이라 누가 언제 어떤 신고의 채팅을 열었는지 남긴다
        log.info("관리자 채팅 기록 열람 - adminId: " + adminId + ", reportId: " + reportId
                + ", matchId: " + matchId + ", before: " + before + ", " + messages.size() + "건");

        return new ReportChatResponse(messages, hasMore);
    }

    @Override
    @Transactional
    public void banForContent(int userId, Integer banDays, String banReason, String contentType, int contentId) {

        if (!"FEED".equals(contentType) && !"COMMENT".equals(contentType)) {
            throw new IllegalArgumentException("정지할 게시물 또는 댓글을 확인해 주세요.");
        }

        applyModeration(userId, true, banDays, banReason);
        resolveContentReports(contentType, contentId);

        log.info("피드 제재 - userId: " + userId + ", " + contentType + " #" + contentId
                + ", banDays: " + (banDays == null ? "영구" : banDays));
    }

    /**
     * 누적 경고 / 정지 이력을 갱신하고, ban이면 정지한다
     * 기간이 있으면 만료 후 풀리고, 누적 50일 도달 또는 영구 선택(banDays null)은 만료일 없이 정지한다.
     */
    private void applyModeration(int userId, boolean ban, Integer banDays, String banReason) {

        ReportModerationHistory history = userMapper.selectReportModerationHistoryForUpdate(userId);

        if (history == null) {
            throw new IllegalArgumentException("신고 대상 회원을 찾을 수 없습니다.");
        }

        int addedSuspensionDays = ban && banDays != null ? banDays : 0;
        boolean thresholdReached = ban
                && (banDays == null
                || history.getSuspensionDays() + banDays >= PERMANENT_BAN_THRESHOLD_DAYS);

        userMapper.incrementReportModerationHistory(userId, addedSuspensionDays, ban ? 1 : 0);

        if (ban && userMapper.banUser(userId, thresholdReached ? null : banDays, banReason) == 0) {
            throw new IllegalArgumentException("정지할 수 없는 회원입니다.");
        }
    }

    private boolean isContentReport(ReportResponse report) {
        return ("FEED".equals(report.getTargetType()) || "COMMENT".equals(report.getTargetType()))
                && report.getTargetContentId() != null;
    }

    /**
     * 신고된 글 / 댓글을 "관리자에 의해 삭제"로 바꾼다
     * 이미 지워졌거나 관리자 삭제된 글 / 댓글이면 그냥 넘어간다 (정지는 그대로 진행)
     */
    private void hideContent(String type, int contentId, int userId) {

        if ("COMMENT".equals(type)) {
            feedMapper.markCommentAdminDeleted(contentId, userId);
            return;
        }

        FeedResponse feed = feedMapper.selectFeed(userId, contentId);

        if (feed != null && feedMapper.markFeedAdminDeleted(contentId, userId) > 0) {
            TransactionUtils.afterCommit(() -> fileStorageService.delete(feed.getImageUrl()));
        }
    }

    /** 같은 글 / 댓글에 들어온 대기 중 신고를 모두 해결 처리하고 신고한 회원들에게 알린다 */
    private void resolveContentReports(String type, int contentId) {

        List<Integer> reporterIds = reportMapper.selectPendingReporterIdsByContent(type, contentId);

        if (reporterIds.isEmpty()) {
            return;
        }

        reportMapper.resolvePendingReportsByContent(type, contentId);

        reporterIds.forEach(reporterId -> notificationService.notifySystem(reporterId, RESOLVED_MESSAGE, null));

        log.info("같은 " + type + " #" + contentId + " 대기 신고 " + reporterIds.size() + "건 함께 해결 처리");
    }

    @Override
    @Transactional
    public int resetExpiredModerationHistory() {
        return userMapper.resetExpiredReportModerationHistory();
    }
}
