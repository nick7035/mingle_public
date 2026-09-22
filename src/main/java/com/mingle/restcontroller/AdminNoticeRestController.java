package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.NoticeBroadcastResponse;
import com.mingle.dto.NoticeRequest;
import com.mingle.service.NotificationService;

/**
 * 관리자 공지사항 (security-context.xml의 /api/admin/** 는 ROLE_ADMIN만)
 *
 * POST /api/admin/notifications/broadcast { content } → 모든 활성 회원의 알림함에 즉시 저장 + 토스트
 */
@RestController
public class AdminNoticeRestController {

    @Autowired
    private NotificationService notificationService;

    @PostMapping("/api/admin/notifications/broadcast")
    public ResponseEntity<NoticeBroadcastResponse> broadcastNotice(
            @RequestBody NoticeRequest request) {

        int sentCount = notificationService.broadcastNotice(request.getContent());

        return ResponseEntity.ok(new NoticeBroadcastResponse(sentCount));
    }
}
