package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.NoticeResponse;
import com.mingle.service.NoticeService;

/**
 * 공지사항 보기 (로그인한 회원)
 *
 * GET /api/notices/{noticeId} → { id, title, content, createdAt }
 *     알림함 / 토스트에서 NOTICE 알림을 누르면 화면(common.js의 openNoticePopup)이 팝업으로 보여 준다.
 *     지워진 공지면 400
 */
@RestController
public class NoticeRestController {

    @Autowired
    private NoticeService noticeService;

    @GetMapping("/api/notices/{noticeId:\\d+}")
    public ResponseEntity<NoticeResponse> getNotice(
            @PathVariable int noticeId) {

        NoticeResponse notice = noticeService.getNotice(noticeId);

        // 발송 인원은 관리자 화면에서만 쓴다
        notice.setSentCount(0);

        return ResponseEntity.ok(notice);
    }
}
