package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.NoticeRequest;
import com.mingle.dto.NoticeResponse;
import com.mingle.dto.PageResponse;
import com.mingle.mapper.NoticeMapper;
import com.mingle.mapper.NotificationMapper;
import com.mingle.mapper.UserMapper;
import com.mingle.vo.NoticeVO;

import lombok.extern.log4j.Log4j;

@Log4j
@Service
public class NoticeServiceImpl implements NoticeService {

    @Autowired
    private NoticeMapper noticeMapper;

    @Autowired
    private NotificationMapper notificationMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private NotificationService notificationService;


    @Override
    @Transactional
    public NoticeResponse createNotice(int adminId, NoticeRequest request) {

        String title = (request == null || request.getTitle() == null) ? "" : request.getTitle().trim();
        String content = (request == null || request.getContent() == null) ? "" : request.getContent().trim();

        if (title.isEmpty()) {
            throw new IllegalArgumentException("공지 제목을 입력해 주세요.");
        }
        if (content.isEmpty()) {
            throw new IllegalArgumentException("공지 내용을 입력해 주세요.");
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("공지 제목은 " + MAX_TITLE_LENGTH + "자까지 쓸 수 있습니다.");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new IllegalArgumentException("공지 내용은 " + MAX_CONTENT_LENGTH + "자까지 쓸 수 있습니다.");
        }

        NoticeVO notice = new NoticeVO();
        notice.setAdminId(adminId);
        notice.setTitle(title);
        notice.setContent(content);

        noticeMapper.insertNotice(notice);

        // 알림함에는 제목만 들어간다 (누르면 화면이 내용을 팝업)
        List<Integer> userIds = userMapper.selectActiveUserIds();

        for (int userId : userIds) {
            notificationService.notifyNotice(userId, notice.getId(), title);
        }

        noticeMapper.updateSentCount(notice.getId(), userIds.size());

        log.info("공지사항 발송 - noticeId: " + notice.getId() + ", 대상: " + userIds.size() + "명, title: " + title);

        return noticeMapper.selectNotice(notice.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NoticeResponse> getNotices(int page) {

        int offset = PageResponse.toOffset(page, ADMIN_PAGE_SIZE);

        return PageResponse.of(
                noticeMapper.selectNotices(offset, ADMIN_PAGE_SIZE),
                Math.max(page, 1),
                ADMIN_PAGE_SIZE,
                noticeMapper.countNotices());
    }

    @Override
    @Transactional(readOnly = true)
    public NoticeResponse getNotice(int noticeId) {

        NoticeResponse notice = noticeMapper.selectNotice(noticeId);

        if (notice == null) {
            throw new IllegalArgumentException("삭제되었거나 없는 공지사항입니다.");
        }
        return notice;
    }

    @Override
    @Transactional
    public void deleteNotice(int noticeId) {

        // 알림이 공지를 가리키므로 알림부터 지운다
        int removedNotifications = notificationMapper.deleteNoticeNotifications(noticeId);

        if (noticeMapper.deleteNotice(noticeId) == 0) {
            throw new IllegalArgumentException("삭제되었거나 없는 공지사항입니다.");
        }

        log.info("공지사항 삭제 - noticeId: " + noticeId + ", 함께 지운 알림: " + removedNotifications);
    }
}
