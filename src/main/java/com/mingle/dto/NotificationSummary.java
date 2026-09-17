package com.mingle.dto;

import lombok.Data;

/**
 * 화면 표시용 알림 요약 (Tinder 기준)
 *
 * - 채팅 아이콘 : 숫자 없이 빨간 점 (안 읽은 대화 / 안 열어 본 새 매칭 / 새 좋아요 중 하나라도 있으면)
 * - 알림함 🔔  : 운영 알림(SYSTEM) + 피드 댓글(FEED) + 피드 좋아요(FEED_LIKE) 중 안 읽은 수
 */
@Data
public class NotificationSummary {

    private int unreadChats;          // 안 읽은 메시지가 있는 대화 수
    private int unseenMatches;        // 아직 열어 보지 않은 새로운 매칭 수
    private int newLikes;             // 채팅 목록(받은 좋아요)을 연 뒤로 새로 받은 좋아요 수
    private int unreadNotifications;  // 알림함 배지 (SYSTEM + FEED + FEED_LIKE)

    /** 채팅 아이콘에 빨간 점 */
    public boolean isChatDot() {
        return unreadChats > 0 || unseenMatches > 0 || newLikes > 0;
    }
}
