package com.mingle.dto;

import java.util.Date;

import lombok.Data;

/**
 * 알림함 항목 (mingle_notifications)
 */
@Data
public class NotificationResponse {

    private int id;
    private String type;        // SYSTEM / LIKE / FEED / MATCH
    private String content;     // 화면에 보여줄 문구
    private Integer targetId;   // 눌렀을 때 갈 곳 (없으면 null)
    private boolean read;       // 읽었는지 (is_read 1)
    private Date createdAt;
}
