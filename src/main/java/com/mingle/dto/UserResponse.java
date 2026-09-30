package com.mingle.dto;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회원 카드 (추천 목록 / 회원 상세 / 받은 좋아요)
 * 필드 이름은 MatchChatResponse와 맞춘다 (userId, photoUrl)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse implements ActivityStatus {

    private int userId;
    private String nickname;
    private String gender;
    private Integer age;
    private Integer height;
    private String job;
    private String region;
    private String introduction;
    private String interests;
    private String photoUrl;     // 대표 사진

    /** 등록된 사진 전체 (대표 사진이 맨 앞, 최대 3장), "||"로 이어 붙인 문자열. 사진이 없으면 null */
    private String photoUrls;

    /* 회원 상세 모달에서만 쓰는 선택 항목 (입력하지 않았으면 null) */
    private String smokeStatus;   // NON_SMOKER / SOMETIMES / SMOKER
    private String drinkStatus;   // NEVER / SOMETIMES / OFTEN
    private String religion;
    private String mbti;
    private String education;

    // 이 회원이 나에게 슈퍼 좋아요를 보냈는지 (추천 카드 / 받은 좋아요 목록에서 맨 앞 + 파란 표시)
    private boolean superLike;

    /**
     * 가려진 카드인지 (무료 회원이 보는 받은 좋아요 목록)
     * true면 닉네임이 가려져 있고, 화면은 사진을 흐리게 보여 준다.
     */
    private boolean locked;

    /** 매칭 전 메시지 (플래티넘이 슈퍼 좋아요와 함께 보낸 메모, 받은 좋아요 / 추천 카드 / 보낸 좋아요) */
    private String likeMessage;

    /** 좋아요를 보낸 시각 (보낸 좋아요 목록) */
    private Date likedAt;

    /* 접속 상태 (추천 카드 / 채팅방 헤더, service.PresenceService.apply가 채운다) */

    /** 지금 접속 중 */
    private boolean online;

    /** 마지막 활동 (접속 중이거나 7일이 지났거나 숨겼으면 null) */
    private Date lastActiveAt;

    /** 접속 상태 숨기기를 켰고 지금 골드 이상 (화면에는 보내지 않는다) */
    @JsonIgnore
    private boolean activityHidden;
}
