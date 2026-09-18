package com.mingle.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 관심사 (mingle_interests)
 * isCustom이 0인 것만 가입 화면의 체크박스 목록(GET /api/interests)에 나온다.
 * 1인 것은 누군가 직접 입력해서 만든 것 — 그 회원의 프로필에는 연결되지만
 * 목록에는 계속 쌓이지 않도록 다른 회원 화면에는 보이지 않는다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InterestVO {

    private int id;
    private String name;
    private int isCustom;
}
