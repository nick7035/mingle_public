package com.mingle.dto;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MatchChatResponse implements ActivityStatus {

    private int matchId;
    private int userId;

    private String nickname;
    private String gender;

    private int age;
    private int height;

    private String job;
    private String region;

    private String interests;

    private String photoUrl;

    // 마지막 메시지 미리보기 (텍스트는 내용, 사진/동영상은 "사진"/"동영상") - mingle_matches.last_message
    private String lastMessage;
    private Date lastMessageAt;

    // 상대가 보낸 안 읽은 메시지 수 (목록에는 숫자 대신 점 + 굵은 글씨로 표시)
    private int unreadCount;

    // 아직 메시지가 없는 매칭 (Tinder의 "새로운 매칭" 줄에 보인다)
    private boolean newMatch;

    // 새로운 매칭을 아직 열어 보지 않음 (안 읽은 MATCH 알림이 있음 → 빨간 점)
    private boolean unseen;

    // 상대가 매칭을 취소한 대화 (대화 내용만 볼 수 있음, 목록에 "대화 종료" 표시)
    private boolean readOnly;

    /* 상대 접속 상태 (service.PresenceService.apply가 채운다) */

    // 지금 접속 중
    private boolean online;

    // 마지막 활동 (접속 중이거나 7일이 지났거나 숨겼으면 null)
    private Date lastActiveAt;

    // 접속 상태 숨기기를 켰고 지금 골드 이상 (화면에는 보내지 않는다)
    @JsonIgnore
    private boolean activityHidden;
}