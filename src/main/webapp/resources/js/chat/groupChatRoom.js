/* =========================================================
   모임 단체 채팅방

   GET    /api/group-chats/{roomId}            방 이름 / 멤버
   GET    /api/group-chats/{roomId}/messages   최근 메시지
   POST   /api/group-chats/{roomId}/messages   보내기 { content } 또는 { messageType: IMAGE / VIDEO, tempFileName }
   POST   /api/group-chats/{roomId}/files      사진 / 동영상 임시 업로드 (file) → { tempFileName, url, messageType }
   DELETE /api/group-chats/{roomId}/members/me 나가기 (방장은 못 나간다)
   DELETE /api/group-chats/{roomId}            폭파 (방장만)
   새 메시지는 /user/queue/group-chat으로 실시간으로 온다 (common.js가 연결 후 onGroupChatConnect를 부른다)

   사진 / 동영상은 1:1 채팅처럼 고르면 temp에 올려 미리보기만 띄우고, 전송을 눌러야 보낸다.
   1:1 채팅과 달리 읽음 표시는 없다.
   ========================================================= */

/* 첨부해 두고 아직 보내지 않은 사진 / 동영상 { tempFileName, url, messageType } */
let groupPendingUpload = null;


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

    initGroupAttachButton();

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
    scrollGroupMessagesToBottom();
}


function scrollGroupMessagesToBottom() {

    const box = document.getElementById("chatMessages");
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

    if (message.messageType === "IMAGE") {

        const image = document.createElement("img");
        image.src = resolveUrl(message.fileUrl);
        image.alt = "사진";
        image.classList.add("message-image");

        // 사진이 늦게 뜨면 높이가 바뀌므로 다 뜬 뒤에 다시 맨 아래로
        image.addEventListener("load", scrollGroupMessagesToBottom);

        content.appendChild(image);

    } else if (message.messageType === "VIDEO") {

        const video = document.createElement("video");
        video.src = resolveUrl(message.fileUrl);
        video.controls = true;
        video.classList.add("message-video");

        content.appendChild(video);

    } else {

        content.textContent = message.content;
    }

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


/* 첨부해 둔 사진 / 동영상이 있으면 먼저 보내고, 입력한 글자가 있으면 이어서 보낸다 */
function sendGroupMessage() {

    const input = document.getElementById("messageInput");
    const content = input.value.trim();
    const upload = groupPendingUpload;

    if (content === "" && !upload) {
        return;
    }

    const button = document.getElementById("sendBtn");
    button.disabled = true;

    const sendFile = !upload ? Promise.resolve()
        : postGroupMessage({ messageType: upload.messageType, tempFileName: upload.tempFileName })
            .then(clearGroupPendingUpload);

    sendFile
        .then(function () {

            if (content !== "") {
                return postGroupMessage({ content: content })
                    .then(function () { input.value = ""; });
            }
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


function postGroupMessage(body) {

    return sendJson("POST", "/api/group-chats/" + groupRoomId + "/messages", body)
        .then(appendGroupMessage);
}


/* =========================================================
   사진 / 동영상 첨부 (고르면 바로 temp에 올리지만, 미리보기만 띄우고
   실제 전송은 전송 버튼을 눌러야 한다, 1:1 채팅방과 같은 방식)
   ========================================================= */

function initGroupAttachButton() {

    const attachBtn = document.getElementById("attachBtn");
    const fileInput = document.getElementById("fileInput");

    attachBtn.addEventListener("click", function () {
        fileInput.click();
    });

    fileInput.addEventListener("change", function () {

        const file = fileInput.files[0];

        if (file) {
            stageGroupFile(file);
        }

        fileInput.value = "";
    });

    document.getElementById("pendingFilePreview").addEventListener("click", function (event) {

        if (event.target.closest(".pending-file-remove")) {
            clearGroupPendingUpload();
        }
    });
}


function stageGroupFile(file) {

    const formData = new FormData();
    formData.append("file", file);

    const attachBtn = document.getElementById("attachBtn");
    attachBtn.disabled = true;

    sendJson("POST", "/api/group-chats/" + groupRoomId + "/files", formData)
        .then(function (data) {

            groupPendingUpload = {
                tempFileName: data.tempFileName,
                url: data.url,
                messageType: data.messageType
            };
            renderGroupPendingPreview();
        })
        .catch(function (error) {

            console.error("단체 채팅 파일 업로드 오류:", error);
            alert(error.message);
        })
        .finally(function () {

            attachBtn.disabled = false;
        });
}


/* 첨부 미리보기 (사진/동영상 + 취소 버튼) */
function renderGroupPendingPreview() {

    const box = document.getElementById("pendingFilePreview");

    box.innerHTML = "";
    box.hidden = !groupPendingUpload;

    if (!groupPendingUpload) {
        return;
    }

    const video = groupPendingUpload.messageType === "VIDEO";
    const media = document.createElement(video ? "video" : "img");

    media.src = resolveUrl(groupPendingUpload.url);

    if (video) {
        media.muted = true;
    }

    const removeBtn = document.createElement("button");
    removeBtn.type = "button";
    removeBtn.className = "pending-file-remove";
    removeBtn.setAttribute("aria-label", "첨부 취소");
    removeBtn.textContent = "✕";

    box.appendChild(media);
    box.appendChild(removeBtn);
}


function clearGroupPendingUpload() {

    groupPendingUpload = null;
    renderGroupPendingPreview();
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
