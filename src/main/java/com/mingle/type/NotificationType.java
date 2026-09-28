package com.mingle.type;

/**
 * 알림 종류 (JSON에는 enum 이름 그대로 나감)
 *
 * 모두 mingle_notifications.noti_type에 저장된다.
 * target_id : MATCH는 matchId, FEED / FEED_LIKE는 feedId, NOTICE는 공지 id, LIKE는 null (SYSTEM은 문의 답변이면 문의 번호)
 */
public enum NotificationType {

    LIKE,   // 좋아요 / 슈퍼 좋아요 받음
    MATCH,  // 매칭 성사
    CHAT,   // 새 채팅 메시지 (토스트만, 알림함에는 저장하지 않는다)
    FEED,      // 내 피드 글에 새 댓글 (댓글마다 하나씩)
    FEED_LIKE, // 내 피드 글에 좋아요 ("OO님 외 N명", 글당 안 읽은 알림 한 줄만 남긴다)
    SYSTEM, // 운영 알림 (주간 피드 인기 보상 등)
    NOTICE, // 관리자 공지사항 (content = 공지 제목, target_id = 공지 id, 누르면 팝업으로 내용)
    GROUP_CHAT // 모임 단체 채팅방 개설 (content = 방 이름, target_id = 채팅방 id, 방을 열면 읽음)
}
