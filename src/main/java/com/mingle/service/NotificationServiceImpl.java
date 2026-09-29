package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.MatchChatResponse;
import com.mingle.dto.NotificationMessage;
import com.mingle.dto.NotificationResponse;
import com.mingle.dto.NotificationSummary;
import com.mingle.dto.UserResponse;
import com.mingle.mapper.NotificationMapper;
import com.mingle.type.NotificationType;
import com.mingle.util.TransactionUtils;
import com.mingle.websocket.StompDestinations;

import lombok.extern.log4j.Log4j;

/**
 * 알림 (WebSocket 토스트 + 알림함)
 *
 * 모든 알림은 알림함(mingle_notifications)에 저장하고, 저장이 커밋된 뒤에 토스트를 보낸다.
 * (토스트를 받은 화면이 바로 요약을 다시 조회해도 저장된 값이 보이도록)
 *
 * notifyMatch / notifyLike : SwipeServiceImpl이 커밋 후(TransactionUtils.afterCommit) 호출하므로
 *                            조회와 저장은 REQUIRES_NEW로 새 트랜잭션에서 한다.
 * 채팅 메시지는 알림함에 저장하지 않는다 (토스트는 ChatMessageServiceImpl이 보낸다)
 * notifySystem             : 호출한 쪽 트랜잭션에 묶인다.
 */
@Service
@Log4j
public class NotificationServiceImpl implements NotificationService {

	/** mingle_notifications.content VARCHAR2(200 CHAR) */
	private static final int MAX_CONTENT_LENGTH = 200;

	@Autowired
	private SimpMessagingTemplate messagingTemplate;

	@Autowired
	private UserService userService;

	@Autowired
	private MatchService matchService;

	@Autowired
	private NotificationMapper notificationMapper;


	/* ================================================================
	   알림 보내기
	   ================================================================ */

	@Override
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void notifyMatch(int matchId, int userId, int targetId) {

		// 각자 기준의 채팅 목록 항목 (nickname = 매칭 상대)
		MatchChatResponse myChat = matchService.getMatchChat(matchId, userId);
		MatchChatResponse targetChat = matchService.getMatchChat(matchId, targetId);

		if (myChat == null || targetChat == null) {
			log.warn("Match notification skipped - 채팅목록 데이터 없음, matchId: " + matchId);
			return;
		}

		NotificationMessage myNotification = matchNotification(targetId, myChat.getNickname(), matchId);
		NotificationMessage targetNotification = matchNotification(userId, targetChat.getNickname(), matchId);

		save(userId, myNotification);
		save(targetId, targetNotification);

		// 목록 항목은 알림 저장 전에 조회했으므로 "안 열어 본 새 매칭"으로 직접 표시한다
		myChat.setUnseen(true);
		targetChat.setUnseen(true);

		TransactionUtils.afterCommit(() -> {

			// 양쪽 채팅 목록의 "새로운 매칭" 줄에 추가 (/user/queue/chat-list)
			sendToUser(userId, StompDestinations.CHAT_LIST, myChat);
			sendToUser(targetId, StompDestinations.CHAT_LIST, targetChat);

			// 양쪽 토스트 (/user/queue/notification, 누르면 채팅방)
			sendToUser(userId, StompDestinations.NOTIFICATION, myNotification);
			sendToUser(targetId, StompDestinations.NOTIFICATION, targetNotification);
		});

		log.info("Match notification - matchId: " + matchId + ", userId: " + userId + ", targetId: " + targetId);
	}

	/** 매칭 알림 (partnerId / partnerNickname = 받는 사람 기준의 매칭 상대) */
	private NotificationMessage matchNotification(int partnerId, String partnerNickname, int matchId) {

		return new NotificationMessage(
				NotificationType.MATCH,
				partnerId,
				partnerNickname,
				partnerNickname + "님과 매칭되었어요!",
				matchId);
	}

