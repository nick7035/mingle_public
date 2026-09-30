package com.mingle.restcontroller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.PageResponse;
import com.mingle.dto.SupportAnswerRequest;
import com.mingle.dto.SupportCategoryResponse;
import com.mingle.dto.SupportGuestTicketRequest;
import com.mingle.dto.SupportTicketRequest;
import com.mingle.dto.SupportTicketResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.SupportTicketService;
import com.mingle.type.SupportCategory;

/**
 * 고객 문의
 *
 * 회원
 *   GET  /api/support/categories                     분류 선택지
 *   GET  /api/support/tickets                        내 문의 (최근 순)
 *   POST /api/support/tickets                        문의 작성 → 201
 * 로그인 전 (로그인 화면 → 고객센터, 정지된 회원 등)
 *   POST /api/support/guest/tickets                  이메일을 남기고 문의 작성 → 201
 * 관리자 (security-context.xml의 /api/admin/** 는 ROLE_ADMIN만)
 *   GET  /api/admin/support/tickets?status=&page=    문의 목록 (답변 대기 먼저)
 *   PUT  /api/admin/support/tickets/{ticketId}/answer 답변 등록 / 수정 → 204 (처음 답변하면 회원에게 알림)
 *
 * 잘못된 입력이면 400 { message } (controller.advice.RestExceptionHandler)
 */
@RestController
public class SupportTicketRestController {

    @Autowired
    private SupportTicketService supportTicketService;


    /* ================= 회원 ================= */

    // 분류 선택지 [{ code, name }]
    @GetMapping("/api/support/categories")
    public ResponseEntity<List<SupportCategoryResponse>> getCategories() {

        List<SupportCategoryResponse> categories = new ArrayList<>();

        for (SupportCategory category : SupportCategory.values()) {

            if (!category.isForMember()) {
                continue;
            }
            categories.add(new SupportCategoryResponse(category.name(), category.getDisplayName()));
        }

        return ResponseEntity.ok(categories);
    }

    @GetMapping("/api/support/tickets")
    public ResponseEntity<List<SupportTicketResponse>> getMyTickets(@LoginUserId int userId) {

        return ResponseEntity.ok(supportTicketService.getMyTickets(userId));
    }

    @PostMapping("/api/support/tickets")
    public ResponseEntity<Void> createTicket(
            @RequestBody SupportTicketRequest request,
            @LoginUserId int userId) {

        supportTicketService.createTicket(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }


    /* ================= 로그인 전 (security-context.xml에서 permitAll) ================= */

    @PostMapping("/api/support/guest/tickets")
    public ResponseEntity<Void> createGuestTicket(@RequestBody SupportGuestTicketRequest request) {

        supportTicketService.createGuestTicket(request);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }


    /* ================= 관리자 ================= */

    // status: PENDING / RESOLVED, 없으면 전체
    @GetMapping("/api/admin/support/tickets")
    public ResponseEntity<PageResponse<SupportTicketResponse>> getTickets(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page) {

        return ResponseEntity.ok(supportTicketService.getTickets(status, page));
    }

    @PutMapping("/api/admin/support/tickets/{ticketId:\\d+}/answer")
    public ResponseEntity<Void> answer(
            @PathVariable int ticketId,
            @RequestBody SupportAnswerRequest request) {

        supportTicketService.answer(ticketId, request.getAnswer());

        return ResponseEntity.noContent().build();
    }
}
