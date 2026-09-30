package com.mingle.service;

import java.util.Arrays;
import java.util.List;

import com.mingle.dto.AdminStatsResponse;

/**
 * 관리자 대시보드 통계
 */
public interface AdminStatsService {

    /** 차트 기간으로 고를 수 있는 일 수 */
    List<Integer> DAY_OPTIONS = Arrays.asList(7, 14, 30);

    int DEFAULT_DAYS = 14;

    /** days가 DAY_OPTIONS에 없으면 IllegalArgumentException (400) */
    AdminStatsResponse getStats(int days);
}
