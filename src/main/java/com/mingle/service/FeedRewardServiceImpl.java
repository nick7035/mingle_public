package com.mingle.service;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.WeeklyFeedWinner;
import com.mingle.mapper.FeedRewardMapper;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class FeedRewardServiceImpl implements FeedRewardService {

	@Autowired
	private FeedRewardMapper feedRewardMapper;

	@Autowired
	private SubscriptionService subscriptionService;

	@Autowired
	private NotificationService notificationService;

	@Override
	public Date getLastWeekStart() {

		Calendar calendar = Calendar.getInstance();
		calendar.setTime(getThisWeekStart());
		calendar.add(Calendar.DAY_OF_MONTH, -7);

		return calendar.getTime();
	}

	@Override
	public Date getThisWeekStart() {

		Calendar calendar = Calendar.getInstance();

		calendar.set(Calendar.HOUR_OF_DAY, 0);
		calendar.set(Calendar.MINUTE, 0);
		calendar.set(Calendar.SECOND, 0);
		calendar.set(Calendar.MILLISECOND, 0);

		// 이번 주 월요일로 (일요일 = 1, 월요일 = 2 → 월요일부터 지난 일수)
		int daysFromMonday = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7;
		calendar.add(Calendar.DAY_OF_MONTH, -daysFromMonday);

		return calendar.getTime();
	}

	@Override
	@Transactional(readOnly = true)
	public List<WeeklyFeedWinner> getWeeklyWinners(Date weekStart) {
		return feedRewardMapper.selectWeeklyWinners(weekStart, MIN_LIKES);
	}

	@Override
	@Transactional
	public void rewardWinner(Date weekStart, WeeklyFeedWinner winner) {

		int userId = winner.getUserId();

		// 먼저 기록한다 (이미 받았으면 PK 중복으로 여기서 멈추고 전부 롤백)
		feedRewardMapper.insertWeeklyReward(weekStart, userId, winner.getLikeCount());

		Date endDate = subscriptionService.grantBonusSubscription(userId, REWARD_PRODUCT_NAME);

		String content = "지난주 피드에서 좋아요를 가장 많이 받았어요(" + winner.getLikeCount() + "개)! "
				+ "골드 7일권을 드렸어요. (" + new SimpleDateFormat("M월 d일 HH:mm").format(endDate) + "까지)";

		notificationService.notifySystem(userId, content, null);

		log.info("주간 피드 보상 - weekStart: " + weekStart + ", userId: " + userId + ", likes: " + winner.getLikeCount());
	}
}
