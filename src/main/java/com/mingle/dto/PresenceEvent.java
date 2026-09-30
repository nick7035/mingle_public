package com.mingle.dto;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 매칭 상대의 접속 상태가 바뀜 (STOMP /user/queue/presence)
 * 접속하면 { online: true }, 모든 연결이 끊기면 { online: false, lastActiveAt: 지금 }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PresenceEvent {

    private int userId;
    private boolean online;
    private Date lastActiveAt;
}
