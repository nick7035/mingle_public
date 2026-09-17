package com.mingle.schedule;

import java.util.Date;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.mingle.dto.WeeklyFeedRewardResult;
import com.mingle.dto.WeeklyFeedWinner;
import com.mingle.service.FeedRewardService;

import lombok.extern.log4j.Log4j;

/**
 * 주간 피드 인기 보상 (매주 월요일 00시)
 *
 * 1등마다 따로 트랜잭션을 연다 (FeedRewardService.rewardWinner).
 * 한 명이 실패해도 다른 1등은 받는다.
 * 서버가 월요일 00시에 꺼져 있었으면 관리자가 수동으로 실행한다. (AdminRewardRestController)
 */
@Component
@Log4j
public class WeeklyFeedRewardTask {

    @Autowired
    private FeedRewardService feedRewardService;


    /** 매주 월요일 00시 - 지난주 1등 */
    @Scheduled(cron = "0 0 0 * * MON")
    public void rewardWeeklyFeedWinners() {

        run(feedRewardService.getLastWeekStart());
    }


    /**
     * weekStart부터 7일 동안의 1등에게 보상 (스케줄 / 수동 실행 공용)
     * 이미 받은 회원은 건너뛰므로 여러 번 실행해도 두 번 주지 않는다.
     */
    public WeeklyFeedRewardResult run(Date weekStart) {

        WeeklyFeedRewardResult result = new WeeklyFeedRewardResult();
        result.setWeekStart(weekStart);
        result.setMinLikes(FeedRewardService.MIN_LIKES);
        result.setWinners(feedRewardService.getWeeklyWinners(weekStart));

        if (result.getWinners().isEmpty()) {
            log.info("주간 피드 보상 - 대상 없음 (좋아요 " + FeedRewardService.MIN_LIKES + "개 이상인 1등 없음), weekStart: " + weekStart);
            return result;
        }

        for (WeeklyFeedWinner winner : result.getWinners()) {

            try {
                feedRewardService.rewardWinner(weekStart, winner);
                result.getRewardedUserIds().add(winner.getUserId());

            } catch (DuplicateKeyException e) {
                log.warn("주간 피드 보상 - 이미 지급됨, userId: " + winner.getUserId());
                result.getAlreadyRewardedUserIds().add(winner.getUserId());

            } catch (RuntimeException e) {
                log.error("주간 피드 보상 실패 - userId: " + winner.getUserId(), e);
                result.getFailedUserIds().add(winner.getUserId());
            }
        }

        log.info("주간 피드 보상 완료 - 지급 " + result.getRewardedUserIds().size()
                + "명 / 1등 " + result.getWinners().size() + "명, weekStart: " + weekStart);

        return result;
    }
}
