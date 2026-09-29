/* =========================================================
   Chat List WebSocket 초기화 (common.js가 연결 후 호출)
   ========================================================= */

function onChatListConnect() {

    subscribeChatList();
    subscribeReceivedLikes();
}


/* =========================================================
   채팅리스트 WebSocket (/user/queue/chat-list)
   ========================================================= */

function subscribeChatList() {

    stompClient.subscribe(

        "/user/queue/chat-list",

        function (message) {

            const data =
                JSON.parse(message.body);

            console.log("채팅리스트 이벤트:", data);

            // 새로운 매칭 / 메시지 중 맞는 곳으로 (renderChatItem)
            renderChatItem(data);

            // 매칭되면 받은 좋아요 목록에서 제거
            removeReceivedLike(data.userId);
        }
    );
}


/* =========================================================
   받은 좋아요 WebSocket (/user/queue/like)
   ========================================================= */

function subscribeReceivedLikes() {

    stompClient.subscribe(

        "/user/queue/like",

        function (message) {

            const user =
                JSON.parse(message.body);

            console.log("새로운 좋아요:", user);

            addReceivedLike(user, false);

            // 이 화면을 보고 있으니 새 좋아요 표시를 바로 지운다
            markLikesSeen();
        }
    );
}


/* =========================================================
   채팅 목록 (서버가 정한 개수씩, 아래로 스크롤하면 다음 페이지)
   GET /api/chats?page= → { items, page, size, totalCount, hasNext }
   ========================================================= */

const loadChatList = createPagedLoader({

    name: "채팅 목록",

    fetchPage: function (page) {
        return fetchJson("/api/chats?section=MESSAGES&page=" + page);
    },

    render: function (data) {

        const chatList =
            document.getElementById("chatList");

        data.items.forEach(function (match) {

            // WebSocket으로 먼저 들어온 항목은 이미 최신이므로 그대로 둠
            if (!findChatItem(match.matchId)) {
                chatList.appendChild(createChatItem(match));
            }
        });

        toggleChatListEmpty();
    }
});


/* =========================================================
   새로운 매칭 (메시지가 없는 매칭)
   메시지 목록과 같은 곳(#chatList)에 "새 매칭" 표시를 달고 섞여 나온다.
   처음 조회만 하고(옆으로 끝까지 미는 페이지네이션은 없앰), 그 이후는 STOMP로 들어온다.
   GET /api/chats?section=NEW&page=1 → { items, page, size, totalCount, hasNext }
   ========================================================= */

function loadNewMatches() {

    fetchJson("/api/chats?section=NEW&page=1")
        .then(function (data) {

            const chatList =
                document.getElementById("chatList");

            data.items.forEach(function (match) {

                if (!findChatItem(match.matchId)) {
                    chatList.appendChild(createChatItem(match));
                }
            });

            toggleChatListEmpty();
        })
        .catch(function (error) {

            console.error("새로운 매칭 조회 오류:", error);
        });
}


function toggleLikeListEmpty() {
    toggleEmptyMessage("likeList", ".like-item", "like-list-empty", "아직 좋아요가 없습니다.");
}


function toggleChatListEmpty() {
    toggleEmptyMessage("chatList", ".chat-item", "chat-list-empty", "아직 대화가 없습니다. 새로운 매칭에게 먼저 인사해 보세요.");
}


/* =========================================================
   받은 좋아요 (서버가 정한 개수씩, 옆으로 끝까지 밀면 다음 페이지)
   GET /api/users/likes?page= → { items, page, size, totalCount, hasNext }
   ========================================================= */

const loadReceivedLikes = createPagedLoader({

    name: "받은 좋아요",

    fetchPage: function (page) {
        return fetchJson("/api/users/likes?page=" + page);
    },

    render: function (data) {

        // 처음 조회는 서버 정렬 순서대로 뒤에 붙인다
        data.items.forEach(function (user) {
            addReceivedLike(user, true);
        });

        setLikeCount(data.totalCount);

        toggleLikeListEmpty();
    }
});


/* 받은 좋아요 개수 (Tinder의 "좋아요 N개") */
let likeCount = 0;

