package com.mingle.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.AdminUserResponse;
import com.mingle.dto.CommentResponse;
import com.mingle.dto.FeedResponse;
import com.mingle.dto.PageResponse;
import com.mingle.dto.SwipeResetResponse;
import com.mingle.dto.TestSwipeResetResponse;
import com.mingle.mapper.AdminUserMapper;
import com.mingle.mapper.FeedMapper;
import com.mingle.util.TransactionUtils;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class AdminUserServiceImpl implements AdminUserService {

    private static final int PAGE_SIZE = 30;

    @Autowired
    private AdminUserMapper adminUserMapper;

    @Autowired
    private FeedMapper feedMapper;

    @Autowired
    private FileStorageService fileStorageService;

    /** 피드에서 정지할 때도 신고 처리와 같은 누적 정지 규칙을 쓴다 */
    @Autowired
    private ReportService reportService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> getUsers(String keyword, int page) {

        String search = (keyword == null) ? null : keyword.trim();
        int offset = PageResponse.toOffset(page, PAGE_SIZE);

        return PageResponse.of(
                adminUserMapper.selectUsers(search, offset, PAGE_SIZE),
                Math.max(page, 1),
                PAGE_SIZE,
                adminUserMapper.countUsers(search));
    }

    @Override
    @Transactional
    public AdminUserResponse updateUserStatus(int adminId, int userId, String status) {

        if (adminId == userId) {
            throw new IllegalArgumentException("자기 자신의 상태는 변경할 수 없습니다.");
        }

        if (!"ACTIVE".equals(status) && !"BANNED".equals(status) && !"WITHDRAWN".equals(status)) {
            throw new IllegalArgumentException("변경할 수 없는 회원 상태입니다.");
        }

        AdminUserResponse user = adminUserMapper.selectUser(userId);

        if (user == null) {
            throw new IllegalArgumentException("없는 회원입니다.");
        }

        if (user.isAdmin()) {
            throw new IllegalArgumentException("관리자 계정의 상태는 변경할 수 없습니다.");
        }

        if ("WITHDRAWN".equals(user.getStatus())) {
            throw new IllegalArgumentException("탈퇴 회원의 상태는 변경할 수 없습니다.");
        }

        if (adminUserMapper.updateUserStatus(userId, status) == 0) {
            throw new IllegalArgumentException("탈퇴 회원의 상태는 변경할 수 없습니다.");
        }

        return adminUserMapper.selectUser(userId);
    }

    @Override
    @Transactional
    public AdminUserResponse banUser(int adminId, int userId, String reason, Integer days,
            Integer feedId, Integer commentId) {

        if (userId <= 0 || adminId == userId) {
            throw new IllegalArgumentException("정지할 회원을 확인해 주세요.");
        }

        String normalizedReason = reason == null ? "" : reason.trim();
        if (normalizedReason.isEmpty() || normalizedReason.length() > 500) {
            throw new IllegalArgumentException("정지 사유를 1~500자로 입력해 주세요.");
        }

        if (days != null && days != 1 && days != 7 && days != 30) {
            throw new IllegalArgumentException("정지 기간은 1일, 7일, 30일 또는 영구 정지만 선택할 수 있습니다.");
        }

        if (feedId == null && commentId == null) {
            throw new IllegalArgumentException("정지할 게시물 또는 댓글을 확인해 주세요.");
        }

        AdminUserResponse user = adminUserMapper.selectUser(userId);
        if (user == null) {
            throw new IllegalArgumentException("없는 회원입니다.");
        }
        if (user.isAdmin()) {
            throw new IllegalArgumentException("관리자 계정은 정지할 수 없습니다.");
        }
        if ("WITHDRAWN".equals(user.getStatus())) {
            throw new IllegalArgumentException("탈퇴 회원은 정지할 수 없습니다.");
        }

        if (commentId != null) {
            CommentResponse comment = feedMapper.selectComment(commentId);
            if (comment == null || comment.getUserId() != userId || comment.isDeleted()
                    || (feedId != null && comment.getFeedId() != feedId)) {
                throw new IllegalArgumentException("정지 대상 댓글을 확인해 주세요.");
            }
            if (feedMapper.markCommentAdminDeleted(commentId, userId) == 0) {
                throw new IllegalArgumentException("정지 대상 댓글을 변경할 수 없습니다.");
            }
        } else {
            FeedResponse feed = feedMapper.selectFeed(adminId, feedId);
            if (feed == null || feed.getUserId() != userId || feed.isAdminDeleted()) {
                throw new IllegalArgumentException("정지 대상 게시물을 확인해 주세요.");
            }
            if (feedMapper.markFeedAdminDeleted(feedId, userId) == 0) {
                throw new IllegalArgumentException("정지 대상 게시물을 변경할 수 없습니다.");
            }
            TransactionUtils.afterCommit(() -> fileStorageService.delete(feed.getImageUrl()));
        }

        // 신고 처리와 같은 규칙으로 정지 (누적 정지일 반영) + 이 글 / 댓글에 들어와 있던 대기 신고도 함께 해결
        reportService.banForContent(userId, days, normalizedReason,
                commentId != null ? "COMMENT" : "FEED",
                commentId != null ? commentId : feedId);

        return adminUserMapper.selectUser(userId);
    }

    @Override
    @Transactional
    public AdminUserResponse deleteUser(int adminId, int userId) {

        if (adminId == userId) {
            throw new IllegalArgumentException("자기 자신은 삭제할 수 없습니다.");
        }

        AdminUserResponse user = adminUserMapper.selectUser(userId);

        if (user == null) {
            throw new IllegalArgumentException("없는 회원입니다.");
        }

        if (user.isAdmin()) {
            throw new IllegalArgumentException("관리자 계정은 삭제할 수 없습니다.");
        }

        // DB에서 지우고 나면 경로를 알 수 없으므로 먼저 모아 둔다
        List<String> files = new ArrayList<>();
        files.addAll(adminUserMapper.selectProfilePhotoUrls(userId));
        files.addAll(adminUserMapper.selectFeedImageUrls(userId));
        files.addAll(adminUserMapper.selectChatFileUrls(userId));

        // FK 순서 (자식 → 부모)
        adminUserMapper.deleteNotifications(userId);
        adminUserMapper.deleteChatMessages(userId);
        adminUserMapper.deleteMatches(userId);
        adminUserMapper.deleteSwipes(userId);
        adminUserMapper.deleteFeedLikes(userId);
        adminUserMapper.deleteFeedComments(userId);
        adminUserMapper.deleteFeeds(userId);
        adminUserMapper.deleteBlocks(userId);
        adminUserMapper.deleteReports(userId);
        adminUserMapper.deleteSupportTickets(userId);
        adminUserMapper.deleteWeeklyRewards(userId);
        adminUserMapper.deleteBoosts(userId);
        adminUserMapper.deleteSubscriptions(userId);
        adminUserMapper.deletePayments(userId);
        adminUserMapper.deleteProfilePhotos(userId);
        adminUserMapper.deleteUserInterests(userId);
        adminUserMapper.deleteProfile(userId);
        adminUserMapper.deleteAuth(userId);
        adminUserMapper.deleteUser(userId);

        // 파일은 DB 삭제가 확정된 뒤에 지운다 (롤백되면 파일은 남아야 한다)
        TransactionUtils.afterCommit(() -> files.forEach(fileStorageService::delete));

        // 누가 누구를 지웠는지는 나중에 확인할 수 있게 남긴다
        log.warn("회원 완전 삭제 - adminId: " + adminId + ", userId: " + userId
                + ", email: " + user.getEmail() + ", 파일 " + files.size() + "개");

        return user;
    }


    /* ================================================================
       스와이프 초기화 (테스트용)
       ================================================================ */

    @Override
    @Transactional(readOnly = true)
    public SwipeResetResponse getSwipeCounts(int userId) {

        requireUser(userId);

        return new SwipeResetResponse(
                adminUserMapper.countSentSwipes(userId),
                adminUserMapper.countReceivedSwipes(userId));
    }

    @Override
    @Transactional
    public SwipeResetResponse resetSwipes(int userId, boolean sent, boolean received) {

        if (!sent && !received) {
            throw new IllegalArgumentException("지울 항목을 골라 주세요.");
        }

        requireUser(userId);

        int sentCount = 0;
        int receivedCount = 0;

        if (sent) {
            sentCount = adminUserMapper.deleteSentSwipes(userId);

            // 오늘의 추천은 이미 스와이프한 회원을 빼고 뽑으므로 다시 뽑게 한다
            adminUserMapper.deleteTopPicks(userId);
        }

        if (received) {
            receivedCount = adminUserMapper.deleteReceivedSwipes(userId);
        }

        log.info("스와이프 초기화 - userId: " + userId + ", 보낸 " + sentCount + "건, 받은 " + receivedCount + "건");

        return new SwipeResetResponse(sentCount, receivedCount);
    }

    @Override
    @Transactional(readOnly = true)
    public TestSwipeResetResponse getTestSwipeCounts() {

        return new TestSwipeResetResponse(
                adminUserMapper.countTestUsers(),
                adminUserMapper.countTestSwipes());
    }

    @Override
    @Transactional
    public TestSwipeResetResponse resetTestSwipes() {

        int users = adminUserMapper.countTestUsers();
        int swipes = adminUserMapper.deleteTestSwipes();

        adminUserMapper.deleteTestTopPicks();

        log.info("테스트 계정 전체 스와이프 초기화 - " + users + "명, " + swipes + "건");

        return new TestSwipeResetResponse(users, swipes);
    }

    private void requireUser(int userId) {

        if (adminUserMapper.selectUser(userId) == null) {
            throw new IllegalArgumentException("없는 회원입니다.");
        }
    }
}
