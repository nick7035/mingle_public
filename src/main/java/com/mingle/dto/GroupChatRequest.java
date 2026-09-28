package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 단체 채팅 요청
 * POST /api/group-chats           { feedId }  : 모임글로 채팅방 만들기
 * POST /api/group-chats/{id}/messages { content } : 메시지 보내기
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GroupChatRequest {

    private int feedId;
    private String content;
}
