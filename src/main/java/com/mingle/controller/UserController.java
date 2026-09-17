package com.mingle.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;


@Controller
@RequestMapping("/users")
public class UserController {

    // 추천 회원(스와이프) JSP
    @GetMapping("/list")
    public String userListPage() {
        return "user/userList";
    }

    // 보낸 좋아요 JSP (목록은 화면에서 /api/users/likes/sent로, 플래티넘이 아니면 구독 안내)
    @GetMapping("/likes/sent")
    public String sentLikesPage() {
        return "user/sentLikes";
    }
}