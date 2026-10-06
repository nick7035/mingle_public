package com.mingle.service;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.SwipeLimitsResponse;
import com.mingle.dto.SwipeLimitsResponse.Quota;
import com.mingle.dto.SwipeRequest;
import com.mingle.dto.SwipeResult;
import com.mingle.exception.LikeLimitExceededException;
import com.mingle.exception.SubscriptionRequiredException;
import com.mingle.exception.SuperLikeLimitExceededException;
import com.mingle.mapper.BlockMapper;
import com.mingle.mapper.MatchMapper;
import com.mingle.mapper.SwipeMapper;
import com.mingle.mapper.UserMapper;
import com.mingle.type.AccountStatus;
import com.mingle.type.SubscriptionTier;
import com.mingle.util.TransactionUtils;
import com.mingle.vo.MatchVO;
import com.mingle.vo.SwipeVO;
import com.mingle.vo.UserVO;

import lombok.extern.log4j.Log4j;


@Service
@Log4j
public class SwipeServiceImpl implements SwipeService {

	private static final List<String> ACTIONS =
			Arrays.asList("LIKE", "PASS", "SUPER_LIKE");

	private static final int LIKE_WINDOW_MINUTES = SubscriptionTier.LIKE_WINDOW_HOURS * 60;

	private static final int SUPER_LIKE_WINDOW_MINUTES = SubscriptionTier.SUPER_LIKE_WINDOW_DAYS * 24 * 60;

	@Autowired
    private SwipeMapper swipeMapper;
	@Autowired
    private MatchMapper matchMapper;
	@Autowired
	private NotificationService notificationService;

	/** 상대 계정 상태 / 차단 관계 확인 */
	@Autowired
	private UserMapper userMapper;
	@Autowired
	private BlockMapper blockMapper;

	/** 개수 제한과 유료 기능이 구독 등급에 따라 달라진다 */
	@Autowired
	private SubscriptionService subscriptionService;

	@Override
	@Transactional
	public SwipeResult swipe(int swiperId, SwipeRequest request) {

		String action = request.getAction();
		int targetId = request.getTargetId();

		if (!ACTIONS.contains(action)) {
			throw new IllegalArgumentException("지원하지 않는 스와이프입니다.");
		}
		if (targetId == swiperId) {
			throw new IllegalArgumentException("자기 자신에게는 스와이프할 수 없습니다.");
		}

		// 카드 목록에서는 빠지지만 API를 직접 부르면 들어올 수 있으므로 여기서도 막는다
		checkSwipeable(swiperId, targetId);

		// 같은 두 회원 사이의 스와이프는 한 번에 하나씩 (동시에 서로 좋아요를 눌러도 매칭이 생기도록)
		swipeMapper.lockUser(Math.min(swiperId, targetId));

	    // 이미 스와이프한 회원이면 아무것도 하지 않음 (알림도 보내지 않음)
	    if (swipeMapper.existsSwipe(swiperId, targetId)) {
	        return SwipeResult.DUPLICATE;
	    }

	    SubscriptionTier tier = subscriptionService.getTier(swiperId);

	    String message = checkLikeMessage(tier, action, request.getMessage());

	    // 좋아요는 최근 12시간 개수 제한 (골드 이상은 제한 없음)
	    if ("LIKE".equals(action)) {

	    	Quota like = likeQuota(swiperId, tier);

	    	if (!like.isUnlimited() && like.getRemaining() == 0) {
	    		throw new LikeLimitExceededException(like.getLimit(), like.getRefillAt());
	    	}
	    }

	    // 슈퍼 좋아요는 최근 7일 개수 제한
	    if ("SUPER_LIKE".equals(action)) {

	    	Quota superLike = superLikeQuota(swiperId, tier);

	    	if (superLike.getRemaining() == 0) {
	    		throw new SuperLikeLimitExceededException(superLike.getLimit(), superLike.getRefillAt());
	    	}
	    }

	    SwipeVO swipe = new SwipeVO();
	    swipe.setSwiperId(swiperId);
	    swipe.setTargetId(targetId);
	    swipe.setAction(action);
	    swipe.setMessage(message);

	    swipeMapper.insertSwipe(swipe);

	    if ("PASS".equals(action)) {
	    	return SwipeResult.PASSED;
	    }

	    // 상대도 나에게 좋아요(슈퍼 포함)를 보냈으면 매칭
	    if (swipeMapper.existsLike(targetId, swiperId)) {

	        int user1Id = Math.min(swiperId, targetId);
	        int user2Id = Math.max(swiperId, targetId);

	        if (!matchMapper.existsMatch(user1Id, user2Id)) {

	            MatchVO match = new MatchVO();
	            match.setUser1Id(user1Id);
	            match.setUser2Id(user2Id);
	            match.setStatus("ACTIVE");

	            try {
	            	matchMapper.insertMatch(match);

	            } catch (DuplicateKeyException e) {
	            	// 다른 요청이 먼저 매칭을 만들었다 (uk_matches_pair)
	            	return SwipeResult.MATCHED;
	            }

	            int matchId = match.getId();

	            log.info("매칭 생성 - matchId: " + matchId + " (" + action + ")");

	            // 커밋 후 양쪽 채팅목록 갱신 + 양쪽 매칭 알림
	            TransactionUtils.afterCommit(() ->
	            		notificationService.notifyMatch(matchId, swiperId, targetId));

	            return SwipeResult.MATCHED;
	        }
	    }

	    // 커밋 후 상대에게 좋아요 / 슈퍼 좋아요 알림
	    boolean superLike = "SUPER_LIKE".equals(action);

	    TransactionUtils.afterCommit(() ->
	    		notificationService.notifyLike(swiperId, targetId, superLike, message));

	    return SwipeResult.LIKED;
	}

