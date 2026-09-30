package com.mingle.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.ActivitySettingResponse;
import com.mingle.exception.SubscriptionRequiredException;
import com.mingle.mapper.UserMapper;
import com.mingle.type.AccountStatus;
import com.mingle.type.SubscriptionTier;
import com.mingle.vo.UserVO;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class AccountServiceImpl implements AccountService {

    /** 비밀번호 최소 길이 (가입과 같다) */
    private static final int MIN_PASSWORD_LENGTH = 8;

    @Autowired
    private UserMapper userMapper;

    /** security-context.xml의 bcryptPasswordEncoder */
    @Autowired
    private PasswordEncoder passwordEncoder;

    /** 접속 상태 숨기기는 골드 이상 */
    @Autowired
    private SubscriptionService subscriptionService;

    @Override
    @Transactional
    public void pause(int userId) {

        userMapper.updateAccountStatus(userId, AccountStatus.PAUSED.name());

        log.info("휴면 전환 - userId: " + userId);
    }

    @Override
    @Transactional
    public void unpause(int userId) {

        userMapper.updateAccountStatus(userId, AccountStatus.ACTIVE.name());

        log.info("휴면 해제 - userId: " + userId);
    }

    @Override
    @Transactional
    public void withdraw(int userId) {

        userMapper.updateAccountStatus(userId, AccountStatus.WITHDRAWN.name());

        log.info("회원 탈퇴 - userId: " + userId);
    }

    @Override
    @Transactional
    public void changePassword(int userId, String currentPassword, String newPassword, String newPasswordConfirm) {

        UserVO user = userMapper.selectUserById(userId);

        if (user == null) {
            throw new IllegalArgumentException("회원 정보를 찾을 수 없습니다.");
        }

        if (user.getKakaoId() != null) {
            throw new IllegalArgumentException("카카오로 가입한 계정은 비밀번호가 없어 바꿀 수 없어요.");
        }

        if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("현재 비밀번호가 올바르지 않습니다.");
        }

        if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("새 비밀번호는 " + MIN_PASSWORD_LENGTH + "자 이상이어야 합니다.");
        }

        if (!newPassword.equals(newPasswordConfirm)) {
            throw new IllegalArgumentException("새 비밀번호가 서로 다릅니다.");
        }

        userMapper.updatePassword(userId, passwordEncoder.encode(newPassword));

        log.info("비밀번호 변경 - userId: " + userId);
    }

    @Override
    @Transactional(readOnly = true)
    public ActivitySettingResponse getActivitySetting(int userId) {

        return new ActivitySettingResponse(
                userMapper.selectHideActivity(userId),
                canHideActivity(userId));
    }

    @Override
    @Transactional
    public void setHideActivity(int userId, boolean hidden) {

        if (hidden && !canHideActivity(userId)) {
            throw new SubscriptionRequiredException("접속 상태 숨기기는 골드 이상 구독 회원만 쓸 수 있어요.");
        }

        userMapper.updateHideActivity(userId, hidden);

        log.info("접속 상태 숨기기 " + (hidden ? "켬" : "끔") + " - userId: " + userId);
    }

    private boolean canHideActivity(int userId) {
        return subscriptionService.getTier(userId).getLevel() >= SubscriptionTier.GOLD.getLevel();
    }

    @Override
    @Transactional
    public int releaseExpiredWithdrawals() {

        int count = 0;

        for (int userId : userMapper.selectExpiredWithdrawnUserIds(AccountStatus.WITHDRAW_RESTORE_DAYS)) {
            mask(userId);
            count++;
        }

        return count;
    }

    @Override
    @Transactional
    public boolean releaseIfExpiredWithdrawal(UserVO user) {

        if (user == null || !AccountStatus.isExpiredWithdrawal(user.getStatus(), user.getWithdrawnAt())) {
            return false;
        }

        mask(user.getId());
        return true;
    }

    private void mask(int userId) {

        userMapper.updateMaskedAccount(userId);
        userMapper.updateMaskedNickname(userId);

        log.info("탈퇴 계정 정리 (이메일 / 닉네임 가림) - userId: " + userId);
    }

    @Override
    @Transactional
    public int pauseDormantAccounts() {
        return userMapper.updateDormantAccounts(AccountStatus.DORMANT_DAYS);
    }
}
