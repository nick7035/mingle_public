package com.mingle.restcontroller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.NotificationReadRequest;
import com.mingle.dto.NotificationResponse;
import com.mingle.dto.NotificationSummary;
import com.mingle.security.LoginUserId;
import com.mingle.service.NotificationService;

/**
 * 알림 (알림함 / 화면 표시 요약 / 읽음 처리)
 * 채팅방의 매칭·채팅 알림 읽음은 STOMP 읽음 처리(ChatMessageService.readMessages)에서 함께 한다.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationRestController {

    @Autowired
    private NotificationService notificationService;


    // 내 알림함 - 안 읽은 알림만 (NotificationService.NOTIFICATION_PAGE_SIZE개씩)
    // lastId: 마지막으로 받은 알림 id (처음은 0), 받은 개수가 페이지 크기보다 적으면 끝
    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getNotifications(
            @RequestParam(defaultValue = "0") int lastId,
            @LoginUserId int userId) {

        return ResponseEntity.ok(notificationService.getUnreadNotifications(userId, lastId));
    }


    // 화면 표시 요약 { unreadChats, unseenMatches, newLikes, unreadNotifications, chatDot }
    @GetMapping("/summary")
    public ResponseEntity<NotificationSummary> getSummary(
            @LoginUserId int userId) {

        return ResponseEntity.ok(notificationService.getSummary(userId));
    }


    // 알림함에서 보여 준 알림 읽음 { ids } (운영 알림 / 피드 댓글 / 피드 좋아요만)
    @PutMapping("/read")
    public ResponseEntity<Void> readNotifications(
            @RequestBody NotificationReadRequest request,
            @LoginUserId int userId) {

        notificationService.readNotifications(userId, request.getIds());

        return ResponseEntity.noContent().build();
    }


    // 피드 글을 열었을 때 (알림을 눌러 들어옴) - 그 글의 댓글 알림 읽음
    @PutMapping("/feeds/{feedId}/read")
    public ResponseEntity<Void> readFeedNotifications(
            @PathVariable int feedId,
            @LoginUserId int userId) {

        notificationService.readFeedNotifications(userId, feedId);

        return ResponseEntity.noContent().build();
    }


    // 채팅 목록(받은 좋아요)을 열었을 때 - 좋아요 알림 읽음
    @PutMapping("/likes/read")
    public ResponseEntity<Void> readLikeNotifications(
            @LoginUserId int userId) {

        notificationService.readLikeNotifications(userId);

        return ResponseEntity.noContent().build();
    }
}
