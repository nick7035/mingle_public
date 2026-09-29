package com.mingle.dto;

import lombok.Data;

/**
 * 정리 실행 요청 (POST /api/admin/cleanup/tasks/{key})
 *
 * confirm : 화면에서 입력한 확인 문구 ("삭제"가 아니면 실행하지 않는다)
 */
@Data
public class CleanupRequest {

    private Integer days;
    private String confirm;
}
