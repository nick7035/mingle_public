package com.mingle.dto;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 추천 카드 화면에서 쓰는 내 등급 혜택과 남은 개수
 * GET /api/swipes/limits
 */
@Data
public class SwipeLimitsResponse {

    private String tier;                  // BASIC / GOLD / PLATINUM
    private String tierName;              // 무료 회원 / 골드 / 플레티넘

    private Quota like;                   // 좋아요 (12시간마다 충전)
    private Quota superLike;              // 슈퍼 좋아요 (7일마다 충전)

    private boolean canRewind;            // 되돌리기
    private boolean canMessageBeforeMatch; // 슈퍼 좋아요에 메시지 첨부
    private int likeMessageMaxLength;


    /** 남은 개수 */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Quota {

        private boolean unlimited;
        private int limit;        // 기간 동안 쓸 수 있는 수 (무제한이면 -1)
        private int remaining;    // 지금 남은 수 (무제한이면 -1)

        /** 다 썼을 때 1개가 다시 생기는 시각 (남아 있거나 무제한이면 null) */
        private Date refillAt;
    }
}
