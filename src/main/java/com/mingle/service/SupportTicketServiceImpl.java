package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.PageResponse;
import com.mingle.dto.SupportTicketRequest;
import com.mingle.dto.SupportTicketResponse;
import com.mingle.mapper.SupportTicketMapper;
import com.mingle.type.SupportCategory;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class SupportTicketServiceImpl implements SupportTicketService {

    /* DDL의 컬럼 길이 */
    private static final int MAX_TITLE_LENGTH = 100;     // title   VARCHAR2(100 CHAR)
    private static final int MAX_CONTENT_LENGTH = 1000;  // content VARCHAR2(1000 CHAR)
    private static final int MAX_ANSWER_LENGTH = 1000;   // answer  VARCHAR2(1000 CHAR)

    /** 관리자 목록 한 페이지 */
    private static final int ADMIN_PAGE_SIZE = 20;

    @Autowired
    private SupportTicketMapper supportTicketMapper;

    /** 답변 알림 */
    @Autowired
    private NotificationService notificationService;

    @Override
    @Transactional
    public void createTicket(int userId, SupportTicketRequest request) {

        if (request == null || SupportCategory.of(request.getCategory()) == null) {
            throw new IllegalArgumentException("문의 분류를 골라 주세요.");
        }

        String title = required(request.getTitle(), MAX_TITLE_LENGTH, "제목");
        String content = required(request.getContent(), MAX_CONTENT_LENGTH, "내용");

        supportTicketMapper.insertTicket(userId, request.getCategory(), title, content);

        log.info("고객 문의 등록 - userId: " + userId + ", category: " + request.getCategory());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportTicketResponse> getMyTickets(int userId) {
        return supportTicketMapper.selectTicketsByUser(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SupportTicketResponse> getTickets(String status, int page) {

        String validStatus = ("PENDING".equals(status) || "RESOLVED".equals(status)) ? status : null;

        int offset = PageResponse.toOffset(page, ADMIN_PAGE_SIZE);

        return PageResponse.of(
                supportTicketMapper.selectTickets(validStatus, offset, ADMIN_PAGE_SIZE),
                Math.max(page, 1),
                ADMIN_PAGE_SIZE,
                supportTicketMapper.countTickets(validStatus));
    }

    @Override
    @Transactional
    public void answer(int ticketId, String answer) {

        SupportTicketResponse ticket = supportTicketMapper.selectTicket(ticketId);

        if (ticket == null) {
            throw new IllegalArgumentException("없는 문의입니다.");
        }

        String text = required(answer, MAX_ANSWER_LENGTH, "답변");

        supportTicketMapper.updateAnswer(ticketId, text);

        // 처음 답변할 때만 알린다 (답변을 고쳐 쓸 때마다 알림이 가지 않게)
        if (!ticket.isResolved()) {
            notificationService.notifySystem(
                    ticket.getUserId(),
                    "문의하신 \"" + ticket.getTitle() + "\"에 답변이 등록되었어요.",
                    ticketId);   // 누르면 고객 문의 화면으로
        }

        log.info("고객 문의 답변 - ticketId: " + ticketId);
    }

    private String required(String value, int max, String label) {

        String text = (value == null) ? "" : value.trim();

        if (text.isEmpty()) {
            throw new IllegalArgumentException(label + "을(를) 입력해 주세요.");
        }
        if (text.length() > max) {
            throw new IllegalArgumentException(label + "은(는) " + max + "자까지 쓸 수 있습니다.");
        }
        return text;
    }
}
