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

    name.textContent = match.nickname || "";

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


/* =========================================================
   상단 메뉴의 현재 등급 (#tierPill)
   GET /api/subscriptions/me → { tier, ... }
   ========================================================= */

// 서버 type.SubscriptionTier의 이름과 같다 (subscription.js도 쓴다)
const TIER_NAMES = {
    BASIC: "무료 회원",
    GOLD: "골드",
    PLATINUM: "플레티넘"
};


function loadTierPill() {

    const tierPill =
        document.getElementById("tierPill");

    if (!tierPill) {
        return;
    }

    fetchJson("/api/subscriptions/me")
        .then(function (subscription) {

            tierPill.textContent = "현재 등급: " + (TIER_NAMES[subscription.tier] || subscription.tier);
            tierPill.hidden = false;
        })
        .catch(function (error) {

            console.error("현재 등급 조회 오류:", error);
        });
}


document.addEventListener("DOMContentLoaded", function () {

    if (!document.getElementById("discoverSidebar")) {
        return;
    }

    initSidebarToggle();
    loadRecentChats();
    loadTierPill();
});
