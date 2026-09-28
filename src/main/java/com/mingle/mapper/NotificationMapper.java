package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.NotificationResponse;
import com.mingle.dto.NotificationSummary;

/**
 * 알림함 (mingle_notifications)
 *
 * target_id : MATCH는 matchId, FEED / FEED_LIKE는 feedId, LIKE / SYSTEM은 null
 * (채팅 메시지는 저장하지 않는다)
 * actor_id  : 알림을 만든 회원 (매칭 상대 / 메시지·댓글·피드 좋아요를 보낸 사람, 없으면 null)
 *             서버 안에서 중복 알림을 막는 데만 쓰고 화면에는 내보내지 않는다
 *             (스와이프 좋아요는 누가 보냈는지 가려야 해서 저장하지 않는다)
 */
@Mapper
public interface NotificationMapper {

	// 알림 저장 (type은 NotificationType 이름)
	int insertNotification(
			@Param("userId") int userId,
			@Param("type") String type,
			@Param("content") String content,
			@Param("targetId") Integer targetId,
			@Param("actorId") Integer actorId);

	// 내 알림 - 읽은 것 포함 (최근 순, lastId보다 오래된 것 size개, lastId가 0이면 처음부터)
	List<NotificationResponse> selectNotifications(
			@Param("userId") int userId,
			@Param("lastId") int lastId,
			@Param("size") int size);

	// 이 회원(actorId)이 이 대상에 대해 이미 알림을 만든 적이 있는지 (읽음 여부 무관)
	boolean existsNotificationFromActor(
			@Param("userId") int userId,
			@Param("type") String type,
			@Param("targetId") int targetId,
			@Param("actorId") int actorId);

	// 알림함에서 누른 알림 하나 읽음 (내 알림만, 종류 무관)
	int updateNotificationRead(
			@Param("userId") int userId,
			@Param("notificationId") int notificationId);

	// 알림함에서 × 로 지운 알림 하나 (내 알림만, 읽음 여부 무관)
	int deleteNotification(
			@Param("userId") int userId,
			@Param("notificationId") int notificationId);

	// 화면 표시용 요약 (채팅 점 / 알림함 배지)
	NotificationSummary selectSummary(@Param("userId") int userId);

	// 받은 좋아요를 봤을 때: 좋아요 알림 읽음
	int updateLikeNotificationsRead(@Param("userId") int userId);

	// 채팅방을 열었을 때: 그 방의 매칭 알림 읽음
	int updateMatchNotificationsRead(
			@Param("userId") int userId,
			@Param("matchId") int matchId);

	// 피드 글을 열었을 때: 그 글의 댓글 / 좋아요 알림 읽음
	int updateFeedNotificationsRead(
			@Param("userId") int userId,
			@Param("feedId") int feedId);

	// 같은 대상의 안 읽은 알림을 읽음으로 (새 알림으로 대신할 때, 기록은 남겨 중복 확인에 쓴다)
	// 바꾼 수를 돌려준다 (0이면 새로 생긴 알림)
	int updateUnreadNotificationsRead(
			@Param("userId") int userId,
			@Param("type") String type,
			@Param("targetId") int targetId);

	// 공지를 지웠을 때: 회원 알림함에 들어간 그 공지 알림도 지운다 (지운 수)
	int deleteNoticeNotifications(@Param("noticeId") int noticeId);
}
