/* =========================================================
   모임 단체 채팅방

   GET    /api/group-chats/{roomId}            방 이름 / 멤버
   GET    /api/group-chats/{roomId}/messages   최근 메시지
   POST   /api/group-chats/{roomId}/messages   보내기 { content }
   DELETE /api/group-chats/{roomId}/members/me 나가기 (방장은 못 나간다)
   DELETE /api/group-chats/{roomId}            폭파 (방장만)
   새 메시지는 /user/queue/group-chat으로 실시간으로 온다 (common.js가 연결 후 onGroupChatConnect를 부른다)

   1:1 채팅과 달리 글자만 보내고, 읽음 표시는 없다.
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    // 로그인하지 않았으면 common.js가 로그인 화면으로 보냄
    if (!userId || !groupRoomId) {
        return;
    }

    loadGroupRoom();

    document.getElementById("sendBtn").addEventListener("click", sendGroupMessage);

    document.getElementById("messageInput").addEventListener("keydown", function (event) {

        // 한글 조합 중 Enter는 무시
        if (event.key === "Enter" && !event.isComposing) {
            event.preventDefault();
            sendGroupMessage();
        }
    });

    document.getElementById("leaveGroupChatBtn").addEventListener("click", leaveGroupRoom);
    document.getElementById("destroyGroupChatBtn").addEventListener("click", destroyGroupRoom);
});


/* common.js의 WebSocket 연결(재연결 포함) 직후 */
function onGroupChatConnect() {

    stompClient.subscribe("/user/queue/group-chat", function (frame) {

        const message = JSON.parse(frame.body);

        if (Number(message.roomId) !== Number(groupRoomId)) {
            return;
        }

        // 방장이 방을 폭파함 → 목록으로
        if (message.messageType === "DESTROYED") {
            alert(message.content);
            location.href = contextPath + "/chats";
            return;
        }

        appendGroupMessage(message);

        // 누가 나갔으면 위쪽 인원 / 멤버 이름을 다시 불러온다
        if (message.messageType === "SYSTEM") {
            fetchJson("/api/group-chats/" + groupRoomId).then(renderGroupRoomHeader);
        }
    });
}


function loadGroupRoom() {

    Promise.all([
        fetchJson("/api/group-chats/" + groupRoomId),
        fetchJson("/api/group-chats/" + groupRoomId + "/messages")
    ])
        .then(function (results) {

            const room = results[0];

            renderGroupRoomHeader(room);

            // 방장은 폭파만, 나머지는 나가기만
            const owner = Number(room.createdBy) === Number(userId);
            document.getElementById("destroyGroupChatBtn").hidden = !owner;
            document.getElementById("leaveGroupChatBtn").hidden = owner;

            results[1].forEach(appendGroupMessage);
        })
        .catch(function (error) {

            // 멤버가 아니거나(나간 방) 없는 방이면 목록으로
            console.error("단체 채팅방 오류:", error);
            alert(error.message);
            location.href = contextPath + "/chats";
        });
}


function renderGroupRoomHeader(room) {

    document.title = room.title;
    document.getElementById("groupChatTitle").textContent = room.title + " · " + room.memberCount + "명";
    document.getElementById("groupChatMembers").textContent = room.members
        .map(function (member) { return member.nickname; })
        .join(", ");
}


function appendGroupMessage(message) {

    const box = document.getElementById("chatMessages");

    // 보낸 직후 응답과 실시간 메시지가 둘 다 오므로 한 번만 붙인다
    if (box.querySelector('[data-message-id="' + message.id + '"]')) {
        return;
    }

    box.appendChild(createGroupMessageElement(message));
    box.scrollTop = box.scrollHeight;
}


function createGroupMessageElement(message) {

    // 안내 ("OO님이 나갔어요.") → 가운데 회색 줄
    if (message.messageType === "SYSTEM") {

        const notice = document.createElement("div");
        notice.classList.add("group-system-message");
        notice.dataset.messageId = message.id;
        notice.textContent = message.content;

        return notice;
    }

    const mine = Number(message.senderId) === Number(userId);

    const messageDiv = document.createElement("div");
    messageDiv.classList.add("message", mine ? "my-message" : "other-message");
    messageDiv.dataset.messageId = message.id;

    // 남이 보낸 메시지는 누가 보냈는지 (사진 + 닉네임)
    if (!mine) {

        const sender = document.createElement("div");
        sender.classList.add("group-message-sender");

        const photo = document.createElement("img");
        photo.src = avatarUrl(message.photoUrl, message.nickname);
        photo.alt = "";

        const name = document.createElement("span");
        name.textContent = message.nickname;

        sender.appendChild(photo);
        sender.appendChild(name);

        messageDiv.appendChild(sender);
    }

    const content = document.createElement("div");
    content.classList.add("message-content");
    content.textContent = message.content;

    const info = document.createElement("div");
    info.classList.add("message-info");

    const time = document.createElement("span");
    time.classList.add("message-time");
    time.textContent = formatTime(message.createdAt);

    info.appendChild(time);

    messageDiv.appendChild(content);
    messageDiv.appendChild(info);

    return messageDiv;
}


function sendGroupMessage() {

    const input = document.getElementById("messageInput");
    const content = input.value.trim();

    if (content === "") {
        return;
    }

    const button = document.getElementById("sendBtn");
    button.disabled = true;

    sendJson("POST", "/api/group-chats/" + groupRoomId + "/messages", { content: content })
        .then(function (message) {

            input.value = "";
            appendGroupMessage(message);
        })
        .catch(function (error) {

            console.error("단체 채팅 전송 오류:", error);
            alert(error.message);
        })
        .finally(function () {

            button.disabled = false;
            input.focus();
        });
}


function leaveGroupRoom() {

    if (!confirm("채팅방에서 나갈까요? 나가면 다시 들어올 수 없어요.")) {
        return;
    }

    sendJson("DELETE", "/api/group-chats/" + groupRoomId + "/members/me")
        .then(function () {

            location.href = contextPath + "/chats";
        })
        .catch(function (error) {

            console.error("단체 채팅방 나가기 오류:", error);
            alert(error.message);
        });
}


/* 방장: 멤버 / 메시지까지 모두 지운다 (보고 있던 멤버는 목록으로 나간다) */
function destroyGroupRoom() {

    if (!confirm("채팅방을 폭파할까요? 모든 멤버가 나가게 되고 대화 내용도 사라져요.")) {
        return;
    }

    sendJson("DELETE", "/api/group-chats/" + groupRoomId)
        .then(function () {

            location.href = contextPath + "/chats";
        })
        .catch(function (error) {

            console.error("단체 채팅방 폭파 오류:", error);
            alert(error.message);
        });
}
