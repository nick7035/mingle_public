package com.mingle.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.mingle.service.PortOneApiClient;

/**
 * 구독 화면
 * 상품 목록 / 현재 등급 / 결제 내역은 화면에서 /api/subscriptions로 불러온다.
 * 결제창(PortOne)에 넘길 상점 아이디 / 채널 키만 여기서 내려 준다.
 */
@Controller
@RequestMapping("/subscription")
public class SubscriptionController {

    @Autowired
    private PortOneApiClient portOneApiClient;

    @GetMapping
    public String subscriptionPage(Model model) {

        model.addAttribute("portoneStoreId", portOneApiClient.getStoreId());
        model.addAttribute("portoneChannelKey", portOneApiClient.getChannelKey());

        return "subscription/subscription";
    }
}
