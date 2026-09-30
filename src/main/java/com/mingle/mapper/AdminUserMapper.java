package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.AdminUserResponse;

/**
 * 관리자 회원 관리 (목록 / 완전 삭제)
 *
 * 완전 삭제는 FK 순서대로 자식 테이블부터 지운다 (service.AdminUserServiceImpl.deleteUser)
 */
@Mapper
public interface AdminUserMapper {

	/* ================= 목록 ================= */

	// 회원 목록 (keyword가 있으면 이메일 / 닉네임 검색, 최근 가입 순, offset부터 size개)
	List<AdminUserResponse> selectUsers(
			@Param("keyword") String keyword,
			@Param("offset") int offset,
			@Param("size") int size);

	int countUsers(@Param("keyword") String keyword);

	// 회원 한 명이 있는지 / ADMIN인지 (없으면 null)
	AdminUserResponse selectUser(@Param("userId") int userId);

	int updateUserStatus(@Param("userId") int userId, @Param("status") String status);


	/* ================= 삭제 전에 모아 둘 파일 주소 ================= */

	List<String> selectProfilePhotoUrls(@Param("userId") int userId);

	List<String> selectFeedImageUrls(@Param("userId") int userId);

	// 이 회원이 참여한 채팅방의 첨부 (채팅방째 지우므로 상대가 보낸 파일도 포함)
	List<String> selectChatFileUrls(@Param("userId") int userId);


	/* ================= 완전 삭제 (이 순서대로 호출) ================= */

	int deleteNotifications(@Param("userId") int userId);
	int deleteChatMessages(@Param("userId") int userId);
	int deleteMatches(@Param("userId") int userId);
	int deleteSwipes(@Param("userId") int userId);
	int deleteFeedLikes(@Param("userId") int userId);
	int deleteFeedComments(@Param("userId") int userId);
	int deleteFeeds(@Param("userId") int userId);
	int deleteBlocks(@Param("userId") int userId);
	int deleteReports(@Param("userId") int userId);
	int deleteSupportTickets(@Param("userId") int userId);
	int deleteWeeklyRewards(@Param("userId") int userId);
	int deleteBoosts(@Param("userId") int userId);
	int deleteSubscriptions(@Param("userId") int userId);
	int deletePayments(@Param("userId") int userId);
	int deleteProfilePhotos(@Param("userId") int userId);
	int deleteUserInterests(@Param("userId") int userId);
	int deleteProfile(@Param("userId") int userId);
	int deleteAuth(@Param("userId") int userId);
	int deleteUser(@Param("userId") int userId);


	/* ================= 스와이프 초기화 (매칭된 두 사람의 스와이프는 빼고) ================= */

	int countSentSwipes(@Param("userId") int userId);
	int countReceivedSwipes(@Param("userId") int userId);
	int deleteSentSwipes(@Param("userId") int userId);
	int deleteReceivedSwipes(@Param("userId") int userId);
	int deleteTopPicks(@Param("userId") int userId);

	// 테스트 계정 (이메일이 @mingle.test)
	int countTestUsers();
	int countTestSwipes();
	int deleteTestSwipes();
	int deleteTestTopPicks();
}
