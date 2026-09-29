package com.mingle.service;

import com.mingle.dto.PageResponse;
import com.mingle.dto.UserResponse;
import com.mingle.exception.SubscriptionRequiredException;
import com.mingle.mapper.UserMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getRecommendedUsers(int userId) {

        List<UserResponse> users = recommendScorer.rank(
                userId,
                userMapper.selectRecommendCandidates(userId, RECOMMEND_CANDIDATE_LIMIT),
                RECOMMEND_BATCH_SIZE);

        // 카드 왼쪽 위 "지금 접속 중" / "3시간 전 활동"
        presenceService.apply(users);

        return users;
    }

	@Override
	@Transactional(readOnly = true)
	public UserResponse getUser(int userId) {
		return userMapper.selectUser(userId);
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