	@Override
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void notifyLike(int userId, int targetId, boolean superLike, String message) {

		// 받은 좋아요 목록에 끼워 넣을 카드
		// 받는 사람이 무료 회원이고 일반 좋아요면 가려져서 온다 (슈퍼 좋아요는 그대로)
		UserResponse likeCard = userService.getReceivedLikeCard(targetId, userId, superLike, message);

		if (likeCard == null) {
			log.warn("Like notification skipped - 없는 회원: " + userId);
			return;
		}

		// Tinder처럼 알림에는 누가 보냈는지 쓰지 않는다 (누군지는 받은 좋아요 목록에서 확인)
		NotificationMessage notification = new NotificationMessage(
				NotificationType.LIKE,
				0,
				null,
				superLike
						? (message == null
								? "누군가 회원님에게 슈퍼 좋아요를 보냈어요!"
								: "누군가 메시지와 함께 슈퍼 좋아요를 보냈어요!")
						: "새로운 좋아요를 받았어요!",
				null);   // 누르면 받은 좋아요 목록(채팅 목록 화면)으로

		save(targetId, notification);

		TransactionUtils.afterCommit(() -> {

			// 받은 좋아요 목록 갱신 (/user/queue/like)
			sendToUser(targetId, StompDestinations.LIKE, likeCard);

			sendToUser(targetId, StompDestinations.NOTIFICATION, notification);
		});

		log.info("Like notification - userId: " + userId + ", targetId: " + targetId + ", superLike: " + superLike);
	}

	@Override
	@Transactional
	public void notifyFeedComment(int feedId, int writerId, int commenterId, String commenterNickname, String comment) {

		// 댓글은 내용이 저마다 달라서 합치지 않고 하나씩 쌓는다 (좋아요는 "OO님 외 N명" 한 줄로 합친다)
		NotificationMessage notification = new NotificationMessage(
				NotificationType.FEED,
				commenterId,
				commenterNickname,
				commenterNickname + "님이 댓글을 남겼어요: " + comment,
				feedId);   // 누르면 피드 화면의 이 글로

		save(writerId, notification);

		TransactionUtils.afterCommit(() ->
				sendToUser(writerId, StompDestinations.NOTIFICATION, notification));

		log.info("Feed comment notification - feedId: " + feedId + ", writerId: " + writerId + ", commenterId: " + commenterId);
	}

	@Override
	@Transactional
	public void notifyCommentReply(int feedId, int commentWriterId, int replierId, String replierNickname, String reply) {

		NotificationMessage notification = new NotificationMessage(
				NotificationType.FEED,
				replierId,
				replierNickname,
				replierNickname + "님이 답글을 남겼어요: " + reply,
				feedId);   // 누르면 피드 화면의 이 글로

		save(commentWriterId, notification);

		TransactionUtils.afterCommit(() ->
				sendToUser(commentWriterId, StompDestinations.NOTIFICATION, notification));

		log.info("Comment reply notification - feedId: " + feedId + ", commentWriterId: " + commentWriterId + ", replierId: " + replierId);
	}

	@Override
	@Transactional
	public void notifyCommentMention(int feedId, int mentionedId, int writerId, String writerNickname, String comment) {

		NotificationMessage notification = new NotificationMessage(
				NotificationType.FEED,
				writerId,
				writerNickname,
				writerNickname + "님이 회원님을 언급했어요: " + comment,
				feedId);   // 누르면 피드 화면의 이 글로

		save(mentionedId, notification);

		TransactionUtils.afterCommit(() ->
				sendToUser(mentionedId, StompDestinations.NOTIFICATION, notification));

		log.info("Comment mention notification - feedId: " + feedId + ", mentionedId: " + mentionedId + ", writerId: " + writerId);
	}

	@Override
	@Transactional
	public void notifyFeedLike(int feedId, int writerId, int likerId, String likerNickname, int otherLikeCount) {

		// 같은 사람이 이 글에 이미 좋아요 알림을 보냈으면 (좋아요를 껐다 다시 켬) 알리지 않는다
		if (notificationMapper.existsNotificationFromActor(writerId, NotificationType.FEED_LIKE.name(), feedId, likerId)) {

			log.info("Feed like notification skipped (다시 누른 좋아요) - feedId: " + feedId + ", likerId: " + likerId);
			return;
		}

		// 글당 안 읽은 좋아요 알림은 한 줄만 (이전 줄은 지우지 않고 읽음으로 돌려 누가 보냈는지 기록을 남긴다)
		int replaced = notificationMapper.updateUnreadNotificationsRead(writerId, NotificationType.FEED_LIKE.name(), feedId);

		String content = (otherLikeCount <= 1)
				? likerNickname + "님이 회원님의 글을 좋아해요."
				: likerNickname + "님 외 " + (otherLikeCount - 1) + "명이 회원님의 글을 좋아해요.";

		NotificationMessage notification = new NotificationMessage(
				NotificationType.FEED_LIKE,
				likerId,
				likerNickname,
				content,
				feedId);   // 누르면 피드 화면의 이 글로

		save(writerId, notification);

		if (replaced == 0) {
			TransactionUtils.afterCommit(() ->
					sendToUser(writerId, StompDestinations.NOTIFICATION, notification));
		}

		log.info("Feed like notification - feedId: " + feedId + ", writerId: " + writerId + ", likerId: " + likerId
				+ ", likes: " + otherLikeCount + (replaced == 0 ? "" : " (문구만 갱신)"));
	}

