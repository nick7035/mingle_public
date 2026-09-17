package com.mingle.exception;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 최근 7일 동안 보낼 수 있는 슈퍼 좋아요를 모두 사용함 (→ 429)
 */
public class SuperLikeLimitExceededException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SuperLikeLimitExceededException(int limit, Date refillAt) {
        super("이번 주 슈퍼 좋아요(" + limit + "개)를 모두 사용했어요."
                + (refillAt == null ? "" : " " + new SimpleDateFormat("M월 d일 HH:mm").format(refillAt) + "에 다시 충전돼요."));
    }
}
