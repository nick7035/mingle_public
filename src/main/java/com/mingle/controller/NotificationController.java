package com.mingle.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 알림함 화면
 * 목록 / 읽음 처리는 화면에서 /api/notifications로 처리한다.
 */
@Controller
@RequestMapping("/notifications")
public class NotificationController {

    @GetMapping
    public String notificationListPage() {

        return "notification/notificationList";
    }
}
