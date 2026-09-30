package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.AdminPaymentsResponse;
import com.mingle.service.AdminPaymentService;

/**
 * 관리자 결제 내역 (/api/admin/** 는 security-context.xml에서 ROLE_ADMIN만)
 *
 * GET /api/admin/payments?period=THIS_MONTH|LAST_MONTH|LAST_30_DAYS|ALL&keyword=&page=
 *     → 매출 요약 + 차트 + 등급별 + 결제 표 한 페이지 (모르는 period면 400 { message })
 */
@RestController
@RequestMapping("/api/admin/payments")
public class AdminPaymentRestController {

    @Autowired
    private AdminPaymentService paymentService;


    @GetMapping
    public ResponseEntity<AdminPaymentsResponse> getPayments(
            @RequestParam(defaultValue = AdminPaymentService.THIS_MONTH) String period,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page) {

        return ResponseEntity.ok(paymentService.getPayments(period, keyword, page));
    }
}
