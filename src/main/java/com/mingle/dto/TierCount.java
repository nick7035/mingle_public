package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 구독 등급별 건수 (관리자 대시보드, tier = BASIC / GOLD / PLATINUM, amount는 결제 합계일 때만) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TierCount {

    private String tier;
    private int count;
    private long amount;
}
