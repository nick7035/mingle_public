package com.mingle.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 관리자 페이지 (security-context.xml에서 /admin/** 은 ROLE_ADMIN만)
 *
 * /admin          관리자 홈 (신고 관리 / 문의 관리 / 회원 관리로 이동 + 공지사항 작성)
 * /admin/reports  신고 관리 화면
 *
 * 목록 / 처리 / 공지 발송은 화면에서 JSON으로 처리한다.
 * (restcontroller.ReportRestController, restcontroller.AdminNoticeRestController)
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
}
