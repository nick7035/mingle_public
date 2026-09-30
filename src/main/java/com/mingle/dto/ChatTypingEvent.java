package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 상대가 메시지를 입력 중 (STOMP /user/queue/chat-typing)
 * 입력하는 동안 몇 초마다 다시 오고, 화면은 한동안 안 오면 표시를 지운다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatTypingEvent {

    private int matchId;
    private int userId;
}
