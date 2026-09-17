package com.mingle.service;

import java.text.SimpleDateFormat;
import java.util.Date;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.BoostStatusResponse;
import com.mingle.exception.SubscriptionRequiredException;
import com.mingle.mapper.BoostMapper;
import com.mingle.type.SubscriptionTier;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class BoostServiceImpl implements BoostService {

	private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;

	@Autowired
	private BoostMapper boostMapper;

	@Autowired
	private SubscriptionService subscriptionService;

	@Override
	@Transactional(readOnly = true)
	public BoostStatusResponse getStatus(int userId) {

		SubscriptionTier tier = SubscriptionTier.of(subscriptionService.getCurrentTier(userId));

		BoostStatusResponse status = new BoostStatusResponse();
		status.setAvailable(tier.canBoost());
		status.setLimit(tier.getBoostLimit());
		status.setDurationMinutes(SubscriptionTier.BOOST_MINUTES);

		Date endsAt = boostMapper.selectActiveBoostEndsAt(userId);
		status.setActive(endsAt != null);
		status.setEndsAt(endsAt);

		int used = boostMapper.countBoostsSince(userId, SubscriptionTier.BOOST_WINDOW_DAYS);
		int remaining = Math.max(0, tier.getBoostLimit() - used);
		status.setRemaining(remaining);

		// 다 썼으면 가장 오래된 부스트가 30일을 벗어나는 순간 다시 생긴다
		if (tier.canBoost() && remaining == 0) {

			Date oldest = boostMapper.selectOldestBoostSince(userId, SubscriptionTier.BOOST_WINDOW_DAYS);

			if (oldest != null) {
				status.setRefillAt(new Date(oldest.getTime() + SubscriptionTier.BOOST_WINDOW_DAYS * DAY_MILLIS));
			}
		}

		return status;
	}

	@Override
	@Transactional
	public BoostStatusResponse startBoost(int userId) {

		BoostStatusResponse status = getStatus(userId);

		if (!status.isAvailable()) {
			throw new SubscriptionRequiredException("부스트는 골드 이상 회원만 이용할 수 있어요.");
		}

		if (status.isActive()) {
			throw new IllegalStateException("이미 부스트 중이에요.");
		}

		if (status.getRemaining() == 0) {
			throw new IllegalStateException("이번 달 부스트를 모두 사용했어요."
					+ (status.getRefillAt() == null ? ""
							: " " + new SimpleDateFormat("M월 d일 HH:mm").format(status.getRefillAt()) + "에 다시 쓸 수 있어요."));
		}

		boostMapper.insertBoost(userId, SubscriptionTier.BOOST_MINUTES);

		log.info("부스트 시작 - userId: " + userId);

		return getStatus(userId);
	}
}
