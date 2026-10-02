package com.mingle.service;

import com.mingle.dto.PageResponse;
import com.mingle.dto.TopPickResponse;
import com.mingle.dto.TopPicksResponse;
import com.mingle.dto.UserResponse;
import com.mingle.exception.SubscriptionRequiredException;
import com.mingle.mapper.TopPickMapper;
import com.mingle.mapper.UserMapper;
import com.mingle.type.AccountStatus;
import com.mingle.type.SubscriptionTier;
import com.mingle.vo.RecommendCandidateVO;
import com.mingle.vo.UserProfileVO;
import com.mingle.vo.UserVO;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

@Service
public class UserServiceImpl implements UserService {

	@Autowired
    private UserMapper userMapper;

	/** 받은 좋아요를 가릴지 등급으로 정한다 */
	@Autowired
	private SubscriptionService subscriptionService;

	/** 가려진 카드에 보여 줄 흐린 사진 */
	@Autowired
	private ImageBlurService imageBlurService;

	/** 추천 순위 (후보 → 점수 → 정렬) */
	@Autowired
	private RecommendScorer recommendScorer;

	@Autowired
	private PresenceService presenceService;

	@Autowired
	private TopPickMapper topPickMapper;

    @Override
    @Transactional
    public List<UserResponse> getRecommendedUsers(int userId) {

        // 오늘의 추천을 먼저 뽑아 두어야 그 회원들을 스와이프 후보에서 뺄 수 있다
        pickTodayIfNeeded(userId);

        List<UserResponse> users = recommendScorer.rank(
                userId,
                userMapper.selectRecommendCandidates(userId, RECOMMEND_CANDIDATE_LIMIT),
                RECOMMEND_BATCH_SIZE);

        // 카드 왼쪽 위 "지금 접속 중" / "3시간 전 활동"
        presenceService.apply(users);

        return users;
    }

	@Override
	@Transactional
	public TopPicksResponse getTopPicks(int userId) {

		pickTodayIfNeeded(userId);

		SubscriptionTier tier = subscriptionService.getTier(userId);

		boolean locked = tier == SubscriptionTier.BASIC;
		int visible = (tier == SubscriptionTier.PLATINUM) ? TOP_PICK_COUNT : 1;

		List<TopPickResponse> picks = topPickMapper.selectTodayPicks(userId, visible);

		for (TopPickResponse pick : picks) {

			UserResponse user = pick.getUser();

			// 이유가 없던 회원이 지금 접속 중이면 그걸 이유로
			presenceService.apply(user);

			if (pick.getReason() == null) {
				pick.setReason(user.isOnline() ? "지금 접속 중" : "잘 맞을 것 같아요");
			}

			// 무료 회원은 흐린 카드만 (상세 조회로 알아낼 수 없게 id도 감춘다)
			if (locked) {
				mask(user);
				user.setUserId(0);
				user.setOnline(false);
				user.setLastActiveAt(null);

				// 지역도 가린다 ("같은 지역 · 서울 마포구" → "같은 지역")
				if (pick.getReason().startsWith("같은 지역")) {
					pick.setReason("같은 지역");
				}
			}
		}

		Date refreshAt = Date.from(
				LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant());

		return new TopPicksResponse(tier.name(), locked, refreshAt, picks);
	}

	/**
	 * 오늘 처음이면 점수 상위 TOP_PICK_COUNT명을 뽑아 저장 (어제까지의 추천은 지운다)
	 * 두 탭이 동시에 뽑으면 늦은 쪽은 기본 키에 걸리므로 먼저 저장된 것을 쓴다
	 */
	private void pickTodayIfNeeded(int userId) {

		if (topPickMapper.countTodayPicks(userId) > 0) {
			return;
		}

		topPickMapper.deleteOldPicks(userId);

		List<RecommendCandidateVO> best = recommendScorer.pickBest(
				userId,
				userMapper.selectRecommendCandidates(userId, RECOMMEND_CANDIDATE_LIMIT),
				TOP_PICK_COUNT);

		UserProfileVO me = userMapper.selectProfile(userId);
		String myRegion = (me == null) ? null : me.getRegion();

		try {
			for (int i = 0; i < best.size(); i++) {

				RecommendCandidateVO candidate = best.get(i);

				topPickMapper.insertPick(
						userId, i + 1, candidate.getCard().getUserId(), topPickReason(candidate, myRegion));
			}
		} catch (DuplicateKeyException e) {
			// 다른 요청이 먼저 뽑았다
		}
	}

