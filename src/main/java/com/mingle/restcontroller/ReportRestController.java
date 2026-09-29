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
 *   POST /api/reports                      신고하기 (채팅 나가기 옆 / 스와이프 프로필 오른쪽 위) → 201
 * 관리자 (security-context.xml의 /api/admin/** 는 ROLE_ADMIN만)
 *   GET  /api/admin/reports?status=&page=  신고 목록 (대기 중 먼저)
 *   PUT  /api/admin/reports/{reportId}     처리 (status, banTarget) → 204 (신고한 회원에게 알림)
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

    @PostMapping("/api/reports")
    public ResponseEntity<Void> createReport(
            @RequestBody ReportRequest request,
            @LoginUserId int userId) {

        reportService.createReport(userId, request);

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
}
