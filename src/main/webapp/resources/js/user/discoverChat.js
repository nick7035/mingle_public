/* =========================================================
   디스커버리 화면 안에서 여는 채팅 패널
   (사이드바에서 대화를 클릭하면 /chats/{matchId}로 이동하지 않고 여기서 연다)

   chat/chatRoom.js와 같은 API/WebSocket을 쓰지만, 페이지를 이동하지 않고
   여러 대화를 번갈아 열 수 있어야 해서 matchId를 변수로 두고 열 때마다 초기화한다.
   ========================================================= */

let activeChatMatchId = null;

let discoverOldestMessageId = 0;
let discoverLoadingMessages = false;
let discoverHasMoreMessages = true;
let discoverFirstPageLoaded = false;

// 상대가 매칭을 취소해 대화 내용만 볼 수 있는 상태
let discoverChatReadOnly = false;

// 첨부한 사진/동영상 (업로드는 바로 하지만, 전송 버튼을 눌러야 실제로 보낸다)
let discoverPendingUpload = null;

// 상대 회원 ID (GET /api/chats/{matchId}로 채운다, 신고하기에 쓴다)
let discoverPartnerId = null;


/* =========================================================
   패널 열기 / 닫기
   ========================================================= */

function openChatPanel(matchId, nickname, photoUrl) {

    activeChatMatchId = matchId;

    // 상태 초기화 (전에 열었던 대화의 흔적을 지운다)
    discoverOldestMessageId = 0;
    discoverLoadingMessages = false;
    discoverHasMoreMessages = true;
    discoverFirstPageLoaded = false;
    discoverChatReadOnly = false;
    discoverPendingUpload = null;
    discoverPartnerId = null;

    document.getElementById("discoverChatMessages").innerHTML = "";
    document.getElementById("discoverChatInputArea").hidden = false;
    document.getElementById("discoverReadOnlyNotice").hidden = true;
    document.getElementById("discoverMessageInput").value = "";
    renderDiscoverPendingFilePreview();

    // 목록에서 클릭한 즉시 알던 정보로 먼저 보여주고, 상세는 서버 응답으로 갱신
    setChatPanelHeader(nickname, photoUrl);
    setChatPanelStatus(null);

    document.getElementById("discoverChatPanel").hidden = false;
    document.getElementById("discoverLayout").classList.add("chat-open");

    loadDiscoverChatRoom();
}


function closeChatPanel() {

    activeChatMatchId = null;

    document.getElementById("discoverChatPanel").hidden = true;
    document.getElementById("discoverLayout").classList.remove("chat-open");
}


function setChatPanelHeader(nickname, photoUrl) {

    document.getElementById("discoverChatName").textContent = nickname || "채팅";
    document.getElementById("discoverChatPhoto").src = avatarUrl(photoUrl, nickname);
}


/* 헤더 이름 아래 접속 상태 (room이 없거나 끝난 대화면 숨김) */
function setChatPanelStatus(room) {

    const statusEl = document.getElementById("discoverChatStatus");

    if (!room || room.readOnly) {
        statusEl.removeAttribute("data-presence-user-id");
        statusEl.hidden = true;
        return;
    }

    bindPresenceText(statusEl, room.partnerId, room);
}


/* 열려 있는 대화의 상대가 입력 중이면 "..." 말풍선 (common.js setTyping) */
document.addEventListener("mingle:typing", function (event) {

    if (activeChatMatchId !== null
            && Number(event.detail.matchId) === Number(activeChatMatchId)
            && !discoverChatReadOnly) {

        renderTypingBubble(document.getElementById("discoverChatMessages"), event.detail.typing);
    }
});


/* =========================================================
   채팅방 WebSocket (common.js가 연결 후 호출)
   /user/queue/** 구독이라 matchId와 무관하게 한 번만 걸어 두고,
   메시지가 오면 지금 열려 있는 대화(activeChatMatchId)인지로 걸러 낸다
   ========================================================= */

function onChatRoomConnect() {

    subscribeDiscoverChatMessages();
    subscribeDiscoverChatRead();
    subscribeDiscoverMatchCancelled();
}


function isDiscoverCurrentRoom(data) {

    return activeChatMatchId !== null && Number(data.matchId) === Number(activeChatMatchId);
}