	/**
	 * 스와이프할 수 있는 상대인지 (없는 회원 / 탈퇴 / 정지 / 차단 관계면 IllegalArgumentException)
	 * 차단 전에 서로 좋아요가 있었어도 여기서 막히므로 차단한 상대와 매칭이 생기지 않는다
	 */
	private void checkSwipeable(int swiperId, int targetId) {

		UserVO target = userMapper.selectUserById(targetId);

		if (target == null
				|| AccountStatus.of(target.getStatus()) == AccountStatus.WITHDRAWN
				|| AccountStatus.isSuspended(target.getStatus(), target.getSuspendedUntil())) {
			throw new IllegalArgumentException("스와이프할 수 없는 회원입니다.");
		}

		if (blockMapper.existsBlock(swiperId, targetId) > 0 || blockMapper.existsBlock(targetId, swiperId) > 0) {
			throw new IllegalArgumentException("스와이프할 수 없는 회원입니다.");
		}
	}

	/**
	 * 매칭 전 메시지 확인 (플래티넘 + 슈퍼 좋아요만)
	 * @return 저장할 메시지 (없으면 null)
	 */
	private String checkLikeMessage(SubscriptionTier tier, String action, String rawMessage) {

		String message = (rawMessage == null) ? "" : rawMessage.trim();

		if (message.isEmpty()) {
			return null;
		}

		if (!"SUPER_LIKE".equals(action)) {
			throw new IllegalArgumentException("메시지는 슈퍼 좋아요에만 함께 보낼 수 있어요.");
		}

		if (!tier.canMessageBeforeMatch()) {
			throw new SubscriptionRequiredException("매칭 전에 메시지를 보내려면 플래티넘 구독이 필요해요.");
		}

		if (message.length() > SubscriptionTier.LIKE_MESSAGE_MAX_LENGTH) {
			throw new IllegalArgumentException("메시지는 " + SubscriptionTier.LIKE_MESSAGE_MAX_LENGTH + "자까지 보낼 수 있어요.");
		}

		return message;
	}

	@Override
	@Transactional
	public void rewind(int userId, int targetId) {

		if (!subscriptionService.getTier(userId).canRewind()) {
			throw new SubscriptionRequiredException("되돌리기는 골드 이상 회원만 이용할 수 있어요.");
		}

		SwipeVO latest = swipeMapper.selectLatestSwipe(userId);

		// 방금 넘긴 카드만 (연달아 여러 장 되돌리거나 예전 카드를 되돌릴 수 없다)
		if (latest == null || latest.getTargetId() != targetId) {
			throw new IllegalArgumentException("방금 넘긴 카드만 되돌릴 수 있어요.");
		}

		// 서로 좋아요 = 이미 매칭됨 (채팅방이 생겼으므로 되돌리지 않는다)
		if (!"PASS".equals(latest.getAction()) && swipeMapper.existsLike(targetId, userId)) {
			throw new IllegalArgumentException("이미 매칭된 상대는 되돌릴 수 없어요.");
		}

		swipeMapper.deleteSwipe(latest.getId(), userId);

		log.info("REWIND " + latest.getAction() + " : " + userId + " -> " + targetId);
	}

	@Override
	@Transactional(readOnly = true)
	public SwipeLimitsResponse getLimits(int userId) {

		SubscriptionTier tier = subscriptionService.getTier(userId);

		SwipeLimitsResponse limits = new SwipeLimitsResponse();
		limits.setTier(tier.name());
		limits.setTierName(tier.getDisplayName());
		limits.setLike(likeQuota(userId, tier));
		limits.setSuperLike(superLikeQuota(userId, tier));
		limits.setCanRewind(tier.canRewind());
		limits.setCanMessageBeforeMatch(tier.canMessageBeforeMatch());
		limits.setLikeMessageMaxLength(SubscriptionTier.LIKE_MESSAGE_MAX_LENGTH);

		return limits;
	}


	/* ================================================================
	   남은 개수 (최근 기간 동안 쓴 수로 계산)
	   ================================================================ */

	private Quota likeQuota(int userId, SubscriptionTier tier) {

		if (tier.isUnlimitedLike()) {
			return new Quota(true, SubscriptionTier.UNLIMITED, SubscriptionTier.UNLIMITED, null);
		}

		return quota(userId, "LIKE", tier.getLikeLimit(), LIKE_WINDOW_MINUTES);
	}

	private Quota superLikeQuota(int userId, SubscriptionTier tier) {
		return quota(userId, "SUPER_LIKE", tier.getSuperLikeLimit(), SUPER_LIKE_WINDOW_MINUTES);
	}

	private Quota quota(int userId, String action, int limit, int windowMinutes) {

		int used = swipeMapper.countSwipesSince(userId, action, windowMinutes);
		int remaining = Math.max(0, limit - used);

		Date refillAt = null;

		// 다 썼으면 가장 오래된 것이 기간을 벗어나는 순간 1개가 생긴다
		if (remaining == 0) {

			Date oldest = swipeMapper.selectOldestSwipeSince(userId, action, windowMinutes);

			if (oldest != null) {
				refillAt = new Date(oldest.getTime() + windowMinutes * 60L * 1000);
			}
		}

		return new Quota(false, limit, remaining, refillAt);
	}
}
