package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SwipeRequest {

    private int targetId;
    private String action;

    /** 매칭 전 메시지 (플래티넘 + SUPER_LIKE만, 선택) */
    private String message;
}