function isMyDiscoverMessage(message) {

    return Number(message.senderId) === Number(userId);
}


function subscribeDiscoverChatMessages() {

    stompClient.subscribe(

        "/user/queue/chat",

        function (frame) {

            const chatMessage =
                JSON.parse(frame.body);

            if (!isDiscoverCurrentRoom(chatMessage)) {
                return;
            }

            addDiscoverMessage(chatMessage);

            if (!isMyDiscoverMessage(chatMessage)) {
                readDiscoverMessages();
            }
        }
    );
}


function subscribeDiscoverChatRead() {

    stompClient.subscribe(

        "/user/queue/chat-read",

        function (frame) {

            const readData =
                JSON.parse(frame.body);

            if (isDiscoverCurrentRoom(readData)) {
                removeDiscoverUnreadCounts();
            }
        }
    );
}


function subscribeDiscoverMatchCancelled() {

    stompClient.subscribe(

        "/user/queue/match-cancelled",

        function (frame) {

            const data =
                JSON.parse(frame.body);

            if (isDiscoverCurrentRoom(data)) {
                switchDiscoverToReadOnly(true);
            }
        }
    );
}


/* =========================================================
   채팅방 정보 (GET /api/chats/{matchId} → { matchId, readOnly, nickname, photoUrl })
   ========================================================= */

function loadDiscoverChatRoom() {

    const matchId = activeChatMatchId;

    fetchJson("/api/chats/" + matchId)
        .then(function (room) {

            // 그 사이에 다른 대화를 열었으면 무시
            if (activeChatMatchId !== matchId) {
                return;
            }

            discoverPartnerId = room.partnerId;

            setChatPanelHeader(room.nickname, room.photoUrl);
            setChatPanelStatus(room);

            // 이 대화의 상대가 이미 입력 중이었으면 바로 표시
            renderTypingBubble(
                document.getElementById("discoverChatMessages"),
                !room.readOnly && isTyping(matchId));

            if (room.readOnly) {
                switchDiscoverToReadOnly(false);
            }

            loadDiscoverMessages();

            // 대화를 열었으니 기존 안 읽은 메시지를 읽음 처리 (chat/chatRoom.js와 동일)
            // → 상대방 화면의 "1" 표시가 실시간으로 사라진다
            readDiscoverMessages();
        })
        .catch(function (error) {

            console.error("채팅방 오류:", error);

            if (error.status === 404 || error.status === 409) {
                alert(error.message);
                closeChatPanel();
            }
        });
}


function switchDiscoverToReadOnly(notify) {

    if (discoverChatReadOnly) {
        return;
    }

    discoverChatReadOnly = true;

    document.getElementById("discoverChatInputArea").hidden = true;
    document.getElementById("discoverReadOnlyNotice").hidden = false;

    // 끝난 대화에는 접속 상태 / 입력 중을 보여 주지 않는다
    setChatPanelStatus(null);
    renderTypingBubble(document.getElementById("discoverChatMessages"), false);

    if (notify) {

        showNotification({
            type: "CANCELLED",
            message: "상대방의 설정에 의해 메시지를 보낼 수 없습니다."
        });
    }
}


/* =========================================================
   메시지 조회 (처음 열기 + 위로 스크롤하면 이전 메시지)
   ========================================================= */

function loadDiscoverMessages() {

    if (discoverLoadingMessages || !discoverHasMoreMessages) {
        return;
    }

    const matchId = activeChatMatchId;

    discoverLoadingMessages = true;

    const chatMessages =
        document.getElementById("discoverChatMessages");

    const previousScrollHeight = chatMessages.scrollHeight;
    const previousScrollTop = chatMessages.scrollTop;

    fetchJson("/api/chats/" + matchId + "/messages?lastMessageId=" + discoverOldestMessageId)
        .then(function (messages) {

            if (activeChatMatchId !== matchId) {
                return;
            }

            const page = document.createDocumentFragment();

            messages.forEach(function (message) {

                if (!findDiscoverMessageElement(message.id)) {
                    page.appendChild(createDiscoverMessageElement(message));
                }
            });

            chatMessages.prepend(page);

            if (messages.length === 0) {
                discoverHasMoreMessages = false;
            }

            updateDiscoverOldestMessageId();
            rebuildDiscoverDateSeparators();

            if (!discoverFirstPageLoaded) {

                discoverFirstPageLoaded = true;
                chatMessages.scrollTop = chatMessages.scrollHeight;

            } else {

                chatMessages.scrollTop =
                    previousScrollTop + (chatMessages.scrollHeight - previousScrollHeight);
            }
        })
        .catch(function (error) {
            console.error("메시지 조회 오류:", error);
        })
        .finally(function () {
            discoverLoadingMessages = false;
        });
}


