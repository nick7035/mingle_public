package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회원 한 명의 스와이프 수 / 지운 수 (관리자 회원 관리의 스와이프 초기화)
 * 매칭된 상대와의 스와이프는 세지도 지우지도 않는다
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SwipeResetResponse {

    /** 이 회원이 보낸 스와이프 */
    private int sent;

    /** 다른 회원이 이 회원에게 보낸 스와이프 */
    private int received;
}
