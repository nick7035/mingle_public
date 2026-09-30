package com.mingle.dto;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 단체 채팅 메시지 (목록 / 전송 결과 / 실시간 /user/queue/group-chat 공통)
 * 화면은 roomId로 지금 보고 있는 방의 메시지인지 확인한다.
 *
 * messageType
 *   TEXT      : 일반 메시지
 *   IMAGE     : 사진 (fileUrl, content는 "사진")
 *   VIDEO     : 동영상 (fileUrl, content는 "동영상")
 *   SYSTEM    : 안내 ("OO님이 나갔어요.", 가운데 회색 줄로 보인다)
 *   DESTROYED : 방장이 방을 폭파함 (저장하지 않고 실시간으로만 보낸다, 받으면 목록으로 나간다)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GroupChatMessageResponse {

    public static final String TEXT = "TEXT";
    public static final String IMAGE = "IMAGE";
    public static final String VIDEO = "VIDEO";
    public static final String SYSTEM = "SYSTEM";
    public static final String DESTROYED = "DESTROYED";

    private int id;
    private int roomId;
    private int senderId;
    private String nickname;
    private String photoUrl;
    private String content;
    private String fileUrl;        // IMAGE / VIDEO
    private String messageType = TEXT;
    private Date createdAt;
}
