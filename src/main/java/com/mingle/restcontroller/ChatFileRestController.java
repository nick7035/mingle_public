package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.mingle.dto.ChatFileUploadResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.ChatFileService;

/**
 * 채팅 사진 / 동영상 업로드
 *
 * 업로드 후 받은 url, messageType으로 STOMP /app/chat/send 전송
 * 실패 응답은 controller.advice (400 잘못된 파일 / 404·409 채팅방 / 413 용량 초과 / 500 저장 실패)
 */
@RestController
@RequestMapping("/api/chats")
public class ChatFileRestController {

    @Autowired
    private ChatFileService chatFileService;

    // POST /api/chats/{matchId}/files (multipart/form-data: file) → { url, messageType }
    @PostMapping("/{matchId:\\d+}/files")
    public ResponseEntity<ChatFileUploadResponse> uploadFile(
            @PathVariable int matchId,
            @RequestParam("file") MultipartFile file,
            @LoginUserId int userId) {

        return ResponseEntity.ok(chatFileService.upload(userId, matchId, file));
    }
}
