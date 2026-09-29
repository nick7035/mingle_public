package com.mingle.service;

import java.util.List;

import com.mingle.dto.ActivityStatus;

/**
 * 접속 상태 (지금 접속 중 / 마지막 활동)
 *
 * 접속 중 = WebSocket 연결이 하나라도 있는 회원 (모든 화면이 common.js로 연결한다)
 * 화면을 옮길 때마다 연결이 잠깐 끊기므로, 끊긴 뒤 OFFLINE_GRACE_SECONDS 동안은 접속 중으로 본다.
 */
public interface PresenceService {

    /** 모든 연결이 끊긴 뒤에도 접속 중으로 보는 시간 (화면 이동) */
    int OFFLINE_GRACE_SECONDS = 15;

    /** 마지막 활동을 보여 주는 기간 (그보다 오래되면 표시하지 않는다) */
    int LAST_ACTIVE_VISIBLE_DAYS = 7;

    /** WebSocket 연결 (sessionId = STOMP 세션) */
    void connected(int userId, String sessionId);

    /** WebSocket 연결 끊김 (같은 세션이 두 번 와도 된다) */
    void disconnected(int userId, String sessionId);

    boolean isOnline(int userId);

    /** 지금 접속 중인 회원 수 (관리자 대시보드) */
    int getOnlineCount();

    /**
     * 화면에 보낼 접속 상태로 바꾼다
     * - 숨긴 회원 : online = false, lastActiveAt = null
     * - 접속 중   : online = true,  lastActiveAt = null
     * - 그 외     : lastActiveAt은 LAST_ACTIVE_VISIBLE_DAYS 안일 때만
     */
    void apply(ActivityStatus status);

    void apply(List<? extends ActivityStatus> statuses);
}
