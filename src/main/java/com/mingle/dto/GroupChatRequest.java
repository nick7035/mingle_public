package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 단체 채팅 요청
 * POST /api/group-chats           { feedId }  : 모임글로 채팅방 만들기
 * POST /api/group-chats/{id}/messages { content } : 글자 보내기
 *                                    { messageType: IMAGE / VIDEO, tempFileName } : 사진 / 동영상 보내기
 *                                    (tempFileName은 POST /api/group-chats/{id}/files가 발급한 이름)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GroupChatRequest {

    private int feedId;
    private String content;
    private String messageType;    // TEXT / IMAGE / VIDEO (없으면 TEXT)
    private String tempFileName;   // IMAGE / VIDEO일 때
}
