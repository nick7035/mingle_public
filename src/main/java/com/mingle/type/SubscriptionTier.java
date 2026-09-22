package com.mingle.type;

/**
 * 구독 등급과 혜택 (Tinder 기준)
 *
 * 등급은 따로 저장하지 않고 기간이 남은 구독의 상품 등급으로 계산한다.
 * (SubscriptionService.getCurrentTier, 구독이 없으면 BASIC)
 *
 *                     BASIC        GOLD          PLATINUM
 * 채팅                  O            O             O
 * 좋아요              12시간 20개    무제한         무제한
 * 슈퍼 좋아요          7일 1개       7일 5개        7일 5개
 * 받은 좋아요 보기       흐리게        O             O
 * 되돌리기               X            O             O
 * 부스트 (30분)          X          30일 1회       30일 1회
 * 우선 좋아요            X            X             O
 * 매칭 전 메시지         X            X             O   (슈퍼 좋아요에 메모)
 * 보낸 좋아요 7일 보기   X            X             O
 *
 * 개수는 고정된 시각에 초기화되지 않고, 최근 기간 안에 쓴 개수로 센다.
 * (예: 좋아요는 최근 12시간 동안 보낸 수. 가장 오래된 것이 12시간 지나면 1개 충전)
 * 패스(←)는 등급과 상관없이 무제한이다.
 */
public enum SubscriptionTier {

    //        level 이름         좋아요 슈퍼 되돌리기 부스트 받은좋아요 우선  메모  보낸좋아요   (-1 = UNLIMITED)
    BASIC   (0, "무료 회원", 20,  1, false, 0, false, false, false, false),
    GOLD    (1, "골드",      -1,  5, true,  1, true,  false, false, false),
    PLATINUM(2, "플레티넘",  -1,  5, true,  1, true,  true,  true,  true);

    /** 개수 제한이 없다는 뜻 */
    public static final int UNLIMITED = -1;

    /** 좋아요 충전 기간 (시간) */
    public static final int LIKE_WINDOW_HOURS = 12;

    /** 슈퍼 좋아요 충전 기간 (일) */
    public static final int SUPER_LIKE_WINDOW_DAYS = 7;

    /** 부스트 충전 기간 (일) */
    public static final int BOOST_WINDOW_DAYS = 30;

    /** 부스트 한 번의 노출 시간 (분) */
    public static final int BOOST_MINUTES = 30;

    /** 매칭 전 메시지 최대 길이 */
    public static final int LIKE_MESSAGE_MAX_LENGTH = 140;

    private final int level;
    private final String displayName;
    private final int likeLimit;          // LIKE_WINDOW_HOURS 동안
    private final int superLikeLimit;     // SUPER_LIKE_WINDOW_DAYS 동안
    private final boolean rewind;
    private final int boostLimit;         // BOOST_WINDOW_DAYS 동안
    private final boolean seeLikes;
    private final boolean priorityLike;
    private final boolean messageBeforeMatch;
    private final boolean seeSentLikes;

    SubscriptionTier(int level, String displayName, int likeLimit, int superLikeLimit, boolean rewind,
            int boostLimit, boolean seeLikes, boolean priorityLike, boolean messageBeforeMatch, boolean seeSentLikes) {

        this.level = level;
        this.displayName = displayName;
        this.likeLimit = likeLimit;
        this.superLikeLimit = superLikeLimit;
        this.rewind = rewind;
        this.boostLimit = boostLimit;
        this.seeLikes = seeLikes;
        this.priorityLike = priorityLike;
        this.messageBeforeMatch = messageBeforeMatch;
        this.seeSentLikes = seeSentLikes;
    }

    /** 등급 순서 (BASIC 0 < GOLD 1 < PLATINUM 2) */
    public int getLevel() {
        return level;
    }

    /** 화면에 보여 줄 이름 */
    public String getDisplayName() {
        return displayName;
    }

    /** 12시간 동안 보낼 수 있는 좋아요 수 (UNLIMITED면 제한 없음) */
    public int getLikeLimit() {
        return likeLimit;
    }

    /** 7일 동안 보낼 수 있는 슈퍼 좋아요 수 */
    public int getSuperLikeLimit() {
        return superLikeLimit;
    }

    /** 30일 동안 쓸 수 있는 부스트 수 (0이면 사용 불가) */
    public int getBoostLimit() {
        return boostLimit;
    }

    public boolean isUnlimitedLike() {
        return likeLimit == UNLIMITED;
    }

    /** 방금 넘긴 카드 되돌리기 */
    public boolean canRewind() {
        return rewind;
    }

    public boolean canBoost() {
        return boostLimit > 0;
    }

    /** 받은 좋아요를 가리지 않고 보기 */
    public boolean canSeeLikes() {
        return seeLikes;
    }

    /** 내 좋아요가 상대 목록 앞쪽에 (UserMapper.xml의 priorityLike가 PLATINUM으로 판단한다) */
    public boolean hasPriorityLike() {
        return priorityLike;
    }

    /** 슈퍼 좋아요에 메시지 첨부 */
    public boolean canMessageBeforeMatch() {
        return messageBeforeMatch;
    }

    /** 최근 7일 동안 보낸 좋아요 보기 */
    public boolean canSeeSentLikes() {
        return seeSentLikes;
    }

    /** this가 other보다 낮은 등급인지 */
    public boolean isLowerThan(SubscriptionTier other) {
        return this.level < other.level;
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
