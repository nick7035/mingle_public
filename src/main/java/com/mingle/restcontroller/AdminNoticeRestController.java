package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.NoticeRequest;
import com.mingle.dto.NoticeResponse;
import com.mingle.dto.PageResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.NoticeService;

/**
 * 관리자 공지사항 (security-context.xml의 /api/admin/** 는 ROLE_ADMIN만)
 *
 * POST   /api/admin/notices { title, content } → 저장 + 모든 활성 회원 알림함에 NOTICE 알림 + 토스트
 * GET    /api/admin/notices?page=              → 보낸 공지 목록 (최신순, PageResponse)
 * DELETE /api/admin/notices/{noticeId}         → 204 (회원 알림함의 그 공지 알림도 함께 지운다)
 *
 * 회원이 알림에서 공지를 눌렀을 때는 NoticeRestController (GET /api/notices/{noticeId})
 */
@RestController
public class AdminNoticeRestController {

    @Autowired
    private NoticeService noticeService;

    @PostMapping("/api/admin/notices")
    public ResponseEntity<NoticeResponse> createNotice(
            @RequestBody NoticeRequest request,
            @LoginUserId int adminId) {

        return ResponseEntity.ok(noticeService.createNotice(adminId, request));
    }

    @GetMapping("/api/admin/notices")
    public ResponseEntity<PageResponse<NoticeResponse>> getNotices(
            @RequestParam(defaultValue = "1") int page) {

        return ResponseEntity.ok(noticeService.getNotices(page));
    }

    @DeleteMapping("/api/admin/notices/{noticeId:\\d+}")
    public ResponseEntity<Void> deleteNotice(
            @PathVariable int noticeId) {

        noticeService.deleteNotice(noticeId);

        return ResponseEntity.noContent().build();
    }
}
