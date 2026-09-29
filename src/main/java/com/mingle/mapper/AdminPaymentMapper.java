package com.mingle.mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.AdminPaymentResponse;
import com.mingle.dto.DailyAmount;
import com.mingle.dto.TierCount;

/**
 * 관리자 결제 내역 (service.AdminPaymentServiceImpl)
 *
 * 공통 조건 : 결제 완료(PAID), 기간 [from, to) (from이 null이면 처음부터), keyword(이메일 / 닉네임)
 * 금액 / 건수 집계는 0원 보상 지급을 뺀다
 */
@Mapper
public interface AdminPaymentMapper {

	// { REVENUE, PAYMENT_COUNT, REWARD_COUNT, PAYER_COUNT }
	Map<String, Object> selectSummary(
			@Param("from") Date from,
			@Param("to") Date to,
			@Param("keyword") String keyword);

	// 두 번 이상 결제한 회원 수
	int countRepeatPayers(
			@Param("from") Date from,
			@Param("to") Date to,
			@Param("keyword") String keyword);

	// 날짜별 (monthly면 달별) 매출, 결제가 있던 날만
	List<DailyAmount> selectChart(
			@Param("from") Date from,
			@Param("to") Date to,
			@Param("keyword") String keyword,
			@Param("monthly") boolean monthly);

	List<TierCount> selectTiers(
			@Param("from") Date from,
			@Param("to") Date to,
			@Param("keyword") String keyword);

	// 결제 표 (보상 지급 포함, 최신순)
	List<AdminPaymentResponse> selectPayments(
			@Param("from") Date from,
			@Param("to") Date to,
			@Param("keyword") String keyword,
			@Param("offset") int offset,
			@Param("size") int size);

	int countPayments(
			@Param("from") Date from,
			@Param("to") Date to,
			@Param("keyword") String keyword);
}
