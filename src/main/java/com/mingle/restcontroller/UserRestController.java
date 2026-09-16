package com.mingle.restcontroller;

import java.util.List;

import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.UserResponse;
import com.mingle.service.UserService;

import lombok.extern.log4j.Log4j;

@RestController
@RequestMapping("/api/users")
@Log4j
public class UserRestController {

    @Autowired
    private UserService userService;

    // 추천 회원 목록 (스와이프 카드, 나에게 슈퍼 좋아요 보낸 회원 먼저)
    @GetMapping
    public ResponseEntity<List<UserResponse>> getRecommendedUsers(
            HttpSession session) {

        int userId = (int) session.getAttribute("userId");

        List<UserResponse> users =
                userService.getRecommendedUsers(userId);
        log.info(users);
        return ResponseEntity.ok(users);
    }

    // 내 정보
    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMe(
            HttpSession session) {

        int userId = (int) session.getAttribute("userId");

        UserResponse user =
                userService.getUser(userId);

        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(user);
    }

    // 나를 좋아요한 회원 목록 (채팅 목록 화면의 좋아요 영역)
    @GetMapping("/likes")
    public ResponseEntity<List<UserResponse>> getReceivedLikes(
            HttpSession session) {

        int userId = (int) session.getAttribute("userId");

        return ResponseEntity.ok(
                userService.getReceivedLikes(userId)
        );
    }

    // 회원 상세
    @GetMapping("/{userId:\\d+}")
    public ResponseEntity<UserResponse> getUser(
            @PathVariable int userId) {

        UserResponse user =
                userService.getUser(userId);

        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(user);
    }
}