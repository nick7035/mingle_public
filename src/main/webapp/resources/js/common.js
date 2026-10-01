/* =========================================================
   공통 (WebSocket / 알림 / REST / 시간 포맷)

   페이지에서 먼저 선언해야 하는 전역 변수
   - contextPath
   - userId : 로그인 회원 ID (로그인하지 않았으면 null)
   ========================================================= */

let stompClient = null;


function loadStompJs(callback) {

    // 이미 로드되어 있으면 바로 실행
    if (window.StompJs) {
        callback();
        return;
    }

    const script =
        document.createElement("script");

    script.src =
        "https://cdn.jsdelivr.net/npm/@stomp/stompjs@7.0.0/bundles/stomp.umd.min.js";

    script.onload = function () {

        console.log("STOMP.js 로드 완료");

        callback();
    };

    script.onerror = function () {

        console.error("STOMP.js 로드 실패");
    };

    document.head.appendChild(script);
}


/* =========================================================
   WebSocket 연결
   서버가 로그인 세션으로 회원을 확인하므로 주소에 userId를 붙이지 않는다.
   ========================================================= */

function connectWebSocket() {

    if (stompClient && stompClient.connected) {
        return;
    }

    const protocol =
        location.protocol === "https:"
            ? "wss://"
            : "ws://";

    stompClient =
        new StompJs.Client({

            brokerURL:
                protocol +
                location.host +
                contextPath +
                "/ws-chat",

            reconnectDelay: 5000,


            /* -------------------------------------------------
               연결 성공 (재연결 때마다 다시 호출됨)
               ------------------------------------------------- */

            onConnect: function () {

                console.log("공통 WebSocket 연결 성공");

                // 공통 구독
                subscribeNotifications();
                subscribeErrors();
                subscribePresence();
                subscribeChatTyping();

                // 페이지별 구독
                if (typeof onChatListConnect === "function") {
                    onChatListConnect();
                }

                if (typeof onChatRoomConnect === "function") {
                    onChatRoomConnect();
                }

                if (typeof onGroupChatConnect === "function") {
                    onGroupChatConnect();
                }
            },


            /* -------------------------------------------------
               오류
               ------------------------------------------------- */

            onWebSocketError: function (error) {

                console.error("WebSocket 연결 오류:", error);
            },

            onStompError: function (frame) {

                console.error("STOMP 오류:", frame);
            }
        });

    stompClient.activate();
}


/* =========================================================
   공통 알림 구독 (/user/queue/notification)
   ========================================================= */

function subscribeNotifications() {

    stompClient.subscribe(

        "/user/queue/notification",

        function (message) {

            const notification =
                JSON.parse(message.body);

            console.log("알림 수신:", notification);

            // 지금 그 채팅방을 보고 있으면 메시지가 화면에 바로 뜨므로 토스트는 생략
            // (채팅방 화면이 읽음 처리하므로 표시도 다시 조회하지 않는다)
            if (notification.type === "CHAT" && isViewingChatRoom(notification.targetId)) {
                return;
            }

            showNotification(notification);

            // 채팅 아이콘 점 / 알림함 배지 다시 조회 (서버가 저장을 커밋한 뒤에 보낸 알림이다)
            loadNotificationSummary();

            // 모임 채팅방이 열렸으면 사이드바 / 메시지 목록에 바로 새 방을 띄운다
            if (notification.type === "GROUP_CHAT") {

                if (typeof loadSidebarGroupChats === "function") {
                    loadSidebarGroupChats();
                }
                if (typeof loadGroupChats === "function") {
                    loadGroupChats();
                }
            }
        }
    );
}


/* =========================================================
   STOMP 처리 실패 (/user/queue/errors)
   메시지 전송이 거부됐을 때 등 (본문: { message })
   ========================================================= */

function subscribeErrors() {

    stompClient.subscribe(

        "/user/queue/errors",

        function (message) {

            const error =
                JSON.parse(message.body);

            console.warn("STOMP 처리 실패:", error);

            showNotification({
                type: "ERROR",
                message: error.message
            });
        }
    );
}


