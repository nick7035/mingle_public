package com.mingle.service;

import java.util.Arrays;
import java.util.List;

import com.mingle.dto.CommentRequest;
import com.mingle.dto.CommentResponse;
import com.mingle.dto.FeedCreateRequest;
import com.mingle.dto.FeedResponse;
import com.mingle.dto.FeedUpdateRequest;
import com.mingle.dto.PageResponse;

/**
 * 피드 (글 / 좋아요 / 댓글)
 *
 * 사진은 먼저 temp에 올려 두고(/api/uploads/temp), 글을 저장할 때 feed 폴더로 옮긴다.
 */
public interface FeedService {

    /** 목록을 한 번에 가져오는 개수 (아래로 스크롤하면 다음 페이지) */
    int FEED_PAGE_SIZE = 10;

    /** mingle_feeds의 CHECK 제약과 같아야 함 */
    List<String> CATEGORIES = Arrays.asList("NORMAL", "PLACE", "REVIEW", "MEETUP");

    /** 모임글 (남 / 여 모집 인원, 참가하기) */
    String MEETUP = "MEETUP";

    /** 모임 성별당 최대 인원 (mingle_feed_meetups의 CHECK 제약과 같아야 함) */
    int MAX_MEETUP_CAPACITY = 5;

    int MAX_TITLE_LENGTH = 100;
    int MAX_CONTENT_LENGTH = 1000;
    int MAX_COMMENT_LENGTH = 500;

    /** 피드 목록 (최신순, page는 1부터). category가 null이면 전체, mine이 true면 내가 쓴 글만 */
    PageResponse<FeedResponse> getFeeds(int userId, int page, String category, boolean mine);

    /** 피드 한 건 (없으면 IllegalArgumentException) */
    FeedResponse getFeed(int userId, int feedId);

    /** 피드 작성 (사진이 있으면 temp에서 feed 폴더로 옮긴다) */
    FeedResponse createFeed(int userId, FeedCreateRequest request);

    /** 피드 수정 (본인 글만, 사진 교체 / 제거 포함) */
    FeedResponse updateFeed(int userId, int feedId, FeedUpdateRequest request);

    /**
     * 피드 삭제 (댓글·좋아요는 DB가 함께 지우고 사진 파일도 지운다)
     * 일반 회원은 본인 글만, 관리자(admin)는 누구 글이든 지울 수 있다.
     */
    void deleteFeed(int userId, int feedId, boolean admin);

    /**
     * 관심없음 (이 글을 내 피드에서 숨긴다, 이미 숨겼으면 그대로)
     * 없는 글이거나 내 글이면 IllegalArgumentException
     */
    void hideFeed(int userId, int feedId);

    /** 좋아요 (이미 눌렀으면 그대로, 누른 뒤의 피드를 돌려준다) */
    FeedResponse like(int userId, int feedId);

    /** 좋아요 취소 (안 눌렀으면 그대로, 취소한 뒤의 피드를 돌려준다) */
    FeedResponse unlike(int userId, int feedId);

    /**
     * 모임 참가 (이미 참가했으면 그대로, 참가한 뒤의 피드를 돌려준다)
     * 모임글이 아니거나 내 성별 자리가 다 찼으면 IllegalArgumentException
     */
    FeedResponse joinMeetup(int userId, int feedId);

    /** 모임 참가 취소 (글쓴이는 취소할 수 없다, 취소한 뒤의 피드를 돌려준다) */
    FeedResponse leaveMeetup(int userId, int feedId);

    /** 댓글 + 답글 목록 (오래된 순, 답글은 parentId로 원 댓글을 가리킨다) */
    List<CommentResponse> getComments(int feedId);

    /**
     * 댓글 / 답글 작성 → 방금 쓴 댓글
     * request.parentId가 있으면 답글 (원 댓글에만, 답글에는 달 수 없다)
     * 글쓴이 / 원 댓글 작성자 / @닉네임으로 언급된 회원에게 알림 (한 사람에게 하나씩)
     */
    CommentResponse addComment(int userId, int feedId, CommentRequest request);

    /** 댓글 수정 (본인 댓글만) → 수정한 댓글 */
    CommentResponse updateComment(int userId, int commentId, CommentRequest request);

    /**
     * 댓글 삭제 (일반 회원은 본인 댓글만, 관리자는 누구 댓글이든)
     * 답글이 달린 댓글은 "삭제된 댓글"로 표시만 하고, 답글이 모두 지워지면 그때 지운다
     */
    void deleteComment(int userId, int commentId, boolean admin);
}
