package com.mingle.dto;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MatchChatResponse {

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

    // 마지막 메시지를 상대가 보냄 → 내가 답할 차례 ("내 차례" 표시)
    private boolean yourTurn;

    // 상대가 매칭을 취소한 대화 (대화 내용만 볼 수 있음, 목록에 "대화 종료" 표시)
    private boolean readOnly;
}