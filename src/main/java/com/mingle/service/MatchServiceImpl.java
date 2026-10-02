package com.mingle.service;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.ChatRoomResponse;
import com.mingle.dto.MatchChatResponse;
import com.mingle.dto.PageResponse;
import com.mingle.dto.UserResponse;
import com.mingle.exception.MatchAlreadyCancelledException;
import com.mingle.exception.MatchNotFoundException;
import com.mingle.mapper.MatchMapper;
import com.mingle.mapper.BlockMapper;
import com.mingle.util.TransactionUtils;
import com.mingle.vo.MatchAccessVO;
import com.mingle.websocket.StompDestinations;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class MatchServiceImpl implements MatchService {

	@Autowired
    private MatchMapper matchMapper;

	@Autowired
	private BlockMapper blockMapper;

	@Autowired
	private SimpMessagingTemplate messagingTemplate;

	@Autowired
	private UserService userService;

	@Autowired
	private PresenceService presenceService;

	@Override
	@Transactional(readOnly = true)
	public void checkParticipant(int matchId, int userId) {
		getParticipantAccess(matchId, userId);
	}

	@Override
	@Transactional(readOnly = true)
	public void checkReadableParticipant(int matchId, int userId) {
		getReadableAccess(matchId, userId);
	}

	@Override
	@Transactional(readOnly = true)
	public void checkActiveParticipant(int matchId, int userId) {
		getActiveAccess(matchId, userId);
	}

	@Override
	@Transactional(readOnly = true)
	public ChatRoomResponse getChatRoom(int matchId, int userId) {

		MatchAccessVO access = getReadableAccess(matchId, userId);

		int partnerId = access.getPartnerId();
		String readOnlyReason = findBlockReason(userId, partnerId);

		UserResponse partner = userService.getUser(partnerId);

		// 차단 관계 / 정지된 상대면 접속 상태를 보여 주지 않는다
		boolean showPresence = partner != null && readOnlyReason == null;

		if (showPresence) {
			presenceService.apply(partner);
		}

		return new ChatRoomResponse(
				matchId,
				!isActive(access) || readOnlyReason != null,
				readOnlyReason,
				partnerId,
				(partner == null) ? null : partner.getNickname(),
				(partner == null) ? null : partner.getPhotoUrl(),
				showPresence && partner.isOnline(),
				showPresence ? partner.getLastActiveAt() : null);
	}

	@Override
	@Transactional(readOnly = true)
	public Integer findActivePartnerId(int matchId, int userId) {

		MatchAccessVO access = matchMapper.selectMatchAccess(matchId, userId);

		if (access == null || !access.isParticipant() || !isActive(access)) {
			return null;
		}

		// 차단 관계면 입력 중 표시도 보내지 않는다
		if (findBlockReason(userId, access.getPartnerId()) != null) {
			return null;
		}
		return access.getPartnerId();
	}

	/** 상대가 정지 중이면 SUSPENDED, 내가 차단했으면 BLOCKED_BY_ME, 상대가 나를 차단했으면 BLOCKED_ME, 아니면 null */
	private String findBlockReason(int userId, int partnerId) {

		if (userService.isSuspended(partnerId)) {
			return "SUSPENDED";
		}

		if (blockMapper.existsBlock(userId, partnerId) > 0) {
			return "BLOCKED_BY_ME";
		}
		if (blockMapper.existsBlock(partnerId, userId) > 0) {
			return "BLOCKED_ME";
		}
		return null;
	}

	@Override
    @Transactional
    public void leaveMatch(int matchId, int userId) {

		MatchAccessVO access = getParticipantAccess(matchId, userId);

		if (isActive(access)) {
			leaveActiveMatch(matchId, userId, access.getPartnerId());
			return;
		}

		if (isCancelledByPartner(access, userId)) {
			leaveCancelledMatch(matchId, userId);
			return;
		}

		// 이미 내가 나갔거나 둘 다 나간 매칭
		throw new MatchAlreadyCancelledException();
    }

	@Override
	@Transactional(readOnly = true)
	public PageResponse<MatchChatResponse> getMatches(int userId, String section, int page) {

		String validSection = SECTION_NEW.equals(section) ? SECTION_NEW : SECTION_MESSAGES;

		int size = CHAT_PAGE_SIZE;
		int offset = PageResponse.toOffset(page, size);

		List<MatchChatResponse> matches = matchMapper.selectMatches(userId, validSection, offset, size);

		presenceService.apply(matches);

		return PageResponse.of(
				matches,
				page,
				size,
				matchMapper.countMatches(userId, validSection));
	}

	@Override
	@Transactional(readOnly = true)
	public MatchChatResponse getMatchChat(int matchId, int userId) {

		MatchChatResponse match = matchMapper.selectMatchChat(matchId, userId);

		presenceService.apply(match);

		return match;
	}


	/**
	 * ACTIVE 매칭에서 먼저 나감 → CANCELLED
	 * 커밋 후 상대에게: 채팅방 화면은 읽기 전용으로, 채팅 목록은 "대화 종료" 표시로
	 */
	private void leaveActiveMatch(int matchId, int userId, int partnerId) {

        if (matchMapper.updateMatchCancelled(matchId, userId, null) == 0) {
            // 확인 직후 상대가 먼저 나간 경우 (동시성 엣지케이스)
            throw new MatchAlreadyCancelledException();
        }

        log.info("매칭 나가기(CANCELLED) - matchId: " + matchId + ", userId: " + userId);

        // 상대 채팅 목록 항목은 트랜잭션 안에서 미리 조회 (readOnly = true로 바뀐 상태)
        MatchChatResponse partnerChat = matchMapper.selectMatchChat(matchId, partnerId);
        Map<String, Integer> cancelEvent = Collections.singletonMap("matchId", matchId);

        TransactionUtils.afterCommit(() -> {

        	messagingTemplate.convertAndSendToUser(
        			String.valueOf(partnerId), StompDestinations.MATCH_CANCELLED, cancelEvent);

        	if (partnerChat != null) {
        		messagingTemplate.convertAndSendToUser(
        				String.valueOf(partnerId), StompDestinations.CHAT_LIST, partnerChat);
        	}
        });
	}

	/**
	 * 상대가 먼저 나간 매칭에서 나도 나감 → DESTROYED
	 * 상대는 이미 이 매칭을 볼 수 없으므로 알림 없음
	 */
	private void leaveCancelledMatch(int matchId, int userId) {

		if (matchMapper.updateMatchDestroyed(matchId) == 0) {
			throw new MatchAlreadyCancelledException();
		}

		log.info("매칭 나가기(DESTROYED) - matchId: " + matchId + ", userId: " + userId);
	}

	/** 없는 매칭이거나 참여자가 아니면 404 */
	private MatchAccessVO getParticipantAccess(int matchId, int userId) {

		MatchAccessVO access = matchMapper.selectMatchAccess(matchId, userId);

		if (access == null || !access.isParticipant()) {
			throw new MatchNotFoundException();
		}
		return access;
	}

	/** 대화 내용을 볼 수 있는 매칭: ACTIVE 또는 상대가 먼저 나간 매칭 (아니면 409) */
	private MatchAccessVO getReadableAccess(int matchId, int userId) {

		MatchAccessVO access = getParticipantAccess(matchId, userId);

		if (!isActive(access) && !isCancelledByPartner(access, userId)) {
			throw new MatchAlreadyCancelledException();
		}
		return access;
	}

	/** 메시지를 보낼 수 있는 매칭: ACTIVE만 (막을 상태를 나열하지 않고 ACTIVE일 때만 허용) */
	private MatchAccessVO getActiveAccess(int matchId, int userId) {

		MatchAccessVO access = getParticipantAccess(matchId, userId);

		if (!isActive(access)) {
			throw new MatchAlreadyCancelledException();
		}
		return access;
	}

	private boolean isActive(MatchAccessVO access) {
		return "ACTIVE".equals(access.getStatus());
	}

	/** 상대가 먼저 나간 매칭 (나는 아직 대화 내용을 볼 수 있음) */
	private boolean isCancelledByPartner(MatchAccessVO access, int userId) {
		return "CANCELLED".equals(access.getStatus())
				&& access.getCancelledBy() != null
				&& access.getCancelledBy() != userId;
	}
}
