package com.mingle.restcontroller;

import java.util.List;

import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.ChatMessageResponse;
import com.mingle.dto.ChatRoomResponse;
import com.mingle.dto.MatchChatResponse;
import com.mingle.service.ChatMessageService;
import com.mingle.service.MatchService;

import lombok.extern.log4j.Log4j;

// 메시지 전송 / 읽음 처리는 STOMP (/app/chat/send, /app/chat/read → websocket.ChatMessageController)
// 404 / 409는 controller.advice.MatchExceptionHandler가 응답
@RestController
@RequestMapping("/api/chats")
@Log4j
public class ChatRestController {

    @Autowired
    private MatchService matchService;

    @Autowired
    private ChatMessageService chatMessageService;


    // 채팅 목록
    @GetMapping
    public ResponseEntity<List<MatchChatResponse>> getChats(
            HttpSession session) {

        int userId = (int) session.getAttribute("userId");

        List<MatchChatResponse> matches =
                matchService.getMatches(userId);
        log.info(matches);
        return ResponseEntity.ok(matches);
    }


    // 채팅방 정보 { matchId, readOnly } (상대가 취소한 매칭이면 readOnly = true)
    @GetMapping("/{matchId}")
    public ResponseEntity<ChatRoomResponse> getChatRoom(
            @PathVariable int matchId,
            HttpSession session) {

        int userId = (int) session.getAttribute("userId");

        return ResponseEntity.ok(matchService.getChatRoom(matchId, userId));
    }


    // 채팅 메시지 조회 (ChatMessageService.MESSAGE_PAGE_SIZE개씩, lastMessageId보다 이전 것)
    @GetMapping("/{matchId}/messages")
    public ResponseEntity<List<ChatMessageResponse>> getMessages(
            @PathVariable int matchId,
            @RequestParam(defaultValue = "0") int lastMessageId,
            HttpSession session) {

        int userId = (int) session.getAttribute("userId");

        return ResponseEntity.ok(
                chatMessageService.getMessages(userId, matchId, lastMessageId)
        );
    }
}
