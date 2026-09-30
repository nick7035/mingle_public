package com.mingle.type;

/**
 * 고객 문의 분류 (mingle_support_tickets.category, ck_tickets_category)
 */
public enum SupportCategory {

    ACCOUNT_SUSPENDED("계정 정지 문의"),   // 로그인 전 고객센터에서만 고른다
    USAGE("이용 방법"),
    BUG("오류 신고"),
    PAYMENT("결제 / 구독"),
    ETC("기타");

    private final String displayName;

    SupportCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** 로그인한 회원의 고객센터에서도 고를 수 있는 분류인지 (정지된 회원은 로그인할 수 없다) */
    public boolean isForMember() {
        return this != ACCOUNT_SUSPENDED;
    }

    /** 화면에서 보낸 값 확인 (없는 값이면 null) */
    public static SupportCategory of(String value) {

        try {
            return (value == null) ? null : valueOf(value);

        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
