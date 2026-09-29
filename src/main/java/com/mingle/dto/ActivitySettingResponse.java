package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 접속 상태 숨기기 설정 (GET /api/account/activity)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActivitySettingResponse {

    /** 저장된 설정값 (구독이 끝나 적용되지 않아도 true일 수 있다) */
    private boolean hidden;

    /** 지금 골드 이상이라 켤 수 있고, 켜 두면 적용된다 */
    private boolean available;
}
