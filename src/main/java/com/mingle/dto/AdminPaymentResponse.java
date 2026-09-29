package com.mingle.dto;

import java.util.Date;

import lombok.Data;

/**
 * 관리자 결제 내역 한 줄 (AdminPaymentsResponse.payments)
 */
@Data
public class AdminPaymentResponse {

    private int paymentId;

    private int userId;
    private String email;
    private String nickname;

    /** 결제 시점의 상품명 (업그레이드 / 보상 지급 문구 포함) */
    private String productName;

    /** GOLD / PLATINUM */
    private String tier;

    private long amount;

    /** 카카오페이 결제(PortOne)인지, 0원 보상 지급인지 */
    private boolean reward;

    private Date paidAt;

    /** 이 결제로 생긴 구독 기간 (없으면 null) */
    private Date startDate;
    private Date endDate;

    /** ACTIVE(이용 중) / CANCELLED(해지 예약) / EXPIRED(만료), 구독이 없으면 null */
    private String subscriptionStatus;
}
