package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 단체 채팅방 멤버 한 명 (GroupChatRoomResponse.members) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GroupChatMemberResponse {

    private int userId;
    private String nickname;
    private String photoUrl;   // 대표 사진 (없으면 null)
}