function setLikeCount(count) {

    likeCount = Math.max(0, count);

    const label = document.getElementById("likeCount");

    if (label) {
        label.textContent = likeCount > 0 ? likeCount : "";
    }
}


/* 받은 좋아요를 봤음 → 채팅 아이콘의 새 좋아요 표시 제거 */
function markLikesSeen() {

    sendJson("PUT", "/api/notifications/likes/read")
        .then(loadNotificationSummary)
        .catch(function (error) {

            console.error("좋아요 읽음 처리 오류:", error);
        });
}


/* 목록이 비었으면 안내 문구 표시, 항목이 생기면 제거 */
function toggleEmptyMessage(listId, itemSelector, emptyClass, emptyText) {

    const list =
        document.getElementById(listId);

    if (!list) {
        return;
    }

    const empty =
        list.querySelector("." + emptyClass);

    const hasItem =
        list.querySelector(itemSelector) !== null;

    if (hasItem && empty) {

        empty.remove();

    } else if (!hasItem && !empty) {

        const emptyDiv =
            document.createElement("div");

        emptyDiv.classList.add(emptyClass);
        emptyDiv.textContent = emptyText;

        list.appendChild(emptyDiv);
    }
}


/* =========================================================
   채팅리스트 갱신
   ========================================================= */

function findChatItem(matchId) {

    return document.querySelector(
        '.chat-item[data-match-id="' + matchId + '"]'
    );
}


/*
   실시간 목록 항목 (MatchChatResponse) 을 메시지 목록(#chatList) 맨 위에 놓는다
   - 메시지가 없는 새 매칭     : "새 매칭" 표시를 달고 들어간다 (상대가 취소했으면 Tinder처럼 사라짐)
   - 첫 메시지가 오가면        : 같은 항목이 갱신되며 "새 매칭" 표시가 빠진다
*/
function renderChatItem(data) {

    const chatList =
        document.getElementById("chatList");

    if (!chatList) {
        return;
    }

    if (data.newMatch && data.readOnly) {

        const existing = findChatItem(data.matchId);

        if (existing) {
            existing.remove();
            toggleChatListEmpty();
        }

        return;
    }

    let chatItem =
        findChatItem(data.matchId);

    if (chatItem) {
        updateChatItem(chatItem, data);
    } else {
        chatItem = createChatItem(data);
    }

    // 최근 소식(새 매칭 / 새 메시지)이 있는 대화를 맨 위로 이동
    chatList.prepend(chatItem);

    toggleChatListEmpty();
}


function updateChatItem(chatItem, data) {

    chatItem.querySelector(".last-message").textContent =
        getLastMessagePreview(data);

    const lastMessageTime =
        chatItem.querySelector(".last-message-time");

    if (lastMessageTime && data.lastMessageAt) {
        lastMessageTime.textContent = formatTime(data.lastMessageAt);
    }

    updateChatStatus(chatItem, data);

    updateReadOnlyBadge(chatItem, data.readOnly);
    updateNewMatchBadge(chatItem, data.newMatch);

    const presenceDot =
        chatItem.querySelector(".presence-dot");

    if (presenceDot) {
        presenceDot.hidden = !(data.online && !data.readOnly);
    }
}


/* 마지막 메시지 미리보기 (사진/동영상은 서버가 "사진"/"동영상"으로 저장해 둠) */
function getLastMessagePreview(data) {

    if (data.lastMessage) {
        return data.lastMessage;
    }

    return data.newMatch ? "매칭되었어요! 먼저 인사해 보세요." : "대화를 시작해보세요.";
}


/* =========================================================
   대화 상태 표시 (Tinder 기준, 숫자는 보여 주지 않는다)
   - 안 읽은 메시지 : 빨간 점 + 굵은 글씨
   ========================================================= */

function updateChatStatus(chatItem, data) {

    const unread =
        Number(data.unreadCount) > 0;

    chatItem.classList.toggle("unread", unread);

    let dot =
        chatItem.querySelector(".unread-dot");

    if (unread && !dot) {

        dot = document.createElement("span");
        dot.classList.add("unread-dot");

        chatItem.querySelector(".chat-bottom").appendChild(dot);

    } else if (!unread && dot) {

        dot.remove();
    }
}


