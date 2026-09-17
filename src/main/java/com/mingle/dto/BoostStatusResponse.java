package com.mingle.dto;

import java.util.Date;

import lombok.Data;

/**
 * 부스트 상태 (GET /api/boosts/me)
 *
 * 부스트 : 30분 동안 다른 회원의 추천 카드 앞쪽에 보인다. (골드 이상, 30일에 1회)
 */
@Data
public class BoostStatusResponse {

    private boolean available;   // 등급상 쓸 수 있는지 (무료 회원 false)

    private boolean active;      // 지금 부스트 중
    private Date endsAt;         // 부스트가 끝나는 시각 (active일 때만)

    private int limit;           // 30일 동안 쓸 수 있는 수
    private int remaining;       // 지금 남은 수
    private Date refillAt;       // 다 썼을 때 다시 쓸 수 있는 시각 (남아 있으면 null)

    private int durationMinutes; // 한 번의 노출 시간
}
