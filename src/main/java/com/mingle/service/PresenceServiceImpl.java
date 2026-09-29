package com.mingle.service;

import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.mingle.dto.ActivityStatus;
import com.mingle.dto.PresenceEvent;
import com.mingle.mapper.MatchMapper;
import com.mingle.mapper.UserMapper;
import com.mingle.websocket.StompDestinations;

import lombok.extern.log4j.Log4j;

/**
 * 접속 상태 (서버 메모리, 서버를 다시 켜면 모두 다시 연결하면서 채워진다)
 *
 * sessions        : 회원별 열린 WebSocket 세션 (탭마다 하나)
 * pendingOffline  : 모든 연결이 끊겨 OFFLINE_GRACE_SECONDS 뒤 접속 종료 처리를 기다리는 회원
 *                   (그 사이 다시 연결되면 지워지고, 예약된 처리는 아무것도 하지 않는다)
 *
 * 접속 / 접속 종료가 확정되면 mingle_users.last_active_at을 갱신하고
 * 진행 중인 매칭 상대에게 /user/queue/presence로 알린다 (접속 상태를 숨긴 회원은 알리지 않는다).
 */
@Service
@Log4j
public class PresenceServiceImpl implements PresenceService, DisposableBean {

    private static final long LAST_ACTIVE_VISIBLE_MILLIS =
            TimeUnit.DAYS.toMillis(LAST_ACTIVE_VISIBLE_DAYS);

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private MatchMapper matchMapper;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    private final Map<Integer, Set<String>> sessions = new HashMap<>();

    private final Map<Integer, Object> pendingOffline = new HashMap<>();

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "presence-offline");
                thread.setDaemon(true);
                return thread;
            });


    @Override
    public void connected(int userId, String sessionId) {

        boolean cameOnline;

        synchronized (this) {

            // 화면 이동으로 잠깐 끊겼다 다시 연결된 경우 → 접속 종료 처리 취소
            boolean wasPending = pendingOffline.remove(userId) != null;

            Set<String> userSessions = sessions.computeIfAbsent(userId, key -> new HashSet<>());

            cameOnline = userSessions.isEmpty() && !wasPending;

            userSessions.add(sessionId);
        }

        if (cameOnline) {
            changeStatus(userId, true);
        }
    }

    @Override
    public void disconnected(int userId, String sessionId) {

        Object token = new Object();

        synchronized (this) {

            Set<String> userSessions = sessions.get(userId);

            if (userSessions == null || !userSessions.remove(sessionId) || !userSessions.isEmpty()) {
                return;
            }

            sessions.remove(userId);
            pendingOffline.put(userId, token);
        }

        scheduler.schedule(() -> goOffline(userId, token), OFFLINE_GRACE_SECONDS, TimeUnit.SECONDS);
    }

    /** 예약한 뒤로 다시 연결되지 않았을 때만 접속 종료 */
    private void goOffline(int userId, Object token) {

        synchronized (this) {
            if (!pendingOffline.remove(userId, token)) {
                return;
            }
        }

        changeStatus(userId, false);
    }

    /** 마지막 활동 갱신 + 매칭 상대에게 알림 (실패해도 접속 처리에는 영향 없음) */
    private void changeStatus(int userId, boolean online) {

        try {
            userMapper.updateLastActiveAt(userId);

            if (Boolean.TRUE.equals(userMapper.selectActivityHidden(userId))) {
                return;
            }

            PresenceEvent event = new PresenceEvent(userId, online, online ? null : new Date());

            for (int partnerId : matchMapper.selectActivePartnerIds(userId)) {
                messagingTemplate.convertAndSendToUser(
                        String.valueOf(partnerId), StompDestinations.PRESENCE, event);
            }

        } catch (RuntimeException e) {
            log.error("접속 상태 처리 오류 - userId: " + userId + ", online: " + online, e);
        }
    }

    @Override
    public synchronized boolean isOnline(int userId) {
        return sessions.containsKey(userId) || pendingOffline.containsKey(userId);
    }

    @Override
    public synchronized int getOnlineCount() {

        Set<Integer> online = new HashSet<>(sessions.keySet());
        online.addAll(pendingOffline.keySet());

        return online.size();
    }

    @Override
    public void apply(ActivityStatus status) {

        if (status == null) {
            return;
        }

        if (status.isActivityHidden()) {
            status.setOnline(false);
            status.setLastActiveAt(null);
            return;
        }

        if (isOnline(status.getUserId())) {
            status.setOnline(true);
            status.setLastActiveAt(null);
            return;
        }

        status.setOnline(false);

        Date lastActiveAt = status.getLastActiveAt();

        if (lastActiveAt != null
                && System.currentTimeMillis() - lastActiveAt.getTime() > LAST_ACTIVE_VISIBLE_MILLIS) {
            status.setLastActiveAt(null);
        }
    }

    @Override
    public void apply(List<? extends ActivityStatus> statuses) {

        if (statuses != null) {
            statuses.forEach(this::apply);
        }
    }

    @Override
    public void destroy() {
        scheduler.shutdownNow();
    }
}