/* =========================================================
   새 채팅 아이템 생성 (MatchChatResponse)
   ========================================================= */

function createChatItem(data) {

    const chatItem =
        document.createElement("div");

    chatItem.classList.add("chat-item");

    chatItem.dataset.matchId =
        data.matchId;


    /* -------------------------------------------------
       프로필
       ------------------------------------------------- */

    const chatProfile =
        document.createElement("div");

    chatProfile.classList.add("chat-profile");

    const image =
        document.createElement("img");

    image.src = avatarUrl(data.photoUrl, data.nickname);
    image.alt = "프로필";
    image.classList.add("chat-profile-image");

    chatProfile.appendChild(image);

    // 상대가 접속 중이면 사진 오른쪽 아래 초록 점 (끝난 대화는 표시하지 않음)
    chatProfile.appendChild(createPresenceDot(data.userId, data.online && !data.readOnly));


    /* -------------------------------------------------
       정보
       ------------------------------------------------- */

    const chatInfo =
        document.createElement("div");

    chatInfo.classList.add("chat-info");


    /* 상단 */

    const chatTop =
        document.createElement("div");

    chatTop.classList.add("chat-top");

    const nickname =
        document.createElement("span");

    nickname.classList.add("chat-nickname");
    nickname.textContent = data.nickname || "";

    const time =
        document.createElement("span");

    time.classList.add("last-message-time");

    if (data.lastMessageAt) {
        time.textContent = formatTime(data.lastMessageAt);
    }

    chatTop.appendChild(nickname);
    chatTop.appendChild(time);


    /* 하단 */

    const chatBottom =
        document.createElement("div");

    chatBottom.classList.add("chat-bottom");

    const lastMessage =
        document.createElement("span");

    lastMessage.classList.add("last-message");
    lastMessage.textContent = getLastMessagePreview(data);

    // 상대가 입력 중이면 미리보기 대신 보인다 (.chat-item.typing)
    const typingText =
        document.createElement("span");

    typingText.classList.add("typing-text");
    typingText.textContent = "입력 중…";

    chatBottom.appendChild(lastMessage);
    chatBottom.appendChild(typingText);


    chatInfo.appendChild(chatTop);
    chatInfo.appendChild(chatBottom);

    chatItem.appendChild(chatProfile);
    chatItem.appendChild(chatInfo);

    updateChatStatus(chatItem, data);

    updateReadOnlyBadge(chatItem, data.readOnly);
    updateNewMatchBadge(chatItem, data.newMatch);

    chatItem.classList.toggle("typing", isTyping(data.matchId));

    return chatItem;
}


/* 상대가 입력 중인 대화는 미리보기 자리에 "입력 중…" (common.js setTyping) */
document.addEventListener("mingle:typing", function (event) {

    const chatItem =
        findChatItem(event.detail.matchId);

    if (chatItem) {
        chatItem.classList.toggle("typing", event.detail.typing);
    }
});


/* =========================================================
   모임 단체 채팅 (GET /api/group-chats, 누르면 /group-chats/{roomId})
   1:1 채팅 목록과 같은 모양, 사진 자리에는 모임 아이콘
   ========================================================= */

function loadGroupChats() {

    fetchJson("/api/group-chats")
        .then(function (rooms) {

            const list = document.getElementById("groupChatList");
            list.textContent = "";

            rooms.forEach(function (room) {
                list.appendChild(createGroupChatItem(room));
            });

            document.getElementById("groupChatSection").hidden = rooms.length === 0;
        })
        .catch(function (error) {

            console.error("모임 채팅 목록 오류:", error);
        });
}


