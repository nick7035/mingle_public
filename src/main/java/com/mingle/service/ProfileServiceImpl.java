package com.mingle.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ProfilePhotoService profilePhotoService;

    @Autowired
    private InterestService interestService;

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
        response.setStatus(user.getStatus());
        response.setKakaoAccount(user.getKakaoId() != null);

        response.setNickname(profile.getNickname());
        response.setBirthDate(profile.getBirthDate());
        response.setGender(profile.getGender());
        response.setRegion(profile.getRegion());

        response.setJob(profile.getJob());
        response.setHeight(profile.getHeight());
        response.setSmokeStatus(profile.getSmokeStatus());
        response.setDrinkStatus(profile.getDrinkStatus());
        response.setReligion(profile.getReligion());
        response.setMbti(profile.getMbti());
        response.setEducation(profile.getEducation());
        response.setIdealType(profile.getIdealType());

        response.setInterestIds(userMapper.selectUserInterestIds(userId));
        response.setCustomInterestNames(userMapper.selectUserCustomInterestNames(userId));
        response.setPhotos(userMapper.selectPhotos(userId));

        return response;
    }

    @Override
    @Transactional
    public void updateProfile(int userId, ProfileUpdateRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("수정할 내용을 입력해 주세요.");
        }

        UserProfileVO profile = new UserProfileVO();
        profile.setUserId(userId);
        profile.setNickname(ProfileValidator.nickname(request.getNickname()));
        profile.setRegion(ProfileValidator.region(request.getRegion()));

        ProfileValidator.fillOptions(profile, request);

        // 목록에서 고른 것 + 직접 입력한 것을 합쳐서 개수를 센다
        Set<Integer> interestIds = new LinkedHashSet<>();

        if (request.getInterestIds() != null) {
            interestIds.addAll(request.getInterestIds());
        }
        interestIds.addAll(interestService.resolveCustomInterestIds(request.getCustomInterestNames()));

        List<Integer> mergedInterestIds = new ArrayList<>(interestIds);
        ProfileValidator.interests(mergedInterestIds);

        String phone = ProfileValidator.phone(request.getPhone());

        // 본인 닉네임은 그대로 둘 수 있어야 하므로 자기 자신은 빼고 확인한다
        if (userMapper.countByNicknameExcept(profile.getNickname(), userId) > 0) {
            throw new IllegalArgumentException("이미 사용 중인 닉네임입니다.");
        }

        if (userMapper.updateProfile(profile) == 0) {
            throw new IllegalStateException("프로필 정보를 찾을 수 없습니다.");
        }

        userMapper.updatePhone(userId, phone);

        // 관심사는 지우고 다시 넣는다 (고른 것만 남기기)
        userMapper.deleteUserInterests(userId);
        userMapper.insertUserInterests(userId, mergedInterestIds);

        // 새로 올린 사진은 temp에서 옮겨 온다 (없으면 아무것도 하지 않음)
        profilePhotoService.addPhotos(userId, request.getTempFileNames());

        log.info("프로필 수정 - userId: " + userId);
    }
}
