package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.GroupChatMemberResponse;
import com.mingle.dto.GroupChatMessageResponse;
import com.mingle.dto.GroupChatRoomResponse;

/**
 * 모임 단체 채팅방 (mingle_group_chats / members / messages)
 */
@Mapper
public interface GroupChatMapper {

	// 방 만들기 (selectKey로 room.id가 채워짐)
	int insertRoom(
			@Param("room") GroupChatRoomResponse room,
			@Param("createdBy") int createdBy);

	// 모임 참가자 전원을 방 멤버로 (INSERT ... SELECT)
	int insertMembersFromMeetup(
			@Param("roomId") int roomId,
			@Param("feedId") int feedId);

	// 방 한 건 (members는 따로 채운다, 없으면 null)
	GroupChatRoomResponse selectRoom(int roomId);

	// 내가 들어가 있는 방 (최근 메시지 순)
	List<GroupChatRoomResponse> selectMyRooms(int userId);

	List<GroupChatMemberResponse> selectMembers(int roomId);

	// 멤버 회원 번호 (메시지를 실시간으로 보낼 대상)
	List<Integer> selectMemberIds(int roomId);

	boolean existsMember(
			@Param("roomId") int roomId,
			@Param("userId") int userId);

	// 방을 열었음 (사이드바 하이라이트를 끈다)
	int updateOpened(
			@Param("roomId") int roomId,
			@Param("userId") int userId);

	int deleteMember(
			@Param("roomId") int roomId,
			@Param("userId") int userId);

	// 방에 올라온 사진 / 동영상 파일 경로 (폭파 후 파일 정리용)
	List<String> selectFileUrls(int roomId);

	// 방 폭파 (멤버 / 메시지도 함께 지워진다)
	int deleteRoom(int roomId);

	// 메시지 (selectKey로 message.id가 채워짐)
	int insertMessage(GroupChatMessageResponse message);

	GroupChatMessageResponse selectMessage(int messageId);

	// 최근 메시지 limit개 (오래된 순으로 돌려준다)
	List<GroupChatMessageResponse> selectRecentMessages(
			@Param("roomId") int roomId,
			@Param("limit") int limit);
}
