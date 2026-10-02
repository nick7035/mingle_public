package com.mingle.dto;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 채팅방 정보 (GET /api/chats/{matchId})
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatRoomResponse {

    private int matchId;
    private boolean readOnly;   // 상대가 매칭을 취소했거나 차단 관계 / 정지된 상대라 대화 내용만 볼 수 있음

    // 차단 / 정지 때문에 읽기 전용이면 SUSPENDED(상대가 정지 중) / BLOCKED_BY_ME(내가 차단) / BLOCKED_ME(상대가 차단), 아니면 null
    private String readOnlyReason;

    // 채팅방 헤더에 표시할 상대 정보 (partnerId는 신고하기에 쓴다)
    private int partnerId;
    private String nickname;
    private String photoUrl;

    // 상대 접속 상태 (헤더 이름 아래 "지금 접속 중" / "3시간 전 활동", 숨겼거나 차단 관계면 false / null)
    private boolean online;
    private Date lastActiveAt;
}
