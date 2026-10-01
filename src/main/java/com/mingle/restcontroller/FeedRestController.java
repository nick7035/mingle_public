package com.mingle.restcontroller;

import java.util.List;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.CommentRequest;
import com.mingle.dto.CommentResponse;
import com.mingle.dto.FeedCreateRequest;
import com.mingle.dto.FeedResponse;
import com.mingle.dto.FeedUpdateRequest;
import com.mingle.dto.PageResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.FeedService;

/**
 * 피드 (글 / 좋아요 / 댓글)
 * 사진은 /api/uploads/temp로 먼저 올리고 임시 파일명만 보낸다.
 */
@RestController
@RequestMapping("/api/feeds")
public class FeedRestController {

    @Autowired
    private FeedService feedService;


    // 피드 목록 (FeedService.FEED_PAGE_SIZE개씩, 아래로 스크롤하면 다음 page)
    // category 없으면 전체 피드, mine=true면 내가 쓴 글만 (탭 필터)
    @GetMapping
    public ResponseEntity<PageResponse<FeedResponse>> getFeeds(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "false") boolean mine,
            @LoginUserId int userId) {

        return ResponseEntity.ok(feedService.getFeeds(userId, page, category, mine));
    }


    // 피드 한 건 (알림을 눌러 들어왔을 때, 없거나 삭제된 글이면 400)
    @GetMapping("/{feedId}")
    public ResponseEntity<FeedResponse> getFeed(
            @PathVariable int feedId,
            @LoginUserId int userId) {

        return ResponseEntity.ok(feedService.getFeed(userId, feedId));
    }


    // 피드 작성
    @PostMapping
    public ResponseEntity<FeedResponse> createFeed(
            @RequestBody FeedCreateRequest request,
            @LoginUserId int userId) {

        return ResponseEntity.ok(feedService.createFeed(userId, request));
    }


    // 피드 수정 (본인 글만, 사진 교체 / 제거 포함)
    @PutMapping("/{feedId}")
    public ResponseEntity<FeedResponse> updateFeed(
            @PathVariable int feedId,
            @RequestBody FeedUpdateRequest request,
            @LoginUserId int userId) {

        return ResponseEntity.ok(feedService.updateFeed(userId, feedId, request));
    }


    // 피드 삭제 (본인 글만, 관리자는 누구 글이든)
    @DeleteMapping("/{feedId}")
    public ResponseEntity<Void> deleteFeed(
            @PathVariable int feedId,
            @LoginUserId int userId,
            HttpServletRequest request) {

        feedService.deleteFeed(userId, feedId, isAdmin(request));

        return ResponseEntity.noContent().build();
    }

    // 관심없음: 이 글을 내 피드에서 숨긴다 (204)
    @PutMapping("/{feedId}/hidden")
    public ResponseEntity<Void> hideFeed(
            @PathVariable int feedId,
            @LoginUserId int userId) {

        feedService.hideFeed(userId, feedId);

        return ResponseEntity.noContent().build();
    }


    // 좋아요 → 바뀐 피드 (여러 번 보내도 한 번만)
    @PutMapping("/{feedId}/like")
    public ResponseEntity<FeedResponse> like(
            @PathVariable int feedId,
            @LoginUserId int userId) {

        return ResponseEntity.ok(feedService.like(userId, feedId));
    }

    // 좋아요 취소 → 바뀐 피드
    @DeleteMapping("/{feedId}/like")
    public ResponseEntity<FeedResponse> unlike(
            @PathVariable int feedId,
            @LoginUserId int userId) {

        return ResponseEntity.ok(feedService.unlike(userId, feedId));
    }


    /* ================= 모임글 ================= */

    // 모임 참가 → 바뀐 피드 (내 성별 자리가 다 찼으면 400)
    @PutMapping("/{feedId}/join")
    public ResponseEntity<FeedResponse> joinMeetup(
            @PathVariable int feedId,
            @LoginUserId int userId) {

        return ResponseEntity.ok(feedService.joinMeetup(userId, feedId));
    }

    // 모임 참가 취소 → 바뀐 피드 (글쓴이는 취소할 수 없다)
    @DeleteMapping("/{feedId}/join")
    public ResponseEntity<FeedResponse> leaveMeetup(
            @PathVariable int feedId,
            @LoginUserId int userId) {

        return ResponseEntity.ok(feedService.leaveMeetup(userId, feedId));
    }


    /* ================= 댓글 ================= */

    @GetMapping("/{feedId}/comments")
    public ResponseEntity<List<CommentResponse>> getComments(
            @PathVariable int feedId) {

        return ResponseEntity.ok(feedService.getComments(feedId));
    }


    // 댓글 작성 → 201 방금 쓴 댓글
    @PostMapping("/{feedId}/comments")
    public ResponseEntity<CommentResponse> addComment(
            @PathVariable int feedId,
            @RequestBody CommentRequest request,
            @LoginUserId int userId) {

        return ResponseEntity.status(HttpStatus.CREATED).body(feedService.addComment(userId, feedId, request));
    }


    // 댓글 수정 (본인 댓글만) → 수정한 댓글
    @PutMapping("/comments/{commentId}")
    public ResponseEntity<CommentResponse> updateComment(
            @PathVariable int commentId,
            @RequestBody CommentRequest request,
            @LoginUserId int userId) {

        return ResponseEntity.ok(feedService.updateComment(userId, commentId, request));
    }


    // 댓글 삭제 (본인 댓글만, 관리자는 누구 댓글이든)
    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable int commentId,
            @LoginUserId int userId,
            HttpServletRequest request) {

        feedService.deleteComment(userId, commentId, isAdmin(request));

        return ResponseEntity.noContent().build();
    }


    /**
     * 관리자인지 (mingle_auth의 ADMIN → Security에서 ROLE_ADMIN)
     * isUserInRole은 ROLE_ 접두사를 알아서 붙여 비교한다.
     */
    private boolean isAdmin(HttpServletRequest request) {
        return request.isUserInRole("ADMIN");
    }
}
