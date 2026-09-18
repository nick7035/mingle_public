package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.security.LoginUserId;
import com.mingle.service.ProfilePhotoService;


/**
 * 프로필 사진 (등록된 사진 관리)
 *
 * 사진을 올리는 것은 공용 임시 업로드(UploadRestController, /api/uploads/temp)를 쓰고,
 * 가입 / 프로필 수정 폼을 제출해야 profile 폴더로 옮겨진다.
 */
@RestController
@RequestMapping("/api/profile-photos")
public class ProfilePhotoRestController {

    @Autowired
    private ProfilePhotoService profilePhotoService;


    // 사진 삭제 (본인 것만)
    @DeleteMapping("/{photoId}")
    public ResponseEntity<Void> deletePhoto(
            @PathVariable int photoId,
            @LoginUserId int userId) {

        profilePhotoService.deletePhoto(userId, photoId);

        return ResponseEntity.noContent().build();
    }


    // 대표 사진 지정 (본인 것만)
    @PutMapping("/{photoId}/primary")
    public ResponseEntity<Void> setPrimaryPhoto(
            @PathVariable int photoId,
            @LoginUserId int userId) {

        profilePhotoService.setPrimaryPhoto(userId, photoId);

        return ResponseEntity.noContent().build();
    }
}
