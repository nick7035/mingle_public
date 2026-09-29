package com.mingle.websocket;

import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import com.mingle.service.PresenceService;

/**
 * STOMP 연결 / 끊김 → 접속 상태 (PresenceService)
 * WebSocketConfig와 같은 root 컨텍스트에 있어야 이벤트를 받는다.
 */
@Component
public class PresenceEventListener {

    @Autowired
    private PresenceService presenceService;

    @EventListener
    public void onConnected(SessionConnectedEvent event) {

        Integer userId = toUserId(event.getUser());
        String sessionId = StompHeaderAccessor.wrap(event.getMessage()).getSessionId();

        if (userId != null && sessionId != null) {
            presenceService.connected(userId, sessionId);
        }
    }

    @EventListener
    public void onDisconnected(SessionDisconnectEvent event) {

        Integer userId = toUserId(event.getUser());

        if (userId != null) {
            presenceService.disconnected(userId, event.getSessionId());
        }
    }

    private Integer toUserId(Principal user) {
        return (user instanceof ChatUserPrincipal) ? ((ChatUserPrincipal) user).getUserId() : null;
    }
}
