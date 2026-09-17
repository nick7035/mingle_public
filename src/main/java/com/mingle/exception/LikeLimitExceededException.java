package com.mingle.exception;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 최근 12시간 동안 보낼 수 있는 좋아요를 모두 사용함 (→ 429)
 * 무료 회원만 걸린다. 골드 이상은 좋아요가 무제한이다.
 */
public class LikeLimitExceededException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LikeLimitExceededException(int limit, Date refillAt) {
        super("좋아요(" + limit + "개)를 모두 사용했어요. "
                + (refillAt == null ? "" : new SimpleDateFormat("HH:mm").format(refillAt) + "에 다시 충전돼요. ")
                + "골드 이상은 무제한이에요.");
    }
}