function createGroupChatItem(room) {

    const item = document.createElement("a");
    item.classList.add("chat-item", "group-chat-item");
    item.classList.toggle("new", !room.opened);
    item.href = groupChatUrl(room.id);

    const profile = document.createElement("div");
    profile.classList.add("chat-profile", "group-chat-icon");
    profile.textContent = "👥";

    const info = document.createElement("div");
    info.classList.add("chat-info");

    const top = document.createElement("div");
    top.classList.add("chat-top");

    const title = document.createElement("span");
    title.classList.add("chat-nickname");
    title.textContent = room.title + " (" + room.memberCount + "명)";

    const time = document.createElement("span");
    time.classList.add("last-message-time");
    time.textContent = room.lastMessageAt ? formatTime(room.lastMessageAt) : "";

    top.appendChild(title);
    top.appendChild(time);

    const bottom = document.createElement("div");
    bottom.classList.add("chat-bottom");

    const lastMessage = document.createElement("span");
    lastMessage.classList.add("last-message");
    lastMessage.textContent = room.lastMessage || "모임 채팅방이 열렸어요. 먼저 인사해 보세요!";

    bottom.appendChild(lastMessage);

    info.appendChild(top);
    info.appendChild(bottom);

    item.appendChild(profile);
    item.appendChild(info);

    return item;
}


/* =========================================================
   상대가 매칭을 취소한 대화 (대화 내용만 볼 수 있음)
   ========================================================= */

function updateReadOnlyBadge(chatItem, readOnly) {

    chatItem.classList.toggle("read-only", !!readOnly);

    let badge =
        chatItem.querySelector(".read-only-badge");

    if (readOnly && !badge) {

        badge = document.createElement("span");
        badge.classList.add("read-only-badge");
        badge.textContent = "대화 종료";

        chatItem.querySelector(".chat-nickname").after(badge);

    } else if (!readOnly && badge) {

        badge.remove();
    }
}


/* =========================================================
   메시지가 아직 없는 새 매칭 (첫 메시지가 오가면 사라진다)
   ========================================================= */

function updateNewMatchBadge(chatItem, newMatch) {

    let badge =
        chatItem.querySelector(".new-match-badge");

    if (newMatch && !badge) {

        badge = document.createElement("span");
        badge.classList.add("new-match-badge");
        badge.textContent = "새 매칭";

        chatItem.querySelector(".chat-nickname").after(badge);

    } else if (!newMatch && badge) {

        badge.remove();
    }
}


/* =========================================================
   받은 좋아요 추가 (UserResponse)
   atEnd: 처음 목록 조회는 순서대로 뒤에, 실시간 좋아요는 맨 앞에
   ========================================================= */

function addReceivedLike(user, atEnd) {

    const likeList =
        document.getElementById("likeList");

    if (!likeList || !user || !user.userId) {
        return;
    }

    // 이미 있으면 추가하지 않음
    if (likeList.querySelector('.like-item[data-user-id="' + user.userId + '"]')) {
        return;
    }

    const likeItem =
        document.createElement("div");

    likeItem.classList.add("like-item");
    likeItem.dataset.userId = user.userId;

    // 무료 회원에게는 서버가 닉네임을 가려서 보낸다 (사진은 흐리게)
    if (user.locked) {
        likeItem.classList.add("locked");
    }

    if (user.superLike) {
        likeItem.classList.add("super-liked-me");
    }


    /* 프로필 */

    const profile =
        document.createElement("div");

    profile.classList.add("like-profile");

    const image =
        document.createElement("img");

    image.src = avatarUrl(user.photoUrl, user.nickname);
    image.alt = "프로필";
    image.classList.add("like-image");

    profile.appendChild(image);


    /* 이름 */

    const name =
        document.createElement("div");

    name.classList.add("like-name");
    name.textContent = user.nickname || "";

    if (user.superLike) {

        const badge =
            document.createElement("span");

        badge.classList.add("super-like-badge");
        badge.textContent = "★ ";

        name.prepend(badge);
    }


    /* 좋아요 버튼 */

    const likeButton =
        document.createElement("button");

    likeButton.type = "button";
    likeButton.classList.add("like-back-btn");
    likeButton.dataset.userId = user.userId;
    likeButton.textContent = "♡";


    likeItem.appendChild(profile);
    likeItem.appendChild(name);

    // 플래티넘 회원이 슈퍼 좋아요와 함께 보낸 메시지
    if (user.likeMessage) {

        const likeMessage =
            document.createElement("div");

        likeMessage.classList.add("like-message");
        likeMessage.textContent = user.likeMessage;
        likeMessage.title = user.likeMessage;

        likeItem.appendChild(likeMessage);
    }

    if (user.locked) {

        // 무료 회원은 목록에서 좋아요를 보낼 수 없다 (추천 카드에서 만나면 그때 보낼 수 있음)
        likeItem.addEventListener("click", function () {

            if (confirm("누가 보냈는지 보려면 골드 이상 구독이 필요해요. 구독 화면으로 갈까요?")) {
                location.href = contextPath + "/subscription";
            }
        });

    } else {
        likeItem.appendChild(likeButton);

        // 사진 / 이름을 누르면 상세 프로필 (userDetail.js, ♡ 버튼은 아래 document 클릭에서 처리)
        likeItem.addEventListener("click", function (event) {

            if (event.target.closest(".like-back-btn")) {
                return;
            }

            openUserDetail(user.userId);
        });
    }

    if (!atEnd) {
        setLikeCount(likeCount + 1);
    }

    if (atEnd) {

        // 처음 조회: 서버가 슈퍼 좋아요 → 최신순으로 정렬해서 줌
        likeList.appendChild(likeItem);

    } else if (user.superLike) {

        // 실시간 슈퍼 좋아요는 맨 앞
        likeList.prepend(likeItem);

    } else {

        // 실시간 일반 좋아요는 슈퍼 좋아요들 바로 뒤
        const superLikes =
            likeList.querySelectorAll(".like-item.super-liked-me");

        const lastSuperLike =
            superLikes[superLikes.length - 1];

        if (lastSuperLike) {
            lastSuperLike.after(likeItem);
        } else {
            likeList.prepend(likeItem);
        }
    }

    toggleLikeListEmpty();
}


