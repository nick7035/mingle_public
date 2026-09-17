package com.mingle.dto;

import java.util.List;

import lombok.Data;

/**
 * 알림함에서 화면에 보여 준 알림 읽음 처리 (PUT /api/notifications/read)
 */
@Data
public class NotificationReadRequest {

    private List<Integer> ids;
}
