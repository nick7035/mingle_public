package com.mingle.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.AdminUserResponse;
import com.mingle.dto.PageResponse;
import com.mingle.mapper.AdminUserMapper;
import com.mingle.util.TransactionUtils;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class AdminUserServiceImpl implements AdminUserService {

    private static final int PAGE_SIZE = 30;

    @Autowired
    private AdminUserMapper adminUserMapper;

    @Autowired
    private FileStorageService fileStorageService;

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
}
