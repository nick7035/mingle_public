package com.mingle.service;

import java.util.List;
import com.mingle.dto.NotificationResponse;
import com.mingle.dto.NotificationSummary;

/**
 * 알림 (토스트 + 알림함 저장 + 화면 표시 기준)
 *
 * 표시 기준은 Tinder를 따른다.
 * - 좋아요  : 토스트에 누가 보냈는지 쓰지 않는다. 받은 좋아요 목록을 열면 새 좋아요 표시가 사라진다.
 * - 매칭    : 양쪽 모두 "OO님과 매칭되었어요". 채팅방을 열기 전까지 새로운 매칭에 빨간 점.
 * - 댓글    : 내 글에 남이 댓글을 달면 "OO님이 댓글을 남겼어요: 내용". 글을 열면 읽음.
 * - 피드 좋아요 : "OO님 외 N명이 회원님의 글을 좋아해요". 글을 열면 읽음.
 * - 채팅    : "OO님이 새 메시지를 보냈어요." 토스트만 (알림함에는 저장하지 않음, ChatMessageServiceImpl이 보낸다)
 *            목록에는 숫자 대신 빨간 점 + 굵은 글씨.
 * - 채팅 아이콘 : 위 셋 중 하나라도 있으면 숫자 없이 빨간 점
 * - 알림함 🔔  : 운영 알림(SYSTEM) + 피드 댓글(FEED) + 피드 좋아요(FEED_LIKE)만 숫자 배지
 */
public interface NotificationService {

    /** 알림함 한 번에 보여 줄 개수 */
    int NOTIFICATION_PAGE_SIZE = 20;

    /** 매칭 성사 → 양쪽 채팅목록 갱신 + 양쪽 알림함 저장 + 양쪽 토스트 */
    void notifyMatch(int matchId, int userId, int targetId);

    /**
     * 좋아요 / 슈퍼 좋아요 받음 → 받은 좋아요 목록 갱신 + 알림함 저장 + 토스트 (보낸 사람은 밝히지 않음)
     * message : 플래티넘의 매칭 전 메시지 (없으면 null, 받은 좋아요 카드에 보인다)
     */
    void notifyLike(int userId, int targetId, boolean superLike, String message);

    /**
     * 내 피드 글에 새 댓글 → 글쓴이에게 알림함 저장 + 커밋 후 토스트
     * 댓글마다 알림이 하나씩 쌓인다 (합치지 않음). 호출한 쪽(댓글 저장) 트랜잭션에 묶인다.
     */
    void notifyFeedComment(int feedId, int writerId, int commenterId, String commenterNickname, String comment);

    /**
     * 내 댓글에 답글 → 댓글 작성자에게 알림함 저장 + 커밋 후 토스트
     * 누르면 피드 화면의 그 글로 간다. 호출한 쪽(답글 저장) 트랜잭션에 묶인다.
     */
    void notifyCommentReply(int feedId, int commentWriterId, int replierId, String replierNickname, String reply);

    /**
     * 댓글에서 @닉네임으로 언급됨 → 언급된 회원에게 알림함 저장 + 커밋 후 토스트
     * 누르면 피드 화면의 그 글로 간다. 호출한 쪽(댓글 저장) 트랜잭션에 묶인다.
     */
    void notifyCommentMention(int feedId, int mentionedId, int writerId, String writerNickname, String comment);

    /**
     * 내 피드 글에 좋아요 → 글쓴이에게 알림함 저장 (+ 새로 생긴 알림이면 토스트)
     * - 같은 사람이 같은 글에 다시 누른 좋아요(껐다 켜기)는 알리지 않는다 (actor_id로 확인)
     * - 같은 글의 안 읽은 좋아요 알림은 "OO님 외 N명" 한 줄로 바꾼다 (이미 있었으면 토스트는 생략)
     *
     * @param otherLikeCount 글쓴이 본인을 뺀 이 글의 좋아요 수 (방금 누른 것 포함)
     */
    void notifyFeedLike(int feedId, int writerId, int likerId, String likerNickname, int otherLikeCount);

    /** 운영 알림 (SYSTEM) → 알림함 저장 + 커밋 후 토스트. 호출한 쪽 트랜잭션에 묶인다. */
    void notifySystem(int userId, String content, Integer targetId);

    /**
     * 관리자 공지사항 (NOTICE) → 알림함 저장 + 커밋 후 토스트. 호출한 쪽 트랜잭션에 묶인다.
     * 알림 문구는 공지 제목, 누르면 화면이 GET /api/notices/{noticeId}로 내용을 팝업한다.
     * 전체 발송은 NoticeService.createNotice
     */
    void notifyNotice(int userId, int noticeId, String title);

    /**
     * 모임 단체 채팅방 개설 (GROUP_CHAT) → 멤버에게 알림함 저장 + 커밋 후 토스트. 호출한 쪽 트랜잭션에 묶인다.
     * 누르면 채팅방으로, 방을 열면 읽음 (readGroupChatNotifications)
     */
    void notifyGroupChatOpened(int userId, int roomId, String title);


    /** 화면 표시용 요약 (채팅 아이콘 점 / 알림함 배지) */
    NotificationSummary getSummary(int userId);

    /**
     * 내 알림함 - 읽은 알림 포함, 지우기 전까지 남는다 (최근 순, NOTIFICATION_PAGE_SIZE개씩)
     * lastId보다 오래된 것을 준다 (처음은 0)
     */
    List<NotificationResponse> getNotifications(int userId, int lastId);

    /** 알림함에서 누른 알림 읽음 (종류 무관, 내 알림만) */
    void readNotification(int userId, int notificationId);

    /** 알림함에서 × 로 지운 알림 (내 알림만, 읽음 여부 무관) */
    void deleteNotification(int userId, int notificationId);

    /** 받은 좋아요 목록을 봤을 때 - 좋아요 알림 읽음 */
    void readLikeNotifications(int userId);

    /** 채팅방을 열었을 때 - 그 방의 매칭 알림 읽음 */
    void readMatchNotifications(int userId, int matchId);

    /** 피드 글을 열었을 때 - 그 글의 댓글 / 좋아요 알림 읽음 */
    void readFeedNotifications(int userId, int feedId);

    /** 공지 팝업을 열었을 때 (토스트에서 연 경우 등) - 그 공지 알림 읽음 */
    void readNoticeNotifications(int userId, int noticeId);

    /** 단체 채팅방을 열었을 때 - 그 방의 개설 알림 읽음 */
    void readGroupChatNotifications(int userId, int roomId);
}
