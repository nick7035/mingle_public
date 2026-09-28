package com.mingle.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 옛 알림함 주소
 * 알림은 이제 사이드바의 알림 모달(include/appModals.jsp)에서 본다.
 * 옛 주소로 들어오면(북마크 / 모달이 없는 화면의 링크) 디스커버리로 보내 알림 모달을 연다.
 */
@Controller
@RequestMapping("/notifications")
public class NotificationController {

    @GetMapping
    public String notificationListPage() {

        return "redirect:/users/list?openNotifications";
    }
}
