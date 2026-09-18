package com.mingle.dto;

import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회원가입 요청 (POST /api/auth/signup, POST /api/auth/signup/kakao)
 *
 * 비밀번호는 평문으로 들어오고 AuthService가 BCrypt로 바꿔 저장한다.
 * 카카오 가입은 이메일 / 비밀번호를 받지 않는다 (카카오 계정 정보를 쓴다).
 * 닉네임 / 생년월일 / 성별은 mingle_user_profiles에서 NOT NULL이라 가입할 때 함께 받는다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SignupRequest implements ProfileOptionFields {

    /* 계정 (카카오 가입은 비움) */
    private String email;
    private String password;
    private String passwordConfirm;
    private String phone;

    /* 프로필 (필수) */
    private String nickname;

    // JSON "yyyy-MM-dd" (시간대를 정하지 않으면 UTC로 읽어 날짜가 하루 밀릴 수 있다)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Seoul")
    private Date birthDate;

    private String gender;   // MALE / FEMALE
    private String region;

    /* 관심사 (mingle_interests의 ID, 체크박스로 고름) */
    private List<Integer> interestIds;

    /* 목록에 없어서 직접 입력한 관심사 이름 (service.InterestService가 ID로 바꿔서 interestIds와 합친다) */
    private List<String> customInterestNames;

    /* 새로 올린 사진의 임시 파일명 (temp 폴더에 올라와 있는 것) */
    private List<String> tempFileNames;

    /* 프로필 (선택, 비워두면 저장하지 않음) */
    private String job;
    private Integer height;
    private String smokeStatus;
    private String drinkStatus;
    private String religion;
    private String mbti;
    private String education;
    private String idealType;
}
