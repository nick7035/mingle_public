package com.mingle.type;

/**
 * 구독 등급과 혜택
 *
 * 등급은 따로 저장하지 않고 기간이 남은 구독의 상품 등급으로 계산한다.
 * (SubscriptionService.getCurrentTier, 구독이 없으면 BASIC)
 */
public enum SubscriptionTier {

    /** 무료 회원 */
    BASIC(1),

    /** 골드 */
    GOLD(3),

    /** 플래티넘 (슈퍼 좋아요 무제한) */
    PLATINUM(-1);

    /** 하루 제한이 없다는 뜻 */
    public static final int UNLIMITED = -1;

    private final int dailySuperLikeLimit;

    SubscriptionTier(int dailySuperLikeLimit) {
        this.dailySuperLikeLimit = dailySuperLikeLimit;
    }

    /** 하루에 보낼 수 있는 슈퍼 좋아요 수 (UNLIMITED면 제한 없음) */
    public int getDailySuperLikeLimit() {
        return dailySuperLikeLimit;
    }

    public boolean isUnlimitedSuperLike() {
        return dailySuperLikeLimit == UNLIMITED;
    }

    /** 문자열 등급 → enum (모르는 값이면 무료 회원으로 본다) */
    public static SubscriptionTier of(String tier) {

        if (tier == null) {
            return BASIC;
        }

        try {
            return valueOf(tier.trim().toUpperCase());

        } catch (IllegalArgumentException e) {
            return BASIC;
        }
    }
}