/* =========================================================
   접속 상태 (지금 접속 중 / 마지막 활동)
   서버가 online / lastActiveAt을 채워 준다 (숨긴 회원은 false / null)

   실시간 갱신: 매칭 상대의 접속 상태가 바뀌면 /user/queue/presence
   → data-presence-user-id가 붙은 점(.presence-dot)과 문구(.presence-text)를 바꾼다
   ========================================================= */

function subscribePresence() {

    stompClient.subscribe(

        "/user/queue/presence",

        function (frame) {

            const presence =
                JSON.parse(frame.body);

            document
                .querySelectorAll('[data-presence-user-id="' + presence.userId + '"]')
                .forEach(function (element) {
                    applyPresence(element, presence);
                });
        }
    );
}


/* "지금 접속 중" / "N분 전 활동" / 보여 줄 게 없으면 null */
function activityLabel(user) {

    if (!user) {
        return null;
    }

    if (user.online) {
        return "지금 접속 중";
    }

    if (!user.lastActiveAt) {
        return null;
    }

    const minutes =
        Math.floor((Date.now() - Number(user.lastActiveAt)) / 60000);

    if (minutes < 1) {
        return "방금 전 활동";
    }

    if (minutes < 60) {
        return minutes + "분 전 활동";
    }

    const hours = Math.floor(minutes / 60);

    if (hours < 24) {
        return hours + "시간 전 활동";
    }

    return Math.floor(hours / 24) + "일 전 활동";
}


/* 접속 중일 때만 보이는 초록 점 (userId의 접속 상태가 바뀌면 같이 바뀐다) */
function createPresenceDot(userId, online) {

    const dot =
        document.createElement("span");

    dot.classList.add("presence-dot");
    dot.dataset.presenceUserId = userId;
    dot.hidden = !online;

    return dot;
}


/* 접속 상태 문구를 채울 요소로 등록 (채팅방 헤더 등) */
function bindPresenceText(element, userId, user) {

    element.classList.add("presence-text");
    element.dataset.presenceUserId = userId;

    applyPresence(element, user);
}


function applyPresence(element, user) {

    if (element.classList.contains("presence-dot")) {
        element.hidden = !user.online;
        return;
    }

    const label = activityLabel(user);

    element.textContent = label || "";
    element.hidden = !label;
    element.classList.toggle("online", !!user.online);
}


/* =========================================================
   입력 중 표시
   - 보내기: 입력창에 글자를 치면 notifyTyping(matchId) (TYPING_SEND_INTERVAL마다 한 번만)
   - 받기  : /user/queue/chat-typing → TYPING_SHOW_MS 동안 입력 중
            상대 메시지가 도착하면 바로 끝낸다
   화면은 document의 "mingle:typing" 이벤트 { matchId, typing }를 받아 표시한다
   ========================================================= */

const TYPING_SEND_INTERVAL = 2000;

const TYPING_SHOW_MS = 4000;

let lastTypingSent = { matchId: null, at: 0 };

const typingTimers = {};


function notifyTyping(matchId) {

    if (!matchId || !stompClient || !stompClient.connected) {
        return;
    }

    const now = Date.now();

    if (lastTypingSent.matchId === matchId && now - lastTypingSent.at < TYPING_SEND_INTERVAL) {
        return;
    }

    lastTypingSent = { matchId: matchId, at: now };

    stompClient.publish({
        destination: "/app/chat/typing",
        body: JSON.stringify({ matchId: matchId })
    });
}


/* 메시지를 보낸 뒤 다시 치기 시작하면 바로 알리도록 */
function resetTypingNotice() {

    lastTypingSent = { matchId: null, at: 0 };
}


function subscribeChatTyping() {

    stompClient.subscribe(

        "/user/queue/chat-typing",

        function (frame) {

            setTyping(JSON.parse(frame.body).matchId, true);
        }
    );

    // 상대 메시지가 도착하면 입력 중 끝
    stompClient.subscribe(

        "/user/queue/chat",

        function (frame) {

            const message =
                JSON.parse(frame.body);

            if (Number(message.senderId) !== Number(userId) && isTyping(message.matchId)) {
                setTyping(message.matchId, false);
            }
        }
    );
}


function setTyping(matchId, typing) {

    const key = Number(matchId);

    clearTimeout(typingTimers[key]);
    delete typingTimers[key];

    if (typing) {
        typingTimers[key] = setTimeout(function () {
            setTyping(key, false);
        }, TYPING_SHOW_MS);
    }

    document.dispatchEvent(
        new CustomEvent("mingle:typing", { detail: { matchId: key, typing: typing } })
    );
}


