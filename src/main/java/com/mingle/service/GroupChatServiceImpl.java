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
import com.mingle.dto.UserResponse;
import com.mingle.mapper.FeedMapper;
import com.mingle.mapper.GroupChatMapper;
import com.mingle.util.TransactionUtils;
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

    @Autowired
    private NotificationService notificationService;

    /** 나간 사람 닉네임 (안내 메시지) */
    @Autowired
    private UserService userService;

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

        // 글쓴이는 바로 방으로 들어가므로 알리지 않고, 나머지 멤버에게 알림 (사이드바에는 새 방으로 표시된다)
        for (int memberId : groupChatMapper.selectMemberIds(room.getId())) {

            if (memberId != userId) {
                notificationService.notifyGroupChatOpened(memberId, room.getId(), room.getTitle());
            }
        }

        log.info("단체 채팅방 개설 - userId: " + userId + ", feedId: " + feedId + ", roomId: " + room.getId());

        return getRoom(userId, room.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupChatRoomResponse> getMyRooms(int userId) {
        return groupChatMapper.selectMyRooms(userId);
    }

    @Override
    @Transactional
    public GroupChatRoomResponse getRoom(int userId, int roomId) {

        checkMember(userId, roomId);

        // 방을 열었으니 사이드바 하이라이트와 개설 알림을 끈다
        groupChatMapper.updateOpened(roomId, userId);
        notificationService.readGroupChatNotifications(userId, roomId);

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

        return saveAndBroadcast(message);
    }

    @Override
    @Transactional
    public void leaveRoom(int userId, int roomId) {

        GroupChatRoomResponse room = groupChatMapper.selectRoom(roomId);

        if (room == null) {
            return;
        }

        // 방장이 나가면 방을 폭파할 사람이 없어진다
        if (room.getCreatedBy() == userId) {
            throw new IllegalArgumentException("방장은 나갈 수 없어요. 방을 없애려면 채팅방을 폭파해 주세요.");
        }

        if (groupChatMapper.deleteMember(roomId, userId) == 0) {
            return;
        }

        // 남은 멤버에게 "OO님이 나갔어요." (보낸 사람 = 나간 사람)
        GroupChatMessageResponse notice = new GroupChatMessageResponse();
        notice.setRoomId(roomId);
        notice.setSenderId(userId);
        notice.setMessageType(GroupChatMessageResponse.SYSTEM);
        notice.setContent(nicknameOf(userId) + "님이 나갔어요.");

        saveAndBroadcast(notice);

        log.info("단체 채팅방 나가기 - userId: " + userId + ", roomId: " + roomId);
    }

    @Override
    @Transactional
    public void destroyRoom(int userId, int roomId) {

        GroupChatRoomResponse room = groupChatMapper.selectRoom(roomId);

        if (room == null) {
            throw new IllegalArgumentException("없는 채팅방입니다.");
        }
        if (room.getCreatedBy() != userId) {
            throw new IllegalArgumentException("방장만 채팅방을 폭파할 수 있어요.");
        }

        // 지우기 전에 알릴 멤버를 읽어 둔다
        List<Integer> memberIds = groupChatMapper.selectMemberIds(roomId);

        groupChatMapper.deleteRoom(roomId);

        // 채팅방을 보고 있는 멤버는 바로 목록으로 나가게 하고, 나머지 멤버에게는 알림
        GroupChatMessageResponse destroyed = new GroupChatMessageResponse();
        destroyed.setRoomId(roomId);
        destroyed.setSenderId(userId);
        destroyed.setMessageType(GroupChatMessageResponse.DESTROYED);
        destroyed.setContent("방장이 채팅방을 폭파했어요.");

        TransactionUtils.afterCommit(() -> {
            for (int memberId : memberIds) {
                if (memberId != userId) {
                    messagingTemplate.convertAndSendToUser(String.valueOf(memberId), StompDestinations.GROUP_CHAT, destroyed);
                }
            }
        });

        for (int memberId : memberIds) {

            if (memberId == userId) {
                continue;
            }

            notificationService.notifySystem(memberId, "'" + room.getTitle() + "' 모임 채팅방이 폭파됐어요.", null);
        }

        log.info("단체 채팅방 폭파 - userId: " + userId + ", roomId: " + roomId + ", 멤버: " + memberIds.size());
    }


    /**
     * 메시지를 저장하고 멤버 전원에게 실시간으로 보낸다 (보낸 사람의 다른 탭도 받는다)
     * 전송은 커밋 후에 한다 (롤백된 메시지가 화면에 뜨지 않게, 멤버 목록은 트랜잭션 안에서 미리 읽는다)
     */
    private GroupChatMessageResponse saveAndBroadcast(GroupChatMessageResponse message) {

        groupChatMapper.insertMessage(message);   // selectKey로 message.id가 채워진다

        GroupChatMessageResponse saved = groupChatMapper.selectMessage(message.getId());
        List<Integer> memberIds = groupChatMapper.selectMemberIds(message.getRoomId());

        TransactionUtils.afterCommit(() -> {
            for (int memberId : memberIds) {
                messagingTemplate.convertAndSendToUser(String.valueOf(memberId), StompDestinations.GROUP_CHAT, saved);
            }
        });

        return saved;
    }

    /** 안내 문구에 쓸 닉네임 (조회되지 않으면 "누군가") */
    private String nicknameOf(int userId) {

        UserResponse user = userService.getUser(userId);

        return (user == null) ? "누군가" : user.getNickname();
    }

    private void checkMember(int userId, int roomId) {

        if (!groupChatMapper.existsMember(roomId, userId)) {
            throw new IllegalArgumentException("들어갈 수 없는 채팅방입니다.");
        }
    }
}
