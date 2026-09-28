package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 구독 결제 요청 (POST /api/subscriptions)
 *
 * 금액은 받지 않는다. 서버가 상품 가격을 그대로 쓰기 때문에 금액을 조작할 수 없다.
 * paymentId는 화면이 PortOne 결제창에 넘긴 결제 번호다 (mingle-{회원}-{상품}-{시각}).
 * 서버가 이 번호로 PortOne에 직접 조회해서 실제 결제 금액을 확인한다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequest {

    private int productId;
    private String paymentId;
}
