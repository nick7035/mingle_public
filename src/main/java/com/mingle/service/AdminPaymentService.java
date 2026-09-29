package com.mingle.service;

import java.util.Arrays;
import java.util.List;

import com.mingle.dto.AdminPaymentsResponse;

/**
 * 관리자 결제 내역 (관리자 홈 "이번 달 구독 매출" 카드 → /admin/payments)
 */
public interface AdminPaymentService {

    String THIS_MONTH = "THIS_MONTH";
    String LAST_MONTH = "LAST_MONTH";
    String LAST_30_DAYS = "LAST_30_DAYS";
    String ALL = "ALL";

    List<String> PERIODS = Arrays.asList(THIS_MONTH, LAST_MONTH, LAST_30_DAYS, ALL);

    /** 결제 표 한 페이지 행 수 */
    int PAGE_SIZE = 30;

    /**
     * 기간 / 검색어에 맞는 매출 요약 + 차트 + 등급별 + 결제 표 한 페이지
     * 모르는 period면 IllegalArgumentException (400)
     */
    AdminPaymentsResponse getPayments(String period, String keyword, int page);
}
