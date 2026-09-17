package com.mingle.mapper;

import java.util.Date;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 부스트 (mingle_boosts)
 */
@Mapper
public interface BoostMapper {

	// 부스트 시작 (지금부터 minutes분)
	int insertBoost(
			@Param("userId") int userId,
			@Param("minutes") int minutes);

	// 진행 중인 부스트의 종료 시각 (없으면 null)
	Date selectActiveBoostEndsAt(@Param("userId") int userId);

	// 최근 days일 동안 시작한 부스트 수
	int countBoostsSince(
			@Param("userId") int userId,
			@Param("days") int days);

	// 최근 days일 동안 시작한 부스트 중 가장 오래된 시각 (없으면 null, 충전 시각 계산용)
	Date selectOldestBoostSince(
			@Param("userId") int userId,
			@Param("days") int days);
}
