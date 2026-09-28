package com.mingle.service;

import java.util.List;

import com.mingle.dto.GroupChatMessageResponse;
import com.mingle.dto.GroupChatRoomResponse;

/**
 * 모임 단체 채팅방
 *
 * 모임글 정원이 다 차면 글쓴이가 방을 연다. 그 순간의 모임 참가자 전원이 멤버가 되고,
 * 이후 모임 참가 / 참가 취소는 막힌다. 나간 멤버는 다시 들어올 수 없다.
 * 메시지는 글자만 보내고, 멤버 전원에게 /user/queue/group-chat으로 실시간 전달한다.
 */
public interface GroupChatService {

    /** 한 번에 불러오는 최근 메시지 수 */
    int MESSAGE_LIMIT = 200;

    int MAX_MESSAGE_LENGTH = 1000;

    /** 방 만들기 (글쓴이만, 정원이 다 찼을 때만, 모임글 하나에 방 하나) → 만든 방 */
    GroupChatRoomResponse createRoom(int userId, int feedId);

    /** 내가 들어가 있는 방 (최근 메시지 순) */
    List<GroupChatRoomResponse> getMyRooms(int userId);

    /** 방 한 건 + 멤버 (멤버가 아니면 IllegalArgumentException) */
    GroupChatRoomResponse getRoom(int userId, int roomId);

    /** 최근 메시지 (오래된 순) */
    List<GroupChatMessageResponse> getMessages(int userId, int roomId);

    /** 메시지 보내기 → 저장한 메시지 (멤버 전원에게 실시간으로도 보낸다) */
    GroupChatMessageResponse sendMessage(int userId, int roomId, String content);

    /** 방 나가기 (다시 들어올 수 없다) */
    void leaveRoom(int userId, int roomId);
}
