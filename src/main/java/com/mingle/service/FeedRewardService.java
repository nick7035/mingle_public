package com.mingle.service;

import java.util.Date;
import java.util.List;

import com.mingle.dto.WeeklyFeedWinner;

/**
 * 주간 피드 인기 보상
 *
 * 매주 월요일 00시에 지난주(월 00시 ~ 월 00시) 피드 좋아요를 가장 많이 받은 회원에게
 * 골드 7일권을 준다. (WeeklyFeedRewardTask)
 * - 동점이면 모두 준다
 * - 좋아요가 MIN_LIKES개보다 적으면 아무도 주지 않는다
 * - 같은 주에 같은 회원에게 두 번 주지 않는다 (mingle_weekly_rewards PK)
 */
public interface FeedRewardService {

    /** 보상을 받을 수 있는 최소 좋아요 수 */
    int MIN_LIKES = 10;

    /** 보상 상품 이름 (mingle_products에 is_active = 0으로 넣어 둔 숨김 상품) */
    String REWARD_PRODUCT_NAME = "주간 인기 보상 골드 7일";

    /** 지난주 시작 시각 (지금 기준 지난주 월요일 00:00) */
    Date getLastWeekStart();

    /** 이번 주 시작 시각 (이번 주 월요일 00:00, 수동 실행으로 테스트할 때 쓴다) */
    Date getThisWeekStart();

    /** weekStart부터 7일 동안의 1등들 */
    List<WeeklyFeedWinner> getWeeklyWinners(Date weekStart);

    /**
     * 한 명에게 보상 지급 (기록 + 골드 구독 + 알림을 한 트랜잭션으로)
     * 이미 받았으면 DuplicateKeyException
     */
    void rewardWinner(Date weekStart, WeeklyFeedWinner winner);
}
