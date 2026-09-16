package com.mingle.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 구독 이력 (mingle_subscriptions)
 * 결제 1건에 구독 1건 (uk_subscriptions_payment)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionVO {

    private int id;
    private int userId;
    private int productId;
    private int paymentId;
    private int durationDays;   // 이 값으로 end_date를 계산한다
}
