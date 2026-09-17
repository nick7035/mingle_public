package com.mingle.service;

import com.mingle.dto.BoostStatusResponse;

/**
 * 부스트 (Tinder의 Boost)
 *
 * 30분 동안 다른 회원의 추천 카드 앞쪽에 보인다.
 * 골드 이상, 최근 30일 동안 1회 (SubscriptionTier.boostLimit)
 */
public interface BoostService {

    /** 내 부스트 상태 */
    BoostStatusResponse getStatus(int userId);

    /**
     * 부스트 시작
     * - 무료 회원 : SubscriptionRequiredException (403)
     * - 이미 부스트 중 / 남은 횟수 없음 : IllegalStateException (409)
     *
     * @return 시작한 뒤의 상태
     */
    BoostStatusResponse startBoost(int userId);
}
