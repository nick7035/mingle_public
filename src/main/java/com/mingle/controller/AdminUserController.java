package com.mingle.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 관리자 회원 관리 화면 (security-context.xml에서 /admin/** 은 ROLE_ADMIN만)
 *
 * 목록 / 검색 / 삭제는 화면에서 JSON으로 처리한다. (restcontroller.AdminUserRestController)
 */
@Controller
public class AdminUserController {

    @GetMapping("/admin/users")
    public String usersPage() {

        return "admin/users";
    }
}
