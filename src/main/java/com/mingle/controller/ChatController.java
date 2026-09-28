package com.mingle.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 채팅 화면
 *
 * /chats            채팅 목록 (좋아요 / 새로운 매칭 / 메시지)
 * /chats/{matchId}  채팅방
 *
 * 볼 수 있는 채팅방인지는 화면이 /api/chats/{matchId}로 확인한다 (아니면 목록으로)
 */
@Controller
public class ChatController {

    @GetMapping("/chats")
    public String chatListPage() {
        return "chat/chatList";
    }

    // 채팅방 번호는 화면 JS가 주소에서 읽는다
    @GetMapping("/chats/{matchId:\\d+}")
    public String chatRoomPage() {

        return "chat/chatRoom";
    }


    // 모임 단체 채팅방 (방 번호는 화면 JS가 주소에서 읽는다)
    @GetMapping("/group-chats/{roomId:\\d+}")
    public String groupChatRoomPage() {

        return "chat/groupChatRoom";
    }


    /* ---------------- 예전 주소 (북마크 / 이미 저장된 링크) → 새 주소 ---------------- */

    @GetMapping("/chat/list")
    public String oldChatListPage() {
        return "redirect:/chats";
    }

    @GetMapping("/chat/room")
    public String oldChatRoomPage(
            @RequestParam int matchId) {

        return "redirect:/chats/" + matchId;
    }
}
