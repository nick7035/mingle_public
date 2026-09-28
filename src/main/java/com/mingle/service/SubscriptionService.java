package com.mingle.service;

import java.util.Date;
import java.util.List;

import com.mingle.dto.PaymentHistoryResponse;
import com.mingle.dto.PaymentRequest;
import com.mingle.dto.ProductResponse;
import com.mingle.dto.SubscriptionResponse;
import com.mingle.type.SubscriptionTier;

/**
 * 구독 (상품 / 결제 / 등급)
 *
 * 결제는 PortOne(카카오페이). 화면이 결제창으로 결제한 뒤, 서버가 PortOne에 결제 금액을 확인하고
 * 결제 내역과 구독을 함께 만든다.
 * 등급은 따로 저장하지 않고, 기간이 유효한 구독의 상품 등급으로 계산한다.
 *
 * 살 수 있는 규칙
 * - 구독이 없으면        : 아무 상품이나 정가로 구매
 * - 같은 등급은          : 이용이 끝난 뒤에만 구매 (여러 개를 이어 사지 않는다)
 * - 상위 등급으로 올리면 : 이용 중인 상품과 같은 기간만 (골드 1개월 → 플래티넘 1개월),
 *                         기존 상품의 남은 금액을 새 상품 정가에서 빼고 새 기간을 시작한다
 * - 하위 등급은         : 이용이 끝난 뒤에만 구매
 */
public interface SubscriptionService {

    /** 구독이 없을 때의 기본 등급 */
    String BASIC_TIER = "BASIC";

    /** 판매 중인 상품 목록 (회원 상태에 따라 buyable / payAmount가 채워진다) */
    List<ProductResponse> getProducts(int userId);

    /** 지금 내 구독 (없으면 BASIC) */
    SubscriptionResponse getMySubscription(int userId);

    /** 지금 내 등급 (BASIC / GOLD / PLATINUM) */
    String getCurrentTier(int userId);

    /** 지금 내 등급과 혜택 (기능 제한을 확인할 때는 이것을 쓴다) */
    SubscriptionTier getTier(int userId);

    /**
     * 결제 (결제 내역 + 구독을 한 트랜잭션으로 만든다)
     * 살 수 없는 상품이면 IllegalArgumentException
     *
     * @return 결제 후의 내 구독
     */
    SubscriptionResponse pay(int userId, PaymentRequest request);

    /**
     * 보상 구독 지급 (0원 결제 내역 + 구독)
     * 이용 중인 구독이 있으면 그 구독이 모두 끝난 뒤부터 이어 붙인다.
     * (플래티넘 이용 중에 골드를 받아도 플래티넘 기간이 줄지 않는다)
     * 상품이 없으면 IllegalStateException
     *
     * @return 지급한 구독의 종료일
     */
    Date grantBonusSubscription(int userId, String productName);

    /** 내 결제 / 구독 내역 (최근 순) */
    List<PaymentHistoryResponse> getPaymentHistory(int userId);
}
