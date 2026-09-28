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
 * temp 폴더에 올려 두고 미리보기만 보여 준다. 전송 버튼을 눌러
 * 받은 tempFileName, messageType으로 STOMP /app/chat/send를 보내야 실제로 전송되고,
 * 그때 서버가 chat 폴더로 옮긴다 (보내지 않으면 temp 파일은 정리 작업이 지운다).
 * 실패 응답은 controller.advice (400 잘못된 파일 / 404·409 채팅방 / 413 용량 초과 / 500 저장 실패)
 */
@RestController
@RequestMapping("/api/chats")
public class ChatFileRestController {

    @Autowired
    private ChatFileService chatFileService;

    // POST /api/chats/{matchId}/files (multipart/form-data: file) → { tempFileName, url, messageType }
    @PostMapping("/{matchId:\\d+}/files")
    public ResponseEntity<ChatFileUploadResponse> uploadFile(
            @PathVariable int matchId,
            @RequestParam("file") MultipartFile file,
            @LoginUserId int userId) {

        return ResponseEntity.ok(chatFileService.upload(userId, matchId, file));
    }
}
