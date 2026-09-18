package com.mingle.type;

/**
 * 고객 문의 분류 (mingle_support_tickets.category, ck_tickets_category)
 */
public enum SupportCategory {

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

    /** 화면에서 보낸 값 확인 (없는 값이면 null) */
    public static SupportCategory of(String value) {

        try {
            return (value == null) ? null : valueOf(value);

        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
