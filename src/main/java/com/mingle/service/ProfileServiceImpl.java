package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.ProfileResponse;
import com.mingle.dto.ProfileUpdateRequest;
import com.mingle.mapper.UserMapper;
import com.mingle.vo.UserProfileVO;
import com.mingle.vo.UserVO;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class ProfileServiceImpl implements ProfileService {

    private static final List<String> SMOKE_STATUSES = java.util.Arrays.asList("NON_SMOKER", "SOMETIMES", "SMOKER");
    private static final List<String> DRINK_STATUSES = java.util.Arrays.asList("NEVER", "SOMETIMES", "OFTEN");

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ProfilePhotoService profilePhotoService;

    @Override
    @Transactional(readOnly = true)
    public ProfileResponse getMyProfile(int userId) {

        UserProfileVO profile = userMapper.selectProfile(userId);
        UserVO user = userMapper.selectUserById(userId);

        if (profile == null || user == null) {
            // 가입할 때 프로필까지 같은 트랜잭션으로 넣으므로 정상적으로는 생기지 않는다
            throw new IllegalStateException("프로필 정보를 찾을 수 없습니다.");
        }

        ProfileResponse response = new ProfileResponse();

        response.setUserId(userId);
        response.setEmail(user.getEmail());
        response.setPhone(user.getPhone());

        response.setNickname(profile.getNickname());
        response.setBirthDate(profile.getBirthDate());
        response.setGender(profile.getGender());
        response.setRegion(profile.getRegion());
        response.setJob(profile.getJob());
        response.setHeight(profile.getHeight());
        response.setEducation(profile.getEducation());
        response.setMbti(profile.getMbti());
        response.setSmokeStatus(profile.getSmokeStatus());
        response.setDrinkStatus(profile.getDrinkStatus());
        response.setReligion(profile.getReligion());
        response.setIdealType(profile.getIdealType());

        response.setInterestIds(userMapper.selectUserInterestIds(userId));
        response.setPhotos(userMapper.selectPhotos(userId));

        return response;
    }

    @Override
    @Transactional
    public void updateProfile(int userId, ProfileUpdateRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("수정할 내용을 입력해 주세요.");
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

        validate(nickname, phone, region, job, request.getHeight(), request.getInterestIds());
        validateExtra(education, mbti, smokeStatus, drinkStatus, religion, idealType);

        // 본인 닉네임은 그대로 둘 수 있어야 하므로 자기 자신은 빼고 확인한다
        if (userMapper.countByNicknameExcept(nickname, userId) > 0) {
            throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");
        }

        if (userMapper.updateProfile(
                userId,
                nickname,
                emptyToNull(region),
                emptyToNull(job),
                request.getHeight(),
                emptyToNull(education),
                emptyToNull(smokeStatus),
                emptyToNull(drinkStatus),
                emptyToNull(religion),
                emptyToNull(mbti),
                emptyToNull(idealType)) == 0) {

            throw new IllegalStateException("프로필 정보를 찾을 수 없습니다.");
        }

        userMapper.updatePhone(userId, phone);

        // 관심사는 지우고 다시 넣는다 (고른 것만 남기기)
        userMapper.deleteUserInterests(userId);
        userMapper.insertUserInterests(userId, request.getInterestIds());

        // 새로 올린 사진은 temp에서 옮겨 온다 (없으면 아무것도 하지 않음)
        profilePhotoService.addPhotos(userId, request.getTempFileNames());

        log.info("프로필 수정 - userId: " + userId);
    }

    private void validate(String nickname, String phone, String region, String job,
                          Integer height, List<Integer> interestIds) {

        if (nickname.isEmpty()) {
            throw new IllegalArgumentException("닉네임을 입력해 주세요.");
        }
        if (nickname.length() > MAX_NICKNAME_LENGTH) {
            throw new IllegalArgumentException("닉네임은 " + MAX_NICKNAME_LENGTH + "자까지 쓸 수 있습니다.");
        }
        if (phone.isEmpty()) {
            // 비밀번호 찾기에서 쓰므로 비워 둘 수 없다
            throw new IllegalArgumentException("휴대폰 번호를 입력해 주세요.");
        }
        if (phone.length() > MAX_PHONE_LENGTH) {
            throw new IllegalArgumentException("휴대폰 번호가 너무 깁니다.");
        }
        // 거주 지역은 선택 입력 (비워두면 저장하지 않음)
        if (region.length() > MAX_REGION_LENGTH) {
            throw new IllegalArgumentException("거주 지역은 " + MAX_REGION_LENGTH + "자까지 쓸 수 있습니다.");
        }
        if (job.length() > MAX_JOB_LENGTH) {
            throw new IllegalArgumentException("직업은 " + MAX_JOB_LENGTH + "자까지 쓸 수 있습니다.");
        }
        // ck_profiles_height (100 ~ 250), 입력하지 않으면 저장하지 않는다
        if (height != null && (height < 100 || height > 250)) {
            throw new IllegalArgumentException("키는 100cm에서 250cm 사이로 입력해 주세요.");
        }
        if (interestIds == null || interestIds.size() < InterestService.MIN_INTERESTS) {
            throw new IllegalArgumentException("관심사를 " + InterestService.MIN_INTERESTS + "개 이상 골라 주세요.");
        }
    }

    /** mingle_user_profiles의 선택 항목 (컬럼 길이 / CHECK 제약에 맞는지 확인, 비워두면 통과) */
    private void validateExtra(String education, String mbti,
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

    private String trim(String value) {
        return (value == null) ? "" : value.trim();
    }

    private String emptyToNull(String value) {
        return value.isEmpty() ? null : value;
    }
}
