package com.mingle.restcontroller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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


    // 내 알림함 - 읽은 알림 포함 (NotificationService.NOTIFICATION_PAGE_SIZE개씩)
    // lastId: 마지막으로 받은 알림 id (처음은 0), 받은 개수가 페이지 크기보다 적으면 끝
    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getNotifications(
            @RequestParam(defaultValue = "0") int lastId,
            @LoginUserId int userId) {

        return ResponseEntity.ok(notificationService.getNotifications(userId, lastId));
    }


    // 화면 표시 요약 { unreadChats, unseenMatches, newLikes, unreadNotifications, chatDot }
    @GetMapping("/summary")
    public ResponseEntity<NotificationSummary> getSummary(
            @LoginUserId int userId) {

        return ResponseEntity.ok(notificationService.getSummary(userId));
    }


    // 알림함에서 누른 알림 읽음 (종류 무관, 내 알림만)
    @PutMapping("/{notificationId:\\d+}/read")
    public ResponseEntity<Void> readNotification(
            @PathVariable int notificationId,
            @LoginUserId int userId) {

        notificationService.readNotification(userId, notificationId);

        return ResponseEntity.noContent().build();
    }


    // 알림함에서 × 로 지운 알림 (종류 무관, 내 알림만)
    @DeleteMapping("/{notificationId:\\d+}")
    public ResponseEntity<Void> deleteNotification(
            @PathVariable int notificationId,
            @LoginUserId int userId) {

        notificationService.deleteNotification(userId, notificationId);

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


    // 공지 팝업을 열었을 때 - 그 공지 알림 읽음 (토스트에는 알림 id가 없어서 공지 id로 처리)
    @PutMapping("/notices/{noticeId}/read")
    public ResponseEntity<Void> readNoticeNotifications(
            @PathVariable int noticeId,
            @LoginUserId int userId) {

        notificationService.readNoticeNotifications(userId, noticeId);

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
