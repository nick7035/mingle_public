package com.mingle.controller;

import java.security.Principal;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.mingle.type.AccountStatus;

/**
 * 로그인 화면 / 회원가입 / 비밀번호 찾기
 *
 * 화면을 보여 주는 GET만 있고, 로그인 / 가입 / 비밀번호 찾기는 화면에서 JSON으로 처리한다.
 * (restcontroller.AuthRestController, 로그아웃 /logout은 Spring Security)
 */
@Controller
public class AuthController {


    /* ================= 로그인 화면 ================= */

    /**
     * 로그인 화면
     * 로그인은 화면에서 POST /api/auth/login (틀리면 화면에 바로 문구를 띄운다).
     * 다른 화면에서 넘어온 결과는 쿼리 파라미터로 안내 문구를 고른다.
     *   ?disabled        정지되었거나 탈퇴 후 복구 기간이 지난 계정
     *   ?kakaoError      카카오 로그인 취소 / 실패
     *   ?kakaoEmailTaken 카카오 이메일로 이미 일반 가입한 계정이 있음
     *   ?signup          회원가입 완료
     *   ?withdrawn       탈퇴 완료
     */
    @GetMapping("/login")
    public String loginPage(
            @RequestParam Map<String, String> params,
            Principal principal,
            Model model) {

        // 이미 로그인한 상태면 로그인 화면을 보여 주지 않는다 (익명 사용자는 null)
        if (principal != null) {
            return "redirect:/users/list";
        }

        if (params.containsKey("disabled")) {
            model.addAttribute("error", "정지되었거나 탈퇴한 지 " + AccountStatus.WITHDRAW_RESTORE_DAYS
                    + "일이 지나 로그인할 수 없는 계정입니다.");
        }
        if (params.containsKey("kakaoError")) {
            model.addAttribute("error", "카카오 로그인에 실패했습니다. 다시 시도해 주세요.");
        }
        if (params.containsKey("kakaoEmailTaken")) {
            model.addAttribute("error", "카카오 계정과 같은 이메일로 가입된 계정이 있습니다. 이메일로 로그인해 주세요.");
        }
        if (params.containsKey("signup")) {
            model.addAttribute("message", "회원가입이 완료되었습니다. 로그인해 주세요.");
        }
        if (params.containsKey("withdrawn")) {
            model.addAttribute("message", "탈퇴했습니다. " + AccountStatus.WITHDRAW_RESTORE_DAYS
                    + "일 안에 다시 로그인하면 계정이 복구됩니다.");
        }
        return "login";
    }


    /* ================= 회원가입 ================= */

    /** 가입 화면 (가입은 화면에서 POST /api/auth/signup, restcontroller.AuthRestController) */
    @GetMapping("/signup")
    public String signupPage() {

        return "signup";
    }


    /* ================= 비밀번호 찾기 ================= */

    /** 비밀번호 찾기 화면 (발급은 화면에서 POST /api/auth/password/temp, restcontroller.AuthRestController) */
    @GetMapping("/password/find")
    public String passwordFindPage() {

        return "passwordFind";
    }
}
