package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 고객 문의 분류 선택지 { code, name } (GET /api/support/categories)
 */
@Data
@AllArgsConstructor
public class SupportCategoryResponse {

    private String code;    // type.SupportCategory
    private String name;    // 화면 표시 이름
}