function isTyping(matchId) {

    return typingTimers[Number(matchId)] !== undefined;
}


/* 채팅 메시지 영역 맨 아래의 "..." 말풍선 (새 메시지가 붙으면 keepTypingBubbleLast로 다시 맨 아래로) */
function renderTypingBubble(container, typing) {

    if (!container) {
        return;
    }

    let bubble =
        container.querySelector(".typing-bubble");

    if (!typing) {

        if (bubble) {
            bubble.remove();
        }
        return;
    }

    const atBottom =
        container.scrollHeight - container.scrollTop - container.clientHeight < 80;

    if (!bubble) {

        bubble = document.createElement("div");
        bubble.classList.add("typing-bubble");
        bubble.setAttribute("aria-label", "상대가 입력 중");

        for (let i = 0; i < 3; i++) {
            bubble.appendChild(document.createElement("i"));
        }
    }

    container.appendChild(bubble);

    if (atBottom) {
        container.scrollTop = container.scrollHeight;
    }
}


function keepTypingBubbleLast(container) {

    const bubble =
        container && container.querySelector(".typing-bubble");

    if (bubble) {
        container.appendChild(bubble);
    }
}


/* 채팅방 화면(chatRoom.jsp)만 matchId를 선언한다 */
function isViewingChatRoom(targetId) {

    return typeof matchId !== "undefined"
        && matchId !== null
        && Number(matchId) === Number(targetId);
}


/* =========================================================
   알림 표시
   ========================================================= */

function showNotification(notification) {

    const container =
        getNotificationContainer();

    const element =
        document.createElement("div");

    element.classList.add("notification-toast");


    /* -------------------------------------------------
       아이콘 / 제목
       ------------------------------------------------- */

    const icon =
        document.createElement("div");

    icon.classList.add("notification-icon");

    const title =
        document.createElement("div");

    title.classList.add("notification-title");

    // 표시 문구는 서버가 Tinder 기준으로 만든다 (좋아요는 보낸 사람을 밝히지 않는다)
    if (notification.type === "LIKE") {

        icon.textContent = "♥";
        title.textContent = "새로운 좋아요";

    } else if (notification.type === "MATCH") {

        icon.textContent = "💘";
        title.textContent = "새로운 매칭";

    } else if (notification.type === "CHAT") {

        icon.textContent = "✉";
        title.textContent = "새 메시지";

    } else if (notification.type === "FEED") {

        icon.textContent = "📝";
        title.textContent = "새 댓글";

    } else if (notification.type === "FEED_LIKE") {

        icon.textContent = "❤";
        title.textContent = "내 글 좋아요";

    } else if (notification.type === "SYSTEM") {

        icon.textContent = "🎁";
        title.textContent = "Mingle 알림";

    } else if (notification.type === "NOTICE") {

        icon.textContent = "📢";
        title.textContent = "공지사항";

    } else if (notification.type === "GROUP_CHAT") {

        icon.textContent = "👥";
        title.textContent = "모임 채팅방";

    } else if (notification.type === "ERROR") {

        icon.textContent = "⚠";
        title.textContent = "처리 실패";

    } else {

        icon.textContent = "🔔";
        title.textContent = "알림";
    }


    /* -------------------------------------------------
       내용
       ------------------------------------------------- */

    const content =
        document.createElement("div");

    content.classList.add("notification-content");

    const message =
        document.createElement("div");

    message.classList.add("notification-message");

    message.textContent =
        notification.message || "";

    content.appendChild(title);
    content.appendChild(message);


    /* -------------------------------------------------
       닫기
       ------------------------------------------------- */

    const closeButton =
        document.createElement("button");

    closeButton.type = "button";
    closeButton.classList.add("notification-close");
    closeButton.textContent = "×";

    closeButton.addEventListener("click", function (event) {

        event.stopPropagation();
        removeNotification(element);
    });


    /* -------------------------------------------------
       조립
       ------------------------------------------------- */

    element.appendChild(icon);
    element.appendChild(content);
    element.appendChild(closeButton);


    /* -------------------------------------------------
       알림 클릭 → SYSTEM은 알림 모달, NOTICE는 공지 팝업, 나머지는 해당 채팅방 (없으면 채팅 목록)
       오류 알림은 이동하지 않는다
       ------------------------------------------------- */

    if (notification.type !== "ERROR") {

        element.addEventListener("click", function () {

            // 신고 처리 결과 등 → 알림 모달 (user/discoverModals.js)
            // 모달이 없는 화면(프로필 / 채팅방 등)이면 디스커버리로 가서 모달을 연다
            if (notification.type === "SYSTEM") {

                removeNotification(element);

                if (typeof openNotificationModal === "function" && document.getElementById("notificationModal")) {
                    openNotificationModal(true);
                } else {
                    location.href = contextPath + "/users/list?openNotifications";
                }
                return;
            }

            // 공지 → 이 화면에서 바로 팝업 (targetId = 공지 id)
            if (notification.type === "NOTICE") {
                removeNotification(element);
                openNoticePopup(notification.targetId);
                return;
            }

            // 모임 채팅방 개설 → 그 채팅방 (targetId = 방 번호)
            if (notification.type === "GROUP_CHAT") {
                location.href = groupChatUrl(notification.targetId);
                return;
            }

            // 피드 댓글 / 좋아요 알림 → 피드 화면에서 그 글을 열어 준다 (feed.js)
            if (notification.type === "FEED" || notification.type === "FEED_LIKE") {
                location.href = feedUrl(notification.targetId);
                return;
            }

            location.href = notification.targetId
                ? chatRoomUrl(notification.targetId)
                : chatListUrl();
        });
    }

    container.appendChild(element);


    // 표시 애니메이션
    requestAnimationFrame(function () {
        element.classList.add("show");
    });

    // 4초 후 자동 제거
    setTimeout(function () {
        removeNotification(element);
    }, 4000);
}


