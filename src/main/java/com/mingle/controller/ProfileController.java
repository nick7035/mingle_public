package com.mingle.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 내 프로필 화면
 *
 * 프로필 / 관심사는 화면에서 JSON으로 불러오고, 저장과 계정 관리도 JSON으로 처리한다.
 * (restcontroller.ProfileRestController, InterestRestController, ProfilePhotoRestController, AccountRestController)
 * 휴면 / 탈퇴에서 복구되어 들어왔으면 플래시 속성 restored로 안내 문구를 보여 준다. (security.LoginSessions)
 */
@Controller
public class ProfileController {

    @GetMapping("/profile")
    public String profilePage() {

        return "user/profile";
    }

    // 환경설정 (탈퇴 / 비밀번호 변경 등, 아직 준비 중)
    @GetMapping("/settings")
    public String settingsPage() {

        return "user/settings";
    }
}
