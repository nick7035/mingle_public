package com.mingle.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.CommentRequest;
import com.mingle.dto.CommentResponse;
import com.mingle.dto.FeedCreateRequest;
import com.mingle.dto.FeedResponse;
import com.mingle.dto.FeedUpdateRequest;
import com.mingle.dto.MeetupMemberResponse;
import com.mingle.dto.MeetupResponse;
import com.mingle.dto.PageResponse;
import com.mingle.dto.UserResponse;
import com.mingle.mapper.FeedMapper;
import com.mingle.type.UploadDir;
import com.mingle.util.TransactionUtils;
import com.mingle.vo.CommentVO;
import com.mingle.vo.FeedVO;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class FeedServiceImpl implements FeedService {

    /** 댓글 속 언급 "@닉네임" (공백 전까지가 닉네임) */
    private static final Pattern MENTION = Pattern.compile("@(\\S+)");

    /** 한 댓글에서 알림을 보낼 언급 수 */
    private static final int MAX_MENTIONS = 5;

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

        List<FeedResponse> feeds = feedMapper.selectFeeds(userId, offset, size, category, mine);
        attachMeetups(userId, feeds);

        return PageResponse.of(
                feeds,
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

        attachMeetups(userId, Collections.singletonList(feed));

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

        // 모임글이면 모집 인원이 맞는지 사진을 옮기기 전에 확인한다
        // (사진을 먼저 옮기면 검사에 걸렸을 때 temp 파일이 없어져 다시 올려야 한다)
        String writerGender = null;

        if (MEETUP.equals(category)) {
            writerGender = genderOf(userId);
            validateMeetupCapacity(request.getMaleCapacity(), request.getFemaleCapacity(), writerGender);
        }

        // 사진을 올렸으면 temp에서 feed 폴더로 옮긴다 (이름 검사도 저장소가 한다)
        String tempFileName = trim(request.getTempFileName());

        if (!tempFileName.isEmpty()) {

            String imageUrl = fileStorageService.moveFromTemp(tempFileName, UploadDir.FEED);
            feed.setImageUrl(imageUrl);

            // 저장이 롤백되면 옮겨 둔 파일은 아무 글도 가리키지 않으므로 지운다
            TransactionUtils.afterRollback(() -> fileStorageService.delete(imageUrl));
        }

        feedMapper.insertFeed(feed);   // selectKey로 feed.id가 채워진다

        // 글쓴이도 자기 성별 자리 1개에 들어간다
        if (writerGender != null) {
            feedMapper.insertMeetup(feed.getId(), capacity(request.getMaleCapacity()), capacity(request.getFemaleCapacity()));
            feedMapper.insertMeetupMember(feed.getId(), userId, writerGender);
        }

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

        // 모집 인원은 고칠 수 없으므로 모임글 ↔ 다른 카테고리로는 바꾸지 않는다
        if (MEETUP.equals(feed.getCategory()) != MEETUP.equals(category)) {
            throw new IllegalArgumentException("모임글은 다른 카테고리로, 다른 글은 모임으로 바꿀 수 없습니다.");
        }

        String imageUrl = feed.getImageUrl();
        String oldImageUrl = null;

        String tempFileName = trim(request.getTempFileName());

        if (!tempFileName.isEmpty()) {

            // 새 사진으로 교체 (옛 파일은 수정이 끝난 뒤에 지운다)
            imageUrl = fileStorageService.moveFromTemp(tempFileName, UploadDir.FEED);
            oldImageUrl = feed.getImageUrl();

            // 수정이 롤백되면 옮겨 둔 새 파일은 아무 글도 가리키지 않으므로 지운다
            String newImageUrl = imageUrl;
            TransactionUtils.afterRollback(() -> fileStorageService.delete(newImageUrl));

        } else if (request.isRemoveImage()) {

            imageUrl = null;
            oldImageUrl = feed.getImageUrl();
        }

        if (feedMapper.updateFeed(feedId, userId, title, category, content, imageUrl) == 0) {
            throw new IllegalArgumentException("내가 쓴 글만 수정할 수 있습니다.");
        }

        // DB 변경이 커밋된 뒤에 옛 파일을 지운다 (롤백되면 글이 옛 사진을 계속 가리키므로 남겨야 한다)
        String deleteUrl = oldImageUrl;
        TransactionUtils.afterCommit(() -> fileStorageService.delete(deleteUrl));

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

        // 파일은 삭제가 커밋된 뒤에 지운다 (롤백되면 글과 사진이 그대로 남아야 한다)
        TransactionUtils.afterCommit(() -> fileStorageService.delete(feed.getImageUrl()));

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
    public void hideFeed(int userId, int feedId) {

        // 없는 글이면 여기서 걸린다
        FeedResponse feed = getFeed(userId, feedId);

        if (feed.getUserId() == userId) {
            throw new IllegalArgumentException("내 글은 숨길 수 없습니다.");
        }

        feedMapper.insertFeedHidden(userId, feedId);
    }


    @Override
    @Transactional
    public FeedResponse like(int userId, int feedId) {

        // 없는 글이면 여기서 걸린다
        FeedResponse feed = getFeed(userId, feedId);

        if (feed.isAdminDeleted()) {
            throw new IllegalArgumentException("삭제된 게시물에는 좋아요를 누를 수 없습니다.");
        }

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
    @Transactional
    public FeedResponse joinMeetup(int userId, int feedId) {

        // 없는 글이면 여기서 걸린다
        getFeed(userId, feedId);

        // 행을 잠가 두고 센다 (마지막 자리를 두 명이 동시에 눌러도 한 명만 들어간다)
        MeetupResponse meetup = feedMapper.selectMeetupForUpdate(feedId);

        if (meetup == null) {
            throw new IllegalArgumentException("모임글이 아닙니다.");
        }
        if (meetup.getChatRoomId() != null) {
            throw new IllegalArgumentException("이미 단체 채팅방이 열려 모집이 끝난 모임입니다.");
        }

        attachMembers(userId, meetup);

        // 여러 번 눌러도 한 번만
        if (meetup.isJoined()) {
            return getFeed(userId, feedId);
        }

        String gender = genderOf(userId);
        boolean male = "MALE".equals(gender);

        int capacity = male ? meetup.getMaleCapacity() : meetup.getFemaleCapacity();
        int count = male ? meetup.getMaleCount() : meetup.getFemaleCount();
        String genderName = male ? "남성" : "여성";

        if (capacity == 0) {
            throw new IllegalArgumentException(genderName + "은 모집하지 않는 모임입니다.");
        }
        if (count >= capacity) {
            throw new IllegalArgumentException(genderName + " 자리가 모두 찼습니다.");
        }

        feedMapper.insertMeetupMember(feedId, userId, gender);

        log.info("모임 참가 - userId: " + userId + ", feedId: " + feedId);

        return getFeed(userId, feedId);
    }

    @Override
    @Transactional
    public FeedResponse leaveMeetup(int userId, int feedId) {

        FeedResponse feed = getFeed(userId, feedId);

        if (feed.getMeetup() == null) {
            throw new IllegalArgumentException("모임글이 아닙니다.");
        }
        if (feed.getUserId() == userId) {
            throw new IllegalArgumentException("글쓴이는 참가를 취소할 수 없습니다. 모임을 없애려면 글을 삭제해 주세요.");
        }
        if (feed.getMeetup().getChatRoomId() != null) {
            throw new IllegalArgumentException("단체 채팅방이 열린 뒤에는 참가를 취소할 수 없습니다. 채팅방에서 나가 주세요.");
        }

        // 참가하지 않았으면 그대로
        if (feedMapper.deleteMeetupMember(feedId, userId) > 0) {
            log.info("모임 참가 취소 - userId: " + userId + ", feedId: " + feedId);
        }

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

        if (feed.isAdminDeleted()) {
            throw new IllegalArgumentException("댓글을 작성할 수 없습니다.");
        }

        // 답글이면 답글을 받는 댓글 (일반 댓글이면 null)
        CommentResponse target = (request.getParentId() == null) ? null : findReplyTarget(feedId, request.getParentId());

        CommentVO comment = new CommentVO(0, feedId, userId, (target == null) ? null : target.getId(), content);
        feedMapper.insertComment(comment);   // selectKey로 comment.id가 채워진다

        String nickname = nicknameOf(userId);

        // 한 사람에게 알림은 하나만 (답글 > 글쓴이 > 언급 순), 나에게는 보내지 않는다
        Set<Integer> notified = new HashSet<>();
        notified.add(userId);

        // 남의 댓글에 단 답글이면 그 댓글 작성자에게 알림
        if (target != null && !target.isDeleted() && notified.add(target.getUserId())) {
            notificationService.notifyCommentReply(feedId, target.getUserId(), userId, nickname, content);
        }

        // 남의 글에 단 댓글이면 글쓴이에게 알림
        if (notified.add(feed.getUserId())) {
            notificationService.notifyFeedComment(feedId, feed.getUserId(), userId, nickname, content);
        }

        // @닉네임으로 언급된 사람에게 알림
        for (int mentionedId : findMentionedUserIds(content)) {

            if (notified.add(mentionedId)) {
                notificationService.notifyCommentMention(feedId, mentionedId, userId, nickname, content);
            }
        }

        return feedMapper.selectComment(comment.getId());
    }

    /**
     * 답글을 받을 댓글 (없거나 다른 글의 댓글이면 IllegalArgumentException)
     * 답글은 한 단계만: 답글에 다시 답글을 달 수는 없고, 닉네임을 눌러 언급한다
     */
    private CommentResponse findReplyTarget(int feedId, int commentId) {

        CommentResponse target = feedMapper.selectComment(commentId);

        if (target == null || target.getFeedId() != feedId) {
            throw new IllegalArgumentException("답글을 달 댓글이 없습니다.");
        }
        if (target.getParentId() != null) {
            throw new IllegalArgumentException("답글에는 답글을 달 수 없습니다. 닉네임을 눌러 언급해 주세요.");
        }
        return target;
    }

    /** 댓글 속 "@닉네임"의 회원 id (없는 닉네임은 건너뛴다, 한 댓글에 MAX_MENTIONS명까지) */
    private List<Integer> findMentionedUserIds(String content) {

        Set<String> nicknames = new LinkedHashSet<>();
        Matcher matcher = MENTION.matcher(content);

        while (matcher.find() && nicknames.size() < MAX_MENTIONS) {
            nicknames.add(matcher.group(1));
        }

        if (nicknames.isEmpty()) {
            return Collections.emptyList();
        }
        return feedMapper.selectUserIdsByNicknames(new ArrayList<>(nicknames));
    }

    @Override
    @Transactional
    public CommentResponse updateComment(int userId, int commentId, CommentRequest request) {

        String content = checkCommentContent(request);

        CommentResponse comment = feedMapper.selectComment(commentId);

        if (comment == null || comment.isDeleted()) {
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

        CommentResponse comment = feedMapper.selectComment(commentId);

        if (comment == null || comment.isDeleted()) {
            throw new IllegalArgumentException("없는 댓글입니다.");
        }

        if (!admin && comment.getUserId() != userId) {
            throw new IllegalArgumentException("내가 쓴 댓글만 지울 수 있습니다.");
        }

        if (comment.getParentId() == null && feedMapper.countReplies(commentId) > 0) {

            // 답글이 달린 댓글은 답글이 사라지지 않게 "삭제된 댓글"로만 남긴다
            feedMapper.markCommentDeleted(commentId);

        } else {

            feedMapper.deleteComment(commentId, userId, admin);

            // 마지막 답글이 지워졌고 원 댓글이 이미 삭제 표시였으면 원 댓글도 지운다
            if (comment.getParentId() != null) {

                CommentResponse parent = feedMapper.selectComment(comment.getParentId());

                if (parent != null && parent.isDeleted() && feedMapper.countReplies(parent.getId()) == 0) {
                    feedMapper.deleteComment(parent.getId(), userId, true);
                }
            }
        }

        if (admin) {
            log.warn("관리자 댓글 삭제 - adminId: " + userId + ", commentId: " + commentId);
        }
    }

    /* ================================================================
       모임글
       ================================================================ */

    /** 모임글이면 모집 인원과 참가자를 붙인다 (목록 한 페이지를 쿼리 두 번으로) */
    private void attachMeetups(int userId, List<FeedResponse> feeds) {

        List<Integer> meetupFeedIds = feeds.stream()
                .filter(feed -> MEETUP.equals(feed.getCategory()))
                .map(FeedResponse::getId)
                .collect(Collectors.toList());

        if (meetupFeedIds.isEmpty()) {
            return;
        }

        Map<Integer, MeetupResponse> meetups = feedMapper.selectMeetups(meetupFeedIds).stream()
                .collect(Collectors.toMap(MeetupResponse::getFeedId, meetup -> meetup));

        for (MeetupMemberResponse member : feedMapper.selectMeetupMembers(meetupFeedIds)) {

            MeetupResponse meetup = meetups.get(member.getFeedId());

            if (meetup != null) {
                meetup.getMembers().add(member);
            }
        }

        for (FeedResponse feed : feeds) {

            MeetupResponse meetup = meetups.get(feed.getId());

            if (meetup != null) {
                meetup.setJoined(meetup.getMembers().stream().anyMatch(member -> member.getUserId() == userId));
                feed.setMeetup(meetup);
            }
        }
    }

    /** 잠가 둔 모임 한 건에 참가자를 붙인다 (joinMeetup) */
    private void attachMembers(int userId, MeetupResponse meetup) {

        meetup.setMembers(feedMapper.selectMeetupMembers(Collections.singletonList(meetup.getFeedId())));
        meetup.setJoined(meetup.getMembers().stream().anyMatch(member -> member.getUserId() == userId));
    }

    /**
     * 모집 인원 확인
     * 성별마다 0 ~ MAX_MEETUP_CAPACITY명, 합쳐서 2명 이상, 글쓴이 성별 자리는 1명 이상 (글쓴이가 들어가므로)
     */
    private void validateMeetupCapacity(Integer maleCapacity, Integer femaleCapacity, String writerGender) {

        int male = capacity(maleCapacity);
        int female = capacity(femaleCapacity);

        if (male < 0 || female < 0 || male > MAX_MEETUP_CAPACITY || female > MAX_MEETUP_CAPACITY) {
            throw new IllegalArgumentException("모집 인원은 성별마다 0 ~ " + MAX_MEETUP_CAPACITY + "명으로 정해 주세요.");
        }
        if (male + female < 2) {
            throw new IllegalArgumentException("모집 인원은 글쓴이를 포함해 2명 이상이어야 합니다.");
        }
        if ("MALE".equals(writerGender) ? male < 1 : female < 1) {
            throw new IllegalArgumentException("글쓴이도 인원에 포함돼요. "
                    + ("MALE".equals(writerGender) ? "남" : "여") + " 인원을 1명 이상으로 정해 주세요.");
        }
    }

    private int capacity(Integer value) {
        return (value == null) ? 0 : value;
    }

    /** 참가 자리를 정할 성별 (MALE / FEMALE, 프로필에 없으면 참가할 수 없다) */
    private String genderOf(int userId) {

        UserResponse user = userService.getUser(userId);
        String gender = (user == null) ? null : user.getGender();

        if (!"MALE".equals(gender) && !"FEMALE".equals(gender)) {
            throw new IllegalArgumentException("프로필에 성별이 없어 모임에 참가할 수 없습니다.");
        }
        return gender;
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
