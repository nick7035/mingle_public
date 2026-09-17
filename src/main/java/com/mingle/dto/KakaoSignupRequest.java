package com.mingle.dto;

import java.util.Date;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 카카오 회원가입 - 프로필 완성 요청 (POST /kakao/complete 폼)
 *
 * 이메일 / 비밀번호는 받지 않는다 (카카오 계정 정보와 임의 비밀번호를 AuthService가 채운다).
 * 나머지는 SignupRequest의 프로필 항목과 같다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KakaoSignupRequest {

    private String phone;

    /* 프로필 (필수) */
    private String nickname;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date birthDate;

    private String gender;   // MALE / FEMALE

    /* 관심사 (mingle_interests의 ID, 체크박스로 고름) */
    private List<Integer> interestIds;

    /* 관심사 직접입력 (후보에 없는 것, 없으면 새로 만들어 interestIds에 합친다) */
    private List<String> customInterests;

    /* 새로 올린 사진의 임시 파일명 (temp 폴더에 올라와 있는 것) */
    private List<String> tempFileNames;

    /* 프로필 (선택, 비워두면 저장하지 않음) */
    private String region;
    private String job;
    private Integer height;
    private String education;
    private String mbti;
    private String smokeStatus;   // NON_SMOKER / SOMETIMES / SMOKER
    private String drinkStatus;   // NEVER / SOMETIMES / OFTEN
    private String religion;
    private String idealType;     // 자기소개 및 이상형
}
