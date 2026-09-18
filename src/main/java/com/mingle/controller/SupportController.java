package com.mingle.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 고객 문의 화면
 *
 * /support        회원 : 문의 작성 + 내 문의 / 답변
 * /admin/support  관리자 : 문의 목록 / 답변 (security-context.xml에서 ROLE_ADMIN만)
 *
 * 분류 / 목록 / 작성 / 답변은 화면에서 JSON으로 처리한다. (restcontroller.SupportTicketRestController)
 */
@Controller
public class SupportController {

    @GetMapping("/support")
    public String supportPage() {

        return "support/support";
    }

    @GetMapping("/admin/support")
    public String adminSupportPage() {

        return "support/supportAdmin";
    }
}