/* 좋아요 받은 사람 제거 */
function removeReceivedLike(targetUserId) {

    const likeItem =
        document.querySelector('.like-item[data-user-id="' + targetUserId + '"]');

    if (likeItem) {

        likeItem.remove();

        setLikeCount(likeCount - 1);

        toggleLikeListEmpty();
    }
}


/* =========================================================
   전체 클릭 이벤트
   ========================================================= */

document.addEventListener(
    "click",
    function (event) {

        /* -------------------------------------------------
           좋아요 버튼 → 서로 좋아요라 매칭됨
           (매칭되면 서버가 /user/queue/chat-list로 채팅방을 보내 줌)
           ------------------------------------------------- */

        const likeButton =
            event.target.closest(".like-back-btn");

        if (likeButton) {

            const targetId =
                likeButton.dataset.userId;

            likeButton.disabled = true;

            sendSwipe(targetId, "LIKE")
                .then(function (result) {

                    if (result.matched) {
                        removeReceivedLike(targetId);
                    }
                })
                .catch(function (error) {

                    console.error(error);

                    likeButton.disabled = false;

                    // 429면 서버가 "오늘 좋아요를 모두 사용했어요" 같은 이유를 준다
                    alert(error.message || "좋아요 처리 중 오류가 발생했습니다.");
                });

            return;
        }


        /* -------------------------------------------------
           채팅 아이템 클릭 → 채팅방 (새 매칭도 같은 목록에 있다)
           (채팅방이 읽음 처리하면서 빨간 점이 사라진다)
           ------------------------------------------------- */

        const chatItem =
            event.target.closest(".chat-item");

        if (chatItem && chatItem.dataset.matchId) {

            location.href = chatRoomUrl(chatItem.dataset.matchId);
        }
    }
);


document.addEventListener("DOMContentLoaded", function () {

    // 로그인하지 않았으면 common.js가 로그인 화면으로 보냄
    if (!userId) {
        return;
    }

    loadReceivedLikes();
    onScrollToRightEnd(document.getElementById("likeList"), loadReceivedLikes);

    loadChatList();
    onScrollToBottom(loadChatList);

    loadNewMatches();

    loadGroupChats();

    // 받은 좋아요를 봤으므로 채팅 아이콘의 새 좋아요 표시를 지운다
    markLikesSeen();
});
