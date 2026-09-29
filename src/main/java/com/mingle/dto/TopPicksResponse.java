package com.mingle.dto;

import java.util.Date;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 오늘의 추천 (GET /api/users/top-picks)
 * 등급만큼 보여 준다: 무료 1명(가림) / 골드 1명 / 플래티넘 3명
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TopPicksResponse {

    /** 지금 등급 (BASIC / GOLD / PLATINUM) */
    private String tier;

    /** 무료 회원이라 카드가 가려져 있음 (누르면 구독 안내) */
    private boolean locked;

    /** 새 추천이 뽑히는 시각 (내일 0시) */
    private Date refreshAt;

    private List<TopPickResponse> picks;
}