function getNotificationContainer() {

    let container =
        document.getElementById("notificationContainer");

    if (!container) {

        container =
            document.createElement("div");

        container.id = "notificationContainer";

        document.body.appendChild(container);
    }

    return container;
}


function removeNotification(element) {

    if (!element) {
        return;
    }

    element.classList.remove("show");

    setTimeout(function () {

        if (element.parentNode) {
            element.parentNode.removeChild(element);
        }

    }, 250);
}


/* =========================================================
   REST 요청 공통

   requestApi(method, path, body)
   - body가 FormData면 그대로(파일 업로드), 객체면 JSON으로 보낸다
   - 성공 : 본문이 JSON이면 객체, 아니면 문자열, 없으면(204) null
   - 실패 : Error { status, message } — message는 서버가 준 { message } (없으면 기본 문구)

   fetchJson(path)            GET
   sendJson(method, path, body) POST / PUT / DELETE
   ========================================================= */

function requestApi(method, path, body) {

    const options = { method: method, headers: {} };

    if (body instanceof FormData) {
        options.body = body;
    } else if (body !== undefined && body !== null) {
        options.headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(body);
    }

    return fetch(contextPath + path, options)
        .then(function (response) {

            return response.text().then(function (text) {

                let data = text || null;

                try {
                    data = text ? JSON.parse(text) : null;
                } catch (e) {
                    // JSON이 아닌 본문은 문자열 그대로
                }

                if (!response.ok) {

                    // 로그인해 있는 동안 정지 / 탈퇴됨 → 서버가 세션을 끊었다 (security.AccountStatusFilter)
                    if (response.status === 401 && data && data.code === "ACCOUNT_DISABLED") {
                        alert(data.message);
                        location.href = contextPath + "/login?disabled";
                    }

                    const error = new Error(
                        (data && data.message) || "요청을 처리하지 못했습니다. (" + response.status + ")");

                    error.status = response.status;
                    throw error;
                }

                return data;
            });
        });
}


function fetchJson(path) {
    return requestApi("GET", path);
}


function sendJson(method, path, body) {
    return requestApi(method, path, body);
}


/* =========================================================
   목록 이어 받기 (서버의 PageResponse { items, page, hasNext })

   const loadFeeds = createPagedLoader({
       name: "피드",
       fetchPage: function (page) { return fetchJson("/api/feeds?page=" + page); },
       render: function (data) { ... }
   });
   loadFeeds();   // 부를 때마다 다음 page (진행 중이거나 끝이면 무시)
   ========================================================= */

