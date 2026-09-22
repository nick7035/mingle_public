/* =========================================================
   추천 회원 카드 (한 장씩 보여줌, .user-card.active만 보임)
   ========================================================= */

let userCards = [];

let currentCardIndex = 0;

// 남은 좋아요 수 (최근 12시간 기준, null이면 아직 조회 전, -1이면 무제한)
let remainingLikes = null;

// 남은 슈퍼 좋아요 수 (최근 7일 기준, null이면 아직 조회 전)
let remainingSuperLikes = null;

// 서버의 SubscriptionTier.UNLIMITED와 같은 값
const UNLIMITED_COUNT = -1;


/* 추천 회원 조회 GET /api/users */
function loadRecommendedUsers() {

    fetchRecommendedUsers()
        .then(function () {

            currentCardIndex = 0;
            showCurrentCard();
            updateLikeButtons();
            updateSuperLikeButtons();
            updateRewindButtons();
        })
        .catch(function (error) {

            console.error("유저 목록 조회 오류:", error);
            alert("추천 회원을 불러오지 못했습니다.");
        });
}


// 다음 회원을 받아오는 중인지 (남은 카드가 적어지면 미리 이어서 받는다)
let loadingMoreUsers = false;

// 남은 카드가 이 장수 이하가 되면 다음 회원들을 받아온다
const LOAD_MORE_THRESHOLD = 3;


/* 서버가 준 회원 중 아직 없는 카드만 뒤에 붙인다 (이미 스와이프한 회원은 서버가 빼고 준다) */
function fetchRecommendedUsers() {

    return fetchJson("/api/users")
        .then(function (users) {

            const container =
                document.getElementById("userCardList");

            const emptyMessage =
                container.querySelector(".user-card-empty");

            users.forEach(function (user) {

                const exists = userCards.some(function (card) {
                    return Number(card.dataset.userId) === Number(user.userId);
                });

                if (!exists) {
                    container.insertBefore(createUserCard(user), emptyMessage);
                }
            });

            userCards =
                Array.prototype.slice.call(container.querySelectorAll(".user-card"));
        });
}


function loadMoreUsersIfNeeded() {

    if (loadingMoreUsers || userCards.length - currentCardIndex > LOAD_MORE_THRESHOLD) {
        return;
    }

    loadingMoreUsers = true;

    fetchRecommendedUsers()
        .then(function () {

            showCurrentCard();
            updateLikeButtons();
            updateSuperLikeButtons();
            updateRewindButtons();
        })
        .catch(function (error) {

            console.error("추천 회원 추가 조회 오류:", error);
        })
        .finally(function () {

            loadingMoreUsers = false;
        });
}


/* 카드 생성 (UserResponse) */
function createUserCard(user) {

    const card =
        document.createElement("div");

    card.classList.add("user-card");
    card.dataset.userId = user.userId;

    // 나에게 슈퍼 좋아요를 보낸 회원 (서버가 맨 앞으로 정렬해 줌)
    if (user.superLike) {
        card.classList.add("super-liked-me");
    }


    /* 프로필 사진 (이름 / 직업 / 태그는 아래쪽 그라데이션 위에 올린다) */

    const photo =
        document.createElement("div");

    photo.classList.add("user-card-photo");

    const image =
        document.createElement("img");

    image.src = avatarUrl(user.photoUrl, user.nickname);

    image.alt = user.nickname || "프로필";

    photo.appendChild(image);

    if (user.superLike) {

        const banner =
            document.createElement("div");

        banner.classList.add("super-like-banner");
        banner.textContent = "★ 회원님에게 슈퍼 좋아요를 보냈어요";

        photo.appendChild(banner);
    }

    // 플래티넘 회원이 슈퍼 좋아요와 함께 보낸 메시지
    if (user.likeMessage) {

        const likeMessage =
            document.createElement("div");

        likeMessage.classList.add("like-message-bubble");
        likeMessage.textContent = "💬 " + user.likeMessage;

        photo.appendChild(likeMessage);
    }


    /* 유저 정보 (이름, 나이 / 직업 · 지역 / 관심사 태그) */

    const info =
        document.createElement("div");

    info.classList.add("user-info");

    const nickname =
        document.createElement("h2");

    nickname.textContent =
        [user.nickname, user.age ? user.age + "세" : null]
            .filter(Boolean)
            .join(", ");

    const basicInfo =
        document.createElement("div");

    basicInfo.classList.add("user-basic-info");
    basicInfo.textContent =
        [user.job, user.region]
            .filter(Boolean)
            .join(" · ");

    info.appendChild(nickname);
    info.appendChild(basicInfo);

    const tags = splitInterests(user.interests);

    if (tags.length > 0) {

        const tagList =
            document.createElement("div");

        tagList.classList.add("user-tags");

        tags.forEach(function (tag) {

            const tagEl =
                document.createElement("span");

            tagEl.classList.add("user-tag");
            tagEl.textContent = "#" + tag;

            tagList.appendChild(tagEl);
        });

        info.appendChild(tagList);
    }

    const hint =
        document.createElement("p");

    hint.classList.add("user-card-hint");
    hint.textContent = "👆 카드를 클릭하여 상세 프로필 보기";

    info.appendChild(hint);

    photo.appendChild(info);


    /* 버튼 (swipe.js가 처리) */

    const actions =
        document.createElement("div");

    actions.classList.add("user-actions");

    actions.appendChild(createActionButton("swipe-rewind-btn", "↺", user.userId));
    actions.appendChild(createActionButton("swipe-pass-btn", "✕", user.userId, "스킵"));
    actions.appendChild(createActionButton("swipe-super-like-btn", "★", user.userId));
    actions.appendChild(createActionButton("swipe-like-btn", "♥", user.userId, "좋아요"));


    card.appendChild(photo);
    card.appendChild(actions);

    return card;
}


