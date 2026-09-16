package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.FeedResponse;
import com.mingle.vo.FeedVO;

@Mapper
public interface FeedMapper {

	// 피드 작성 - 사용 안 함 (피드 서비스 아직 없음)
	int insertFeed(FeedVO feed);

	// 피드 목록 (최신순, liked는 userId 기준) - 사용 안 함 (피드 서비스 아직 없음)
	List<FeedResponse> selectFeeds(@Param("userId") int userId);

	// 피드 한 건 (liked는 userId 기준) - 사용 안 함 (피드 서비스 아직 없음)
	FeedResponse selectFeed(
			@Param("userId") int userId,
			@Param("feedId") int feedId);
}
