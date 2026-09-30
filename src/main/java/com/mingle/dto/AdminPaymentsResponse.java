package com.mingle.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * 관리자 결제 내역 (GET /api/admin/payments?period=&keyword=&page=)
 * 금액 / 건수는 0원 보상 지급을 뺀 실제 결제 기준 (보상 지급은 rewardCount와 표에만)
 */
@Data
public class AdminPaymentsResponse {

    /** THIS_MONTH / LAST_MONTH / LAST_30_DAYS / ALL */
    private String period;

    /** 기간 [from, to) (ALL이면 from은 null) */
    private Date from;
    private Date to;

    private long revenue;

    /** 바로 앞 같은 길이 기간의 매출 (ALL이면 null) */
    private Long previousRevenue;

    private int paymentCount;
    private int rewardCount;

    /** 결제한 회원 수 / 그중 두 번 이상 결제한 회원 수 */
    private int payerCount;
    private int repeatPayerCount;

    private long averageAmount;

    /** 차트 (ALL이면 월별 date = yyyy-MM, 아니면 일별 yyyy-MM-dd) */
    private boolean monthly;
    private List<DailyAmount> chart;

    /** 등급별 건수 / 금액 */
    private List<TierCount> tiers;

    /** 결제 표 (최신순) */
    private PageResponse<AdminPaymentResponse> payments;
}
