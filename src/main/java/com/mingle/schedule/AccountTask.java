package com.mingle.schedule;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.mingle.service.AccountService;
import com.mingle.type.AccountStatus;

import lombok.extern.log4j.Log4j;

/**
 * 계정 상태 정리 (type.AccountStatus)
 *
 * 새벽 2시    : DORMANT_DAYS일 넘게 접속하지 않은 회원 → 휴면 (다시 로그인하면 ACTIVE)
 * 새벽 2시 10분 : 탈퇴 후 WITHDRAW_RESTORE_DAYS일이 지난 계정 → 이메일 / 카카오 ID / 닉네임을 가려 재가입 허용
 */
@Component
@Log4j
public class AccountTask {

    @Autowired
    private AccountService accountService;

    @Scheduled(cron = "0 0 2 * * *")
    public void pauseDormantAccounts() {

        int count = accountService.pauseDormantAccounts();

        log.info("자동 휴면 - " + count + "명 (" + AccountStatus.DORMANT_DAYS + "일 미접속)");
    }

    @Scheduled(cron = "0 10 2 * * *")
    public void releaseExpiredWithdrawals() {

        int count = accountService.releaseExpiredWithdrawals();

        log.info("탈퇴 계정 정리 - " + count + "명 (탈퇴 후 " + AccountStatus.WITHDRAW_RESTORE_DAYS + "일 경과)");
    }
}
