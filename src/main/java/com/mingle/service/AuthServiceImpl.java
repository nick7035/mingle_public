package com.mingle.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mingle.dto.KakaoLoginResult;
import com.mingle.dto.KakaoSignupRequest;
import com.mingle.dto.PasswordFindRequest;
import com.mingle.dto.SignupRequest;
import com.mingle.mapper.UserMapper;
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

    /** mingle_user_profiles의 선택 항목 길이 제한 */
    private static final int MAX_EDUCATION_BYTES = 100;   // education VARCHAR2(100 BYTE)
    private static final int MAX_RELIGION_LENGTH = 20;    // religion  VARCHAR2(20 CHAR)
    private static final int MAX_MBTI_LENGTH = 4;         // mbti      VARCHAR2(4 BYTE), 영문만
    private static final int MAX_IDEAL_TYPE_LENGTH = 255; // ideal_type VARCHAR2(255 CHAR)

    private static final List<String> SMOKE_STATUSES = java.util.Arrays.asList("NON_SMOKER", "SOMETIMES", "SMOKER");
    private static final List<String> DRINK_STATUSES = java.util.Arrays.asList("NEVER", "SOMETIMES", "OFTEN");

    /** 액세스 토큰으로 카카오 회원번호 / 이메일을 확인하는 API (카카오 로그인) */
    private static final String KAKAO_USER_INFO_URL = "https://kapi.kakao.com/v2/user/me";

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ProfilePhotoService profilePhotoService;

    @Autowired
    private InterestService interestService;

    /** security-context.xml의 bcryptPasswordEncoder */
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public int signup(SignupRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("가입 정보를 입력해 주세요.");
        }

        String email = normalizeEmail(request.getEmail());
        String nickname = trim(request.getNickname());
        String phone = trim(request.getPhone());
        String region = trim(request.getRegion());

        String job = trim(request.getJob());
        String education = trim(request.getEducation());
        String mbti = trim(request.getMbti()).toUpperCase();
        String smokeStatus = trim(request.getSmokeStatus());
        String drinkStatus = trim(request.getDrinkStatus());
        String religion = trim(request.getReligion());
        String idealType = trim(request.getIdealType());

        validatePassword(request.getPassword(), request.getPasswordConfirm());
        validateProfile(nickname, request.getBirthDate(), request.getGender(), region, job, request.getHeight());
        validateExtraProfile(education, mbti, smokeStatus, drinkStatus, religion, idealType);

        // 후보에서 고른 것 + 직접입력해서 새로 찾거나 만든 것을 합친다 (중복은 한 번만)
        List<Integer> interestIds = resolveInterestIds(request.getInterestIds(), request.getCustomInterests());
        validateInterests(interestIds);

        if (phone.isEmpty()) {
            throw new IllegalArgumentException("휴대폰 번호를 입력해 주세요.");
        }
        if (phone.length() > ProfileService.MAX_PHONE_LENGTH) {
            throw new IllegalArgumentException("휴대폰 번호가 너무 깁니다.");
        }

        // 미리 확인하지만 동시 요청은 통과할 수 있다.
        // 최종 방어는 uk_users_email / uk_profiles_nickname 제약이다.
        if (userMapper.countByEmail(email) > 0) {
            throw new IllegalArgumentException("이미 가입된 이메일입니다.");
        }
        if (userMapper.countByNickname(nickname) > 0) {
            throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");
        }

        int userId = createUserAndProfile(
                null, email, passwordEncoder.encode(request.getPassword()), phone,
                nickname, request.getBirthDate(), request.getGender(),
                region, job, request.getHeight(),
                education, mbti, smokeStatus, drinkStatus, religion, idealType,
                interestIds, request.getTempFileNames());

        log.info("회원가입 - userId: " + userId);

        return userId;
    }

    @Override
    @Transactional
    public String findPassword(PasswordFindRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("정보를 입력해 주세요.");
        }

        String email = normalizeEmail(request.getEmail());
        String nickname = trim(request.getNickname());

        if (nickname.isEmpty()) {
            throw new IllegalArgumentException("닉네임을 입력해 주세요.");
        }

        Integer userId = userMapper.selectUserIdByEmailAndNickname(email, nickname);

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
    public KakaoLoginResult kakaoLogin(String accessToken) {

        if (accessToken == null || accessToken.trim().isEmpty()) {
            throw new IllegalArgumentException("카카오 인증 정보가 없습니다.");
        }

        JsonNode kakaoUser = fetchKakaoUser(accessToken);

        String kakaoId = kakaoUser.path("id").asText(null);
        if (kakaoId == null || kakaoId.isEmpty()) {
            throw new IllegalArgumentException("카카오 인증에 실패했습니다.");
        }

        String kakaoEmail = kakaoUser.path("kakao_account").path("email").asText(null);

        UserVO user = userMapper.selectUserByKakaoId(kakaoId);

        if (user == null) {
            // 처음 로그인하는 카카오 회원 - 프로필을 완성해야 가입이 끝난다
            return new KakaoLoginResult(true, null, kakaoId, kakaoEmail);
        }

        if (!"ACTIVE".equals(user.getStatus())) {
            throw new IllegalArgumentException("탈퇴했거나 이용이 제한된 계정입니다.");
        }

        return new KakaoLoginResult(false, user.getId(), kakaoId, kakaoEmail);
    }

    @Override
    @Transactional
    public int completeKakaoSignup(String kakaoId, String kakaoEmail, KakaoSignupRequest request) {

        if (kakaoId == null || kakaoId.trim().isEmpty()) {
            throw new IllegalArgumentException("카카오 인증 정보가 없습니다. 처음부터 다시 시도해 주세요.");
        }
        if (request == null) {
            throw new IllegalArgumentException("가입 정보를 입력해 주세요.");
        }
        // 완성 화면을 열어 둔 사이 같은 카카오 계정으로 먼저 가입을 끝냈을 수 있다
        if (userMapper.selectUserByKakaoId(kakaoId) != null) {
            throw new IllegalArgumentException("이미 가입된 카카오 계정입니다. 로그인해 주세요.");
        }

        String nickname = trim(request.getNickname());
        String phone = trim(request.getPhone());
        String region = trim(request.getRegion());
        String job = trim(request.getJob());
        String education = trim(request.getEducation());
        String mbti = trim(request.getMbti()).toUpperCase();
        String smokeStatus = trim(request.getSmokeStatus());
        String drinkStatus = trim(request.getDrinkStatus());
        String religion = trim(request.getReligion());
        String idealType = trim(request.getIdealType());

        validateProfile(nickname, request.getBirthDate(), request.getGender(), region, job, request.getHeight());
        validateExtraProfile(education, mbti, smokeStatus, drinkStatus, religion, idealType);

        List<Integer> interestIds = resolveInterestIds(request.getInterestIds(), request.getCustomInterests());
        validateInterests(interestIds);

        if (phone.isEmpty()) {
            throw new IllegalArgumentException("휴대폰 번호를 입력해 주세요.");
        }
        if (phone.length() > ProfileService.MAX_PHONE_LENGTH) {
            throw new IllegalArgumentException("휴대폰 번호가 너무 깁니다.");
        }
        if (userMapper.countByNickname(nickname) > 0) {
            throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");
        }

        String email = resolveKakaoEmail(kakaoId, kakaoEmail);

        // 카카오로만 로그인하는 계정이라 본인도 모르는 임의 비밀번호를 채워 둔다 (password_hash가 NOT NULL)
        String randomPassword = UUID.randomUUID().toString();

        int userId = createUserAndProfile(
                kakaoId, email, passwordEncoder.encode(randomPassword), phone,
                nickname, request.getBirthDate(), request.getGender(),
                region, job, request.getHeight(),
                education, mbti, smokeStatus, drinkStatus, religion, idealType,
                interestIds, request.getTempFileNames());

        log.info("카카오 회원가입 - userId: " + userId);

        return userId;
    }

    /** 회원 → 권한 → 프로필 → 관심사 → 사진을 한 트랜잭션으로 만든다 (일반 가입 / 카카오 가입이 함께 쓴다) */
    private int createUserAndProfile(String kakaoId, String email, String passwordHash, String phone,
                                     String nickname, Date birthDate, String gender,
                                     String region, String job, Integer height,
                                     String education, String mbti, String smokeStatus, String drinkStatus,
                                     String religion, String idealType,
                                     List<Integer> interestIds, List<String> tempFileNames) {

        UserVO user = new UserVO();
        user.setKakaoId(kakaoId);
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setPhone(phone);

        userMapper.insertUser(user);   // selectKey로 user.id가 채워진다

        // 아래는 모두 같은 트랜잭션이라 회원만 생기고 프로필이 없는 상태는 생기지 않는다
        userMapper.insertAuth(user.getId(), DEFAULT_ROLE);

        userMapper.insertProfile(
                user.getId(),
                nickname,
                birthDate,
                gender,
                emptyToNull(region),
                emptyToNull(job),
                height,
                emptyToNull(education),
                emptyToNull(smokeStatus),
                emptyToNull(drinkStatus),
                emptyToNull(religion),
                emptyToNull(mbti),
                emptyToNull(idealType));

        userMapper.insertUserInterests(user.getId(), interestIds);

        // temp에 올려 둔 사진을 profile 폴더로 옮기고 등록 (없으면 아무것도 하지 않음)
        profilePhotoService.addPhotos(user.getId(), tempFileNames);

        return user.getId();
    }

    /** 카카오가 준 이메일을 쓰되, 없거나 이미 다른 계정이 쓰고 있으면 카카오 회원번호로 고유한 이메일을 만든다 */
    private String resolveKakaoEmail(String kakaoId, String kakaoEmail) {

        String value = trim(kakaoEmail).toLowerCase();

        if (!value.isEmpty() && value.contains("@") && userMapper.countByEmail(value) == 0) {
            return value;
        }
        return "kakao_" + kakaoId + "@kakao.mingle";
    }

    /** 카카오 액세스 토큰으로 회원번호 / 이메일을 확인한다 (동의하지 않은 항목은 응답에서 빠진다) */
    private JsonNode fetchKakaoUser(String accessToken) {

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + accessToken);

        try {
            ResponseEntity<String> response = new RestTemplate().exchange(
                    KAKAO_USER_INFO_URL, HttpMethod.GET, new HttpEntity<>(headers), String.class);

            return new ObjectMapper().readTree(response.getBody());

        } catch (RestClientException | IOException e) {
            log.warn("카카오 사용자 정보 조회 실패", e);
            throw new IllegalArgumentException("카카오 인증에 실패했습니다.");
        }
    }

    /** 대소문자와 공백 차이로 중복 가입되지 않도록 정리 */
    private String normalizeEmail(String email) {

        String value = trim(email);

        if (value.isEmpty()) {
            throw new IllegalArgumentException("이메일을 입력해 주세요.");
        }
        if (!value.contains("@")) {
            throw new IllegalArgumentException("이메일 형식이 올바르지 않습니다.");
        }
        return value.toLowerCase();
    }

    private void validatePassword(String password, String passwordConfirm) {

        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("비밀번호는 " + MIN_PASSWORD_LENGTH + "자 이상이어야 합니다.");
        }
        if (!password.equals(passwordConfirm)) {
            throw new IllegalArgumentException("비밀번호가 서로 다릅니다.");
        }
    }

    /** mingle_user_profiles의 NOT NULL 항목과 CHECK 제약, 컬럼 길이에 맞는지 확인 */
    private void validateProfile(String nickname, Date birthDate, String gender,
                                 String region, String job, Integer height) {

        if (nickname.isEmpty()) {
            throw new IllegalArgumentException("닉네임을 입력해 주세요.");
        }
        if (nickname.length() > ProfileService.MAX_NICKNAME_LENGTH) {
            throw new IllegalArgumentException(
                    "닉네임은 " + ProfileService.MAX_NICKNAME_LENGTH + "자까지 쓸 수 있습니다.");
        }
        if (birthDate == null) {
            throw new IllegalArgumentException("생년월일을 입력해 주세요.");
        }
        if (birthDate.after(new Date())) {
            throw new IllegalArgumentException("생년월일이 올바르지 않습니다.");
        }
        if (!"MALE".equals(gender) && !"FEMALE".equals(gender)) {
            throw new IllegalArgumentException("성별을 선택해 주세요.");
        }
        // 거주 지역은 선택 입력 (비워두면 저장하지 않음)
        if (region.length() > ProfileService.MAX_REGION_LENGTH) {
            throw new IllegalArgumentException(
                    "거주 지역은 " + ProfileService.MAX_REGION_LENGTH + "자까지 쓸 수 있습니다.");
        }
        if (job.length() > ProfileService.MAX_JOB_LENGTH) {
            throw new IllegalArgumentException(
                    "직업은 " + ProfileService.MAX_JOB_LENGTH + "자까지 쓸 수 있습니다.");
        }
        // ck_profiles_height (100 ~ 250), 입력하지 않으면 저장하지 않는다
        if (height != null && (height < 100 || height > 250)) {
            throw new IllegalArgumentException("키는 100cm에서 250cm 사이로 입력해 주세요.");
        }
    }

    /** mingle_user_profiles의 선택 항목 (컬럼 길이 / CHECK 제약에 맞는지 확인, 비워두면 통과) */
    private void validateExtraProfile(String education, String mbti,
                                       String smokeStatus, String drinkStatus,
                                       String religion, String idealType) {

        if (education.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_EDUCATION_BYTES) {
            throw new IllegalArgumentException("학력 / 전공을 더 짧게 입력해 주세요.");
        }
        if (!mbti.isEmpty() && (mbti.length() > MAX_MBTI_LENGTH || !mbti.matches("[A-Z]{4}"))) {
            throw new IllegalArgumentException("MBTI는 영문 4자로 입력해 주세요. (예: ENFP)");
        }
        if (!smokeStatus.isEmpty() && !SMOKE_STATUSES.contains(smokeStatus)) {
            throw new IllegalArgumentException("흡연 여부를 다시 선택해 주세요.");
        }
        if (!drinkStatus.isEmpty() && !DRINK_STATUSES.contains(drinkStatus)) {
            throw new IllegalArgumentException("음주 빈도를 다시 선택해 주세요.");
        }
        if (religion.length() > MAX_RELIGION_LENGTH) {
            throw new IllegalArgumentException("종교는 " + MAX_RELIGION_LENGTH + "자까지 쓸 수 있습니다.");
        }
        if (idealType.length() > MAX_IDEAL_TYPE_LENGTH) {
            throw new IllegalArgumentException("자기소개 및 이상형은 " + MAX_IDEAL_TYPE_LENGTH + "자까지 쓸 수 있습니다.");
        }
    }

    /** 추천 카드에 보여 줄 관심사 (선택지에 없는 ID는 FK 제약에 걸린다) */
    private void validateInterests(List<Integer> interestIds) {

        if (interestIds == null || interestIds.size() < InterestService.MIN_INTERESTS) {
            throw new IllegalArgumentException("관심사를 " + InterestService.MIN_INTERESTS + "개 이상 골라 주세요.");
        }
    }

    /** 체크박스로 고른 것 + 직접입력해서 찾거나 새로 만든 것을 하나로 합친다 (중복 제거) */
    private List<Integer> resolveInterestIds(List<Integer> interestIds, List<String> customInterests) {

        Set<Integer> merged = new LinkedHashSet<>();
        if (interestIds != null) {
            merged.addAll(interestIds);
        }

        if (customInterests != null) {
            for (String name : customInterests) {
                if (name == null || name.trim().isEmpty()) {
                    continue;
                }
                merged.add(interestService.findOrCreateInterest(name));
            }
        }

        return new ArrayList<>(merged);
    }

    private String trim(String value) {
        return (value == null) ? "" : value.trim();
    }

    private String emptyToNull(String value) {
        return value.isEmpty() ? null : value;
    }
}
