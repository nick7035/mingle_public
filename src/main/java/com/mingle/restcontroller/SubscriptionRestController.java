package com.mingle.restcontroller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.PaymentHistoryResponse;
import com.mingle.dto.PaymentRequest;
import com.mingle.dto.ProductResponse;
import com.mingle.dto.SubscriptionResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.SubscriptionService;

@RestController
@RequestMapping("/api/subscriptions")
public class SubscriptionRestController {

    @Autowired
    private SubscriptionService subscriptionService;


    // 판매 중인 상품 목록
    @GetMapping("/products")
    public ResponseEntity<List<ProductResponse>> getProducts(@LoginUserId int userId) {

        // 지금 구독 상태에 따라 살 수 있는지와 낼 금액이 달라진다
        return ResponseEntity.ok(subscriptionService.getProducts(userId));
    }


    // 지금 내 구독 (없으면 tier = BASIC)
    @GetMapping("/me")
    public ResponseEntity<SubscriptionResponse> getMySubscription(@LoginUserId int userId) {

        return ResponseEntity.ok(subscriptionService.getMySubscription(userId));
    }


    // 구독 결제 { productId, paymentId } → 201 새 구독
    // PortOne 결제창에서 결제가 끝난 뒤 부른다. 서버가 PortOne에 결제 금액을 확인하고 결제 내역 + 구독 생성
    @PostMapping
    public ResponseEntity<SubscriptionResponse> pay(
            @RequestBody PaymentRequest request,
            @LoginUserId int userId) {

        return ResponseEntity.status(HttpStatus.CREATED).body(subscriptionService.pay(userId, request));
    }


    // 내 결제 / 구독 내역
    @GetMapping("/history")
    public ResponseEntity<List<PaymentHistoryResponse>> getPaymentHistory(@LoginUserId int userId) {

        return ResponseEntity.ok(subscriptionService.getPaymentHistory(userId));
    }
}
