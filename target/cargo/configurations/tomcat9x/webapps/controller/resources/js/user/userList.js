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

    // 신고하기 (report.js의 openReportModal, 오른쪽 위)
    const reportBtn =
        document.createElement("button");

    reportBtn.type = "button";
    reportBtn.classList.add("card-report-btn");
    reportBtn.title = "신고하기";
    reportBtn.textContent = "🚩";
    reportBtn.dataset.userId = user.userId;

    photo.appendChild(reportBtn);

    if (user.superLike) {

        const banner =
            document.createElement("div");

        banner.classList.add("super-like-banner");
        banner.textContent = "★ 회원님에게 슈퍼 좋아요를 보냈어요";

        photo.appendChild(banner);
    }

    // 플레티넘 회원이 슈퍼 좋아요와 함께 보낸 메시지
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

// profileOptionFields.jsp의 <select> 문구와 맞춘다
const SMOKE_STATUS_LABEL = {
    NON_SMOKER: "비흡연",
    SOMETIMES: "가끔",
    SMOKER: "흡연"
};

const DRINK_STATUS_LABEL = {
    NEVER: "마시지 않아요",
    SOMETIMES: "가끔",
    OFTEN: "자주"
};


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
        [user.nickname, user.age ? user.age + "세" : null]
        .filter(Boolean)
        .join(", ");

    document.getElementById("userDetailJobRegion").textContent =
        [user.job, user.region].filter(Boolean).join(" · ");

    renderUserDetailPhotos(user);
    renderUserDetailInfoGrid(user);
    renderUserDetailInterests(user.interests);

    const introBox =
        document.getElementById("userDetailIntroBox");

    introBox.style.display = user.introduction ? "" : "none";

    document.getElementById("userDetailIntroduction").textContent =
        user.introduction || "";

    document.getElementById("userDetailModal").classList.add("show");
}


// 사진 갤러리 (최대 3장, 대표 사진이 맨 앞 → 가장 크게 보이도록 count-1/2/3 클래스로 배치를 바꾼다)
function renderUserDetailPhotos(user) {

    const wrap =
        document.getElementById("userDetailPhotos");

    const urls = (user.photoUrls || "")
        .split("||")
        .map(function (url) { return url.trim(); })
        .filter(Boolean)
        .slice(0, 3);

    // 등록된 사진이 없으면 이니셜 아바타 한 장을 보여 준다
    const list = urls.length ? urls : [null];

    wrap.className = "user-detail-photos count-" + list.length;
    wrap.innerHTML = "";

    list.forEach(function (url) {

        const img = document.createElement("img");

        img.className = "user-detail-photo";
        img.src = avatarUrl(url, user.nickname);
        img.alt = user.nickname ? user.nickname + " 프로필 사진" : "프로필 사진";

        wrap.appendChild(img);
    });
}


// 학력 / 신장 / 흡연 여부 / 음주 빈도 / 종교 / MBTI (입력된 항목만 보여 준다)
function renderUserDetailInfoGrid(user) {

    const items = [
        { label: "학력 / 전공", value: user.education },
        { label: "신장", value: user.height ? user.height + " cm" : null },
        { label: "흡연 여부", value: SMOKE_STATUS_LABEL[user.smokeStatus] },
        { label: "음주 빈도", value: DRINK_STATUS_LABEL[user.drinkStatus] },
        { label: "종교", value: user.religion },
        { label: "MBTI", value: user.mbti, gold: true }
    ].filter(function (item) { return item.value; });

    const grid =
        document.getElementById("userDetailInfoGrid");

    grid.style.display = items.length ? "" : "none";
    grid.innerHTML = "";

    items.forEach(function (item) {

        const box = document.createElement("div");
        box.className = "user-detail-info-box";

        const label = document.createElement("div");
        label.className = "user-detail-info-label";
        label.textContent = item.label;

        const value = document.createElement("div");
        value.className = "user-detail-info-value" + (item.gold ? " gold" : "");
        value.textContent = item.value;

        box.appendChild(label);
        box.appendChild(value);
        grid.appendChild(box);
    });
}


// 관심사 태그 (서버가 ", "로 이어 붙여 보낸다, UserMapper.xml의 LISTAGG 참고)
function renderUserDetailInterests(interests) {

    const section =
        document.getElementById("userDetailInterestsSection");

    const wrap =
        document.getElementById("userDetailInterests");

    const tags = (interests || "")
        .split(",")
        .map(function (tag) { return tag.trim(); })
        .filter(Boolean);

    section.style.display = tags.length ? "" : "none";
    wrap.innerHTML = "";

    tags.forEach(function (tag) {

        const chip = document.createElement("span");
        chip.className = "user-tag-chip";
        chip.textContent = "#" + tag;

        wrap.appendChild(chip);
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

            const reportBtn =
                event.target.closest(".card-report-btn");

            if (reportBtn) {
                openReportModal(reportBtn.dataset.userId,null,0);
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

    document.getElementById("boostBtn")
        .addEventListener("click", startBoost);
});
