package com.mingle.type;

/** 신고 사유별 운영 우선순위 */
public enum ReportSeverity {

    LEVEL_1("경미한 위반", "욕설·비방·스팸은 반복 여부에 따라 1일부터 30일까지 단계적으로 제재"),
    LEVEL_2("중대 위반", "도용·부적절 콘텐츠·미성년 의심은 증빙 검토 후 즉시 정지 검토"),
    LEVEL_3("원 스트라이크", "음란물·사기·약물 관련 신고는 즉시 차단 검토"),
    MANUAL("운영자 재량", "기타 신고는 증빙을 확인한 뒤 운영자가 판단");

    private final String displayName;
    private final String guidance;

    ReportSeverity(String displayName, String guidance) {
        this.displayName = displayName;
        this.guidance = guidance;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getGuidance() {
        return guidance;
    }

    public static ReportSeverity of(String value) {
        try {
            return value == null ? null : valueOf(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}