package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.TopPickResponse;

/**
 * 오늘의 추천 (mingle_top_picks, service.UserServiceImpl.getTopPicks)
 */
@Mapper
public interface TopPickMapper {

	// 오늘 뽑아 둔 추천 수 (0이면 새로 뽑는다)
	int countTodayPicks(int userId);

	// 어제까지의 추천 지우기 (새로 뽑기 전에)
	int deleteOldPicks(int userId);

	int insertPick(
			@Param("userId") int userId,
			@Param("rankNo") int rankNo,
			@Param("targetId") int targetId,
			@Param("reason") String reason);

	// 오늘의 추천 앞에서 limit명 (ACTIVE 회원만, 내가 보낸 스와이프 포함)
	List<TopPickResponse> selectTodayPicks(
			@Param("userId") int userId,
			@Param("limit") int limit);
}