function createPagedLoader(options) {

    let page = 0;
    let loading = false;
    let hasNext = true;

    return function load() {

        if (loading || !hasNext) {
            return;
        }

        loading = true;

        options.fetchPage(page + 1)
            .then(function (data) {

                options.render(data);

                page = data.page;
                hasNext = data.hasNext;
            })
            .catch(function (error) {

                // 더 부르지 않아야 하는 오류(예: 403 구독 필요)는 onError가 true를 돌려준다
                if (options.onError && options.onError(error)) {
                    hasNext = false;
                    return;
                }

                console.error(options.name + " 조회 오류:", error);
            })
            .finally(function () {

                loading = false;
            });
    };
}


/* 화면 맨 아래에 가까워지면 callback (세로 무한 스크롤) */
function onScrollToBottom(callback) {

    window.addEventListener("scroll", function () {

        if (window.innerHeight + window.scrollY >= document.body.offsetHeight - 100) {
            callback();
        }
    });
}


/* 가로 목록의 오른쪽 끝에 가까워지면 callback */
function onScrollToRightEnd(element, callback) {

    if (!element) {
        return;
    }

    element.addEventListener("scroll", function () {

        if (element.scrollLeft + element.clientWidth >= element.scrollWidth - 50) {
            callback();
        }
    });
}


/* "/resources/..." 같은 서버 경로에 contextPath를 붙임 */
function resolveUrl(url) {

    if (url && url.charAt(0) === "/" && url.charAt(1) !== "/") {
        return contextPath + url;
    }

    return url;
}


/* =========================================================
   프로필 사진이 없을 때 쓰는 이니셜 아바타
   이름으로 색을 정해서 같은 사람은 항상 같은 색이 나온다 (매번 랜덤이면 볼 때마다 바뀌어 이상하다)
   ========================================================= */

const AVATAR_COLORS = [
    "#d4af37", "#3b82f6", "#ef4444", "#10b981",
    "#8b5cf6", "#f59e0b", "#ec4899", "#14b8a6"
];

function initialsAvatarUrl(name) {

    const letter =
        (name || "").trim().charAt(0).toUpperCase() || "?";

    let hash = 0;

    for (let i = 0; i < letter.length + (name || "").length; i++) {
        hash = (hash * 31 + (name || "?").charCodeAt(i % (name || "?").length)) >>> 0;
    }

    const color =
        AVATAR_COLORS[hash % AVATAR_COLORS.length];

    const svg =
        '<svg xmlns="http://www.w3.org/2000/svg" width="100" height="100">' +
        '<rect width="100" height="100" fill="' + color + '"/>' +
        '<text x="50" y="53" text-anchor="middle" dominant-baseline="middle" ' +
        'font-family="sans-serif" font-size="46" font-weight="700" fill="#0b0b10">' +
        letter + '</text></svg>';

    return "data:image/svg+xml;charset=UTF-8," + encodeURIComponent(svg);
}


/* 프로필 이미지 src (사진 있으면 사진, 없으면 이니셜 아바타) */
function avatarUrl(photoUrl, name) {

    return photoUrl ? resolveUrl(photoUrl) : initialsAvatarUrl(name);
}






/* =========================================================
   스와이프 POST /api/swipes → { result, matched }
   result  : MATCHED / LIKED / PASSED / DUPLICATE, matched : 매칭 성사면 true
   message : 매칭 전 메시지 (플래티넘 슈퍼 좋아요만)
   ========================================================= */

function sendSwipe(targetId, action, message) {

    return sendJson("POST", "/api/swipes", {
        targetId: targetId,
        action: action,
        message: message || null
    });
}


/* 유료 기능 안내 (403) → 구독 화면 */
function confirmSubscription(message) {

    if (confirm(message + "\n구독 화면으로 갈까요?")) {
        location.href = contextPath + "/subscription";
    }
}


/* =========================================================
   시간 포맷 (서버의 Date는 밀리초 숫자로 옴)
   ========================================================= */

function formatTime(value) {

    const date =
        new Date(Number(value));

    if (isNaN(date.getTime())) {
        return "";
    }

    let hours =
        date.getHours();

    const minutes =
        String(date.getMinutes()).padStart(2, "0");

    const ampm =
        hours < 12 ? "오전" : "오후";

    hours = hours % 12;

    if (hours === 0) {
        hours = 12;
    }

    return ampm + " " + hours + ":" + minutes;
}


