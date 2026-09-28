package com.mingle.dto;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 단체 채팅방 (GET /api/group-chats 목록 / GET /api/group-chats/{roomId} 한 건)
 * members는 한 건 조회에서만 채운다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GroupChatRoomResponse {

    private int id;
    private Integer feedId;          // 모임글 (글이 지워졌으면 null)
    private String title;            // 방 이름 (만들 때의 글 제목)
    private int memberCount;
    private String lastMessage;      // 목록용 (메시지가 없으면 null)
    private Date lastMessageAt;
    private List<GroupChatMemberResponse> members = new ArrayList<>();
}
