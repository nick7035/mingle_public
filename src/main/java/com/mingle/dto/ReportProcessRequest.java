package com.mingle.dto;

import lombok.Data;

/**
 * 관리자 신고 처리 (PUT /api/admin/reports/{reportId})
 */
@Data
public class ReportProcessRequest {

    private String status;      // RESOLVED / REJECTED
    private boolean banTarget;  // RESOLVED일 때 true면 신고당한 회원을 정지(BANNED)한다
    private Integer banDays;    // 정지 기간 (일, 1 ~ ReportService.MAX_BAN_DAYS). null이면 영구 정지
}
