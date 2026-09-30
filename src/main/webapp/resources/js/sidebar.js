/* =========================================================
   왼쪽 사이드바 (디스커버리 / 구독 관리 / 피드 / 메시지·좋아요 화면 공용)

   마크업은 include/sidebar.jsp, 스타일은 css/sidebar.css
   최근 채팅 : GET /api/chats?section=MESSAGES

   디스커버리 화면(#discoverChatPanel + discoverChat.js)에서는 채팅을 누르면
   옆에 채팅 패널이 열리고, 그 화면이 없는 다른 화면에서는 채팅방(/chats/{matchId})으로 이동한다.
   ========================================================= */

const RECENT_CHAT_LIMIT = 6;


function loadRecentChats() {

    fetchJson("/api/chats?section=MESSAGES&page=1")
        .then(renderRecentChats)
        .catch(function (error) {

            console.error("최근 채팅 조회 오류:", error);
        });
}


function renderRecentChats(data) {

    const list =
        document.getElementById("recentChatList");

    const emptyMessage =
        document.getElementById("recentChatEmpty");

    const countBadge =
        document.getElementById("recentChatCount");

    const matches =
        data.items.slice(0, RECENT_CHAT_LIMIT);

    list.querySelectorAll(".sidebar-chat-item").forEach(function (item) {
        item.remove();
    });

    matches.forEach(function (match) {
        list.appendChild(createRecentChatItem(match));
    });

    emptyMessage.hidden = matches.length > 0;

    const unreadCount =
        data.items.filter(function (match) { return match.unreadCount > 0 || match.newMatch; }).length;

    countBadge.textContent = unreadCount;
    countBadge.hidden = unreadCount === 0;
}


function createRecentChatItem(match) {

    const item =
        document.createElement("a");

    item.classList.add("sidebar-chat-item");
    item.classList.toggle("unread", match.unreadCount > 0);
    item.href = chatRoomUrl(match.matchId);

    // 디스커버리 화면에서만 옆에 채팅 패널을 연다 (그 화면이 없으면 그냥 채팅방으로 이동)
    // Ctrl/명령키/휠클릭은 새 탭으로 열도록 그대로 둔다
    item.addEventListener("click", function (event) {

        if (event.ctrlKey || event.metaKey || event.shiftKey || event.button === 1) {
            return;
        }

        if (typeof openChatPanel !== "function" || !document.getElementById("discoverChatPanel")) {
            return;
        }

        event.preventDefault();
        openChatPanel(match.matchId, match.nickname, match.photoUrl);
    });

    const avatar =
        document.createElement("div");

    avatar.classList.add("sidebar-chat-avatar");

    const image =
        document.createElement("img");

    image.src = avatarUrl(match.photoUrl, match.nickname);

    image.alt = match.nickname || "프로필";

    avatar.appendChild(image);

    if (match.unreadCount > 0 || match.newMatch) {

        const dot =
            document.createElement("span");

        dot.classList.add("avatar-dot");

        avatar.appendChild(dot);
    }

    const text =
        document.createElement("div");

    text.classList.add("sidebar-chat-text");

    const nameRow =
        document.createElement("div");

    nameRow.classList.add("sidebar-chat-name");

    const name =
        document.createElement("span");

    name.classList.add("sidebar-chat-nickname");
    name.textContent = match.nickname || "";

    // 상대가 접속 중이면 이름 앞에 초록 점 (끝난 대화는 표시하지 않음)
    name.prepend(createPresenceDot(match.userId, match.online && !match.readOnly));

    const time =
        document.createElement("span");

    time.classList.add("sidebar-chat-time");
    time.textContent = match.lastMessageAt ? formatTime(match.lastMessageAt) : "";

    nameRow.appendChild(name);
    nameRow.appendChild(time);

    const preview =
        document.createElement("div");

    preview.classList.add("sidebar-chat-preview");
    preview.textContent = match.newMatch
        ? "매칭 성사! 인사를 건네보세요"
        : (match.lastMessage || "");

    // 상대가 입력 중이면 미리보기 대신 보인다 (.sidebar-chat-item.typing)
    const typingText =
        document.createElement("div");

    typingText.classList.add("sidebar-chat-typing");
    typingText.textContent = "입력 중…";

    text.appendChild(nameRow);
    text.appendChild(preview);
    text.appendChild(typingText);

    item.appendChild(avatar);
    item.appendChild(text);

    item.dataset.matchId = match.matchId;
    item.classList.toggle("typing", isTyping(match.matchId));

    return item;
}


