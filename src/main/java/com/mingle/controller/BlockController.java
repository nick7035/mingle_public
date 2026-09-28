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
}
