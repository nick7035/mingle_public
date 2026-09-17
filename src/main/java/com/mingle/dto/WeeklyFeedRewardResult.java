package com.mingle.dto;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * 주간 피드 보상 실행 결과 (관리자 수동 실행 응답 / 로그용)
 */
@Data
public class WeeklyFeedRewardResult {

    private Date weekStart;                                   // 집계 시작 (이 시각부터 7일)
    private int minLikes;                                     // 최소 좋아요 수
    private List<WeeklyFeedWinner> winners = new ArrayList<>(); // 1등들 (동점이면 여러 명)

    private List<Integer> rewardedUserIds = new ArrayList<>();  // 이번에 지급
    private List<Integer> alreadyRewardedUserIds = new ArrayList<>(); // 이미 받아서 건너뜀
    private List<Integer> failedUserIds = new ArrayList<>();    // 오류 (로그 확인)
}
