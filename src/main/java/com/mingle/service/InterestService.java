package com.mingle.service;

import java.util.List;

import com.mingle.vo.InterestVO;

/**
 * 관심사 선택지 (mingle_interests)
 * 가입 화면과 프로필 수정 화면이 함께 쓴다.
 */
public interface InterestService {

    /** 골라야 하는 최소 개수 */
    int MIN_INTERESTS = 3;

    /** 이름 길이 제한 (화면 input의 maxlength와 같다) */
    int MAX_CUSTOM_NAME_LENGTH = 30;

    List<InterestVO> getInterests();

    /**
     * 목록에 없어서 직접 입력한 관심사 이름들을 ID로 바꾼다 (없으면 새로 만들고, 있으면 그 ID를 재사용)
     * 공백이거나 중복된 이름은 걸러낸다
     */
    List<Integer> resolveCustomInterestIds(List<String> names);
}
