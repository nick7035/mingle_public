package com.mingle.dto;

import lombok.Data;

/**
 * 주간 피드 인기 1등 (같은 수면 여러 명)
 */
@Data
public class WeeklyFeedWinner {

    private int userId;
    private int likeCount;   // 지난주에 받은 좋아요 수 (본인 좋아요 제외)
}
