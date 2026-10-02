package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.CommentResponse;
import com.mingle.dto.FeedResponse;
import com.mingle.dto.MeetupMemberResponse;
import com.mingle.dto.MeetupResponse;
import com.mingle.vo.CommentVO;
import com.mingle.vo.FeedVO;

@Mapper
public interface FeedMapper {

	/* ================= 피드 ================= */

	// 피드 작성 (selectKey로 feed.id가 채워짐)
	int insertFeed(FeedVO feed);

	// 피드 목록 (최신순, offset부터 size개, liked는 userId 기준)
	// category가 있으면 그 카테고리만, mine이 true면 내가 쓴 글만
	List<FeedResponse> selectFeeds(
			@Param("userId") int userId,
			@Param("offset") int offset,
			@Param("size") int size,
			@Param("category") String category,
			@Param("mine") boolean mine);

	// 전체 피드 수 (더 불러올 게 있는지 확인용, selectFeeds와 같은 필터)
	int countFeeds(
			@Param("userId") int userId,
			@Param("category") String category,
			@Param("mine") boolean mine);

	// 피드 한 건 (liked는 userId 기준, 없으면 null)
	FeedResponse selectFeed(
			@Param("userId") int userId,
			@Param("feedId") int feedId);

	// 피드 수정 (본인 글만, imageUrl이 null이면 사진을 뗀다)
	int updateFeed(
			@Param("feedId") int feedId,
			@Param("userId") int userId,
			@Param("title") String title,
			@Param("category") String category,
			@Param("content") String content,
			@Param("imageUrl") String imageUrl);

	// 피드 삭제 (본인 글만, 관리자는 누구 글이든, 댓글과 좋아요는 FK의 ON DELETE CASCADE로 함께 지워짐)
	int deleteFeed(
			@Param("feedId") int feedId,
			@Param("userId") int userId,
			@Param("admin") boolean admin);

	int markFeedAdminDeleted(
			@Param("feedId") int feedId,
			@Param("userId") int userId);

	int markFeedReportHidden(
			@Param("feedId") int feedId,
			@Param("userId") int userId);

	// 이 사진을 쓰는 피드가 있는지 (schedule.UploadCleanupTask가 고아 파일을 지울 때)
	boolean existsImageUrl(String imageUrl);


	/* ================= 좋아요 ================= */

	int insertFeedLike(
			@Param("feedId") int feedId,
			@Param("userId") int userId);

	int deleteFeedLike(
			@Param("feedId") int feedId,
			@Param("userId") int userId);

	boolean existsFeedLike(
			@Param("feedId") int feedId,
			@Param("userId") int userId);
	
	/* ================= 관심없음 (내 피드에서 숨기기) ================= */
			
	// 이 글을 내 피드에서 숨긴다 (이미 숨겼으면 아무것도 하지 않는다)
	int insertFeedHidden(
			@Param("userId") int userId,
			@Param("feedId") int feedId);


	/* ================= 모임글 ================= */

	int insertMeetup(
			@Param("feedId") int feedId,
			@Param("maleCapacity") int maleCapacity,
			@Param("femaleCapacity") int femaleCapacity);

	// 모집 인원 (참가 / 취소할 때 행을 잠가서 동시에 눌러도 정원을 넘지 않게, 모임글이 아니면 null)
	MeetupResponse selectMeetupForUpdate(int feedId);

	// 여러 글의 모집 인원 (목록 화면, 모임글만 나온다)
	List<MeetupResponse> selectMeetups(@Param("feedIds") List<Integer> feedIds);

	// 여러 글의 참가자 (참가한 순서)
	List<MeetupMemberResponse> selectMeetupMembers(@Param("feedIds") List<Integer> feedIds);

	int insertMeetupMember(
			@Param("feedId") int feedId,
			@Param("userId") int userId,
			@Param("gender") String gender);

	int deleteMeetupMember(
			@Param("feedId") int feedId,
			@Param("userId") int userId);


	/* ================= 댓글 ================= */

	// 댓글 목록 (오래된 순)
	List<CommentResponse> selectComments(int feedId);

	// 댓글 작성 (selectKey로 comment.id가 채워짐)
	int insertComment(CommentVO comment);

	// 댓글 수정 (본인 댓글만)
	int updateComment(
			@Param("commentId") int commentId,
			@Param("userId") int userId,
			@Param("content") String content);

	// 댓글 삭제 (본인 댓글만, 관리자는 누구 댓글이든)
	int deleteComment(
			@Param("commentId") int commentId,
			@Param("userId") int userId,
			@Param("admin") boolean admin);

	// 댓글 하나 (없으면 null, 삭제 표시된 댓글도 돌려준다)
	CommentResponse selectComment(int commentId);

	// 이 댓글에 달린 답글 수
	int countReplies(int commentId);

	// 답글이 남아 있는 댓글은 지우지 않고 "삭제된 댓글"로 표시만 한다
	int markCommentDeleted(int commentId);

	int markCommentAdminDeleted(
			@Param("commentId") int commentId,
			@Param("userId") int userId);

	// 댓글에서 언급한 닉네임들의 회원 id (없는 닉네임은 빠진다)
	List<Integer> selectUserIdsByNicknames(@Param("nicknames") List<String> nicknames);
}
