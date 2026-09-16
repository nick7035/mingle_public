package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.mingle.dto.PaymentHistoryResponse;
import com.mingle.dto.ProductResponse;
import com.mingle.dto.SubscriptionResponse;
import com.mingle.vo.PaymentVO;
import com.mingle.vo.ProductVO;
import com.mingle.vo.SubscriptionVO;

/**
 * 구독 상품 / 결제 / 구독 이력
 * 세 테이블이 한 흐름(상품 고르기 → 결제 → 구독 생성)이라 한 매퍼에 둔다.
 */
@Mapper
public interface SubscriptionMapper {

	// 판매 중인 상품 목록
	List<ProductResponse> selectActiveProducts();

	// 판매 중인 상품 한 개 (없거나 판매 중지면 null)
	ProductVO selectActiveProduct(int productId);

	// 결제 INSERT (selectKey로 payment.id가 채워짐)
	int insertPayment(PaymentVO payment);

	// 구독 INSERT (결제와 같은 트랜잭션, end_date는 durationDays로 계산)
	int insertSubscription(SubscriptionVO subscription);

	// 지금 유효한 구독 (없으면 null = BASIC)
	SubscriptionResponse selectCurrentSubscription(int userId);

	// 내 결제 / 구독 내역 (최근 결제 순)
	List<PaymentHistoryResponse> selectPaymentHistory(int userId);
}
