package com.mingle.vo;

import java.util.Date;

import com.mingle.dto.UserResponse;

import lombok.Data;

/**
 * 추천 후보 한 명 (UserMapper.selectRecommendCandidates)
 *
 * card는 화면에 내려보낼 카드이고, 나머지는 순위를 매길 때만 쓰는 값이다.
 * (점수 계산 : service.RecommendScorer)
 */
@Data
public class RecommendCandidateVO {

    /** 화면에 보여 줄 카드 (superLike / likeMessage 포함) */
    private UserResponse card;

    private Date lastLoginAt;        // 마지막 접속 (한 번도 로그인하지 않았으면 null)
    private Date createdAt;          // 가입일
    private int commonInterests;     // 나와 겹치는 관심사 수
    private boolean boosted;         // 지금 부스트 중
    private boolean platinum;        // 지금 플레티넘 (우선 좋아요)
}
