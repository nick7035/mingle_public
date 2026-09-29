package com.mingle.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.CleanupLogResponse;
import com.mingle.dto.CleanupRequest;
import com.mingle.dto.CleanupTableResponse;
import com.mingle.dto.CleanupTaskResponse;
import com.mingle.mapper.AdminCleanupMapper;
import com.mingle.type.CleanupTask;
import com.mingle.util.TransactionUtils;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class AdminCleanupServiceImpl implements AdminCleanupService {

    private static final String CONFIRM_TEXT = "삭제";
    private static final int LOG_SIZE = 20;

    /**
     * 테이블 현황에 보여줄 테이블 (그룹 이름, 테이블...)
     * AdminCleanupMapper.countRows에 ${}로 들어가므로 여기 적힌 이름만 쓴다
     */
    private static final String[][] TABLE_GROUPS = {
        { "회원", "mingle_users", "mingle_user_profiles", "mingle_profile_photos", "mingle_user_interests", "mingle_auth" },
        { "매칭 · 채팅", "mingle_swipes", "mingle_matches", "mingle_chat_messages", "mingle_blocks",
                "mingle_group_chats", "mingle_group_chat_members", "mingle_group_chat_messages" },
        { "피드 · 모임", "mingle_feeds", "mingle_feed_comments", "mingle_feed_likes",
                "mingle_feed_meetups", "mingle_feed_meetup_members", "mingle_weekly_rewards" },
        { "운영 · 결제", "mingle_notifications", "mingle_notices", "mingle_reports", "mingle_support_tickets",
                "mingle_boosts", "mingle_subscriptions", "mingle_payments", "mingle_products" },
    };

    @Autowired
    private AdminCleanupMapper cleanupMapper;

    @Autowired
    private AdminUserService adminUserService;

    @Autowired
    private FileStorageService fileStorageService;


    @Override
    @Transactional(readOnly = true)
    public List<CleanupTableResponse> getTables() {

        List<CleanupTableResponse> tables = new ArrayList<>();

        for (String[] group : TABLE_GROUPS) {
            for (int i = 1; i < group.length; i++) {

                int rows;
                try {
                    rows = cleanupMapper.countRows(group[i]);

                } catch (RuntimeException e) {
                    // 아직 SQL을 실행하지 않아 테이블이 없는 경우 등 (화면에는 "없음")
                    log.warn("테이블 행 수 조회 실패 - " + group[i] + ": " + e.getMessage());
                    rows = -1;
                }
                tables.add(new CleanupTableResponse(group[0], group[i], rows));
            }
        }
        return tables;
    }


    @Override
    @Transactional(readOnly = true)
    public List<CleanupTaskResponse> getTasks() {

        List<CleanupTaskResponse> tasks = new ArrayList<>();

        for (CleanupTask task : CleanupTask.values()) {

            int days = task.resolveDays(null);
            tasks.add(CleanupTaskResponse.of(task, days, count(task, days)));
        }
        return tasks;
    }


    @Override
    @Transactional(readOnly = true)
    public CleanupTaskResponse preview(String key, Integer days) {

        CleanupTask task = CleanupTask.of(key);
        int resolvedDays = task.resolveDays(days);

        CleanupTaskResponse response = CleanupTaskResponse.of(task, resolvedDays, count(task, resolvedDays));
        response.setRows(previewRows(task, resolvedDays));
        return response;
    }


    @Override
    @Transactional
    public int run(int adminId, String key, CleanupRequest request) {

        CleanupTask task = CleanupTask.of(key);

        if (request == null || !CONFIRM_TEXT.equals(request.getConfirm() == null ? null : request.getConfirm().trim())) {
            throw new IllegalArgumentException("확인 문구로 \"" + CONFIRM_TEXT + "\"를 입력해야 정리합니다.");
        }

        int days = task.resolveDays(request.getDays());
        int deleted = delete(adminId, task, days);

        cleanupMapper.insertLog(task.name(), task.getDisplayName(),
                task.getDayOptions().isEmpty() ? null : days, deleted, adminId);

        log.warn("데이터 정리 - adminId: " + adminId + ", 작업: " + task.name()
                + (days > 0 ? ", 기준 " + days + "일" : "") + ", " + deleted + "행");

        return deleted;
    }


    @Override
    @Transactional(readOnly = true)
    public List<CleanupLogResponse> getLogs() {

        try {
            return cleanupMapper.selectRecentLogs(LOG_SIZE);

        } catch (RuntimeException e) {
            // docs/sql/2026-09-29_cleanup_logs.sql을 아직 실행하지 않은 경우
            log.warn("정리 기록 조회 실패: " + e.getMessage());
            return Collections.emptyList();
        }
    }


    /* ================= 작업별 SQL 연결 ================= */

    private int count(CleanupTask task, int days) {

        switch (task) {
            case READ_NOTIFICATIONS:      return cleanupMapper.countReadNotifications(days);
            case DESTROYED_CHAT_MESSAGES: return cleanupMapper.countDestroyedChatMessages(days);
            case EMPTY_GROUP_CHATS:       return cleanupMapper.countEmptyGroupChats();
            case ORPHAN_NOTIFICATIONS:    return cleanupMapper.countOrphanNotifications();
            case EXPIRED_BOOSTS:          return cleanupMapper.countExpiredBoosts(days);
            case PROCESSED_REPORTS:       return cleanupMapper.countProcessedReports(days);
            case RESOLVED_TICKETS:        return cleanupMapper.countResolvedTickets(days);
            case DUMMY_USERS:             return cleanupMapper.countDummyUsers();
            default: throw new IllegalArgumentException("없는 정리 작업입니다.");
        }
    }

    private List<Map<String, Object>> previewRows(CleanupTask task, int days) {

        switch (task) {
            case READ_NOTIFICATIONS:      return cleanupMapper.previewReadNotifications(days);
            case DESTROYED_CHAT_MESSAGES: return cleanupMapper.previewDestroyedChatMessages(days);
            case EMPTY_GROUP_CHATS:       return cleanupMapper.previewEmptyGroupChats();
            case ORPHAN_NOTIFICATIONS:    return cleanupMapper.previewOrphanNotifications();
            case EXPIRED_BOOSTS:          return cleanupMapper.previewExpiredBoosts(days);
            case PROCESSED_REPORTS:       return cleanupMapper.previewProcessedReports(days);
            case RESOLVED_TICKETS:        return cleanupMapper.previewResolvedTickets(days);
            case DUMMY_USERS:             return cleanupMapper.previewDummyUsers();
            default: throw new IllegalArgumentException("없는 정리 작업입니다.");
        }
    }

    private int delete(int adminId, CleanupTask task, int days) {

        switch (task) {
            case READ_NOTIFICATIONS:
                return cleanupMapper.deleteReadNotifications(days);

            case DESTROYED_CHAT_MESSAGES: {
                // DB에서 지우고 나면 경로를 알 수 없으므로 먼저 모아 두고, 커밋된 뒤에 파일을 지운다
                List<String> files = cleanupMapper.selectDestroyedChatFileUrls(days);
                int deleted = cleanupMapper.deleteDestroyedChatMessages(days);
                TransactionUtils.afterCommit(() -> files.forEach(fileStorageService::delete));
                return deleted;
            }

            case EMPTY_GROUP_CHATS:
                cleanupMapper.deleteEmptyGroupChatNotifications();
                return cleanupMapper.deleteEmptyGroupChats();

            case ORPHAN_NOTIFICATIONS:
                return cleanupMapper.deleteOrphanNotifications();

            case EXPIRED_BOOSTS:
                return cleanupMapper.deleteExpiredBoosts(days);

            case PROCESSED_REPORTS:
                return cleanupMapper.deleteProcessedReports(days);

            case RESOLVED_TICKETS:
                return cleanupMapper.deleteResolvedTickets(days);

            case DUMMY_USERS: {
                // 회원 관리의 완전 삭제와 같은 순서로 (같은 트랜잭션에 묶여 한 명이라도 실패하면 모두 되돌린다)
                List<Integer> userIds = cleanupMapper.selectDummyUserIds();
                userIds.forEach(userId -> adminUserService.deleteUser(adminId, userId));
                return userIds.size();
            }

            default:
                throw new IllegalArgumentException("없는 정리 작업입니다.");
        }
    }
}
