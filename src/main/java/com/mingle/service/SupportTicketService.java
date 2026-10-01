package com.mingle.service;

import java.util.List;

import com.mingle.dto.PageResponse;
import com.mingle.dto.SupportGuestTicketRequest;
import com.mingle.dto.SupportTicketRequest;
import com.mingle.dto.SupportTicketResponse;

/**
 * 고객 문의
 *
 * 회원 : 문의 작성 / 내 문의와 답변 보기
 * 관리자 : 문의 목록 / 답변 등록 (답변하면 문의한 회원에게 알림)
 */
public interface SupportTicketService {

    /** 잘못된 입력이면 IllegalArgumentException */
    void createTicket(int userId, SupportTicketRequest request);

    /**
     * 로그인 전 문의 (정지된 회원 등), 답변은 관리자가 적힌 이메일로 따로 연락한다.
     * 잘못된 입력이면 IllegalArgumentException
     */
    void createGuestTicket(SupportGuestTicketRequest request);

    /** 내 문의 (최근 순) */
    List<SupportTicketResponse> getMyTickets(int userId);

    /**
     * 관리자 목록 (답변 대기 먼저)
     * @param status PENDING / RESOLVED, null이면 전체
     */
    PageResponse<SupportTicketResponse> getTickets(String status, int page);

    /** 답변 등록 (다시 쓰면 고쳐진다), 없는 문의거나 답변이 비었으면 IllegalArgumentException */
    void answer(int ticketId, String answer);
}
