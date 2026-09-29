/* =========================================================
   오늘의 추천 (디스커버리 위쪽 가로 줄)

   GET /api/users/top-picks → { tier, locked, refreshAt, picks: [{ rank, user, reason, myAction }] }
     무료     : 1명, 흐린 카드 (누르면 구독 안내)
     골드     : 1명 + 옆 2칸은 플래티넘 안내
     플래티넘 : 3명
   ♡ → POST /api/swipes (LIKE), 카드 → 상세 프로필 (userDetail.js)
   좋아요를 보낸 회원은 아래 스와이프 카드 목록(userList.js)에서도 뺀다.

   필요한 것: common.js, userDetail.js, userList.js(userCards / currentCardIndex / showCurrentCard)
   ========================================================= */

const TOP_PICKS_API = "/api/users/top-picks";

/* 접어 두었는지 (이 브라우저에만 기억) */
const TOP_PICKS_FOLDED_KEY = "mingle.topPicksFolded";

/* 골드 화면에서 옆에 보여 줄 플래티넘 안내 칸 수 (플래티넘 3명 - 골드 1명) */
const TOP_PICKS_PLATINUM_EXTRA = 2;

let topPicksRefreshAt = null;

let topPicksTimer = null;


function loadTopPicks() {

    fetchJson(TOP_PICKS_API)
        .then(renderTopPicks)
        .catch(function (error) {

            console.error("오늘의 추천 조회 오류:", error);
        });
}


function renderTopPicks(data) {

    const section = document.getElementById("topPicks");
    const row = document.getElementById("topPicksRow");

    row.innerHTML = "";

    // 추천할 회원이 없으면 줄 자체를 숨긴다
    if (!data.picks || data.picks.length === 0) {
        section.hidden = true;
        return;
    }

    data.picks.forEach(function (pick) {
        row.appendChild(createTopPickCard(pick, data.locked));
    });

    if (data.tier === "GOLD") {
        for (let i = 0; i < TOP_PICKS_PLATINUM_EXTRA; i++) {
            row.appendChild(createPlatinumSlot(i === 0));
        }
    }

    row.classList.toggle("single", row.childElementCount === 1);

    document.getElementById("topPicksUnlock").hidden = !data.locked;

    section.hidden = false;

    topPicksRefreshAt = Number(data.refreshAt);
    startTopPicksCountdown();
}


/* 카드 한 장 (TopPickResponse) */
function createTopPickCard(pick, locked) {

    const user = pick.user;

    const card = document.createElement("div");
    card.classList.add("top-pick");
    card.classList.toggle("locked", locked);
    card.dataset.userId = user.userId;
    card.tabIndex = 0;
    card.setAttribute("role", "button");
    card.setAttribute("aria-label", locked ? "오늘의 추천 (골드 이상 공개)" : (user.nickname + " 프로필 보기"));

    const image = document.createElement("img");
    image.src = avatarUrl(user.photoUrl, user.nickname);
    image.alt = "";
    card.appendChild(image);

    const info = document.createElement("div");
    info.classList.add("top-pick-info");

    const name = document.createElement("div");
    name.classList.add("top-pick-name");
    name.textContent = [user.nickname, user.age].filter(Boolean).join(", ");

    const reason = document.createElement("div");
    reason.classList.add("top-pick-reason");
    reason.textContent = pick.reason || "";

    info.appendChild(name);
    info.appendChild(reason);
    card.appendChild(info);

    if (locked) {

        const lock = document.createElement("span");
        lock.classList.add("top-pick-lock");
        lock.textContent = "🔒";
        card.appendChild(lock);

    } else {

        const heart = document.createElement("button");
        heart.type = "button";
        heart.classList.add("top-pick-heart");
        heart.title = "좋아요";
        heart.textContent = "♡";
        card.appendChild(heart);

        heart.addEventListener("click", function (event) {
            event.stopPropagation();
            likeTopPick(card, heart);
        });

        applyTopPickAction(card, pick.myAction);
    }

    const open = function () {

        if (locked) {
            confirmSubscription("오늘의 추천은 골드 이상 회원에게 공개돼요.");
            return;
        }

        openUserDetail(user.userId, ["✦ 오늘의 추천", pick.reason]);
    };

    card.addEventListener("click", open);
    card.addEventListener("keydown", function (event) {
        if (event.key === "Enter" || event.key === " ") {
            event.preventDefault();
            open();
        }
    });

    return card;
}


