package com.mingle.restcontroller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.mingle.dto.ChatFileUploadResponse;
import com.mingle.dto.GroupChatMessageResponse;
import com.mingle.dto.GroupChatRequest;
import com.mingle.dto.GroupChatRoomResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.GroupChatService;

/**
 * 모임 단체 채팅방 (멤버만 볼 수 있다, 아니면 400)
 */
@RestController
@RequestMapping("/api/group-chats")
public class GroupChatRestController {

    @Autowired
    private GroupChatService groupChatService;


    // 모임글로 방 만들기 { feedId } → 201 만든 방 (글쓴이만, 정원이 다 찼을 때만)
    @PostMapping
    public ResponseEntity<GroupChatRoomResponse> createRoom(
            @RequestBody GroupChatRequest request,
            @LoginUserId int userId) {

        return ResponseEntity.status(HttpStatus.CREATED).body(groupChatService.createRoom(userId, request.getFeedId()));
    }


    // 내 단체 채팅방 목록 (최근 메시지 순)
    @GetMapping
    public ResponseEntity<List<GroupChatRoomResponse>> getMyRooms(@LoginUserId int userId) {

        return ResponseEntity.ok(groupChatService.getMyRooms(userId));
    }


    // 방 한 건 + 멤버
    @GetMapping("/{roomId}")
    public ResponseEntity<GroupChatRoomResponse> getRoom(
            @PathVariable int roomId,
            @LoginUserId int userId) {

        return ResponseEntity.ok(groupChatService.getRoom(userId, roomId));
    }


    // 최근 메시지 (오래된 순)
    @GetMapping("/{roomId}/messages")
    public ResponseEntity<List<GroupChatMessageResponse>> getMessages(
            @PathVariable int roomId,
            @LoginUserId int userId) {

        return ResponseEntity.ok(groupChatService.getMessages(userId, roomId));
    }


    // 메시지 보내기 { content } 또는 { messageType: IMAGE / VIDEO, tempFileName }
    // → 201 저장한 메시지 (멤버 전원에게 /user/queue/group-chat으로도 간다)
    @PostMapping("/{roomId}/messages")
    public ResponseEntity<GroupChatMessageResponse> sendMessage(
            @PathVariable int roomId,
            @RequestBody GroupChatRequest request,
            @LoginUserId int userId) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(groupChatService.sendMessage(userId, roomId, request));
    }


    // 사진 / 동영상 임시 업로드 (multipart/form-data: file) → { tempFileName, url, messageType }
    // 미리보기만 보여 주고, 전송 버튼을 누르면 그 tempFileName으로 위의 메시지 보내기를 부른다
    @PostMapping("/{roomId}/files")
    public ResponseEntity<ChatFileUploadResponse> uploadFile(
            @PathVariable int roomId,
            @RequestParam("file") MultipartFile file,
            @LoginUserId int userId) {

        return ResponseEntity.ok(groupChatService.uploadFile(userId, roomId, file));
    }


    // 방 폭파 (방장만, 멤버 / 메시지까지 모두 지운다)
    @DeleteMapping("/{roomId}")
    public ResponseEntity<Void> destroyRoom(
            @PathVariable int roomId,
            @LoginUserId int userId) {

        groupChatService.destroyRoom(userId, roomId);

        return ResponseEntity.noContent().build();
    }


    // 방 나가기 (다시 들어올 수 없다, 방장은 나갈 수 없다)
    @DeleteMapping("/{roomId}/members/me")
    public ResponseEntity<Void> leaveRoom(
            @PathVariable int roomId,
            @LoginUserId int userId) {

        groupChatService.leaveRoom(userId, roomId);

        return ResponseEntity.noContent().build();
    }
}
