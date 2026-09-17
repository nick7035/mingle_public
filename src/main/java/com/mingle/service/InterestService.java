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

    /** 관심사 이름 길이 제한 (mingle_interests.name) */
    int MAX_INTEREST_NAME_LENGTH = 120;

    List<InterestVO> getInterests();

    /** 이름으로 관심사를 찾고, 없으면 새로 만들어 id를 돌려준다 (가입 화면 직접입력) */
    int findOrCreateInterest(String name);
}