/* "개발, 고양이" / "개발/고양이" 등을 ["개발", "고양이"]로 (최대 4개) */
function splitInterests(interests) {

    if (!interests) {
        return [];
    }

    return interests
        .split(/[,、/]+/)
        .map(function (tag) { return tag.trim(); })
        .filter(Boolean)
        .slice(0, 4);
}


function createActionButton(className, iconText, targetUserId, labelText) {

    const button =
        document.createElement("button");

    button.type = "button";
    button.classList.add(className);
    button.dataset.userId = targetUserId;

    const icon =
        document.createElement("span");

    icon.textContent = iconText;

    button.appendChild(icon);

    if (labelText) {

        const label =
            document.createElement("span");

        label.classList.add("button-label");
        label.textContent = labelText;

        button.appendChild(label);
    }

    return button;
}


/* 현재 카드는 가운데, 바로 전/다음 카드는 옆에서 블러로, 나머지는 숨긴다 */
function showCurrentCard() {

    userCards.forEach(function (card, index) {

        const offset = index - currentCardIndex;

        card.classList.remove("active", "pos-current", "pos-prev", "pos-next", "pos-far");

        if (offset === 0) {
            card.classList.add("active", "pos-current");
        } else if (offset === -1) {
            card.classList.add("pos-prev");
        } else if (offset === 1) {
            card.classList.add("pos-next");
        } else {
            card.classList.add("pos-far");
        }
    });

    document.querySelector(".user-card-empty").style.display =
        currentCardIndex >= userCards.length ? "block" : "none";
}


/* 스와이프 후 다음 카드 (swipe.js에서 호출) */
function showNextCard() {

    currentCardIndex++;
    showCurrentCard();
    loadMoreUsersIfNeeded();
}


/* =========================================================
   내 등급 혜택 + 남은 좋아요 / 슈퍼 좋아요 (버튼 오른쪽 위 숫자)
   GET /api/swipes/limits
     → { tier, tierName,
         like: { unlimited, limit, remaining, refillAt },
         superLike: { ... },
         canRewind, canMessageBeforeMatch, likeMessageMaxLength }

   좋아요는 12시간, 슈퍼 좋아요는 7일 단위로 센다 (쓴 지 기간이 지나면 1개씩 돌아온다)
   ========================================================= */

// null이면 아직 조회 전
let swipeLimits = null;


function loadSwipeLimits() {

    fetchJson("/api/swipes/limits")
        .then(function (data) {

            swipeLimits = data;

            remainingLikes = data.like.unlimited ? UNLIMITED_COUNT : data.like.remaining;
            remainingSuperLikes = data.superLike.remaining;

            updateLikeButtons();
            updateSuperLikeButtons();
            updateRewindButtons();

            const tierPill =
                document.getElementById("tierPill");

            if (tierPill && data.tierName) {
                tierPill.textContent = "현재 등급: " + data.tierName;
                tierPill.hidden = false;
            }
        })
        .catch(function (error) {

            console.error("등급 혜택 조회 오류:", error);
        });
}


function setRemainingLikes(count) {

    remainingLikes = count;
    updateLikeButtons();
}


