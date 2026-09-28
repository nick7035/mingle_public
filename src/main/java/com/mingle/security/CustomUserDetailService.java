package com.mingle.security;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.mingle.mapper.UserMapper;
import com.mingle.type.AccountStatus;
import com.mingle.vo.UserVO;

/**
 * 로그인한 회원 정보(LoginUser) 만들기 (security-context.xml에 빈 등록)
 *
 * 비밀번호 대조는 AuthService.authenticate가 BCryptPasswordEncoder로 한다.
 * mingle_auth의 role은 USER / ADMIN이라 hasRole('USER')와 맞추려면 ROLE_ 접두사가 필요하다.
 *
 * 로그인할 수 있는 상태는 type.AccountStatus.canLogin
 * (휴면 / 7일 안의 탈퇴는 로그인되고, 성공하면 AuthService.onLoginSuccess가 ACTIVE로 되돌린다)
 */
public class CustomUserDetailService implements UserDetailsService {

    @Autowired
    private UserMapper userMapper;

    /** 이메일 로그인 */
    @Override
    public UserDetails loadUserByUsername(String email) {

        UserVO user = userMapper.selectUserByEmail(normalizeEmail(email));

        if (user == null) {
            // 없는 이메일과 틀린 비밀번호를 구분해서 알려주면 가입 여부를 확인하는 데 악용될 수 있다.
            // 그래서 두 경우 모두 같은 문구를 쓴다.
            throw new UsernameNotFoundException("이메일 또는 비밀번호가 올바르지 않습니다.");
        }

        return toLoginUser(user);
    }

    /** 확인이 끝난 회원 ID로 만든다 (이메일 로그인 / 카카오 로그인) */
    public LoginUser loadUserById(int userId) {

        UserVO user = userMapper.selectUserById(userId);

        if (user == null) {
            throw new UsernameNotFoundException("회원 정보를 찾을 수 없습니다.");
        }

        return toLoginUser(user);
    }

    private LoginUser toLoginUser(UserVO user) {

        return new LoginUser(
                user.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                AccountStatus.canLogin(user.getStatus(), user.getWithdrawnAt(), user.getSuspendedUntil()),
                getAuthorities(user.getId()));
    }

    /** mingle_auth의 권한 목록 (없으면 일반 회원으로 처리) */
    private List<GrantedAuthority> getAuthorities(int userId) {

        List<GrantedAuthority> authorities = new ArrayList<>();

        for (String role : userMapper.selectRoles(userId)) {

            if (role == null || role.trim().isEmpty()) {
                continue;
            }

            // DB에 'admin ', 'ROLE_ADMIN'처럼 들어가 있어도 ROLE_ADMIN 하나로 맞춘다
            String name = role.trim().toUpperCase();

            authorities.add(new SimpleGrantedAuthority(name.startsWith("ROLE_") ? name : "ROLE_" + name));
        }

        if (authorities.isEmpty()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        }

        return authorities;
    }

    /** 가입할 때와 같은 형태로 맞춰서 조회 (대소문자 / 공백 차이) */
    private String normalizeEmail(String email) {
        return (email == null) ? null : email.trim().toLowerCase();
    }
}
