package com.mingle.service;

import com.mingle.dto.ProfileResponse;
import com.mingle.dto.ProfileUpdateRequest;

/**
 * 내 프로필 (프로필 수정 화면)
 * 사진 등록 / 삭제 / 대표 지정은 ProfilePhotoService가 담당한다.
 * 입력 검사 규칙은 ProfileValidator (가입과 같은 규칙)
 */
public interface ProfileService {

    /** 내 프로필 (계정 정보 + 관심사 + 사진), 프로필이 없으면 IllegalStateException */
    ProfileResponse getMyProfile(int userId);

    /**
     * 프로필 수정 (닉네임 / 휴대폰 / 지역 / 선택 항목 / 관심사 + 새 사진)
     * 잘못된 입력이나 닉네임 중복이면 IllegalArgumentException
     */
    void updateProfile(int userId, ProfileUpdateRequest request);
}