	@Override
	@Transactional
	public void notifySystem(int userId, String content, Integer targetId) {

		NotificationMessage notification = new NotificationMessage(
				NotificationType.SYSTEM,
				0,      // 운영 알림은 보낸 회원이 없다
				null,
				content,
				targetId);

		save(userId, notification);

		// 저장이 커밋된 뒤에 보낸다 (롤백되면 토스트도 가지 않는다)
		TransactionUtils.afterCommit(() ->
				sendToUser(userId, StompDestinations.NOTIFICATION, notification));

		log.info("System notification - userId: " + userId + ", content: " + content);
	}

	@Override
	@Transactional
	public void notifyNotice(int userId, int noticeId, String title) {

		NotificationMessage notification = new NotificationMessage(
				NotificationType.NOTICE,
				0,      // 공지는 보낸 회원을 밝히지 않는다
				null,
				title,
				noticeId);

		save(userId, notification);

		// 저장이 커밋된 뒤에 보낸다 (롤백되면 토스트도 가지 않는다)
		TransactionUtils.afterCommit(() ->
				sendToUser(userId, StompDestinations.NOTIFICATION, notification));
	}


	@Override
	@Transactional
	public void notifyGroupChatOpened(int userId, int roomId, String title) {

		NotificationMessage notification = new NotificationMessage(
				NotificationType.GROUP_CHAT,
				0,
				null,
				"'" + title + "' 모임 채팅방이 열렸어요",
				roomId);

		save(userId, notification);

		// 저장이 커밋된 뒤에 보낸다 (롤백되면 토스트도 가지 않는다)
		TransactionUtils.afterCommit(() ->
				sendToUser(userId, StompDestinations.NOTIFICATION, notification));
	}


	/* ================================================================
	   조회 / 읽음
	   ================================================================ */

	@Override
	@Transactional(readOnly = true)
	public NotificationSummary getSummary(int userId) {
		return notificationMapper.selectSummary(userId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<NotificationResponse> getNotifications(int userId, int lastId) {
		return notificationMapper.selectNotifications(userId, Math.max(lastId, 0), NOTIFICATION_PAGE_SIZE);
	}

	@Override
	@Transactional
	public void readNotification(int userId, int notificationId) {
		notificationMapper.updateNotificationRead(userId, notificationId);
	}

	@Override
	@Transactional
	public void deleteNotification(int userId, int notificationId) {
		notificationMapper.deleteNotification(userId, notificationId);
	}

	@Override
	@Transactional
	public void readLikeNotifications(int userId) {
		notificationMapper.updateLikeNotificationsRead(userId);
	}

	@Override
	@Transactional
	public void readMatchNotifications(int userId, int matchId) {
		notificationMapper.updateMatchNotificationsRead(userId, matchId);
	}

	@Override
	@Transactional
	public void readFeedNotifications(int userId, int feedId) {
		notificationMapper.updateFeedNotificationsRead(userId, feedId);
	}

	@Override
	@Transactional
	public void readNoticeNotifications(int userId, int noticeId) {
		notificationMapper.updateUnreadNotificationsRead(userId, NotificationType.NOTICE.name(), noticeId);
	}

	@Override
	@Transactional
	public void readGroupChatNotifications(int userId, int roomId) {
		notificationMapper.updateUnreadNotificationsRead(userId, NotificationType.GROUP_CHAT.name(), roomId);
	}


	/* ================================================================
	   공통
	   ================================================================ */

	/** 알림함 저장 (content는 200자까지) */
	private void save(int userId, NotificationMessage notification) {

		String content = (notification.getMessage() == null) ? "" : notification.getMessage();

		if (content.length() > MAX_CONTENT_LENGTH) {
			content = content.substring(0, MAX_CONTENT_LENGTH - 3) + "...";
		}

		// senderId가 0이면 보낸 회원이 없거나 밝히지 않는 알림 (운영 알림 / 스와이프 좋아요)
		Integer actorId = (notification.getSenderId() > 0) ? notification.getSenderId() : null;

		notificationMapper.insertNotification(
				userId,
				notification.getType().name(),
				content,
				notification.getTargetId(),
				actorId);
	}

	private void sendToUser(int userId, String destination, Object payload) {
		messagingTemplate.convertAndSendToUser(String.valueOf(userId), destination, payload);
	}
}
