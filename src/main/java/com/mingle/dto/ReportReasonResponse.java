package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 신고 사유 선택지 { code, name } (GET /api/reports/reasons)
 */
@Data
@AllArgsConstructor
public class ReportReasonResponse {

    private String code;    // type.ReportReason
    private String name;    // 화면 표시 이름
}
