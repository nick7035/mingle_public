package com.mingle.dto;

import lombok.Data;

/**
 * 접속 상태 숨기기 켜기 / 끄기 (PUT /api/account/activity)
 */
@Data
public class ActivitySettingRequest {

    private boolean hidden;
}
