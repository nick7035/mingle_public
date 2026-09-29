package com.mingle.type;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 관리자 데이터 정리 작업 (/admin/database)
 *
 * dayOptions가 비어 있으면 기준일 없이 조건에 맞는 것을 모두 지운다.
 * previewColumns는 미리보기 표의 열 (AdminCleanupMapper.xml의 preview 별칭과 맞춘다)
 */
public enum CleanupTask {

    READ_NOTIFICATIONS(
            "읽은 알림",
            "읽음 처리된 알림 중 받은 지 기준일이 지난 것",
            "mingle_notifications",
            days(7, 30, 90), 30, false,
            "id", "user_id", "noti_type", "content", "created_at"),

    DESTROYED_CHAT_MESSAGES(
            "끝난 매칭의 1:1 채팅",
            "두 사람 모두 나간 매칭에서 처음 나간 지 기준일이 지난 대화의 메시지 (첨부 파일 포함)",
            "mingle_chat_messages",
            days(30, 90), 30, false,
            "id", "match_id", "sender_id", "message_type", "created_at"),

    EMPTY_GROUP_CHATS(
            "빈 단체 채팅방",
            "멤버가 모두 나간 모임 채팅방 (남은 메시지와 개설 알림도 함께)",
            "mingle_group_chats · messages",
            days(), 0, false,
            "id", "title", "message_count", "created_at"),

    ORPHAN_NOTIFICATIONS(
            "대상이 사라진 알림",
            "눌러도 열 곳이 없는 알림 (지워진 피드 / 매칭 / 공지 / 단체 채팅방)",
            "mingle_notifications",
            days(), 0, false,
            "id", "user_id", "noti_type", "target_id", "created_at"),

    EXPIRED_BOOSTS(
            "만료된 부스트",
            "끝난 지 기준일이 지난 부스트 기록",
            "mingle_boosts",
            days(7, 30), 30, false,
            "id", "user_id", "started_at", "ends_at"),

    PROCESSED_REPORTS(
            "처리 끝난 신고",
            "대기 중이 아닌 신고 중 처리한 지 기준일이 지난 것",
            "mingle_reports",
            days(90, 180), 90, false,
            "id", "reporter_id", "target_id", "status", "processed_at"),

    RESOLVED_TICKETS(
            "답변 끝난 문의",
            "답변 완료(RESOLVED)된 문의 중 답변한 지 기준일이 지난 것 (답변 대기 문의는 지우지 않는다)",
            "mingle_support_tickets",
            days(30, 90, 180), 90, false,
            "id", "user_id", "category", "title", "answered_at"),

    DUMMY_USERS(
            "더미 회원",
            "docs/dummy_users.sql로 넣은 테스트 회원 (dummy*@mingle.test). 회원 관리의 완전 삭제와 같은 방식으로 관련 데이터와 사진 파일까지 지운다",
            "mingle_users 외 관련 테이블 전부",
            days(), 0, true,
            "id", "email", "nickname", "created_at");


    private final String displayName;
    private final String description;
    private final String tables;
    private final List<Integer> dayOptions;
    private final int defaultDays;
    private final boolean danger;          // 화면에서 "되돌릴 수 없음 · 큰 작업"으로 표시
    private final List<String> previewColumns;

    CleanupTask(String displayName, String description, String tables,
                List<Integer> dayOptions, int defaultDays, boolean danger, String... previewColumns) {

        this.displayName = displayName;
        this.description = description;
        this.tables = tables;
        this.dayOptions = dayOptions;
        this.defaultDays = defaultDays;
        this.danger = danger;
        this.previewColumns = Collections.unmodifiableList(Arrays.asList(previewColumns));
    }

    private static List<Integer> days(Integer... values) {
        return Collections.unmodifiableList(Arrays.asList(values));
    }

    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
    public String getTables() { return tables; }
    public List<Integer> getDayOptions() { return dayOptions; }
    public int getDefaultDays() { return defaultDays; }
    public boolean isDanger() { return danger; }
    public List<String> getPreviewColumns() { return previewColumns; }

    /**
     * 화면에서 보낸 기준일 확인 (기준일이 없는 작업은 0, 고를 수 없는 값이면 IllegalArgumentException)
     * days가 null이면 기본값
     */
    public int resolveDays(Integer days) {

        if (dayOptions.isEmpty()) {
            return 0;
        }
        if (days == null) {
            return defaultDays;
        }
        if (!dayOptions.contains(days)) {
            throw new IllegalArgumentException("고를 수 없는 기준일입니다: " + days + "일");
        }
        return days;
    }

    /** 화면에서 보낸 값 확인 (없는 작업이면 IllegalArgumentException) */
    public static CleanupTask of(String value) {

        try {
            return valueOf(value);

        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("없는 정리 작업입니다.");
        }
    }
}
