package com.mingle.restcontroller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.PageResponse;
import com.mingle.dto.ReportChatResponse;
import com.mingle.dto.ReportProcessRequest;
import com.mingle.dto.ReportReasonResponse;
import com.mingle.dto.ReportRequest;
import com.mingle.dto.ReportResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.ReportService;
import com.mingle.type.ReportReason;

/**
 * 회원 신고
 *
 * 회원
 *   GET  /api/reports/reasons              신고 사유 선택지
 *   POST /api/users/{userId}/reports       회원 신고 (스와이프 카드) → 201
 *   POST /api/chats/{matchId}/reports      채팅 신고 (상대를 함께 차단) → 201
 *   POST /api/feeds/{feedId}/reports       피드 글 신고 → 201
 *   POST /api/comments/{commentId}/reports 댓글 신고 → 201
 * 관리자 (security-context.xml의 /api/admin/** 는 ROLE_ADMIN만)
 *   GET  /api/admin/reports?status=&page=  신고 목록 (대기 중 먼저)
 *   PUT  /api/admin/reports/{reportId}     처리 (status, banTarget) → 204 (신고한 회원에게 알림)
 *   GET  /api/admin/reports/{reportId}/messages?before=  채팅 신고의 대화 기록 (50개씩, 열람 로그 남김)
 *
 * 잘못된 입력이면 400 { message } (controller.advice.RestExceptionHandler)
 */
@RestController
public class ReportRestController {

    @Autowired
    private ReportService reportService;


    /* ================= 회원 ================= */

    @GetMapping("/api/reports/reasons")
    public ResponseEntity<List<ReportReasonResponse>> getReasons() {

        List<ReportReasonResponse> reasons = new ArrayList<>();

        for (ReportReason reason : ReportReason.values()) {
            reasons.add(new ReportReasonResponse(reason.name(), reason.getDisplayName()));
        }

        return ResponseEntity.ok(reasons);
    }

    /*
       신고하기 : 주소가 곧 신고 종류이고, 신고당한 회원은 서버가 대상에서 찾는다
       본문 { reason, detail } → 201
    */

    // 스와이프 카드에서 회원 신고 (USER)
    @PostMapping("/api/users/{targetUserId:\\d+}/reports")
    public ResponseEntity<Void> reportUser(
            @PathVariable int targetUserId,
            @RequestBody ReportRequest request,
            @LoginUserId int userId) {

        reportService.reportUser(userId, targetUserId, request);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // 채팅방에서 상대 신고 (MESSAGE, 신고와 함께 차단)
    @PostMapping("/api/chats/{matchId:\\d+}/reports")
    public ResponseEntity<Void> reportChat(
            @PathVariable int matchId,
            @RequestBody ReportRequest request,
            @LoginUserId int userId) {

        reportService.reportChat(userId, matchId, request);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // 피드 글 신고 (FEED)
    @PostMapping("/api/feeds/{feedId:\\d+}/reports")
    public ResponseEntity<Void> reportFeed(
            @PathVariable int feedId,
            @RequestBody ReportRequest request,
            @LoginUserId int userId) {

        reportService.reportFeed(userId, feedId, request);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // 댓글 신고 (COMMENT)
    @PostMapping("/api/comments/{commentId:\\d+}/reports")
    public ResponseEntity<Void> reportComment(
            @PathVariable int commentId,
            @RequestBody ReportRequest request,
            @LoginUserId int userId) {

        reportService.reportComment(userId, commentId, request);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }


    /* ================= 관리자 ================= */

    // status: PENDING / RESOLVED / REJECTED, severity: LEVEL_1 / LEVEL_2 / LEVEL_3 / MANUAL
    @GetMapping("/api/admin/reports")
    public ResponseEntity<PageResponse<ReportResponse>> getReports(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String severity,
            @RequestParam(defaultValue = "1") int page) {

        return ResponseEntity.ok(reportService.getReports(status, severity, page));
    }

    @PutMapping("/api/admin/reports/{reportId:\\d+}")
    public ResponseEntity<Void> processReport(
            @PathVariable int reportId,
            @RequestBody ReportProcessRequest request) {

        reportService.processReport(reportId, request);

        return ResponseEntity.noContent().build();
    }

    // 채팅 신고의 대화 기록 (읽기 전용, before = 이미 받은 것 중 가장 오래된 메시지 id, 0이면 최근부터)
    @GetMapping("/api/admin/reports/{reportId:\\d+}/messages")
    public ResponseEntity<ReportChatResponse> getReportChat(
            @PathVariable int reportId,
            @RequestParam(defaultValue = "0") int before,
            @LoginUserId int adminId) {

        return ResponseEntity.ok(reportService.getReportChat(adminId, reportId, before));
    }
}
