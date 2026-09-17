package com.mingle.type;

/**
 * 알림 종류 (JSON에는 enum 이름 그대로 나감)
 *
 * 모두 mingle_notifications.noti_type에 저장된다.
 * target_id : MATCH / CHAT은 matchId, FEED / FEED_LIKE는 feedId, LIKE / SYSTEM은 null
 */
public enum NotificationType {

    LIKE,   // 좋아요 / 슈퍼 좋아요 받음
    MATCH,  // 매칭 성사
    CHAT,   // 새 채팅 메시지 (채팅방당 안 읽은 알림 한 줄만 남긴다)
    FEED,      // 내 피드 글에 새 댓글 (댓글마다 하나씩)
    FEED_LIKE, // 내 피드 글에 좋아요 ("OO님 외 N명", 글당 안 읽은 알림 한 줄만 남긴다)
    SYSTEM  // 운영 알림 (주간 피드 인기 보상 등)
}