/* 상대가 입력 중인 대화는 미리보기 자리에 "입력 중…" (common.js setTyping) */
document.addEventListener("mingle:typing", function (event) {

    const item =
        document.querySelector('.sidebar-chat-item[data-match-id="' + event.detail.matchId + '"]');

    if (item) {
        item.classList.toggle("typing", event.detail.typing);
    }
});


/* =========================================================
   모임 단체 채팅방 (GET /api/group-chats, 1:1 채팅 위에 붙는다)
   아직 안 연 방은 금색으로 하이라이트, 방을 열면 서버가 opened로 바꿔 다음부터 사라진다
   새 방이 열렸다는 알림이 오면 common.js가 다시 부른다
   ========================================================= */

function loadSidebarGroupChats() {

    const list = document.getElementById("recentGroupChatList");

    if (!list) {
        return;
    }

    fetchJson("/api/group-chats")
        .then(function (rooms) {

            list.textContent = "";

            rooms.slice(0, RECENT_CHAT_LIMIT).forEach(function (room) {
                list.appendChild(createSidebarGroupChatItem(room));
            });

            showChatSubheaders(rooms.length > 0);
        })
        .catch(function (error) {

            console.error("모임 채팅 조회 오류:", error);

            // 못 불러왔으면 소제목 없이 하나의 목록으로 되돌린다
            list.textContent = "";
            showChatSubheaders(false);
        });
}


/*
   모임 채팅이 있으면 "모임 채팅 / 1:1 채팅" 소제목으로 나누고,
   빈 목록 문구도 1:1 대화만 없다는 뜻으로 바꾼다 (모임 채팅이 없으면 소제목 없이 하나의 목록)
*/
function showChatSubheaders(hasGroupChats) {

    const groupHeader = document.getElementById("groupChatSubheader");
    const directHeader = document.getElementById("directChatSubheader");
    const emptyMessage = document.getElementById("recentChatEmpty");

    if (groupHeader) {
        groupHeader.hidden = !hasGroupChats;
    }
    if (directHeader) {
        directHeader.hidden = !hasGroupChats;
    }
    if (emptyMessage) {
        emptyMessage.textContent = hasGroupChats ? "아직 1:1 대화가 없어요." : "아직 대화가 없어요.";
    }
}


function createSidebarGroupChatItem(room) {

    const item = document.createElement("a");
    item.classList.add("sidebar-chat-item", "sidebar-group-chat-item");
    item.classList.toggle("new", !room.opened);
    item.href = groupChatUrl(room.id);

    const avatar = document.createElement("div");
    avatar.classList.add("sidebar-chat-avatar", "sidebar-group-chat-icon");
    avatar.textContent = "👥";

    const text = document.createElement("div");
    text.classList.add("sidebar-chat-text");

    const nameRow = document.createElement("div");
    nameRow.classList.add("sidebar-chat-name");

    const name = document.createElement("span");
    name.textContent = room.title + " (" + room.memberCount + ")";

    const time = document.createElement("span");
    time.classList.add("sidebar-chat-time");
    time.textContent = room.opened
        ? (room.lastMessageAt ? formatTime(room.lastMessageAt) : "")
        : "NEW";

    nameRow.appendChild(name);
    nameRow.appendChild(time);

    const preview = document.createElement("div");
    preview.classList.add("sidebar-chat-preview");
    preview.textContent = room.opened
        ? (room.lastMessage || "모임 채팅방")
        : "모임 채팅방이 열렸어요!";

    text.appendChild(nameRow);
    text.appendChild(preview);

    item.appendChild(avatar);
    item.appendChild(text);

    return item;
}


/* =========================================================
   사이드바 열기/닫기 (좁은 화면에서 ☰를 누르면 열림)
   ========================================================= */

function initSidebarToggle() {

    const toggle =
        document.getElementById("sidebarToggle");

    const sidebar =
        document.getElementById("discoverSidebar");

    if (!toggle || !sidebar) {
        return;
    }

    toggle.addEventListener("click", function () {
        sidebar.classList.toggle("open");
    });
}


document.addEventListener("DOMContentLoaded", function () {

    if (!document.getElementById("discoverSidebar")) {
        return;
    }

    initSidebarToggle();
    loadSidebarGroupChats();
    loadRecentChats();
});
