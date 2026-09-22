package com.mingle.dto;

import java.util.Date;
import java.util.List;

import com.mingle.vo.UserPhotoVO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 내 프로필 (프로필 수정 화면)
 *
 * 이메일 / 생년월일 / 성별은 보여 주기만 하고 바꾸지 않는다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileResponse implements ProfileOptionFields {

    private int userId;
    private String email;
    private String phone;

    /** 계정 상태 (ACTIVE / PAUSED ...) */
    private String status;

    /** 카카오로 가입한 계정 (비밀번호가 없어 비밀번호 변경을 보여 주지 않는다) */
    private boolean kakaoAccount;

    private String nickname;
    private Date birthDate;
    private String gender;
    private String region;

    /* 선택 항목 */
    private String job;
    private Integer height;
    private String smokeStatus;
    private String drinkStatus;
    private String religion;
    private String mbti;
    private String education;
    private String idealType;

    /** 고른 관심사 ID (체크박스 표시용) */
    private List<Integer> interestIds;

    /** 직접 입력해서 만든 관심사 이름 (목록에 없어서 체크박스로 그려지지 않는 것) */
    private List<String> customInterestNames;

    /** 등록한 사진 (대표 사진이 먼저) */
    private List<UserPhotoVO> photos;
}
