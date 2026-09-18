package com.mingle.dto;

/**
 * 가입 / 카카오 가입 / 프로필 수정 폼에 공통으로 있는 선택 항목
 * (service.ProfileValidator가 이 값을 검사하고 정리한다)
 */
public interface ProfileOptionFields {

    String getJob();
    Integer getHeight();
    String getSmokeStatus();
    String getDrinkStatus();
    String getReligion();
    String getMbti();
    String getEducation();
    String getIdealType();
}
