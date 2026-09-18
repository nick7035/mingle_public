package com.mingle.service;

import com.mingle.vo.UserVO;

/**
 * 계정 관리 (휴면 / 탈퇴 / 비밀번호 변경 / 자동 휴면)
 * 계정 상태 규칙은 type.AccountStatus
 */
public interface AccountService {

    /** 휴면 전환 (추천에 보이지 않는다, 다시 로그인하거나 해제하면 ACTIVE) */
    void pause(int userId);

    /** 휴면 해제 */
    void unpause(int userId);

    /** 탈퇴 (7일 안에 다시 로그인하면 복구된다) */
    void withdraw(int userId);

    /**
     * 비밀번호 변경 (현재 비밀번호 확인)
     * 틀렸거나 새 비밀번호가 조건에 맞지 않으면 IllegalArgumentException
     * 카카오로 가입한 계정은 비밀번호가 없어 바꿀 수 없다
     */
    void changePassword(int userId, String currentPassword, String newPassword, String newPasswordConfirm);

    /**
     * 복구 기간이 지난 탈퇴 계정의 이메일 / 카카오 ID / 휴대폰 / 닉네임을 가린다 (schedule.AccountTask)
     * 같은 이메일, 카카오 계정, 닉네임으로 다시 가입할 수 있게 된다.
     *
     * @return 정리한 계정 수
     */
    int releaseExpiredWithdrawals();

    /**
     * 이 회원이 복구 기간이 지난 탈퇴 계정이면 바로 가린다 (가입하는 순간, 매일 정리 전이어도 재가입되게)
     *
     * @return 가렸으면 true (이메일 / 카카오 ID가 비었으니 새로 가입해도 된다)
     */
    boolean releaseIfExpiredWithdrawal(UserVO user);

    /**
     * 오래 접속하지 않은 회원을 휴면으로 (schedule.AccountTask)
     *
     * @return 휴면으로 바뀐 회원 수
     */
    int pauseDormantAccounts();
}