/* 좋아요를 보낸 뒤 1 감소 / 되돌리면 1 증가 (swipe.js에서 호출) */
function decreaseRemainingLikes() {

    // 아직 조회 전(null)이거나 무제한 등급(-1)이면 바꾸지 않는다
    if (remainingLikes !== null && remainingLikes > 0) {
        setRemainingLikes(remainingLikes - 1);
    }
}

function increaseRemainingLikes() {

    if (remainingLikes !== null && remainingLikes !== UNLIMITED_COUNT) {
        setRemainingLikes(remainingLikes + 1);
    }
}


function updateLikeButtons() {

    if (remainingLikes === null) {
        return;
    }

    // 골드 이상은 제한이 없어서 숫자를 붙이지 않는다
    const unlimited = remainingLikes === UNLIMITED_COUNT;

    document
        .querySelectorAll(".swipe-like-btn")
        .forEach(function (button) {

            if (unlimited) {
                delete button.dataset.remaining;
                button.classList.remove("empty");
                button.title = "좋아요";
                return;
            }

            button.dataset.remaining = remainingLikes;
            button.classList.toggle("empty", remainingLikes === 0);
            button.title = "좋아요 (12시간 동안 " + remainingLikes + "개 남음)";
        });
}


function setRemainingSuperLikes(count) {

    remainingSuperLikes = count;
    updateSuperLikeButtons();
}


function decreaseRemainingSuperLikes() {

    if (remainingSuperLikes !== null && remainingSuperLikes > 0) {
        setRemainingSuperLikes(remainingSuperLikes - 1);
    }
}

function increaseRemainingSuperLikes() {

    if (remainingSuperLikes !== null) {
        setRemainingSuperLikes(remainingSuperLikes + 1);
    }
}


function updateSuperLikeButtons() {

    if (remainingSuperLikes === null) {
        return;
    }

    document
        .querySelectorAll(".swipe-super-like-btn")
        .forEach(function (button) {

            button.dataset.remaining = remainingSuperLikes;
            button.classList.toggle("empty", remainingSuperLikes === 0);
            button.title = "슈퍼 좋아요 (이번 주 " + remainingSuperLikes + "개 남음)";
        });
}


/* =========================================================
   되돌리기 (골드 이상, 방금 넘긴 카드만)
   swipe.js가 마지막으로 넘긴 카드를 기억해 두고, 되돌리면 그 카드를 다시 보여 준다
   ========================================================= */

// { card, targetId, action } (없으면 null)
let lastSwipe = null;


function rememberLastSwipe(card, targetId, action) {

    lastSwipe = { card: card, targetId: targetId, action: action };
    updateRewindButtons();
}


function forgetLastSwipe() {

    lastSwipe = null;
    updateRewindButtons();
}


/* 넘긴 카드를 다시 현재 카드로 */
function showSwipedCardAgain(card) {

    card.classList.remove("swiped-pass", "swiped-like", "swiped-super-like");

    const index = userCards.indexOf(card);

    if (index >= 0) {
        currentCardIndex = index;
        showCurrentCard();
    }
}


function updateRewindButtons() {

    const locked = swipeLimits !== null && !swipeLimits.canRewind;

    document
        .querySelectorAll(".swipe-rewind-btn")
        .forEach(function (button) {

            button.classList.toggle("locked", locked);
            button.classList.toggle("empty", !locked && lastSwipe === null);
            button.title = locked ? "되돌리기 (골드 이상)" : "되돌리기";
        });
}


/* =========================================================
   부스트 (골드 이상, 30일에 1회, 30분 동안 다른 사람 추천 앞쪽에)
   GET  /api/boosts/me → { available, active, endsAt, limit, remaining, refillAt, durationMinutes }
   POST /api/boosts    → 시작한 뒤의 상태
   ========================================================= */

let boostStatus = null;

let boostTimer = null;


function loadBoostStatus() {

    fetchJson("/api/boosts/me")
        .then(renderBoostStatus)
        .catch(function (error) {

            console.error("부스트 조회 오류:", error);
        });
}