/* 날짜 Key (yyyy-MM-dd) */
function formatDateKey(value) {

    const date =
        new Date(Number(value));

    if (isNaN(date.getTime())) {
        return "";
    }

    return (
        date.getFullYear() +
        "-" +
        String(date.getMonth() + 1).padStart(2, "0") +
        "-" +
        String(date.getDate()).padStart(2, "0")
    );
}


/* 날짜 + 시각 (yyyy.MM.dd HH:mm, 관리자 화면 / 문의) */
function formatDateTime(value) {

    const date =
        new Date(Number(value));

    if (value === null || value === undefined || isNaN(date.getTime())) {
        return "";
    }

    function pad(n) {
        return String(n).padStart(2, "0");
    }

    return (
        date.getFullYear() + "." + pad(date.getMonth() + 1) + "." + pad(date.getDate()) +
        " " + pad(date.getHours()) + ":" + pad(date.getMinutes())
    );
}


/* 날짜 표시 (yyyy년 M월 d일) */
function formatDate(value) {

    const date =
        new Date(Number(value));

    if (isNaN(date.getTime())) {
        return "";
    }

    return (
        date.getFullYear() + "년 " +
        (date.getMonth() + 1) + "월 " +
        date.getDate() + "일"
    );
}


/* =========================================================
   헤더 표시 (Tinder 기준)
   GET /api/notifications/summary
     → { unreadChats, unseenMatches, newLikes, unreadNotifications, chatDot }

   - .chat-dot            : 채팅 아이콘 빨간 점 (숫자 없음)
                            안 읽은 대화 / 안 열어 본 새 매칭 / 새 좋아요 중 하나라도 있으면
   - .notification-badge  : 알림함 숫자 (운영 알림만)

   둘 다 없는 화면(채팅방 등)에서는 조회하지 않는다
   ========================================================= */

let summaryTimer = null;


/* 알림이 연달아 와도 한 번만 조회 */
function loadNotificationSummary() {

    if (!document.querySelector(".chat-dot, .notification-badge")) {
        return;
    }

    clearTimeout(summaryTimer);

    summaryTimer = setTimeout(function () {

        fetchJson("/api/notifications/summary")
            .then(applyNotificationSummary)
            .catch(function (error) {

                console.error("알림 표시 조회 오류:", error);
            });

    }, 200);
}


function applyNotificationSummary(summary) {

    document
        .querySelectorAll(".chat-dot")
        .forEach(function (dot) {

            dot.hidden = !summary.chatDot;
        });

    const count = summary.unreadNotifications;

    document
        .querySelectorAll(".notification-badge")
        .forEach(function (badge) {

            badge.textContent = count > 99 ? "99+" : count;
            badge.hidden = count <= 0;
        });
}


/* =========================================================
   페이지 이동
   ========================================================= */

/* 추천 회원(스와이프) 화면 (뒤로가기 버튼) */
function goUserList() {
    location.href = contextPath + "/users/list";
}


/* 뒤로가기 화살표 (data-back): 같은 사이트에서 온 경우 이전 화면으로, 아니면(주소 직접 입력 등) 디스커버리로 */
document.addEventListener("click", function (event) {

    const backButton = event.target.closest("[data-back]");

    if (!backButton) {
        return;
    }

    event.preventDefault();

    if (history.length > 1 && document.referrer.indexOf(location.origin) === 0) {
        history.back();
        return;
    }

    goUserList();
});


/* 채팅 목록 / 채팅방 주소 (/chats, /chats/{matchId}) */
function chatListUrl() {
    return contextPath + "/chats";
}

function chatRoomUrl(matchId) {
    return contextPath + "/chats/" + matchId;
}

/* 모임 단체 채팅방 */
function groupChatUrl(roomId) {
    return contextPath + "/group-chats/" + roomId;
}


/* 피드의 특정 글 (알림에서 들어갈 때, feed.js가 그 글을 열어 준다) */
function feedUrl(feedId) {
    return contextPath + "/feeds?feedId=" + feedId;
}


