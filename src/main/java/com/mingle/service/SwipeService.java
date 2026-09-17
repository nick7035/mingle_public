package com.mingle.service;

import com.mingle.dto.SwipeLimitsResponse;
import com.mingle.dto.SwipeRequest;
import com.mingle.dto.SwipeResult;
import com.mingle.type.SubscriptionTier;

/**
 * 스와이프 (패스 / 좋아요 / 슈퍼 좋아요 / 되돌리기)
 * 등급별 개수와 기능은 SubscriptionTier 참고
 */
public interface SwipeService {

    /**
     * 스와이프 (LIKE / PASS / SUPER_LIKE)
     * - 좋아요 : 최근 12시간 개수 제한 (무료 회원만) → LikeLimitExceededException (429)
     * - 슈퍼 좋아요 : 최근 7일 개수 제한 → SuperLikeLimitExceededException (429)
     * - 메시지 첨부 : 플래티넘 + 슈퍼 좋아요만 → 아니면 SubscriptionRequiredException (403)
     * 결과에 맞는 실시간 알림(매칭 / 좋아요)도 커밋 후 보낸다.
     */
    SwipeResult swipe(int swiperId, SwipeRequest request);

    /**
     * 되돌리기 (골드 이상)
     * 가장 최근에 넘긴 카드(targetId)만 되돌릴 수 있고, 이미 매칭됐으면 되돌릴 수 없다.
     * 스와이프 기록을 지우므로 쓴 좋아요 / 슈퍼 좋아요 개수도 돌아온다.
     */
    void rewind(int userId, int targetId);

    /** 내 등급 혜택과 남은 좋아요 / 슈퍼 좋아요 */
    SwipeLimitsResponse getLimits(int userId);

    /** 지금 내 등급 */
    SubscriptionTier getTier(int userId);
}
