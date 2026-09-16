package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.PaymentHistoryResponse;
import com.mingle.dto.PaymentRequest;
import com.mingle.dto.ProductResponse;
import com.mingle.dto.SubscriptionResponse;
import com.mingle.mapper.SubscriptionMapper;
import com.mingle.vo.PaymentVO;
import com.mingle.vo.ProductVO;
import com.mingle.vo.SubscriptionVO;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class SubscriptionServiceImpl implements SubscriptionService {

    @Autowired
    private SubscriptionMapper subscriptionMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getProducts() {
        return subscriptionMapper.selectActiveProducts();
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionResponse getMySubscription(int userId) {

        SubscriptionResponse subscription = subscriptionMapper.selectCurrentSubscription(userId);

        // 유효한 구독이 없으면 무료 등급
        return (subscription == null) ? SubscriptionResponse.basic() : subscription;
    }

    @Override
    @Transactional(readOnly = true)
    public String getCurrentTier(int userId) {
        return getMySubscription(userId).getTier();
    }

    @Override
    @Transactional
    public SubscriptionResponse pay(int userId, PaymentRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("상품을 선택해 주세요.");
        }

        // 금액과 기간은 화면에서 받지 않고 DB의 상품에서 읽는다 (금액 조작 방지)
        ProductVO product = subscriptionMapper.selectActiveProduct(request.getProductId());

        if (product == null) {
            throw new IllegalArgumentException("판매 중인 상품이 아닙니다.");
        }

        PaymentVO payment = new PaymentVO();
        payment.setUserId(userId);
        payment.setProductId(product.getId());
        payment.setProductName(product.getName());
        payment.setAmount(product.getPrice());

        subscriptionMapper.insertPayment(payment);   // selectKey로 payment.id가 채워진다

        // 결제와 같은 트랜잭션이라 결제만 남고 구독이 없는 상태는 생기지 않는다
        SubscriptionVO subscription = new SubscriptionVO();
        subscription.setUserId(userId);
        subscription.setProductId(product.getId());
        subscription.setPaymentId(payment.getId());
        subscription.setDurationDays(product.getDurationDays());

        subscriptionMapper.insertSubscription(subscription);

        log.info("구독 결제 - userId: " + userId
                + ", product: " + product.getName()
                + ", amount: " + product.getPrice());

        return getMySubscription(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentHistoryResponse> getPaymentHistory(int userId) {
        return subscriptionMapper.selectPaymentHistory(userId);
    }
}
