package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 실패 응답 본문 { "message": "..." }
 * 화면은 이 message를 그대로 사용자에게 보여 준다. (REST / STOMP 공통)
 */
@Data
@AllArgsConstructor
public class ErrorResponse {

    private String message;
}
