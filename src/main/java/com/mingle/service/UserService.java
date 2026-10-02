package com.mingle.service;

import java.util.List;

import com.mingle.dto.PageResponse;
import com.mingle.dto.TopPicksResponse;
import com.mingle.dto.UserResponse;

/**
 * 회원 정보 조회
 * 로그인 / 회원가입 / 비밀번호 찾기는 AuthService와 Spring Security가 담당한다.
 */
public interface UserService {

	/** 받은 좋아요를 한 번에 가져오는 개수 (옆으로 스크롤하면 다음 페이지) */
	int LIKE_PAGE_SIZE = 20;

	/** 추천 회원을 한 번에 내려보내는 수 (카드를 거의 다 넘기면 다음 묶음) */
	int RECOMMEND_BATCH_SIZE = 30;

	/** 순위를 매길 후보 수 (DB에서 이만큼 뽑아 점수로 정렬한 뒤 RECOMMEND_BATCH_SIZE명만 쓴다) */
	int RECOMMEND_CANDIDATE_LIMIT = 300;

	/**
	 * 추천 회원 RECOMMEND_BATCH_SIZE명 (이성, 아직 스와이프하지 않은 회원)
	 * 슈퍼 좋아요 보낸 회원 → 부스트 → 플래티넘 → 점수 순 (점수 규칙은 RecommendScorer)
	 */
	List<UserResponse> getRecommendedUsers(int userId);

	/** 오늘의 추천으로 하루에 뽑아 두는 수 (가장 많이 보는 플래티넘 기준) */
	int TOP_PICK_COUNT = 3;

	/**
	 * 오늘의 추천 (그날 처음 부르면 점수 상위 TOP_PICK_COUNT명을 뽑아 저장, 하루 동안 같은 회원)
	 * 등급만큼 보여 준다: 무료 1명(가림) / 골드 1명 / 플래티넘 3명
	 */
	TopPicksResponse getTopPicks(int userId);

	// 회원 한 명 (없거나 ACTIVE가 아니면 null)
	UserResponse getUser(int userId);

	// 지금 정지 중인 회원인지 (채팅 전송 / 프로필 조회를 막을 때 쓴다)
	boolean isSuspended(int userId);

	// 받은 좋아요 목록 (슈퍼 좋아요 먼저, page는 1부터)
	PageResponse<UserResponse> getReceivedLikes(int userId, int page);

	/**
	 * 받은 좋아요 카드 한 장 (실시간 알림용)
	 * 보는 사람(viewerId)이 받은 좋아요를 볼 수 없는 등급(무료)이면 일반 좋아요는 가려서 돌려준다.
	 * 슈퍼 좋아요는 보낸 사람이 드러나야 하므로 가리지 않는다. (message = 매칭 전 메시지)
	 */
	UserResponse getReceivedLikeCard(int viewerId, int senderId, boolean superLike, String message);

	/**
	 * 최근 7일 동안 내가 좋아요 / 슈퍼 좋아요를 보냈고 아직 매칭되지 않은 회원 (플래티넘)
	 * 플래티넘이 아니면 SubscriptionRequiredException (403)
	 */
	PageResponse<UserResponse> getSentLikes(int userId, int page);
}
