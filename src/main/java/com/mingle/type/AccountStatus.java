package com.mingle.type;

import java.util.Date;

/**
 * 계정 상태 (mingle_users.status, ck_users_status)
 *
 * ACTIVE    : 정상
 * PAUSED    : 휴면 (직접 전환했거나 30일 미접속). 추천에 보이지 않고, 다시 로그인하면 ACTIVE로 돌아온다
 * BANNED    : 정지 (로그인 불가). suspended_until이 있으면 그 시각이 지나면 다시 로그인할 수 있다
 * WITHDRAWN : 탈퇴. 탈퇴 후 7일 안에 로그인하면 복구되고, 지나면 로그인할 수 없다
 */
public enum AccountStatus {

    ACTIVE,
    PAUSED,
    BANNED,
    WITHDRAWN;

    /** 탈퇴 후 로그인으로 복구할 수 있는 기간 (일) */
    public static final int WITHDRAW_RESTORE_DAYS = 7;

    /** 이 기간 동안 로그인하지 않으면 자동 휴면 (일) */
    public static final int DORMANT_DAYS = 30;

    private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;


    /** 복구 기간이 지난 탈퇴 계정의 이메일 / 닉네임에 쓰는 표시 (다시 가입할 수 있게 원래 값을 비운다) */
    public static final String MASKED_EMAIL_DOMAIN = "@withdrawn.local";
    public static final String MASKED_NICKNAME_PREFIX = "탈퇴회원";

    /** 복구 기간이 지난 탈퇴 계정인지 (이메일 / 카카오 계정 / 닉네임을 비워 재가입을 허용한다) */
    public static boolean isExpiredWithdrawal(String status, Date withdrawnAt) {
        return of(status) == WITHDRAWN && !canLogin(status, withdrawnAt, null);
    }

    /**
     * 로그인할 수 있는 상태인지
     * (휴면 / 복구 가능한 탈퇴 / 기간이 끝난 정지는 로그인하면서 ACTIVE로 되돌린다 - AuthService.onLoginSuccess)
     */
    public static boolean canLogin(String status, Date withdrawnAt, Date suspendedUntil) {

        AccountStatus accountStatus = of(status);

        if (accountStatus == ACTIVE || accountStatus == PAUSED) {
            return true;
        }

        if (accountStatus == WITHDRAWN && withdrawnAt != null) {
            return System.currentTimeMillis() - withdrawnAt.getTime() <= WITHDRAW_RESTORE_DAYS * DAY_MILLIS;
        }

        if (accountStatus == BANNED && suspendedUntil != null) {
            return System.currentTimeMillis() >= suspendedUntil.getTime();
        }

        return false;
    }

    /** 아직 정지 중인지 (기간이 끝난 정지는 false, 영구 정지는 true) */
    public static boolean isSuspended(String status, Date suspendedUntil) {

        return of(status) == BANNED
                && (suspendedUntil == null || System.currentTimeMillis() < suspendedUntil.getTime());
    }

    /** 모르는 값이면 로그인할 수 없도록 BANNED로 본다 */
    public static AccountStatus of(String status) {

        try {
            return valueOf(status);

        } catch (RuntimeException e) {
            return BANNED;
        }
    }
}
