package com.mingle.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 프로필 수정 요청 (PUT /api/profile)
 *
 * 사진은 먼저 /api/uploads/temp로 올려 두고,
 * 여기에는 그때 받은 임시 파일명만 담아 보낸다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileUpdateRequest implements ProfileOptionFields {

    private String nickname;
    private String phone;
    private String region;

    private List<Integer> interestIds;

    /** 목록에 없어서 직접 입력한 관심사 이름 (서버가 찾거나 새로 만들어 interestIds와 합친다) */
    private List<String> customInterestNames;

    /** 새로 추가할 사진의 임시 파일명 (temp 폴더에 올라와 있는 것) */
    private List<String> tempFileNames;

    /* 선택 항목 */
    private String job;
    private Integer height;
    private String smokeStatus;
    private String drinkStatus;
    private String religion;
    private String mbti;
    private String education;
    private String idealType;
}
