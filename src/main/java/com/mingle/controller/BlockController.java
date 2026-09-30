package com.mingle.controller;

import java.util.Collections;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.BlockRequest;
import com.mingle.security.LoginUserId;
import com.mingle.service.BlockService;

import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import com.mingle.dto.BlockedUserResponse;

@RestController
@RequestMapping("/api/blocks")
public class BlockController {

    @Autowired
    private BlockService blockService;

    @PostMapping
    public ResponseEntity<Map<String, Object>> blockUser(@RequestBody BlockRequest request,
                                                         @LoginUserId int userId) {
                                                            
        int blockedId = request.getBlockedId();

        if (userId == blockedId) {
            return ResponseEntity.badRequest().body(Collections.singletonMap("message", "자기 자신은 차단할 수 없습니다."));
        }

        // 서비스 실행 (DB 인서트 작동)
        blockService.blockUser(userId, blockedId);

        return ResponseEntity.ok(Collections.singletonMap("success", true));
    }

        // 내가 차단한 회원 목록
    @GetMapping
    public ResponseEntity<List<BlockedUserResponse>> getBlockedUsers(@LoginUserId int userId) {
        return ResponseEntity.ok(blockService.getBlockedUsers(userId));
    }

    // 차단 해제 (204)
    @DeleteMapping("/{blockedId:\\d+}")
    public ResponseEntity<Void> unblockUser(@PathVariable int blockedId,
                                            @LoginUserId int userId) {
        blockService.unblockUser(userId, blockedId);
        return ResponseEntity.noContent().build();
    }
}
