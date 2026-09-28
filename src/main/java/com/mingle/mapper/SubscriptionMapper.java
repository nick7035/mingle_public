package com.mingle.mapper;

import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.AdminProductResponse;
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

	// 관리자 상품 목록 (판매 중지 상품 포함)
	List<AdminProductResponse> selectAdminProducts();

	AdminProductResponse selectAdminProduct(int productId);

	int updateProduct(@Param("productId") int productId,
			@Param("price") int price,
			@Param("durationDays") int durationDays,
			@Param("description") String description,
			@Param("active") int active);

	// 판매 중인 상품 한 개 (없거나 판매 중지면 null)
	ProductVO selectActiveProduct(int productId);

	// 이름으로 상품 한 개 (판매 중지 상품도 포함, 보상용 숨김 상품을 찾을 때 쓴다)
	ProductVO selectProductByName(String name);

	// 이용 중이거나 앞으로 시작할 구독 중 가장 늦은 종료일 (없으면 null)
	Date selectLastSubscriptionEndDate(int userId);

	// 결제 INSERT (selectKey로 payment.id가 채워짐)
	int insertPayment(PaymentVO payment);

	// 이미 처리한 PortOne 결제인지 (같은 결제로 구독을 두 번 만들지 않게)
	PaymentVO selectPaymentByPortonePaymentId(String portonePaymentId);

	// 구독 INSERT (결제와 같은 트랜잭션)
	int insertSubscription(SubscriptionVO subscription);

	// 업그레이드 결제가 완료되면 기존 구독을 종료한다
	int updateSubscriptionEnded(int userId);

	// 지금 유효한 구독 (없으면 null = BASIC)
	SubscriptionResponse selectCurrentSubscription(int userId);

	// 내 결제 / 구독 내역 (최근 결제 순)
	List<PaymentHistoryResponse> selectPaymentHistory(int userId);
}