/* 골드 화면 옆칸: 플래티넘이면 하루 3명 */
function createPlatinumSlot(first) {

    const slot = document.createElement("a");
    slot.classList.add("top-pick", "top-pick-slot");
    slot.href = contextPath + "/subscription";

    const text = document.createElement("div");
    text.innerHTML = first
        ? "<b>+" + TOP_PICKS_PLATINUM_EXTRA + "명</b>플래티넘은<br>하루 3명"
        : "<b>🔒</b>플래티넘<br>전용";

    slot.appendChild(text);

    return slot;
}


/* 이미 보낸 스와이프 표시 (LIKE / SUPER_LIKE → 좋아요 보냄, PASS → 넘김) */
function applyTopPickAction(card, action) {

    if (!action) {
        return;
    }

    const liked = action === "LIKE" || action === "SUPER_LIKE";

    card.classList.toggle("liked", liked);
    card.classList.toggle("passed", !liked);

    const heart = card.querySelector(".top-pick-heart");

    if (heart) {
        heart.textContent = liked ? "♥" : "✕";
        heart.disabled = true;
    }

    let done = card.querySelector(".top-pick-done");

    if (!done) {
        done = document.createElement("span");
        done.classList.add("top-pick-done");
        card.appendChild(done);
    }

    done.textContent = liked ? "좋아요 보냄" : "넘김";
}


function likeTopPick(card, heart) {

    const targetId = Number(card.dataset.userId);

    heart.disabled = true;

    sendSwipe(targetId, "LIKE")
        .then(function () {

            // 이미 아래 카드에서 스와이프한 경우(DUPLICATE)도 좋아요 보낸 것으로 보여 준다
            applyTopPickAction(card, "LIKE");
            removeFromSwipeDeck(targetId);

            if (typeof decreaseRemainingLikes === "function") {
                decreaseRemainingLikes();
            }
        })
        .catch(function (error) {

            heart.disabled = false;

            if (error.status === 403) {
                confirmSubscription(error.message);
                return;
            }

            alert(error.message || "좋아요를 보내지 못했습니다.");
        });
}


/* 아래 스와이프 카드 목록에서 그 회원 빼기 (userList.js의 userCards / currentCardIndex) */
function removeFromSwipeDeck(targetId) {

    const index = userCards.findIndex(function (card) {
        return Number(card.dataset.userId) === Number(targetId);
    });

    // 없거나 이미 넘긴 카드
    if (index < currentCardIndex) {
        return;
    }

    userCards[index].remove();
    userCards.splice(index, 1);

    showCurrentCard();

    if (typeof loadMoreUsersIfNeeded === "function") {
        loadMoreUsersIfNeeded();
    }
}


/* 아래 스와이프 카드에서 추천 회원을 넘기거나 좋아요했을 때 (swipe.js가 부른다) */
function markTopPickSwiped(targetId, action) {

    const card = document.querySelector('.top-pick[data-user-id="' + targetId + '"]');

    if (card && !card.classList.contains("locked")) {
        applyTopPickAction(card, action);
    }
}


/* =========================================================
   새 추천까지 남은 시간 (0이 되면 다시 불러온다)
   ========================================================= */

function startTopPicksCountdown() {

    clearInterval(topPicksTimer);

    updateTopPicksCountdown();
    topPicksTimer = setInterval(updateTopPicksCountdown, 1000);
}


function updateTopPicksCountdown() {

    const left = Math.max(0, Math.floor((topPicksRefreshAt - Date.now()) / 1000));

    const pad = function (n) {
        return String(n).padStart(2, "0");
    };

    document.getElementById("topPicksCountdown").textContent =
        pad(Math.floor(left / 3600)) + ":" + pad(Math.floor(left % 3600 / 60)) + ":" + pad(left % 60);

    if (left === 0) {
        clearInterval(topPicksTimer);
        setTimeout(loadTopPicks, 2000);
    }
}


/* =========================================================
   접기 / 펼치기
   ========================================================= */

function setTopPicksFolded(folded) {

    document.getElementById("topPicks").classList.toggle("folded", folded);
    document.getElementById("topPicksBody").hidden = folded;
    document.getElementById("topPicksToggle").setAttribute("aria-expanded", String(!folded));

    try {
        localStorage.setItem(TOP_PICKS_FOLDED_KEY, folded ? "1" : "0");
    } catch (e) {
        // 저장이 막힌 브라우저면 이번 화면에서만 접힌다
    }
}


document.addEventListener("DOMContentLoaded", function () {

    if (!userId) {
        return;
    }

    let folded = false;

    try {
        folded = localStorage.getItem(TOP_PICKS_FOLDED_KEY) === "1";
    } catch (e) {
        folded = false;
    }

    setTopPicksFolded(folded);

    document.getElementById("topPicksToggle").addEventListener("click", function () {
        setTopPicksFolded(!document.getElementById("topPicks").classList.contains("folded"));
    });

    loadTopPicks();
});