function findDiscoverMessageElement(messageId) {

    return document.querySelector(
        '#discoverChatMessages .message[data-message-id="' + messageId + '"]'
    );
}


function updateDiscoverOldestMessageId() {

    let minId = Infinity;

    document
        .querySelectorAll("#discoverChatMessages .message")
        .forEach(function (message) {

            const id = Number(message.dataset.messageId);

            if (id < minId) {
                minId = id;
            }
        });

    if (minId !== Infinity) {
        discoverOldestMessageId = minId;
    }
}


function addDiscoverMessage(message) {

    const chatMessages =
        document.getElementById("discoverChatMessages");

    if (!chatMessages || findDiscoverMessageElement(message.id)) {
        return;
    }

    const messages = chatMessages.querySelectorAll(".message");
    const lastMessage = messages[messages.length - 1];

    if (
        message.createdAt &&
        (!lastMessage ||
            formatDateKey(lastMessage.dataset.createdAt) !== formatDateKey(message.createdAt))
    ) {
        chatMessages.appendChild(createDiscoverDateSeparator(message.createdAt));
    }

    chatMessages.appendChild(createDiscoverMessageElement(message));
    keepTypingBubbleLast(chatMessages);
    chatMessages.scrollTop = chatMessages.scrollHeight;
}


function createDiscoverMessageElement(message) {

    const messageDiv =
        document.createElement("div");

    messageDiv.classList.add(
        "message",
        isMyDiscoverMessage(message) ? "my-message" : "other-message"
    );

    messageDiv.dataset.messageId = message.id;
    messageDiv.dataset.senderId = message.senderId;
    messageDiv.dataset.createdAt = message.createdAt || "";

    const content =
        document.createElement("div");

    content.classList.add("message-content");

    if (message.messageType === "IMAGE") {

        const image = document.createElement("img");
        image.src = resolveUrl(message.fileUrl);
        image.alt = "사진";
        image.classList.add("message-image");
        content.appendChild(image);

    } else if (message.messageType === "VIDEO") {

        const video = document.createElement("video");
        video.src = resolveUrl(message.fileUrl);
        video.controls = true;
        video.classList.add("message-video");
        content.appendChild(video);

    } else {

        content.textContent = message.content || "";
    }

    const info =
        document.createElement("div");

    info.classList.add("message-info");

    if (isMyDiscoverMessage(message) && Number(message.isRead) === 0) {

        const unread = document.createElement("span");
        unread.classList.add("message-unread-count");
        unread.textContent = "1";
        info.appendChild(unread);
    }

    if (message.createdAt) {

        const time = document.createElement("span");
        time.classList.add("message-time");
        time.textContent = formatTime(message.createdAt);
        info.appendChild(time);
    }

    messageDiv.appendChild(content);
    messageDiv.appendChild(info);

    return messageDiv;
}


function createDiscoverDateSeparator(createdAt) {

    const separator = document.createElement("div");
    separator.classList.add("date-separator");
    separator.dataset.date = formatDateKey(createdAt);

    const span = document.createElement("span");
    span.textContent = formatDate(createdAt);

    separator.appendChild(span);
    return separator;
}


function rebuildDiscoverDateSeparators() {

    const chatMessages =
        document.getElementById("discoverChatMessages");

    if (!chatMessages) {
        return;
    }

    chatMessages.querySelectorAll(".date-separator").forEach(function (separator) {
        separator.remove();
    });

    let previousDate = null;

    chatMessages.querySelectorAll(".message").forEach(function (message) {

        const createdAt = message.dataset.createdAt;

        if (!createdAt) {
            return;
        }

        const currentDate = formatDateKey(createdAt);

        if (currentDate !== previousDate) {
            chatMessages.insertBefore(createDiscoverDateSeparator(createdAt), message);
            previousDate = currentDate;
        }
    });
}


