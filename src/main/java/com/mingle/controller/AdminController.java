package com.mingle.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 관리자 페이지 (security-context.xml에서 /admin/** 은 ROLE_ADMIN만)
 *
 * /admin          관리자 홈 (신고 관리 / 문의 관리 / 회원 관리 / 공지사항 관리로 이동)
 * /admin/reports  신고 관리 화면
 * /admin/notices  공지사항 관리 화면 (작성 + 보낸 공지 목록)
 * /admin/billing  구독 상품 관리 화면
 * /admin/payments 결제 내역 (관리자 홈의 "이번 달 구독 매출" 카드에서 들어온다)
 * /admin/database 데이터 정리 화면 (테이블 현황 / 정리 작업 / 정리 기록)
 *
 * 목록 / 처리 / 공지 발송은 화면에서 JSON으로 처리한다.
 * (restcontroller.ReportRestController, restcontroller.AdminNoticeRestController, restcontroller.AdminCleanupRestController)
 */
@Controller
public class AdminController {

    @GetMapping("/admin")
    public String dashboardPage() {

        return "admin/dashboard";
    }

    @GetMapping("/admin/reports")
    public String reportsPage() {

        return "admin/reports";
    }

    @GetMapping("/admin/notices")
    public String noticesPage() {

        return "admin/notices";
    }

    @GetMapping("/admin/billing")
    public String billingPage() {

        return "admin/billing";
    }

    @GetMapping("/admin/payments")
    public String paymentsPage() {

        return "admin/payments";
    }

    @GetMapping("/admin/database")
    public String databasePage() {

        return "admin/database";
    }
}
