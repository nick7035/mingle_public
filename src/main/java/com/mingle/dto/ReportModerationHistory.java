package com.mingle.dto;

import lombok.Data;

/** 신고 대상 회원의 누적 제재 통계 */
@Data
public class ReportModerationHistory {

    private int warningCount;
    private int suspensionDays;
}