package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 스와이프 결과 { result, matched } (POST /api/swipes)
 *
 * result  : MATCHED / LIKED / PASSED / DUPLICATE (SwipeResult)
 * matched : 이번 스와이프로 매칭이 성사됐으면 true (화면은 이 값만 보면 된다)
 */
@Data
@AllArgsConstructor
public class SwipeResponse {

    private SwipeResult result;
    private boolean matched;

    public static SwipeResponse of(SwipeResult result) {
        return new SwipeResponse(result, result == SwipeResult.MATCHED);
    }
}
