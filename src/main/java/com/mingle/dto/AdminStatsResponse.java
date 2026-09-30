package com.mingle.dto;

import java.util.List;

import lombok.Data;

/**
 * 관리자 대시보드 (GET /api/admin/stats?days=)
 * 회원 수는 관리자 계정을 뺀 값
 */
@Data
public class AdminStatsResponse {

    private int days;

    /* 숫자 카드 */
    private int todaySignups;
    private int yesterdaySignups;
    private int todayMatches;
    private int yesterdayMatches;

    private long monthRevenue;       // 이번 달 결제 합계 (0원 보상 지급 제외)
    private int monthPaymentCount;

    private int onlineCount;         // 지금 접속 중 (관리자 포함)
    private int activeUserCount;     // ACTIVE 회원

    private int pendingReports;
    private int pendingTickets;

    /* 차트 (오래된 날부터 days개) */
    private List<DailyCount> signups;
    private List<DailyCount> matches;

    /** ACTIVE 회원의 지금 구독 등급 분포 */
    private List<TierCount> tiers;

    /** 이번 달 결제 등급별 건수 / 합계 */
    private List<TierCount> monthPayments;
}
