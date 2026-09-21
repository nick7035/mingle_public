package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.CommentRequest;
import com.mingle.dto.CommentResponse;
import com.mingle.dto.FeedCreateRequest;
import com.mingle.dto.FeedResponse;
import com.mingle.dto.FeedUpdateRequest;
import com.mingle.dto.PageResponse;
import com.mingle.dto.UserResponse;
import com.mingle.mapper.FeedMapper;
import com.mingle.type.UploadDir;
import com.mingle.vo.CommentVO;
import com.mingle.vo.FeedVO;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class FeedServiceImpl implements FeedService {

    @Autowired
    private FeedMapper feedMapper;

    @Autowired
    private BadWordFilterService badWordFilterService;

    @Autowired
    private FileStorageService fileStorageService;

    /** 댓글 / 좋아요 알림 */
    @Autowired
    private NotificationService notificationService;

    /** 댓글 단 사람 / 좋아요 누른 사람의 닉네임 (알림 문구) */
    @Autowired
    private UserService userService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FeedResponse> getFeeds(int userId, int page, String category, boolean mine) {

        if (category != null && !CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("없는 카테고리입니다.");
        }

        int size = FEED_PAGE_SIZE;
        int offset = PageResponse.toOffset(page, size);

        return PageResponse.of(
                feedMapper.selectFeeds(userId, offset, size, category, mine),
                page,
                size,
                feedMapper.countFeeds(userId, category, mine));
    }

    @Override
    @Transactional(readOnly = true)
    public FeedResponse getFeed(int userId, int feedId) {

        FeedResponse feed = feedMapper.selectFeed(userId, feedId);

        if (feed == null) {
            throw new IllegalArgumentException("없는 글입니다.");
        }
        return feed;
    }

    @Override
    @Transactional
    public FeedResponse createFeed(int userId, FeedCreateRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("내용을 입력해 주세요.");
        }

        String title = trim(request.getTitle());
        String content = trim(request.getContent());
        String category = trim(request.getCategory());

        validate(title, content, category);

        FeedVO feed = new FeedVO();
        feed.setUserId(userId);
        feed.setTitle(title);
        feed.setCategory(category);
        feed.setContent(content);

        // 사진을 올렸으면 temp에서 feed 폴더로 옮긴다 (이름 검사도 저장소가 한다)
        String tempFileName = trim(request.getTempFileName());

        if (!tempFileName.isEmpty()) {
            feed.setImageUrl(fileStorageService.moveFromTemp(tempFileName, UploadDir.FEED));
        }

        feedMapper.insertFeed(feed);   // selectKey로 feed.id가 채워진다

        log.info("피드 작성 - userId: " + userId + ", feedId: " + feed.getId());

        return getFeed(userId, feed.getId());
    }

    @Override
    @Transactional
    public FeedResponse updateFeed(int userId, int feedId, FeedUpdateRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("수정할 내용을 입력해 주세요.");
        }

        FeedResponse feed = getFeed(userId, feedId);

        if (feed.getUserId() != userId) {
            throw new IllegalArgumentException("내가 쓴 글만 수정할 수 있습니다.");
        }

        String title = trim(request.getTitle());
        String content = trim(request.getContent());
        String category = trim(request.getCategory());

        validate(title, content, category);

        String imageUrl = feed.getImageUrl();
        String oldImageUrl = null;

        String tempFileName = trim(request.getTempFileName());

        if (!tempFileName.isEmpty()) {

            // 새 사진으로 교체 (옛 파일은 수정이 끝난 뒤에 지운다)
            imageUrl = fileStorageService.moveFromTemp(tempFileName, UploadDir.FEED);
            oldImageUrl = feed.getImageUrl();

        } else if (request.isRemoveImage()) {

            imageUrl = null;
            oldImageUrl = feed.getImageUrl();
        }

        if (feedMapper.updateFeed(feedId, userId, title, category, content, imageUrl) == 0) {
            throw new IllegalArgumentException("내가 쓴 글만 수정할 수 있습니다.");
        }

        // DB가 먼저 바뀐 뒤에 파일을 지운다 (지우고 실패하면 사진 없는 글이 된다)
        fileStorageService.delete(oldImageUrl);

        log.info("피드 수정 - userId: " + userId + ", feedId: " + feedId);

        return getFeed(userId, feedId);
    }

    @Override
    @Transactional
    public void deleteFeed(int userId, int feedId, boolean admin) {

        // 사진 경로를 먼저 읽어 둔다 (지우고 나면 알 수 없음)
        FeedResponse feed = feedMapper.selectFeed(userId, feedId);

        if (feed == null) {
            throw new IllegalArgumentException("없는 글입니다.");
        }

        // 일반 회원이 남의 글을 지우려 하면 0건 (댓글과 좋아요는 FK의 ON DELETE CASCADE로 함께 지워진다)
        if (feedMapper.deleteFeed(feedId, userId, admin) == 0) {
            throw new IllegalArgumentException("내가 쓴 글만 지울 수 있습니다.");
        }

        fileStorageService.delete(feed.getImageUrl());

        // 관리자가 남의 글을 지운 경우는 나중에 확인할 수 있게 따로 남긴다
        if (admin && feed.getUserId() != userId) {
            log.warn("관리자 피드 삭제 - adminId: " + userId
                    + ", feedId: " + feedId
                    + ", 작성자: " + feed.getUserId()
                    + ", 제목: " + feed.getTitle());
        } else {
            log.info("피드 삭제 - userId: " + userId + ", feedId: " + feedId);
        }
    }

    @Override
    @Transactional
    public FeedResponse like(int userId, int feedId) {

        // 없는 글이면 여기서 걸린다
        FeedResponse feed = getFeed(userId, feedId);

        // 여러 번 눌러도 한 번만 (알림도 다시 보내지 않는다)
        if (feedMapper.existsFeedLike(feedId, userId)) {
            return feed;
        }

        feedMapper.insertFeedLike(feedId, userId);

        FeedResponse liked = getFeed(userId, feedId);

        // 남의 글에 누른 좋아요면 글쓴이에게 알림 (내 글에 누른 좋아요는 알리지 않는다)
        int writerId = feed.getUserId();

        if (writerId != userId) {

            // "OO님 외 N명"의 N은 글쓴이 본인 좋아요를 뺀 수로 센다
            int otherLikeCount = liked.getLikeCount()
                    - (feedMapper.existsFeedLike(feedId, writerId) ? 1 : 0);

            notificationService.notifyFeedLike(feedId, writerId, userId, nicknameOf(userId), otherLikeCount);
        }

        return liked;
    }

    @Override
    @Transactional
    public FeedResponse unlike(int userId, int feedId) {

        // 없는 글이면 여기서 걸린다
        getFeed(userId, feedId);

        // 좋아요 취소는 알림을 지우지 않는다 (이미 본 알림일 수 있고, 토스트는 되돌릴 수 없다)
        feedMapper.deleteFeedLike(feedId, userId);

        return getFeed(userId, feedId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(int feedId) {
        return feedMapper.selectComments(feedId);
    }

    @Override
    @Transactional
    public CommentResponse addComment(int userId, int feedId, CommentRequest request) {

        String content = checkCommentContent(request);

        // 없는 글에는 댓글을 달 수 없다 (FK 위반 대신 안내 문구로)
        FeedResponse feed = getFeed(userId, feedId);

        CommentVO comment = new CommentVO(0, feedId, userId, content);
        feedMapper.insertComment(comment);   // selectKey로 comment.id가 채워진다

        // 남의 글에 단 댓글이면 글쓴이에게 알림 (내 글에 단 댓글은 알리지 않는다)
        if (feed.getUserId() != userId) {

            notificationService.notifyFeedComment(feedId, feed.getUserId(), userId, nicknameOf(userId), content);
        }

        return feedMapper.selectComment(comment.getId());
    }

    @Override
    @Transactional
    public CommentResponse updateComment(int userId, int commentId, CommentRequest request) {

        String content = checkCommentContent(request);

        if (feedMapper.selectComment(commentId) == null) {
            throw new IllegalArgumentException("없는 댓글입니다.");
        }

        if (feedMapper.updateComment(commentId, userId, content) == 0) {
            throw new IllegalArgumentException("내가 쓴 댓글만 고칠 수 있습니다.");
        }

        return feedMapper.selectComment(commentId);
    }

    @Override
    @Transactional
    public void deleteComment(int userId, int commentId, boolean admin) {

        if (feedMapper.deleteComment(commentId, userId, admin) == 0) {
            throw new IllegalArgumentException(admin
                    ? "없는 댓글입니다."
                    : "내가 쓴 댓글만 지울 수 있습니다.");
        }

        if (admin) {
            log.warn("관리자 댓글 삭제 - adminId: " + userId + ", commentId: " + commentId);
        }
    }

    /** 알림 문구에 쓸 닉네임 (탈퇴 등으로 조회되지 않으면 "누군가") */
    private String nicknameOf(int userId) {

        UserResponse user = userService.getUser(userId);

        return (user == null) ? "누군가" : user.getNickname();
    }

    private String checkCommentContent(CommentRequest request) {

        String content = (request == null) ? "" : trim(request.getContent());

        if (content.isEmpty()) {
            throw new IllegalArgumentException("댓글 내용을 입력해 주세요.");
        }
        if (content.length() > MAX_COMMENT_LENGTH) {
            throw new IllegalArgumentException("댓글은 " + MAX_COMMENT_LENGTH + "자까지 쓸 수 있습니다.");
        }
        return badWordFilterService.filterText(content);
    }

    private void validate(String title, String content, String category) {

        if (title.isEmpty()) {
            throw new IllegalArgumentException("제목을 입력해 주세요.");
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("제목은 " + MAX_TITLE_LENGTH + "자까지 쓸 수 있습니다.");
        }
        if (content.isEmpty()) {
            throw new IllegalArgumentException("내용을 입력해 주세요.");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new IllegalArgumentException("내용은 " + MAX_CONTENT_LENGTH + "자까지 쓸 수 있습니다.");
        }
        if (!CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("카테고리를 선택해 주세요.");
        }
        if (badWordFilterService.hasBadWord(title) || badWordFilterService.hasBadWord(content)) {
            throw new IllegalArgumentException("제목 또는 내용에 부적절한 단어가 포함되어 있습니다.");
        }
    }

    private String trim(String value) {
        return (value == null) ? "" : value.trim();
    }
}
