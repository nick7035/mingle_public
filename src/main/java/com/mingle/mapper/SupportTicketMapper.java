package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.SupportTicketResponse;

/**
 * 고객 문의 (mingle_support_tickets)
 */
@Mapper
public interface SupportTicketMapper {

	// 문의 저장
	int insertTicket(
			@Param("userId") int userId,
			@Param("category") String category,
			@Param("title") String title,
			@Param("content") String content);

	// 로그인 전 문의 저장 (userId는 가입한 이메일일 때만, 아니면 null)
	int insertGuestTicket(
			@Param("userId") Integer userId,
			@Param("contactEmail") String contactEmail,
			@Param("category") String category,
			@Param("title") String title,
			@Param("content") String content);

	// 내 문의 (최근 순)
	List<SupportTicketResponse> selectTicketsByUser(@Param("userId") int userId);

	// 관리자 목록 (status가 null이면 전체, 최근 순, offset부터 size개)
	List<SupportTicketResponse> selectTickets(
			@Param("status") String status,
			@Param("offset") int offset,
			@Param("size") int size);

	// 관리자 목록 전체 수
	int countTickets(@Param("status") String status);

	// 문의 한 건 (없으면 null)
	SupportTicketResponse selectTicket(@Param("ticketId") int ticketId);

	// 답변 저장 (답변을 고쳐 쓸 수도 있다)
	int updateAnswer(
			@Param("ticketId") int ticketId,
			@Param("answer") String answer);
}