function renderBoostStatus(status) {

    boostStatus = status;

    clearInterval(boostTimer);

    const button = document.getElementById("boostBtn");
    const label = document.getElementById("boostStatus");

    if (!button || !label) {
        return;
    }

    button.classList.toggle("locked", !status.available);
    button.classList.toggle("active", status.active);

    if (!status.available) {
        label.textContent = "골드 이상 · 30분 동안 먼저 보여요";
        return;
    }

    if (status.active) {

        const tick = function () {

            const left = Number(status.endsAt) - Date.now();

            if (left <= 0) {
                clearInterval(boostTimer);
                loadBoostStatus();
                return;
            }

            const minutes = Math.floor(left / 60000);
            const seconds = String(Math.floor(left / 1000) % 60).padStart(2, "0");

            label.textContent = "부스트 중 · " + minutes + ":" + seconds + " 남음";
        };

        tick();
        boostTimer = setInterval(tick, 1000);
        return;
    }

    label.textContent = status.remaining > 0
        ? status.durationMinutes + "분 동안 먼저 보여요 (" + status.remaining + "회 남음)"
        : formatDate(status.refillAt) + " " + formatTime(status.refillAt) + "에 다시 쓸 수 있어요";
}


function startBoost() {

    if (!boostStatus) {
        return;
    }

    if (!boostStatus.available) {
        confirmSubscription("부스트는 골드 이상 회원만 이용할 수 있어요.");
        return;
    }

    if (boostStatus.active) {
        return;
    }

    if (boostStatus.remaining === 0) {
        alert("이번 달 부스트를 모두 사용했어요.");
        return;
    }

    if (!confirm(boostStatus.durationMinutes + "분 동안 다른 회원의 추천에 먼저 보여요. 부스트를 쓸까요?")) {
        return;
    }

    sendJson("POST", "/api/boosts")
        .then(renderBoostStatus)
        .catch(function (error) {

            if (error.status === 403) {
                confirmSubscription(error.message);
                return;
            }

            alert(error.message);
            loadBoostStatus();
        });
}


/* =========================================================
   유저 상세 모달
   ========================================================= */

function loadUserDetail(targetUserId) {

    fetchJson("/api/users/" + targetUserId)
        .then(function (user) {

            showUserDetail(user);
        })
        .catch(function (error) {

            console.error(error);
            alert("유저 정보를 불러오는 중 오류가 발생했습니다.");
        });
}


function showUserDetail(user) {

    document.getElementById("userDetailNickname").textContent =
        user.nickname || "";

    document.getElementById("userDetailBasicInfo").textContent =
        [
            user.age ? user.age + "세" : null,
            user.gender,
            user.height ? user.height + "cm" : null
        ]
        .filter(Boolean)
        .join(" · ");

    document.getElementById("userDetailJob").textContent =
        user.job || "";

    document.getElementById("userDetailRegion").textContent =
        user.region || "";

    document.getElementById("userDetailIntroduction").textContent =
        user.introduction || "";

    document.getElementById("userDetailInterests").textContent =
        user.interests || "";

    document.getElementById("userDetailPhoto").src =
        avatarUrl(user.photoUrl, user.nickname);

    document.getElementById("userDetailModal").classList.add("show");
}


/* =========================================================
   사이드바 - 최근 채팅 및 매칭내역
   GET /api/chats?section=MESSAGES&page=1 (PageResponse<MatchChatResponse>)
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

    // 그냥 클릭하면 페이지 이동 없이 옆에 채팅 패널을 연다
    // (Ctrl/명령키/휠클릭은 새 탭으로 열도록 그대로 둔다)
    item.addEventListener("click", function (event) {

        if (event.ctrlKey || event.metaKey || event.shiftKey || event.button === 1) {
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
   사이드바 열기/닫기 (좁은 화면에서 MENU를 누르면 열림)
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
   페이지 시작
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    // 로그인하지 않았으면 common.js가 로그인 화면으로 보냄
    if (!userId) {
        return;
    }

    const modal =
        document.getElementById("userDetailModal");

    // 카드 클릭 → 상세 (좋아요 / 슈퍼 좋아요 / 패스 버튼 영역은 제외)
    document.getElementById("userCardList")
        .addEventListener("click", function (event) {

            if (event.target.closest(".user-actions")) {
                return;
            }

            const card =
                event.target.closest(".user-card");

            if (card) {
                loadUserDetail(card.dataset.userId);
            }
        });

    // 닫기 버튼
    document.getElementById("userDetailCloseBtn")
        .addEventListener("click", function () {
            modal.classList.remove("show");
        });

    // 모달 바깥쪽 클릭하면 닫기
    modal.addEventListener("click", function (event) {

        if (event.target === modal) {
            modal.classList.remove("show");
        }
    });

    loadRecommendedUsers();
    loadSwipeLimits();
    loadBoostStatus();
    loadRecentChats();
    initSidebarToggle();

    document.getElementById("boostBtn")
        .addEventListener("click", startBoost);
});
