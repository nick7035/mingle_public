package com.mingle.type;

/**
 * 실시간 알림 종류 (JSON에는 "LIKE" / "MATCH" 문자열로 나감)
 */
public enum NotificationType {

    LIKE,   // 좋아요 / 슈퍼 좋아요 받음
    MATCH   // 매칭 성사
}