	/** 카드 아래 추천 이유 (관심사 2개 이상 → 같은 시/도 → 관심사 1개, 없으면 null) */
	private String topPickReason(RecommendCandidateVO candidate, String myRegion) {

		int common = candidate.getCommonInterests();
		String region = candidate.getCard().getRegion();

		if (common >= 2) {
			return "공통 관심사 " + common + "개";
		}

		if (region != null && myRegion != null
				&& firstWord(region).equals(firstWord(myRegion))) {
			return "같은 지역 · " + region;
		}

		if (common == 1) {
			return "공통 관심사 1개";
		}

		return null;
	}

	/** "서울 강남구" → "서울" */
	private String firstWord(String region) {
		return region.trim().split("\\s+")[0];
	}

	@Override
	@Transactional(readOnly = true)
	public UserResponse getUser(int userId) {
		return userMapper.selectUser(userId);
	}

	@Override
	@Transactional(readOnly = true)
	public boolean isSuspended(int userId) {

		UserVO user = userMapper.selectUserById(userId);

		return user != null && AccountStatus.isSuspended(user.getStatus(), user.getSuspendedUntil());
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<UserResponse> getReceivedLikes(int userId, int page) {

		int size = LIKE_PAGE_SIZE;
		int offset = PageResponse.toOffset(page, size);

		List<UserResponse> likes = userMapper.selectReceivedLikes(userId, offset, size);

		// 무료 회원에게는 일반 좋아요만 가린다 (원본 사진 주소도 내려보내지 않는다)
		// 슈퍼 좋아요는 보낸 사람이 드러나야 의미가 있어서 그대로 보여 준다 (추천 카드와 같은 규칙)
		if (!subscriptionService.getTier(userId).canSeeLikes()) {
			likes.stream()
			     .filter(like -> !like.isSuperLike())
			     .forEach(this::mask);
		}

		return PageResponse.of(
				likes,
				page,
				size,
				userMapper.countReceivedLikes(userId));
	}

	@Override
	@Transactional(readOnly = true)
	public UserResponse getReceivedLikeCard(int viewerId, int senderId, boolean superLike, String message) {

		UserResponse user = userMapper.selectUser(senderId);

		if (user == null) {
			return null;
		}

		// 받은 좋아요 목록에서 맨 위에 두기 위한 표시
		user.setSuperLike(superLike);
		user.setLikeMessage(message);

		// 목록과 같은 규칙: 일반 좋아요만 가리고 슈퍼 좋아요는 그대로 보여 준다
		if (!superLike && !subscriptionService.getTier(viewerId).canSeeLikes()) {
			mask(user);
		}

		return user;
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<UserResponse> getSentLikes(int userId, int page) {

		if (!subscriptionService.getTier(userId).canSeeSentLikes()) {
			throw new SubscriptionRequiredException("보낸 좋아요는 플래티넘 회원만 볼 수 있어요.");
		}

		int size = LIKE_PAGE_SIZE;
		int offset = PageResponse.toOffset(page, size);

		return PageResponse.of(
				userMapper.selectSentLikes(userId, offset, size),
				page,
				size,
				userMapper.countSentLikes(userId));
	}


	/** 누구인지 알 수 있는 값은 지우고, 사진은 흐린 복사본으로 바꾼다 */
	private void mask(UserResponse user) {

		user.setNickname("???");
		user.setJob(null);
		user.setRegion(null);
		user.setIntroduction(null);
		user.setInterests(null);
		user.setAge(null);

		// 원본 주소를 그대로 주면 개발자 도구로 볼 수 있으므로 흐린 복사본만 내려보낸다
		user.setPhotoUrl(imageBlurService.getBlurredUrl(user.getPhotoUrl()));

		user.setLocked(true);
	}
}
