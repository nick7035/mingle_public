package com.mingle.service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.KakaoLoginResult;
import com.mingle.dto.KakaoProfile;
import com.mingle.dto.LoginRequest;
import com.mingle.dto.PasswordFindRequest;
import com.mingle.dto.SignupRequest;
import com.mingle.mapper.UserMapper;
import com.mingle.type.AccountStatus;
import com.mingle.vo.UserProfileVO;
import com.mingle.vo.UserVO;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class AuthServiceImpl implements AuthService {

    /** 비밀번호 최소 길이 */
    private static final int MIN_PASSWORD_LENGTH = 8;

    /** 임시 비밀번호 길이 */
    private static final int TEMP_PASSWORD_LENGTH = 8;

    /** 가입 시 부여하는 권한 (mingle_auth.role, 화면에서는 ROLE_USER) */
    private static final String DEFAULT_ROLE = "USER";

    /** 카카오에서 이메일 제공에 동의하지 않았을 때 쓰는 값 (mingle_users.email이 NOT NULL + UNIQUE) */
    private static final String KAKAO_EMAIL_DOMAIN = "@kakao.local";

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ProfilePhotoService profilePhotoService;

    @Autowired
    private InterestService interestService;

    /** 복구 기간이 지난 탈퇴 계정 정리 (재가입) */
    @Autowired
    private AccountService accountService;

    /** security-context.xml의 bcryptPasswordEncoder */
    @Autowired
    private PasswordEncoder passwordEncoder;



    /* ================================================================
       회원가입
       ================================================================ */

    @Override
    @Transactional
    public int signup(SignupRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("가입 정보를 입력해 주세요.");
        }

        String email = normalizeEmail(request.getEmail());

        validatePassword(request.getPassword(), request.getPasswordConfirm());

        if (isTaken(userMapper.selectUserByEmail(email))) {
            throw new IllegalArgumentException("이미 가입된 이메일입니다.");
        }

        UserVO user = new UserVO();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));

        return createAccount(user, request);
    }

    @Override
    @Transactional
    public int signupWithKakao(KakaoProfile kakao, SignupRequest request) {

        if (kakao == null || request == null) {
            throw new IllegalArgumentException("카카오 로그인부터 다시 진행해 주세요.");
        }

        // 프로필을 입력하는 동안 다른 탭에서 가입을 마쳤을 수 있다
        if (isTaken(userMapper.selectUserByKakaoId(kakao.getKakaoId()))) {
            throw new IllegalArgumentException("이미 가입된 카카오 계정입니다. 다시 로그인해 주세요.");
        }

        String email = kakaoEmail(kakao);

        if (isTaken(userMapper.selectUserByEmail(email))) {
            throw new IllegalArgumentException("같은 이메일로 가입된 계정이 있습니다. 이메일로 로그인해 주세요.");
        }

        UserVO user = new UserVO();
        user.setKakaoId(kakao.getKakaoId());
        user.setEmail(email);

        // 카카오 계정은 비밀번호로 로그인하지 않지만 컬럼이 NOT NULL이라 아무도 모르는 값을 해시로 넣는다
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));

        return createAccount(user, request);
    }

    /**
     * 회원 → 권한 → 프로필 → 관심사 → 사진 (일반 / 카카오 가입 공통, 호출한 쪽 트랜잭션)
     * 모두 같은 트랜잭션이라 회원만 생기고 프로필이 없는 상태는 생기지 않는다.
     */
    private int createAccount(UserVO user, SignupRequest request) {

        UserProfileVO profile = new UserProfileVO();
        profile.setNickname(ProfileValidator.nickname(request.getNickname()));
        profile.setRegion(ProfileValidator.region(request.getRegion()));
        profile.setBirthDate(request.getBirthDate());
        profile.setGender(request.getGender());

        ProfileValidator.birthDateAndGender(request.getBirthDate(), request.getGender());
        ProfileValidator.fillOptions(profile, request);

        // 목록에서 고른 것 + 직접 입력해서 새로 만들거나 재사용한 것을 합쳐서 최소 개수를 확인한다
        List<Integer> interestIds = mergeInterestIds(request.getInterestIds(), request.getCustomInterestNames());
        ProfileValidator.interests(interestIds);

        user.setPhone(ProfileValidator.phone(request.getPhone()));

        // 미리 확인하지만 동시 요청은 통과할 수 있다. 최종 방어는 uk_profiles_nickname 제약이다.
        if (userMapper.countByNickname(profile.getNickname()) > 0) {
            throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");
        }

        userMapper.insertUser(user);   // selectKey로 user.id가 채워진다

        userMapper.insertAuth(user.getId(), DEFAULT_ROLE);

        profile.setUserId(user.getId());
        userMapper.insertProfile(profile);

        userMapper.insertUserInterests(user.getId(), interestIds);

        // temp에 올려 둔 사진을 profile 폴더로 옮기고 등록 (없으면 아무것도 하지 않음)
        profilePhotoService.addPhotos(user.getId(), request.getTempFileNames());

        log.info("회원가입 - userId: " + user.getId() + (user.getKakaoId() == null ? "" : " (카카오)"));

        return user.getId();
    }

    /** 목록에서 고른 ID + 직접 입력해서 찾거나 새로 만든 ID (중복 제거, 순서는 고른 순서를 따른다) */
    private List<Integer> mergeInterestIds(List<Integer> interestIds, List<String> customInterestNames) {

        Set<Integer> merged = new LinkedHashSet<>();

        if (interestIds != null) {
            merged.addAll(interestIds);
        }
        merged.addAll(interestService.resolveCustomInterestIds(customInterestNames));

        return new ArrayList<>(merged);
    }


    /* ================================================================
       카카오 로그인 / 로그인 후 처리
       ================================================================ */

    @Override
    @Transactional(readOnly = true)
    public KakaoLoginResult kakaoLogin(KakaoProfile kakao) {

        UserVO user = userMapper.selectUserByKakaoId(kakao.getKakaoId());

        // 없거나 복구 기간이 지난 탈퇴 계정이면 새로 가입 (탈퇴 계정 정리는 가입할 때 한다)
        if (user == null || isExpiredWithdrawal(user)) {

            // 카카오 이메일로 이미 일반 가입한 회원 (계정을 합치지 않고 이메일 로그인을 안내한다)
            if (kakao.getEmail() != null) {

                UserVO emailOwner = userMapper.selectUserByEmail(normalizeEmail(kakao.getEmail()));

                if (emailOwner != null && emailOwner.getId() != (user == null ? 0 : user.getId())
                        && !isExpiredWithdrawal(emailOwner)) {
                    return KakaoLoginResult.of(KakaoLoginResult.Type.EMAIL_TAKEN);
                }
            }

            return KakaoLoginResult.of(KakaoLoginResult.Type.SIGNUP);
        }

        if (!AccountStatus.canLogin(user.getStatus(), user.getWithdrawnAt(), user.getSuspendedUntil())) {
            return KakaoLoginResult.of(KakaoLoginResult.Type.DISABLED);
        }

        return KakaoLoginResult.login(user.getId());
    }

    @Override
    @Transactional
    public boolean onLoginSuccess(int userId) {

        userMapper.updateLastLoginAt(userId);

        UserVO user = userMapper.selectUserById(userId);

        // 로그인할 수 있는 상태인 것은 로그인 단계에서 이미 확인했다 (휴면 / 7일 안의 탈퇴)
        if (user != null && AccountStatus.of(user.getStatus()) != AccountStatus.ACTIVE) {

            userMapper.updateAccountStatus(userId, AccountStatus.ACTIVE.name());

            log.info("계정 복구 (" + user.getStatus() + " → ACTIVE) - userId: " + userId);
            return true;
        }

        return false;
    }


    /* ================================================================
       이메일 로그인 확인
       ================================================================ */

    @Override
    @Transactional(readOnly = true)
    public int authenticate(LoginRequest request) {

        // 없는 이메일과 틀린 비밀번호를 구분하지 않는다 (가입 여부 확인에 악용 방지)
        String wrong = "이메일 또는 비밀번호가 올바르지 않습니다.";

        if (request == null || request.getEmail() == null || request.getPassword() == null) {
            throw new BadCredentialsException(wrong);
        }

        UserVO user = userMapper.selectUserByEmail(request.getEmail().trim().toLowerCase());

        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException(wrong);
        }

        if (AccountStatus.isSuspended(user.getStatus(), user.getSuspendedUntil())) {
            String reason = user.getSuspendedReason();

            throw new DisabledException((user.getSuspendedUntil() == null
                    ? "이용이 정지된 계정입니다."
                    : new SimpleDateFormat("yyyy.MM.dd HH:mm").format(user.getSuspendedUntil())
                            + "까지 이용이 정지된 계정입니다.")
                    + (reason == null || reason.isEmpty() ? "" : "\n정지 사유 : " + reason));
        }

        if (!AccountStatus.canLogin(user.getStatus(), user.getWithdrawnAt(), user.getSuspendedUntil())) {
            throw new DisabledException("정지되었거나 탈퇴한 지 " + AccountStatus.WITHDRAW_RESTORE_DAYS
                    + "일이 지나 로그인할 수 없는 계정입니다.");
        }

        return user.getId();
    }


    /* ================================================================
       비밀번호 찾기 / 닉네임 확인
       ================================================================ */

    @Override
    @Transactional
    public String findPassword(PasswordFindRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("정보를 입력해 주세요.");
        }

        String email = normalizeEmail(request.getEmail());

        // 휴대폰 인증은 컨트롤러가 먼저 확인했다 (PhoneVerificationService.requireVerified)
        String phone = (request.getPhone() == null) ? "" : request.getPhone().replaceAll("[^0-9]", "");

        if (phone.isEmpty()) {
            throw new IllegalArgumentException("휴대폰 본인인증을 완료해 주세요.");
        }

        Integer userId = userMapper.selectUserIdByEmailAndPhone(email, phone);

        if (userId == null) {
            throw new IllegalArgumentException("일치하는 회원 정보를 찾을 수 없습니다.");
        }

        // 저장된 비밀번호는 해시라 되돌릴 수 없으므로 임시 비밀번호를 새로 발급한다
        String tempPassword = UUID.randomUUID().toString().substring(0, TEMP_PASSWORD_LENGTH);

        userMapper.updatePassword(userId, passwordEncoder.encode(tempPassword));

        log.info("임시 비밀번호 발급 - userId: " + userId);

        return tempPassword;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isNicknameAvailable(String nickname, Integer myUserId) {

        String value = ProfileValidator.nickname(nickname);

        return (myUserId == null)
                ? userMapper.countByNickname(value) == 0
                : userMapper.countByNicknameExcept(value, myUserId) == 0;
    }


    /* ================================================================
       공통
       ================================================================ */

    /**
     * 이메일 / 카카오 계정을 이미 쓰고 있는지
     * 복구 기간이 지난 탈퇴 계정이면 그 자리에서 가리고 "쓰고 있지 않음"으로 본다 (재가입 허용)
     */
    private boolean isTaken(UserVO owner) {
        return owner != null && !accountService.releaseIfExpiredWithdrawal(owner);
    }

    private boolean isExpiredWithdrawal(UserVO user) {
        return AccountStatus.isExpiredWithdrawal(user.getStatus(), user.getWithdrawnAt());
    }

    /** 대소문자와 공백 차이로 중복 가입되지 않도록 정리 */
    private String normalizeEmail(String email) {

        String value = ProfileValidator.trim(email);

        if (value.isEmpty()) {
            throw new IllegalArgumentException("이메일을 입력해 주세요.");
        }
        if (!value.contains("@")) {
            throw new IllegalArgumentException("이메일 형식이 올바르지 않습니다.");
        }
        return value.toLowerCase();
    }

    /** 카카오 계정 이메일 (동의하지 않았으면 카카오 회원 번호로 만든 값) */
    private String kakaoEmail(KakaoProfile kakao) {

        return (kakao.getEmail() == null)
                ? "kakao_" + kakao.getKakaoId() + KAKAO_EMAIL_DOMAIN
                : normalizeEmail(kakao.getEmail());
    }

    private void validatePassword(String password, String passwordConfirm) {

        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("비밀번호는 " + MIN_PASSWORD_LENGTH + "자 이상이어야 합니다.");
        }
        if (!password.equals(passwordConfirm)) {
            throw new IllegalArgumentException("비밀번호가 서로 다릅니다.");
        }
    }
}
