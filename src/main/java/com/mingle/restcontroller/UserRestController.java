package com.mingle.restcontroller;

import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.PageResponse;
import com.mingle.dto.TopPicksResponse;
import com.mingle.dto.UserResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.UserService;

@RestController
@RequestMapping("/api/users")
public class UserRestController {

    @Autowired
    private UserService userService;

    // 추천 회원 (스와이프 카드, UserService.RECOMMEND_BATCH_SIZE명씩)
    // 이미 스와이프한 회원은 빠지므로 같은 요청을 다시 보내면 다음 회원들이 온다
    @GetMapping
    public ResponseEntity<List<UserResponse>> getRecommendedUsers(
            @LoginUserId int userId) {

        return ResponseEntity.ok(userService.getRecommendedUsers(userId));
    }

    // 오늘의 추천 (디스커버리 위쪽, 무료 1명 가림 / 골드 1명 / 플래티넘 3명)
    @GetMapping("/top-picks")
    public ResponseEntity<TopPicksResponse> getTopPicks(
            @LoginUserId int userId) {

        return ResponseEntity.ok(userService.getTopPicks(userId));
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

    // 회원 상세 (정지 / 탈퇴 등으로 볼 수 없으면 404 + { message })
    @GetMapping("/{userId:\\d+}")
    public ResponseEntity<?> getUser(
            @PathVariable int userId) {

        UserResponse user =
                userService.getUser(userId);

        if (user == null) {

            String message = userService.isSuspended(userId)
                    ? "정지된 유저의 프로필입니다."
                    : "탈퇴했거나 볼 수 없는 유저입니다.";

            return ResponseEntity.status(404).body(Collections.singletonMap("message", message));
        }

        return ResponseEntity.ok(user);
    }
}