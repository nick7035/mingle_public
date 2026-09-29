package com.mingle.dto;

import java.util.Date;

/**
 * 접속 상태를 보여 주는 회원 정보 (UserResponse / MatchChatResponse)
 *
 * 쿼리가 lastActiveAt / activityHidden을 채우고,
 * service.PresenceService.apply가 화면에 보낼 값(online / lastActiveAt)으로 바꾼다.
 */
public interface ActivityStatus {

    /** 접속 상태를 보여 줄 회원 */
    int getUserId();

    Date getLastActiveAt();

    void setLastActiveAt(Date lastActiveAt);

    /** 접속 상태 숨기기를 켰고 지금 골드 이상 (화면에는 보내지 않는다) */
    boolean isActivityHidden();

    void setOnline(boolean online);
}