/* =========================================================
   결과 문구 (성공 auth-message / 실패 auth-error)
   <div id="..." hidden></div> 에 넣고 보여 준다
   ========================================================= */

function showResultMessage(id, message, success) {

    const box = document.getElementById(id);

    box.textContent = message;
    box.className = success ? "auth-message" : "auth-error";
    box.hidden = false;
}


/* =========================================================
   로그인한 나 (GET /api/auth/me → { userId, email, admin })
   한 화면에서 여러 번 불러도 요청은 한 번만 보낸다
   ========================================================= */

let mePromise = null;

function loadMe() {

    if (!mePromise) {
        mePromise = fetchJson("/api/auth/me");
    }
    return mePromise;
}


/* =========================================================
   네비게이션의 등급 표시 (class="tier-pill" id="tierPill" hidden)
   GET /api/subscriptions/me → { tier: BASIC/GOLD/PLATINUM, ... }
   ========================================================= */

const TIER_NAMES = {
    BASIC: "무료 회원",
    GOLD: "골드",
    PLATINUM: "플래티넘"
};

function loadTierPill() {

    const tierPill = document.getElementById("tierPill");

    if (!tierPill) {
        return;
    }

    fetchJson("/api/subscriptions/me")
        .then(function (subscription) {

            tierPill.textContent = "현재 등급: " + (TIER_NAMES[subscription.tier] || subscription.tier);
            tierPill.hidden = false;
        })
        .catch(function (error) {
            console.error("등급 조회 오류:", error);
        });
}


/* 관리자에게만 보이는 요소 (class="admin-only" hidden) */
function showAdminOnly() {

    loadMe()
        .then(function (me) {

            if (!me.admin) {
                return;
            }

            document.querySelectorAll(".admin-only").forEach(function (element) {
                element.hidden = false;
            });
        })
        .catch(function (error) {
            console.error("내 정보 오류:", error);
        });
}


/* =========================================================
   로그아웃 (헤더의 .logout-action → POST /api/auth/logout)
   ========================================================= */

document.addEventListener("click", function (event) {

    const link = event.target.closest(".logout-action");

    if (!link) {
        return;
    }

    event.preventDefault();

    sendJson("POST", "/api/auth/logout")
        .catch(function (error) {
            console.error("로그아웃 오류:", error);
        })
        .then(function () {
            location.href = contextPath + "/login";
        });
});


/* =========================================================
   공통 초기화
   ========================================================= */

document.addEventListener(
    "DOMContentLoaded",
    function () {

        const css =
            document.createElement("link");

        css.rel = "stylesheet";
        css.href = contextPath + "/resources/css/common.css";

        document.head.appendChild(css);

        // 로그인하지 않았으면 WebSocket 연결(401)을 시도하지 않고 로그인 화면으로
        if (!userId) {
            location.href = contextPath + "/login";
            return;
        }

        loadStompJs(connectWebSocket);
        loadNotificationSummary();

        if (document.querySelector(".admin-only")) {
            showAdminOnly();
        }

        loadTierPill();

        initProfileMenu();
    }
);


/* =========================================================
   상단 "프로필" 버튼 드롭다운 (내 정보 수정 / 환경설정 / 로그아웃)
   .app-profile-menu > .app-profile-btn + .app-profile-dropdown 구조가 있는
   화면이면 어디서든 동작한다 (없으면 그냥 아무 일도 안 함)
   ========================================================= */

function initProfileMenu() {

    const menu = document.querySelector(".app-profile-menu");
    const button = document.getElementById("profileMenuBtn");
    const dropdown = document.getElementById("profileMenuDropdown");

    if (!menu || !button || !dropdown) {
        return;
    }

    loadProfileBtnAvatar(button);

    button.addEventListener("click", function (event) {

        event.stopPropagation();
        dropdown.hidden = !dropdown.hidden;
    });

    document.addEventListener("click", function (event) {

        if (!dropdown.hidden && !menu.contains(event.target)) {
            dropdown.hidden = true;
        }
    });

    document.addEventListener("keydown", function (event) {

        if (event.key === "Escape") {
            dropdown.hidden = true;
        }
    });
}


/* 프로필 버튼 앞에 내 대표 사진을 작은 동그라미로 붙인다
   GET /api/users/me → { nickname, photoUrl, ... } (사진 없으면 이니셜 아바타) */
