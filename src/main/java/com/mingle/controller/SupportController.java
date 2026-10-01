package com.mingle.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.mingle.type.SupportCategory;

/**
 * 고객 문의 화면
 *
 * /support        회원 : 사이드바의 고객센터 모달(include/appModals.jsp)로 옮겨 갔다.
 *                        옛 주소로 들어오면 디스커버리로 보내 고객센터 모달을 연다.
 * /support/guest  로그인 전 : 로그인 화면의 고객센터 링크 (정지된 회원 등, security-context.xml에서 permitAll)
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

    /** 로그인 전 고객센터 (로그인 화면의 고객센터 링크, 정지된 회원 등) */
    @GetMapping("/support/guest")
    public String guestSupportPage(Model model) {

        model.addAttribute("categories", SupportCategory.values());

        return "support/supportGuest";
    }

    @GetMapping("/admin/support")
    public String adminSupportPage() {

        return "support/supportAdmin";
    }
}
