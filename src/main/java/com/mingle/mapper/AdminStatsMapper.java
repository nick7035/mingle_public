package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.DailyCount;
import com.mingle.dto.TierCount;

/**
 * 관리자 대시보드 통계 (service.AdminStatsServiceImpl)
 * 날짜별 목록은 오늘까지 days일, 건수가 없는 날도 0으로 채운다
 */
@Mapper
public interface AdminStatsMapper {

	// 날짜별 가입 (관리자 계정 제외)
	List<DailyCount> selectDailySignups(@Param("days") int days);

	// 날짜별 매칭 성사
	List<DailyCount> selectDailyMatches(@Param("days") int days);

	// ACTIVE 회원의 지금 구독 등급별 수 (관리자 계정 제외)
	List<TierCount> selectTierCounts();

	// 이번 달 결제 등급별 건수 / 합계 (0원 보상 지급 제외)
	List<TierCount> selectMonthPayments();

	int countPendingReports();

	int countPendingTickets();
}