function loadProfileBtnAvatar(button) {

    const avatar = document.createElement("img");
    avatar.className = "app-profile-avatar";
    avatar.alt = "";
    avatar.src = initialsAvatarUrl("나");

    button.prepend(avatar);

    fetchJson("/api/users/me")
        .then(function (me) {
            avatar.src = avatarUrl(me.photoUrl, me.nickname);
        })
        .catch(function (error) {
            console.error("내 사진 조회 오류:", error);
        });
}


/* =========================================================
   공지사항 팝업 (알림함 / 알림 모달 / 토스트에서 NOTICE 알림을 눌렀을 때)
   GET /api/notices/{noticeId} → { title, content, createdAt }
   PUT /api/notifications/notices/{noticeId}/read (그 공지 알림 읽음)

   어느 화면에서나 열 수 있게 마크업은 처음 열 때 만들고,
   스타일(css/noticePopup.css)도 그때 한 번만 불러온다.
   ========================================================= */

function openNoticePopup(noticeId) {

    if (!noticeId) {
        return;
    }

    Promise.all([fetchJson("/api/notices/" + noticeId), loadNoticePopupCss()])
        .then(function (results) {

            showNoticePopup(results[0]);

            return sendJson("PUT", "/api/notifications/notices/" + noticeId + "/read")
                .then(loadNotificationSummary);
        })
        .catch(function (error) {

            // 관리자가 지운 공지 (서버가 "삭제되었거나 없는 공지사항입니다." 를 준다)
            alert(error.message);
        });
}


// 스타일을 다 받은 뒤에 띄운다 (처음 한 번만 불러오고, 실패해도 팝업은 띄운다)
let noticePopupCssPromise = null;

function loadNoticePopupCss() {

    if (!noticePopupCssPromise) {

        noticePopupCssPromise = new Promise(function (resolve) {

            const css = document.createElement("link");
            css.rel = "stylesheet";
            css.href = contextPath + "/resources/css/noticePopup.css";
            css.onload = resolve;
            css.onerror = resolve;
            document.head.appendChild(css);
        });
    }

    return noticePopupCssPromise;
}


function showNoticePopup(notice) {

    const popup = getNoticePopup();

    popup.querySelector(".notice-popup-title").textContent = notice.title;
    popup.querySelector(".notice-popup-date").textContent = formatDateTime(notice.createdAt);
    popup.querySelector(".notice-popup-body").textContent = notice.content;
    popup.querySelector(".notice-popup-body").scrollTop = 0;

    popup.hidden = false;
    popup.querySelector(".notice-popup-ok").focus();
}


function closeNoticePopup() {

    const popup = document.getElementById("noticePopup");

    if (popup) {
        popup.hidden = true;
    }
}


function getNoticePopup() {

    let popup = document.getElementById("noticePopup");

    if (popup) {
        return popup;
    }

    popup = document.createElement("div");
    popup.id = "noticePopup";
    popup.className = "notice-popup";
    popup.hidden = true;
    popup.setAttribute("role", "dialog");
    popup.setAttribute("aria-modal", "true");

    popup.innerHTML =
        '<div class="notice-popup-box">' +
        '  <div class="notice-popup-head">' +
        '    <div>' +
        '      <div class="notice-popup-tag">📢 공지사항</div>' +
        '      <h3 class="notice-popup-title"></h3>' +
        '      <div class="notice-popup-date"></div>' +
        '    </div>' +
        '    <button type="button" class="notice-popup-close" aria-label="닫기">×</button>' +
        '  </div>' +
        '  <div class="notice-popup-body"></div>' +
        '  <div class="notice-popup-foot">' +
        '    <button type="button" class="notice-popup-ok">확인</button>' +
        '  </div>' +
        '</div>';

    popup.querySelector(".notice-popup-close").addEventListener("click", closeNoticePopup);
    popup.querySelector(".notice-popup-ok").addEventListener("click", closeNoticePopup);

    // 바깥쪽을 누르거나 Esc
    popup.addEventListener("click", function (event) {

        if (event.target === popup) {
            closeNoticePopup();
        }
    });

    document.addEventListener("keydown", function (event) {

        if (event.key === "Escape") {
            closeNoticePopup();
        }
    });

    document.body.appendChild(popup);

    return popup;
}
