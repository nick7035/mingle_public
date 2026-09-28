package com.mingle.dto;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 단체 채팅 메시지 (목록 / 전송 결과 / 실시간 /user/queue/group-chat 공통)
 * 화면은 roomId로 지금 보고 있는 방의 메시지인지 확인한다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GroupChatMessageResponse {

    private int id;
    private int roomId;
    private int senderId;
    private String nickname;
    private String photoUrl;
    private String content;
    private Date createdAt;
}
