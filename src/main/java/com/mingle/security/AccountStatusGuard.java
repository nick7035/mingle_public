package com.mingle.security;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;

import com.mingle.mapper.UserMapper;
import com.mingle.type.AccountStatus;
import com.mingle.vo.UserVO;

/**
 * 로그인한 회원이 지금도 활동할 수 있는 계정인지 (security-context.xml에 빈 등록)
 *
 * 로그인할 때만 정지 / 탈퇴를 확인하면 이미 로그인해 있던 회원은 로그아웃할 때까지 계속 활동할 수 있다.
 * 그래서 요청마다(AccountStatusFilter) / STOMP 전송마다(ChatMessageController) 여기서 다시 확인한다.
 *
 * 요청마다 DB를 읽지 않도록 회원별 결과를 CACHE_MILLIS 동안 기억한다
 * (정지는 늦어도 그 시간 안에 반영된다).
 */
public class AccountStatusGuard {

    private static final long CACHE_MILLIS = 5_000;

    @Autowired
    private UserMapper userMapper;

    /** 회원 ID → 마지막 확인 결과 */
    private final Map<Integer, Checked> cache = new ConcurrentHashMap<>();

    /** 계속 활동할 수 있으면 true (정지 중 / 복구 기간이 지난 탈퇴 / 없는 회원이면 false) */
    public boolean canAct(int userId) {

        long now = System.currentTimeMillis();
        Checked checked = cache.get(userId);

        if (checked != null && now - checked.at < CACHE_MILLIS) {
            return checked.allowed;
        }

        UserVO user = userMapper.selectUserById(userId);

        // 탈퇴 직후(복구 가능 기간)에는 로그아웃 처리가 따로 되므로 로그인 규칙(canLogin)을 그대로 쓴다
        boolean allowed = user != null
                && AccountStatus.canLogin(user.getStatus(), user.getWithdrawnAt(), user.getSuspendedUntil());

        cache.put(userId, new Checked(allowed, now));

        return allowed;
    }

    private static final class Checked {

        private final boolean allowed;
        private final long at;

        private Checked(boolean allowed, long at) {
            this.allowed = allowed;
            this.at = at;
        }
    }
}
