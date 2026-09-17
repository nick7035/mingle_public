package com.mingle.restcontroller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.PageResponse;
import com.mingle.dto.UserResponse;
import com.mingle.security.LoginUserId;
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
            @LoginUserId int userId) {

        List<UserResponse> users =
                userService.getRecommendedUsers(userId);
        log.info(users);
        return ResponseEntity.ok(users);
    }

    // 내 정보
    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMe(
            @LoginUserId int userId) {

        UserResponse user =
                userService.getUser(userId);

        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(user);
    }

    // 나를 좋아요한 회원 목록 (채팅 목록 화면의 좋아요 영역)
    // UserService.LIKE_PAGE_SIZE개씩, 옆으로 스크롤하면 다음 page
    @GetMapping("/likes")
    public ResponseEntity<PageResponse<UserResponse>> getReceivedLikes(
            @RequestParam(defaultValue = "1") int page,
            @LoginUserId int userId) {

        return ResponseEntity.ok(userService.getReceivedLikes(userId, page));
    }

    // 최근 7일 동안 보낸 좋아요 (플래티넘만, 아니면 403)
    @GetMapping("/likes/sent")
    public ResponseEntity<PageResponse<UserResponse>> getSentLikes(
            @RequestParam(defaultValue = "1") int page,
            @LoginUserId int userId) {

        return ResponseEntity.ok(userService.getSentLikes(userId, page));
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