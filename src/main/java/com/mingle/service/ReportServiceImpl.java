package com.mingle.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.PageResponse;
import com.mingle.dto.ReportModerationHistory;
import com.mingle.dto.ReportProcessRequest;
import com.mingle.dto.ReportRequest;
import com.mingle.dto.ReportResponse;
import com.mingle.mapper.ReportMapper;
import com.mingle.mapper.UserMapper;
import com.mingle.type.ReportReason;
import com.mingle.type.ReportSeverity;

import com.mingle.dto.FeedResponse;
import com.mingle.mapper.FeedMapper;

import lombok.extern.log4j.Log4j;

@Log4j
@Service
public class ReportServiceImpl implements ReportService {

    /** mingle_reports.reason_detail VARCHAR2(500 CHAR) */
    private static final int MAX_DETAIL_LENGTH = 500;

    /** 관리자 목록 한 페이지 */
    private static final int ADMIN_PAGE_SIZE = 20;

    /** mingle_reports.title VARCHAR2(100), content VARCHAR2(1000)은 바이트 기준이라 한글이 3바이트여도 넘지 않게 자른다 */
    private static final int SNAPSHOT_TITLE_LENGTH = 30;
    private static final int SNAPSHOT_CONTENT_LENGTH = 300;

    /** 누적 정지 기간이 이 값 이상이면 영구 정지한다. */
    private static final int PERMANENT_BAN_THRESHOLD_DAYS = 50;

    @Autowired
    private ReportMapper reportMapper;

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

        if (userService.getUser(targetUserId) == null) {
            throw new IllegalArgumentException("신고할 회원을 찾을 수 없습니다.");
        }

        if (ReportReason.of(request.getReason()) == null) {
            throw new IllegalArgumentException("신고 사유를 골라 주세요.");
        }

        if (reportMapper.countByReporterAndTarget(reporterId, targetUserId) > 0) {
            throw new IllegalArgumentException("이미 신고한 회원입니다.");
        }

        String detail = (request.getDetail() == null) ? "" : request.getDetail().trim();

        if (detail.length() > MAX_DETAIL_LENGTH) {
            throw new IllegalArgumentException("신고 내용은 " + MAX_DETAIL_LENGTH + "자까지 쓸 수 있습니다.");
        }

        // mingle_reports에는 match_id 컬럼이 없어서, 채팅에서 신고한 경우 어느 매칭인지를 내용 앞에 남겨 둔다
        if (request.getMatchId() != null) {

            detail = "매칭 #" + request.getMatchId() + "에서 신고" + (detail.isEmpty() ? "" : " · " + detail);

            if (detail.length() > MAX_DETAIL_LENGTH) {
                detail = detail.substring(0, MAX_DETAIL_LENGTH);
            }
        }
        int type = request.getReportType();
        System.out.println("신고 타입 : "+type);
        String typeString="USER";
        switch(type){
            case 0:
                typeString="USER";
                break;
            case 1:
                typeString="MESSAGE";
                break;
            case 2:
                typeString = "FEED";
                break;
            case 3:
                typeString = "COMMENT";
                break;
            default:
                typeString="USER";
                break;
        }

        reportMapper.insertReport(reporterId, targetUserId,typeString ,request.getReason(), detail.isEmpty() ? null : detail);

        // 채팅방에서 신고한 경우(matchId 있음)에는 신고와 동시에 차단
        if (request.getMatchId() != null) {
            blockService.blockUser(reporterId, targetUserId);
        }

        log.info("회원 신고 등록 - reporterId: " + reporterId + ", targetUserId: " + targetUserId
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
