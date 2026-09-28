package com.mingle.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 고객 문의 화면
 *
 * /support        회원 : 사이드바의 고객센터 모달(include/appModals.jsp)로 옮겨 갔다.
 *                        옛 주소로 들어오면 디스커버리로 보내 고객센터 모달을 연다.
 * /admin/support  관리자 : 문의 목록 / 답변 (security-context.xml에서 ROLE_ADMIN만)
 *
 * 분류 / 목록 / 작성 / 답변은 화면에서 JSON으로 처리한다. (restcontroller.SupportTicketRestController)
 */
@Controller
public class SupportController {

    @GetMapping("/support")
    public String supportPage() {

        return "redirect:/users/list?openSupport";
    }

    @GetMapping("/admin/support")
    public String adminSupportPage() {

        return "support/supportAdmin";
    }
}
