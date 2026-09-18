package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.ProfileResponse;
import com.mingle.dto.ProfileUpdateRequest;
import com.mingle.security.LoginUserId;
import com.mingle.service.ProfileService;

/**
 * 내 프로필 조회 / 수정 (화면은 controller.ProfileController의 GET /profile)
 *
 * 사진은 먼저 /api/uploads/temp로 올려 두고 임시 파일명만 tempFileNames로 보낸다.
 * 잘못된 입력이면 400 { message } (controller.advice.RestExceptionHandler)
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileRestController {

    @Autowired
    private ProfileService profileService;


    // 내 프로필 (등록된 사진 / 고른 관심사 / 계정 상태 포함)
    @GetMapping
    public ResponseEntity<ProfileResponse> getMyProfile(@LoginUserId int userId) {

        return ResponseEntity.ok(profileService.getMyProfile(userId));
    }

    // 프로필 저장
    @PutMapping
    public ResponseEntity<Void> updateProfile(
            @RequestBody ProfileUpdateRequest request,
            @LoginUserId int userId) {

        profileService.updateProfile(userId, request);

        return ResponseEntity.noContent().build();
    }
}
