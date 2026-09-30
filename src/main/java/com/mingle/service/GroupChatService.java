package com.mingle.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.mingle.dto.ChatFileUploadResponse;
import com.mingle.dto.GroupChatMessageResponse;
import com.mingle.dto.GroupChatRequest;
import com.mingle.dto.GroupChatRoomResponse;

/**
 * 모임 단체 채팅방
 *
 * 모임글 정원이 다 차면 글쓴이가 방을 연다. 그 순간의 모임 참가자 전원이 멤버가 되고,
 * 이후 모임 참가 / 참가 취소는 막힌다. 나간 멤버는 다시 들어올 수 없다.
 * 메시지는 글자 / 사진 / 동영상을 보내고, 멤버 전원에게 /user/queue/group-chat으로 실시간 전달한다.
 */
public interface GroupChatService {

    /** 한 번에 불러오는 최근 메시지 수 */
    int MESSAGE_LIMIT = 200;

    int MAX_MESSAGE_LENGTH = 1000;

    /** 방 만들기 (글쓴이만, 정원이 다 찼을 때만, 모임글 하나에 방 하나) → 만든 방 */
    GroupChatRoomResponse createRoom(int userId, int feedId);

    /** 내가 들어가 있는 방 (최근 메시지 순) */
    List<GroupChatRoomResponse> getMyRooms(int userId);

    /** 방 한 건 + 멤버 (멤버가 아니면 IllegalArgumentException). 방을 연 것으로 보고 새 방 표시 / 개설 알림을 끈다 */
    GroupChatRoomResponse getRoom(int userId, int roomId);

    /** 최근 메시지 (오래된 순) */
    List<GroupChatMessageResponse> getMessages(int userId, int roomId);

    /**
     * 메시지 보내기 → 저장한 메시지 (멤버 전원에게 실시간으로도 보낸다)
     * TEXT는 content, IMAGE / VIDEO는 uploadFile이 발급한 tempFileName (chat 폴더로 옮긴다)
     */
    GroupChatMessageResponse sendMessage(int userId, int roomId, GroupChatRequest request);

    /**
     * 사진 / 동영상을 temp에 올린다 (멤버만) → { tempFileName, url, messageType }
     * 실제 전송은 그 tempFileName으로 sendMessage를 불러야 한다 (안 보내면 temp 정리 작업이 지운다)
     */
    ChatFileUploadResponse uploadFile(int userId, int roomId, MultipartFile file);

    /** 방 나가기 (다시 들어올 수 없다, 남은 멤버에게 "OO님이 나갔어요." 안내, 방장은 나갈 수 없다) */
    void leaveRoom(int userId, int roomId);

    /**
     * 방 폭파 (방장만, 멤버 / 메시지까지 모두 지운다)
     * 방을 보고 있는 멤버는 실시간으로 목록으로 나가고, 멤버 전원에게 운영 알림이 간다.
     * 모임글은 그대로라 정원이 다 차 있으면 방장이 방을 다시 열 수 있다.
     */
    void destroyRoom(int userId, int roomId);
}
