package com.mingle.type;

/**
 * 신고 사유 (mingle_reports.reason_type)
 * 기존 mingle_reports에 이미 쓰이던 코드(FAKE_PROFILE / INAPPROPRIATE / ABUSE / SPAM / ETC)와 맞춘다
 */
public enum ReportReason {

    FAKE_PROFILE("가짜 프로필 / 도용 사진"),
    INAPPROPRIATE("부적절한 사진 · 메시지"),
    ABUSE("욕설 · 희롱"),
    SPAM("스팸 · 광고"),
    UNDERAGE("미성년자로 의심"),
    SEXUAL_CONTENT("음란물 유포"),
    FRAUD("사기 / 금전 요구"),
    DRUGS("약물 관련 위반"),
    ETC("기타");

    private final String displayName;

    ReportReason(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ReportSeverity getSeverity() {

        switch (this) {
            case ABUSE:
            case SPAM:
                return ReportSeverity.LEVEL_1;
            case FAKE_PROFILE:
            case INAPPROPRIATE:
            case UNDERAGE:
                return ReportSeverity.LEVEL_2;
            case SEXUAL_CONTENT:
            case FRAUD:
            case DRUGS:
                return ReportSeverity.LEVEL_3;
            default:
                return ReportSeverity.MANUAL;
        }
    }

    public static ReportSeverity severityOf(String value) {
        ReportReason reason = of(value);
        return reason == null ? ReportSeverity.MANUAL : reason.getSeverity();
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
