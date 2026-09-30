package com.mingle.dto;

import lombok.Data;

/**
 * 오늘의 추천 한 명 (TopPicksResponse.picks)
 */
@Data
public class TopPickResponse {

    /** 오늘의 추천 순서 (1부터) */
    private int rank;

    /** 회원 카드 (무료 회원에게는 가린 카드: 닉네임 ???, 흐린 사진, userId 0) */
    private UserResponse user;

    /** 카드 아래 추천 이유 ("공통 관심사 4개", "같은 지역 · 서울 마포구", "지금 접속 중") */
    private String reason;

    /** 내가 이미 보낸 스와이프 (LIKE / SUPER_LIKE / PASS, 아직이면 null) */
    private String myAction;
}