/* 위로 스크롤하면 이전 메시지 */
function initDiscoverChatScroll() {

    const chatMessages =
        document.getElementById("discoverChatMessages");

    if (!chatMessages) {
        return;
    }

    chatMessages.addEventListener("scroll", function () {

        if (discoverFirstPageLoaded && this.scrollTop <= 50) {
            loadDiscoverMessages();
        }
    });
}


/* =========================================================
   메시지 전송 (STOMP /app/chat/send)
   ========================================================= */

function ensureDiscoverConnected() {

    if (stompClient && stompClient.connected) {
        return true;
    }

    alert("채팅 서버에 연결 중입니다. 잠시 후 다시 시도해 주세요.");
    return false;
}


function sendDiscoverMessage() {

    const input =
        document.getElementById("discoverMessageInput");

    if (!input || !activeChatMatchId || discoverChatReadOnly || !ensureDiscoverConnected()) {
        return;
    }

    const content = input.value.trim();

    // 첨부해 둔 사진/동영상이 있으면 먼저 보내고, 미리보기를 지운다
    if (discoverPendingUpload) {

        stompClient.publish({
            destination: "/app/chat/send",
            body: JSON.stringify({
                matchId: activeChatMatchId,
                messageType: discoverPendingUpload.messageType,
                tempFileName: discoverPendingUpload.tempFileName
            })
        });

        clearDiscoverPendingUpload();
    }

    if (content !== "") {

        stompClient.publish({
            destination: "/app/chat/send",
            body: JSON.stringify({
                matchId: activeChatMatchId,
                messageType: "TEXT",
                content: content
            })
        });
    }

    input.value = "";
    input.focus();

    resetTypingNotice();
}


/* 사진/동영상을 고르면 바로 업로드하지만, 미리보기만 띄우고 실제 전송은 전송 버튼을 눌러야 한다 */
function initDiscoverAttachButton() {

    const attachBtn = document.getElementById("discoverAttachBtn");
    const fileInput = document.getElementById("discoverFileInput");

    if (!attachBtn || !fileInput) {
        return;
    }

    attachBtn.addEventListener("click", function () {
        fileInput.click();
    });

    fileInput.addEventListener("change", function () {

        const file = fileInput.files[0];

        if (!file) {
            return;
        }

        stageDiscoverFile(file);
        fileInput.value = "";
    });

    document.getElementById("discoverPendingFilePreview")
        .addEventListener("click", function (event) {

            if (event.target.closest(".pending-file-remove")) {
                clearDiscoverPendingUpload();
            }
        });
}


function stageDiscoverFile(file) {

    const matchId = activeChatMatchId;

    const formData = new FormData();
    formData.append("file", file);

    sendJson("POST", "/api/chats/" + matchId + "/files", formData)
        .then(function (data) {

            // 그 사이에 다른 대화를 열었으면 무시
            if (activeChatMatchId !== matchId) {
                return;
            }

            discoverPendingUpload = {
                tempFileName: data.tempFileName,
                url: data.url,
                messageType: data.messageType
            };
            renderDiscoverPendingFilePreview();
        })
        .catch(function (error) {

            console.error("파일 업로드 오류:", error);
            alert(error.message);
        });
}


