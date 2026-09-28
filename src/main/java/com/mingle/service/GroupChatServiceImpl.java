package com.mingle.service;

import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.FeedResponse;
import com.mingle.dto.GroupChatMessageResponse;
import com.mingle.dto.GroupChatRoomResponse;
import com.mingle.dto.MeetupResponse;
import com.mingle.mapper.FeedMapper;
import com.mingle.mapper.GroupChatMapper;
import com.mingle.websocket.StompDestinations;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class GroupChatServiceImpl implements GroupChatService {

    @Autowired
    private GroupChatMapper groupChatMapper;

    @Autowired
    private FeedMapper feedMapper;

    @Autowired
    private BadWordFilterService badWordFilterService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Override
    @Transactional
    public GroupChatRoomResponse createRoom(int userId, int feedId) {

        FeedResponse feed = feedMapper.selectFeed(userId, feedId);

        if (feed == null) {
            throw new IllegalArgumentException("없는 글입니다.");
        }
        if (feed.getUserId() != userId) {
            throw new IllegalArgumentException("모임 글쓴이만 채팅방을 열 수 있습니다.");
        }

        // 모임 행을 잠가 둔다 (방을 여는 사이에 누가 참가 / 취소하지 못하게)
        MeetupResponse meetup = feedMapper.selectMeetupForUpdate(feedId);

        if (meetup == null) {
            throw new IllegalArgumentException("모임글이 아닙니다.");
        }
        if (meetup.getChatRoomId() != null) {
            return getRoom(userId, meetup.getChatRoomId());
        }

        meetup.setMembers(feedMapper.selectMeetupMembers(Collections.singletonList(feedId)));

        if (!meetup.isFull()) {
            throw new IllegalArgumentException("정원이 다 차야 채팅방을 열 수 있습니다.");
        }

        GroupChatRoomResponse room = new GroupChatRoomResponse();
        room.setFeedId(feedId);
        room.setTitle(feed.getTitle());

        try {
            groupChatMapper.insertRoom(room, userId);   // selectKey로 room.id가 채워진다

        } catch (DuplicateKeyException e) {
            // 두 번 눌러 다른 요청이 먼저 만들었다
            throw new IllegalStateException("이미 채팅방이 열렸습니다. 새로고침해 주세요.");
        }

        groupChatMapper.insertMembersFromMeetup(room.getId(), feedId);

        log.info("단체 채팅방 개설 - userId: " + userId + ", feedId: " + feedId + ", roomId: " + room.getId());

        return getRoom(userId, room.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupChatRoomResponse> getMyRooms(int userId) {
        return groupChatMapper.selectMyRooms(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public GroupChatRoomResponse getRoom(int userId, int roomId) {

        checkMember(userId, roomId);

        GroupChatRoomResponse room = groupChatMapper.selectRoom(roomId);
        room.setMembers(groupChatMapper.selectMembers(roomId));

        return room;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupChatMessageResponse> getMessages(int userId, int roomId) {

        checkMember(userId, roomId);

        return groupChatMapper.selectRecentMessages(roomId, MESSAGE_LIMIT);
    }

    @Override
    @Transactional
    public GroupChatMessageResponse sendMessage(int userId, int roomId, String content) {

        checkMember(userId, roomId);

        String text = (content == null) ? "" : content.trim();

        if (text.isEmpty()) {
            throw new IllegalArgumentException("메시지를 입력해 주세요.");
        }
        if (text.length() > MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException("메시지는 " + MAX_MESSAGE_LENGTH + "자까지 보낼 수 있습니다.");
        }

        GroupChatMessageResponse message = new GroupChatMessageResponse();
        message.setRoomId(roomId);
        message.setSenderId(userId);
        message.setContent(badWordFilterService.filterText(text));

        groupChatMapper.insertMessage(message);   // selectKey로 message.id가 채워진다

        GroupChatMessageResponse saved = groupChatMapper.selectMessage(message.getId());

        // 보낸 사람 포함 멤버 전원 (다른 탭에서 보고 있어도 받는다)
        for (int memberId : groupChatMapper.selectMemberIds(roomId)) {
            messagingTemplate.convertAndSendToUser(String.valueOf(memberId), StompDestinations.GROUP_CHAT, saved);
        }

        return saved;
    }

    @Override
    @Transactional
    public void leaveRoom(int userId, int roomId) {

        if (groupChatMapper.deleteMember(roomId, userId) > 0) {
            log.info("단체 채팅방 나가기 - userId: " + userId + ", roomId: " + roomId);
        }
    }

    private void checkMember(int userId, int roomId) {

        if (!groupChatMapper.existsMember(roomId, userId)) {
            throw new IllegalArgumentException("들어갈 수 없는 채팅방입니다.");
        }
    }
}
