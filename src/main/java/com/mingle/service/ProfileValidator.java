package com.mingle.service;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

import com.mingle.dto.ProfileOptionFields;
import com.mingle.type.AccountStatus;
import com.mingle.vo.UserProfileVO;

/**
 * 가입 / 카카오 가입 / 프로필 수정이 같이 쓰는 프로필 입력 검사
 *
 * DB 제약(NOT NULL, CHECK, 컬럼 길이)에 걸리기 전에 사용자에게 보여 줄 문구로 막는다.
 * 잘못된 값이면 IllegalArgumentException
 */
public final class ProfileValidator {

    /* DDL의 컬럼 길이와 같아야 함 (넘기면 ORA-12899) */
    public static final int MAX_NICKNAME_LENGTH = 20;    // nickname   VARCHAR2(20 CHAR)
    public static final int MAX_PHONE_LENGTH = 20;       // phone      VARCHAR2(20)
    public static final int MAX_REGION_LENGTH = 50;      // region     VARCHAR2(50 CHAR)
    public static final int MAX_JOB_LENGTH = 50;         // job        VARCHAR2(50 CHAR)
    public static final int MAX_RELIGION_LENGTH = 20;    // religion   VARCHAR2(20 CHAR)
    public static final int MAX_EDUCATION_LENGTH = 30;   // education  VARCHAR2(100) 바이트 (한글 3바이트 기준)
    public static final int MAX_IDEAL_TYPE_LENGTH = 255; // ideal_type VARCHAR2(255 CHAR)

    public static final int MIN_HEIGHT = 100;            // ck_profiles_height
    public static final int MAX_HEIGHT = 250;

    /** ck_profiles_smoke */
    public static final List<String> SMOKE_STATUSES = Arrays.asList("NON_SMOKER", "SOMETIMES", "SMOKER");

    /** ck_profiles_drink */
    public static final List<String> DRINK_STATUSES = Arrays.asList("NEVER", "SOMETIMES", "OFTEN");

    private static final Pattern MBTI = Pattern.compile("^[EI][SN][TF][JP]$");

    private ProfileValidator() {
    }


    /** 닉네임 (필수) */
    public static String nickname(String value) {

        String nickname = trim(value);

        if (nickname.isEmpty()) {
            throw new IllegalArgumentException("닉네임을 입력해 주세요.");
        }
        if (nickname.length() > MAX_NICKNAME_LENGTH) {
            throw new IllegalArgumentException("닉네임은 " + MAX_NICKNAME_LENGTH + "자까지 쓸 수 있습니다.");
        }
        // 탈퇴 계정 정리에 쓰는 이름 (type.AccountStatus.MASKED_NICKNAME_PREFIX)
        if (nickname.startsWith(AccountStatus.MASKED_NICKNAME_PREFIX)) {
            throw new IllegalArgumentException("\"" + AccountStatus.MASKED_NICKNAME_PREFIX + "\"로 시작하는 닉네임은 쓸 수 없습니다.");
        }
        return nickname;
    }

    /** 휴대폰 번호 (필수, 비밀번호 찾기에 쓴다) */
    public static String phone(String value) {

        String phone = trim(value);

        if (phone.isEmpty()) {
            throw new IllegalArgumentException("휴대폰 번호를 입력해 주세요.");
        }
        if (phone.length() > MAX_PHONE_LENGTH) {
            throw new IllegalArgumentException("휴대폰 번호가 너무 깁니다.");
        }
        return phone;
    }

    /** 거주 지역 (필수) */
    public static String region(String value) {

        String region = trim(value);

        if (region.isEmpty()) {
            throw new IllegalArgumentException("거주 지역을 입력해 주세요.");
        }
        if (region.length() > MAX_REGION_LENGTH) {
            throw new IllegalArgumentException("거주 지역은 " + MAX_REGION_LENGTH + "자까지 쓸 수 있습니다.");
        }
        return region;
    }

    /** 생년월일 / 성별 (가입할 때만 받는다) */
    public static void birthDateAndGender(Date birthDate, String gender) {

        if (birthDate == null) {
            throw new IllegalArgumentException("생년월일을 입력해 주세요.");
        }
        if (birthDate.after(new Date())) {
            throw new IllegalArgumentException("생년월일이 올바르지 않습니다.");
        }
        if (!"MALE".equals(gender) && !"FEMALE".equals(gender)) {
            throw new IllegalArgumentException("성별을 선택해 주세요.");
        }
    }

    /** 관심사 (최소 개수) */
    public static void interests(List<Integer> interestIds) {

        if (interestIds == null || interestIds.size() < InterestService.MIN_INTERESTS) {
            throw new IllegalArgumentException("관심사를 " + InterestService.MIN_INTERESTS + "개 이상 골라 주세요.");
        }
    }

    /**
     * 선택 항목을 검사하고 profile에 채운다 (비어 있으면 null)
     */
    public static void fillOptions(UserProfileVO profile, ProfileOptionFields form) {

        profile.setJob(maxLength(form.getJob(), MAX_JOB_LENGTH, "직업"));

        Integer height = form.getHeight();
        if (height != null && (height < MIN_HEIGHT || height > MAX_HEIGHT)) {
            throw new IllegalArgumentException("키는 " + MIN_HEIGHT + "cm에서 " + MAX_HEIGHT + "cm 사이로 입력해 주세요.");
        }
        profile.setHeight(height);

        profile.setSmokeStatus(oneOf(form.getSmokeStatus(), SMOKE_STATUSES, "흡연 여부"));
        profile.setDrinkStatus(oneOf(form.getDrinkStatus(), DRINK_STATUSES, "음주 빈도"));
        profile.setReligion(maxLength(form.getReligion(), MAX_RELIGION_LENGTH, "종교"));
        profile.setMbti(mbti(form.getMbti()));
        profile.setEducation(maxLength(form.getEducation(), MAX_EDUCATION_LENGTH, "학력"));
        profile.setIdealType(maxLength(form.getIdealType(), MAX_IDEAL_TYPE_LENGTH, "한 줄 소개"));
    }


    private static String maxLength(String value, int max, String label) {

        String text = trim(value);

        if (text.length() > max) {
            throw new IllegalArgumentException(label + "은(는) " + max + "자까지 쓸 수 있습니다.");
        }
        return text.isEmpty() ? null : text;
    }

    private static String oneOf(String value, List<String> allowed, String label) {

        String text = trim(value);

        if (text.isEmpty()) {
            return null;
        }
        if (!allowed.contains(text)) {
            throw new IllegalArgumentException(label + "을(를) 목록에서 골라 주세요.");
        }
        return text;
    }

    private static String mbti(String value) {

        String text = trim(value).toUpperCase();

        if (text.isEmpty()) {
            return null;
        }
        if (!MBTI.matcher(text).matches()) {
            throw new IllegalArgumentException("MBTI는 ENFP처럼 4글자로 입력해 주세요.");
        }
        return text;
    }

    static String trim(String value) {
        return (value == null) ? "" : value.trim();
    }
}