/* 첨부 미리보기 (사진/동영상 + 취소 버튼) */
function renderDiscoverPendingFilePreview() {

    const box = document.getElementById("discoverPendingFilePreview");

    if (!box) {
        return;
    }

    box.innerHTML = "";
    box.hidden = !discoverPendingUpload;

    if (!discoverPendingUpload) {
        return;
    }

    const media = (discoverPendingUpload.messageType === "VIDEO")
        ? document.createElement("video")
        : document.createElement("img");

    media.src = resolveUrl(discoverPendingUpload.url);

    if (discoverPendingUpload.messageType === "VIDEO") {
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


function clearDiscoverPendingUpload() {

    discoverPendingUpload = null;
    renderDiscoverPendingFilePreview();
}


function readDiscoverMessages() {

    if (!stompClient || !stompClient.connected || !activeChatMatchId) {
        return;
    }

    stompClient.publish({
        destination: "/app/chat/read",
        body: JSON.stringify({ matchId: activeChatMatchId })
    });
}


function removeDiscoverUnreadCounts() {

    document
        .querySelectorAll("#discoverChatMessages .my-message .message-unread-count")
        .forEach(function (element) {
            element.remove();
        });
}


function initDiscoverSendButton() {

    const sendBtn = document.getElementById("discoverSendBtn");

    if (sendBtn) {
        sendBtn.addEventListener("click", sendDiscoverMessage);
    }
}


function initDiscoverMessageInput() {

    const input = document.getElementById("discoverMessageInput");

    if (!input) {
        return;
    }

    input.addEventListener("keydown", function (event) {

        if (event.key === "Enter" && !event.isComposing) {
            event.preventDefault();
            sendDiscoverMessage();
        }
    });

    // 글자를 치는 동안 상대에게 입력 중 알림 (common.js notifyTyping)
    input.addEventListener("input", function () {

        if (activeChatMatchId && !discoverChatReadOnly && input.value.trim() !== "") {
            notifyTyping(Number(activeChatMatchId));
        }
    });
}


/* =========================================================
   매칭 나가기 (DELETE /api/matches/{matchId})
   ========================================================= */

function leaveDiscoverMatch() {

    if (!activeChatMatchId) {
        return;
    }

    const message = discoverChatReadOnly
        ? "매칭에서 나가시겠어요? 이 대화는 목록에서 사라지고 다시 볼 수 없습니다."
        : "매칭에서 나가시겠어요? 상대방은 더 이상 메시지를 보낼 수 없고, 이 대화는 목록에서 사라집니다.";

    if (!confirm(message)) {
        return;
    }

    const matchId = activeChatMatchId;

    sendJson("DELETE", "/api/matches/" + matchId)
        .then(function () {

            alert("매칭에서 나갔습니다.");
            closeChatPanel();

            if (typeof loadRecentChats === "function") {
                loadRecentChats();
            }
        })
        .catch(function (error) {

            if (error.status === 404 || error.status === 409) {
                closeChatPanel();
                return;
            }

            console.error("매칭 나가기 오류:", error);
            alert(error.message);
        });
}


/* =========================================================
   패널 초기화 (버튼 이벤트는 페이지 로드 때 한 번만 걸면 된다)
   ========================================================= */

/* =========================================================
   패널 초기화 및 동적 이벤트 바인딩 (100% 작동 버전)
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    const closeBtn = document.getElementById("discoverCloseChatBtn");
    const leaveBtn = document.getElementById("discoverLeaveBtn");

    if (closeBtn) {
        closeBtn.addEventListener("click", closeChatPanel);
    }

    if (leaveBtn) {
        leaveBtn.addEventListener("click", leaveDiscoverMatch);
    }

    // 📌 [핵심 수정] 동적 이벤트 바인딩: 화면 전체(document)에서 발생하는 클릭을 감시합니다.
    document.addEventListener("click", function (event) {
        // 클릭된 요소의 ID가 'reportBtn' 이거나, 그 클래스가 'report-trigger-btn' 인지 확인합니다.
        if (event.target && (event.target.id === "reportBtn" || event.target.classList.contains("report-trigger-btn"))) {
            
            // 브라우저의 기본 동작 방지
            event.preventDefault();

            // 1. 신고 모달창을 띄우는 기존 로직을 정상 실행합니다.
            openReportModal(discoverPartnerId, activeChatMatchId, 1);
            
            // 2. 신고와 동시에 백엔드에서 차단 처리가 함께 일어나도록 API를 호출합니다.
            if (discoverPartnerId && discoverPartnerId !== "") {
                
                fetch("/api/blocks", {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/json"
                    },
                    body: JSON.stringify({
                        blockedId: Number(discoverPartnerId)
                    })
                })
                .then(response => {
                    if (response.ok) return response.json();
                    throw new Error("서버 응답 실패");
                })
                .then(data => {
                    if (data.success) {
                        console.log("💾 신고와 동시에 자동 차단 처리 완료");
                        
                        // 화면을 리로드하여 매칭을 폭파하고 안내 문구가 뜨도록 유도합니다.
                        location.reload(); 
                    }
                })
                .catch(error => {
                    console.error("자동 차단 처리 중 오류:", error);
                });
            }
        }
    });

    initDiscoverChatScroll();
    initDiscoverSendButton();
    initDiscoverMessageInput();
    initDiscoverAttachButton();
});

