package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 테스트 계정(@mingle.test) 전체 스와이프 수 / 지운 수
 * 매칭된 상대와의 스와이프는 세지도 지우지도 않는다
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TestSwipeResetResponse {

    /** 테스트 계정 수 */
    private int users;

    /** 테스트 계정이 보내거나 받은 스와이프 */
    private int swipes;
}
