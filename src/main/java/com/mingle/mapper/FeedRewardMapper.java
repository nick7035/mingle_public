package com.mingle.mapper;

import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.WeeklyFeedWinner;

/**
 * 주간 피드 인기 보상 (mingle_weekly_rewards)
 */
@Mapper
public interface FeedRewardMapper {

	// [weekStart, weekStart + 7일) 동안 좋아요를 가장 많이 받은 회원들 (동점이면 모두, minLikes개 이상만)
	List<WeeklyFeedWinner> selectWeeklyWinners(
			@Param("weekStart") Date weekStart,
			@Param("minLikes") int minLikes);

	// 보상 기록 (PK week_start + user_id → 같은 주에 두 번 주지 않는다)
	int insertWeeklyReward(
			@Param("weekStart") Date weekStart,
			@Param("userId") int userId,
			@Param("likeCount") int likeCount);
}
