package com.mingle.type;

/**
 * 신고 사유 (mingle_reports.reason, ck_reports_reason)
 */
public enum ReportReason {

    FAKE_PROFILE("가짜 프로필 / 도용 사진"),
    INAPPROPRIATE_CONTENT("부적절한 사진 · 메시지"),
    HARASSMENT("욕설 · 희롱"),
    SPAM_AD("스팸 · 광고"),
    UNDERAGE("미성년자로 의심"),
    ETC("기타");

    private final String displayName;

    ReportReason(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** 화면에서 보낸 값 확인 (없는 값이면 null) */
    public static ReportReason of(String value) {

        try {
            return (value == null) ? null : valueOf(value);

        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
