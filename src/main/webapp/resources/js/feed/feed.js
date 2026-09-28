/* =========================================================
   피드 (글 / 좋아요 / 댓글)

   목록은 서버가 정한 개수(10개)씩 받고, 목록 아래 "더 보기"를 누르면 이어서 받는다.
   사진은 photoUpload.js가 temp에 올려 두고, 글을 올릴 때 임시 파일명만 보낸다.
   ========================================================= */

const CATEGORY_NAMES = {
    NORMAL: "일상",
    PLACE: "장소",
    REVIEW: "후기",
    MEETUP: "모임"
};

// 모임 모집 인원 (서버 FeedService.MAX_MEETUP_CAPACITY와 같은 값)
const MAX_MEETUP_CAPACITY = 5;

// 내 성별 (MALE / FEMALE, 모임 카드에서 내 자리가 남았는지 보여 줄 때)
let myGender = null;

// 수정 중인 글 (null이면 새 글쓰기)
let editingFeedId = null;

// 지금 보고 있는 탭 (feed-tabs 버튼의 data-category / data-mine)
let currentTabCategory = "";
let currentTabMine = false;

// 탭을 바꿀 때마다 새로 만든다 (createPagedLoader가 page/hasNext를 안에 들고 있어서)
let loadFeeds = null;


document.addEventListener("DOMContentLoaded", function () {

    // 로그인하지 않았으면 common.js가 로그인 화면으로 보냄
    if (!userId) {
        return;
    }

    // 관리자인지 먼저 알아야 카드에 삭제 버튼을 붙일 수 있다
    // (내 성별은 모임 카드의 참가 버튼에 쓴다)
    Promise.all([loadMe(), fetchJson("/api/users/me")])
        .then(function (results) {
            isAdmin = results[0].admin;
            myGender = results[1].gender;
        })
        .catch(function (error) {
            console.error("내 정보 오류:", error);
        })
        .then(function () {

            startFeedTab(document.querySelector(".feed-tab.active"));

            // 댓글 알림을 눌러 들어왔으면 그 글을 맨 위에 댓글을 연 채로 보여 준다 (/feeds?feedId=)
            const noticeFeedId = new URLSearchParams(location.search).get("feedId");

            if (noticeFeedId) {
                openNoticeFeed(noticeFeedId);
            }
        });

    // 더 보기 → 다음 page (FeedService.FEED_PAGE_SIZE개씩)
    document.getElementById("feedMoreBtn")
        .addEventListener("click", function () {

            if (loadFeeds) {
                loadFeeds();
            }
        });

    document.querySelectorAll(".feed-tab").forEach(function (tab) {

        tab.addEventListener("click", function () {
            startFeedTab(tab);
        });
    });

    document.getElementById("feedWriteBtn")
        .addEventListener("click", function () {

            resetFeedForm();
            openFeedModal();
        });

    document.getElementById("feedWriteCloseBtn")
        .addEventListener("click", closeFeedModal);

    document.getElementById("feedWriteModal")
        .addEventListener("click", function (event) {

            if (event.target === this) {
                closeFeedModal();
            }
        });

    document.getElementById("feedSubmitBtn")
        .addEventListener("click", function () {

            // 같은 폼을 글쓰기와 수정에 함께 쓴다
            if (editingFeedId === null) {
                createFeed();
            } else {
                updateFeed();
            }
        });

    document.getElementById("feedCancelBtn")
        .addEventListener("click", closeFeedModal);

    // 카테고리를 모임으로 고르면 모집 인원 칸을 보여 준다
    document.getElementById("feedCategory")
        .addEventListener("change", updateMeetupCapacityVisible);

    document.querySelectorAll(".meetup-step").forEach(function (button) {

        button.addEventListener("click", function () {

            const value = button.parentElement.querySelector(".meetup-step-value");
            const next = Number(value.textContent) + Number(button.dataset.step);

            value.textContent = Math.max(0, Math.min(MAX_MEETUP_CAPACITY, next));
        });
    });
});


/* 모집 인원 칸은 새 모임글을 쓸 때만 (수정할 때는 인원을 바꿀 수 없다) */
function updateMeetupCapacityVisible() {

    document.getElementById("meetupCapacity").hidden =
        editingFeedId !== null || document.getElementById("feedCategory").value !== "MEETUP";
}


/* =========================================================
   글쓰기 / 수정 모달
   ========================================================= */

function openFeedModal() {
    document.getElementById("feedWriteModal").classList.add("show");
}

function closeFeedModal() {
    document.getElementById("feedWriteModal").classList.remove("show");
}


/* =========================================================
   탭 (전체 피드 / 내가 쓴 글 / 데이트 장소 / 만남 후기)
   ========================================================= */

function startFeedTab(tab) {

    document.querySelectorAll(".feed-tab").forEach(function (button) {
        button.classList.toggle("active", button === tab);
    });

    currentTabCategory = tab.dataset.category;
    currentTabMine = tab.dataset.mine === "true";

    document.getElementById("feedList").textContent = "";
    document.getElementById("feedMoreBtn").hidden = true;

    loadFeeds = createPagedLoader({

        name: "피드",

        fetchPage: function (page) {

            const params = new URLSearchParams({ page: page });

            if (currentTabCategory) {
                params.set("category", currentTabCategory);
            }
            if (currentTabMine) {
                params.set("mine", "true");
            }

            return fetchJson("/api/feeds?" + params.toString());
        },

        render: function (data) {

            const list = document.getElementById("feedList");

            data.items.forEach(function (feed) {

                if (!findFeedCard(feed.id)) {
                    list.appendChild(createFeedCard(feed));
                }
            });

            if (data.totalCount === 0) {
                list.textContent = "아직 올라온 글이 없습니다.";
            }

            // 다음 page가 있을 때만 더 보기 버튼
            document.getElementById("feedMoreBtn").hidden = !data.hasNext;
        }
    });

    loadFeeds();
}


/*
   알림에서 들어온 글 GET /api/feeds/{feedId}
   목록에 아직 없으면 맨 위에 끼워 넣고, 댓글을 열고, 그 글의 댓글 / 좋아요 알림을 읽음 처리한다
   (목록을 불러올 때는 이미 있는 카드를 건너뛰므로 두 번 나오지 않는다)
*/
function openNoticeFeed(feedId) {

    fetchJson("/api/feeds/" + feedId)
        .then(function (feed) {

            let card = findFeedCard(feed.id);

            if (!card) {
                card = createFeedCard(feed);
                document.getElementById("feedList").prepend(card);
            }

            card.classList.add("highlight");

            if (!card.querySelector(".comment-box")) {
                toggleComments(feed.id, card);
            }

            card.scrollIntoView({ behavior: "smooth", block: "start" });

            return sendJson("PUT", "/api/notifications/feeds/" + feed.id + "/read");
        })
        .then(function () {

            loadNotificationSummary();
        })
        .catch(function (error) {

            console.error("알림 글 열기 오류:", error);

            if (error.status === 400) {
                alert("삭제된 글이에요.");
            }
        });
}


function findFeedCard(feedId) {

    return document.querySelector('.feed-card[data-feed-id="' + feedId + '"]');
}


/* =========================================================
   글쓰기
   ========================================================= */

function createFeed() {

    const title = document.getElementById("feedTitle");
    const category = document.getElementById("feedCategory");
    const content = document.getElementById("feedContent");

    const button = document.getElementById("feedSubmitBtn");
    button.disabled = true;

    sendJson("POST", "/api/feeds", {
        title: title.value,
        category: category.value,
        content: content.value,
        tempFileName: getTempFileName(),
        maleCapacity: Number(document.getElementById("meetupMaleCapacity").textContent),
        femaleCapacity: Number(document.getElementById("meetupFemaleCapacity").textContent)
    })
    .then(function (feed) {

        const list = document.getElementById("feedList");

        // 처음 글이면 안내 문구가 들어 있으므로 비운다
        if (!list.querySelector(".feed-card")) {
            list.textContent = "";
        }

        list.prepend(createFeedCard(feed));

        resetFeedForm();
        closeFeedModal();
    })
    .catch(function (error) {

        console.error("피드 작성 오류:", error);
        alert(error.message);
    })
    .finally(function () {

        button.disabled = false;
    });
}


/* photoUpload.js가 넣어 둔 임시 파일명 (사진을 안 올렸으면 null) */
function getTempFileName() {

    const tempInput =
        document.querySelector('#tempPhotoList input[name="tempFileNames"]');

    return tempInput ? tempInput.value : null;
}


/* =========================================================
   수정 (글쓰기 폼을 수정 모드로 바꿔 쓴다)
   ========================================================= */

function startEditFeed(feed) {

    editingFeedId = feed.id;

    document.getElementById("feedTitle").value = feed.title;
    document.getElementById("feedCategory").value = feed.category;
    document.getElementById("feedContent").value = feed.content;

    // 새로 올린 임시 사진이 남아 있으면 지운다
    document.getElementById("tempPhotoList").textContent = "";
    document.getElementById("removeImage").checked = false;

    // 사진이 있는 글에서만 "사진 빼기"를 고를 수 있다
    document.getElementById("removeImageRow").hidden = !feed.imageUrl;

    // 모집 인원은 고칠 수 없어서 모임글 ↔ 다른 카테고리로는 못 바꾼다 (서버도 막는다)
    setCategoryLocked(feed.category === "MEETUP");
    updateMeetupCapacityVisible();

    document.getElementById("feedModalTitle").textContent = "✏️ 피드 수정";
    document.getElementById("feedSubmitBtn").textContent = "수정 저장";

    openFeedModal();
}


function updateFeed() {

    const feedId = editingFeedId;
    const button = document.getElementById("feedSubmitBtn");
    button.disabled = true;

    sendJson("PUT", "/api/feeds/" + feedId, {
        title: document.getElementById("feedTitle").value,
        category: document.getElementById("feedCategory").value,
        content: document.getElementById("feedContent").value,
        tempFileName: getTempFileName(),
        removeImage: document.getElementById("removeImage").checked
    })
    .then(function (feed) {

        // 바뀐 내용으로 카드를 다시 그린다
        const card = findFeedCard(feedId);

        if (card) {
            card.replaceWith(createFeedCard(feed));
        }

        resetFeedForm();
        closeFeedModal();
    })
    .catch(function (error) {

        console.error("피드 수정 오류:", error);
        alert(error.message);
    })
    .finally(function () {

        button.disabled = false;
    });
}


/* 글쓰기 폼을 처음 상태로 */
function resetFeedForm() {

    editingFeedId = null;

    document.getElementById("feedTitle").value = "";
    document.getElementById("feedContent").value = "";
    document.getElementById("feedCategory").value = "NORMAL";

    document.getElementById("tempPhotoList").textContent = "";
    document.getElementById("removeImage").checked = false;
    document.getElementById("removeImageRow").hidden = true;

    document.getElementById("meetupMaleCapacity").textContent = "2";
    document.getElementById("meetupFemaleCapacity").textContent = "2";

    const category = document.getElementById("feedCategory");
    category.disabled = false;
    category.querySelector('option[value="MEETUP"]').disabled = false;
    updateMeetupCapacityVisible();

    document.getElementById("feedModalTitle").textContent = "🔥 피드 작성";
    document.getElementById("feedSubmitBtn").textContent = "게시하기";
}


/* 수정할 때: 모임글이면 카테고리를 잠그고, 아니면 "모임"만 고를 수 없게 한다 */
function setCategoryLocked(meetup) {

    const category = document.getElementById("feedCategory");

    category.disabled = meetup;
    category.querySelector('option[value="MEETUP"]').disabled = !meetup;
}


/* =========================================================
   피드 카드
   ========================================================= */

function createFeedCard(feed) {

    const card = document.createElement("div");
    card.classList.add("feed-card");
    card.dataset.feedId = feed.id;


    /* 윗줄: 작성자 / 카테고리 / 삭제 */

    const top = document.createElement("div");
    top.classList.add("feed-top");

    const writer = document.createElement("span");
    writer.classList.add("feed-writer");
    writer.textContent = feed.nickname;

    const category = document.createElement("span");
    category.classList.add("feed-category");
    category.textContent = CATEGORY_NAMES[feed.category] || feed.category;

    top.appendChild(writer);
    top.appendChild(category);

    const mine = Number(feed.userId) === Number(userId);

    // 내 글이면 수정 / 삭제, 관리자는 남의 글도 삭제만 (수정은 작성자만)
    if (mine || isAdmin) {

        const actions = document.createElement("span");
        actions.classList.add("feed-actions");

        if (mine) {

            const editButton = document.createElement("button");
            editButton.type = "button";
            editButton.classList.add("feed-edit-btn");
            editButton.textContent = "수정";

            editButton.addEventListener("click", function () {
                startEditFeed(feed);
            });

            actions.appendChild(editButton);
        }

        const deleteButton = document.createElement("button");
        deleteButton.type = "button";
        deleteButton.classList.add("feed-delete-btn");
        deleteButton.textContent = mine ? "삭제" : "삭제(관리자)";

        deleteButton.addEventListener("click", function () {
            deleteFeed(feed.id, card, !mine);
        });

        actions.appendChild(deleteButton);

        top.appendChild(actions);
    }


    /* 제목 / 내용 / 사진 */

    const title = document.createElement("div");
    title.classList.add("feed-title");
    title.textContent = feed.title;

    const content = document.createElement("div");
    content.classList.add("feed-content");
    content.textContent = feed.content;

    card.appendChild(top);
    card.appendChild(title);
    card.appendChild(content);

    if (feed.imageUrl) {

        const image = document.createElement("img");
        image.classList.add("feed-image");
        image.src = resolveUrl(feed.imageUrl);
        image.alt = "첨부 사진";

        card.appendChild(image);
    }

    // 모임글이면 남 / 여 자리와 참가 버튼
    if (feed.meetup) {
        card.appendChild(createMeetupBox(feed, card));
    }


    /* 아랫줄: 좋아요 / 댓글 / 시각 */

    const bottom = document.createElement("div");
    bottom.classList.add("feed-bottom");

    const likeButton = document.createElement("button");
    likeButton.type = "button";
    likeButton.classList.add("feed-like-btn");
    setLikeButton(likeButton, feed);

    likeButton.addEventListener("click", function () {
        toggleLike(feed.id, likeButton);
    });

    const commentButton = document.createElement("button");
    commentButton.type = "button";
    commentButton.classList.add("feed-comment-btn");
    commentButton.textContent = "댓글 " + feed.commentCount;

    commentButton.addEventListener("click", function () {
        toggleComments(feed.id, card);
    });

    const time = document.createElement("span");
    time.classList.add("feed-time");
    time.textContent = formatDate(feed.createdAt);

    bottom.appendChild(likeButton);
    bottom.appendChild(commentButton);
    bottom.appendChild(time);
    bottom.appendChild(createFlagActions(feed.userId));

    card.appendChild(bottom);

    return card;
}


/* =========================================================
   모임 (남 / 여 자리 + 참가 버튼)
   PUT / DELETE /api/feeds/{feedId}/join → 바뀐 피드로 카드를 다시 그린다
   ========================================================= */

function createMeetupBox(feed, card) {

    const meetup = feed.meetup;
    const total = meetup.maleCapacity + meetup.femaleCapacity;
    const joinedCount = meetup.maleCount + meetup.femaleCount;

    const box = document.createElement("div");
    box.classList.add("meetup-box");

    const status = document.createElement("div");
    status.classList.add("meetup-status");
    status.classList.toggle("full", meetup.full);
    status.textContent = (meetup.full ? "모집 완료 " : "모집 중 ") + joinedCount + "/" + total;

    box.appendChild(status);

    // 모집하지 않는 성별(정원 0)은 줄을 그리지 않는다
    if (meetup.maleCapacity > 0) {
        box.appendChild(createMeetupRow("MALE", "남", meetup.maleCapacity, meetup));
    }
    if (meetup.femaleCapacity > 0) {
        box.appendChild(createMeetupRow("FEMALE", "여", meetup.femaleCapacity, meetup));
    }

    box.appendChild(createMeetupButton(feed, card));

    return box;
}


function createMeetupRow(gender, label, capacity, meetup) {

    const members = meetup.members.filter(function (member) {
        return member.gender === gender;
    });

    const row = document.createElement("div");
    row.classList.add("meetup-row");

    const name = document.createElement("span");
    name.classList.add("meetup-gender", gender.toLowerCase());
    name.textContent = label;

    // 참가한 자리는 프로필 사진, 빈자리는 점선 동그라미
    const seats = document.createElement("div");
    seats.classList.add("meetup-seats");

    for (let i = 0; i < capacity; i++) {

        const member = members[i];
        const seat = document.createElement(member ? "img" : "span");
        seat.classList.add("meetup-seat");

        if (member) {
            seat.src = avatarUrl(member.photoUrl, member.nickname);
            seat.alt = member.nickname;
            seat.title = member.nickname;
            seat.classList.toggle("me", Number(member.userId) === Number(userId));
        }

        seats.appendChild(seat);
    }

    const count = document.createElement("span");
    count.classList.add("meetup-count");
    count.classList.toggle("done", members.length >= capacity);
    count.textContent = members.length + "/" + capacity;

    row.appendChild(name);
    row.appendChild(seats);
    row.appendChild(count);

    return row;
}


/*
   채팅방이 열렸으면 : 참가자는 채팅방 입장, 나머지는 모집 마감
   글쓴이            : 정원이 다 차면 단체 채팅방 만들기
   참가한 회원       : 참가 취소
   내 자리가 없으면   : 정원 마감 (잠금)
   그 밖             : 참가하기
*/
function createMeetupButton(feed, card) {

    const meetup = feed.meetup;
    const writer = Number(feed.userId) === Number(userId);

    const button = document.createElement("button");
    button.type = "button";
    button.classList.add("meetup-join-btn");

    if (meetup.chatRoomId) {

        if (meetup.joined) {

            button.textContent = "💬 채팅방 입장";
            button.classList.add("join");

            button.addEventListener("click", function () {
                location.href = contextPath + "/group-chats/" + meetup.chatRoomId;
            });

        } else {

            button.textContent = "모집 마감";
            button.disabled = true;
        }

        return button;
    }

    if (writer) {

        if (!meetup.full) {

            button.textContent = "정원이 다 차면 단체 채팅방을 열 수 있어요";
            button.disabled = true;

            return button;
        }

        button.textContent = "💬 단체 채팅방 만들기";
        button.classList.add("join");

        button.addEventListener("click", function () {
            openMeetupChat(feed.id, button);
        });

        return button;
    }

    if (meetup.joined) {

        button.textContent = "참가 취소";
        button.classList.add("leave");

        button.addEventListener("click", function () {

            if (confirm("모임 참가를 취소할까요?")) {
                changeMeetupJoin(feed.id, "DELETE", card, button);
            }
        });

        return button;
    }

    const male = myGender === "MALE";
    const capacity = male ? meetup.maleCapacity : meetup.femaleCapacity;
    const count = male ? meetup.maleCount : meetup.femaleCount;

    // 내 성별을 모르면(조회 실패) 서버가 판단하도록 눌 수 있게 둔다
    if (myGender && count >= capacity) {

        button.textContent = capacity === 0 ? (male ? "남성" : "여성") + " 모집 없음" : "정원 마감";
        button.disabled = true;

        return button;
    }

    button.textContent = "참가하기";
    button.classList.add("join");

    button.addEventListener("click", function () {
        changeMeetupJoin(feed.id, "PUT", card, button);
    });

    return button;
}


/* 글쓴이: POST /api/group-chats { feedId } → 만든 방으로 이동 (이후 참가 / 취소는 막힌다) */
function openMeetupChat(feedId, button) {

    if (!confirm("단체 채팅방을 열까요? 연 뒤에는 참가 / 참가 취소를 할 수 없어요.")) {
        return;
    }

    button.disabled = true;

    sendJson("POST", "/api/group-chats", { feedId: feedId })
        .then(function (room) {

            location.href = contextPath + "/group-chats/" + room.id;
        })
        .catch(function (error) {

            console.error("단체 채팅방 개설 오류:", error);

            button.disabled = false;
            alert(error.message);
        });
}


function changeMeetupJoin(feedId, method, card, button) {

    button.disabled = true;

    sendJson(method, "/api/feeds/" + feedId + "/join")
        .then(function (feed) {

            // 댓글 창이 열려 있으면 다시 그린 카드에도 열어 둔다
            const commentsOpened = !!card.querySelector(".comment-box");
            const newCard = createFeedCard(feed);

            card.replaceWith(newCard);

            if (commentsOpened) {
                toggleComments(feed.id, newCard);
            }
        })
        .catch(function (error) {

            console.error("모임 참가 오류:", error);

            button.disabled = false;
            alert(error.message);
        });
}


/* 신고 / 차단 (자리만 만들어 둠, 실제 기능은 아직 없다) */
function createFlagActions(userId) {

    const wrap = document.createElement("span");
    wrap.classList.add("feed-flag-actions");

    const reportButton = document.createElement("button");
    reportButton.type = "button";
    reportButton.classList.add("feed-flag-btn");
    reportButton.title = "신고";
    reportButton.textContent = "🚫";

    const blockButton = document.createElement("button");
    blockButton.type = "button";
    blockButton.classList.add("feed-flag-btn");
    blockButton.title = "차단";
    blockButton.textContent = "🔥";

    [blockButton].forEach(function (button) {

        button.addEventListener("click", function () {
            alert("준비 중인 기능이에요.");
        });
    });
    reportButton.addEventListener("click", function () {
            openReportModal(userId, null,2);
        });
    wrap.appendChild(reportButton);
    wrap.appendChild(blockButton);

    return wrap;
}


function setLikeButton(button, feed) {

    button.textContent = (feed.liked ? "♥ " : "♡ ") + feed.likeCount;
    button.classList.toggle("liked", feed.liked);

    // 다음에 누르면 취소할지 누를지 (toggleLike)
    button.dataset.liked = feed.liked;
}


/* =========================================================
   좋아요 / 삭제
   ========================================================= */

/* 눌려 있으면 DELETE(취소), 아니면 PUT(좋아요) */
function toggleLike(feedId, button) {

    const method = (button.dataset.liked === "true") ? "DELETE" : "PUT";

    sendJson(method, "/api/feeds/" + feedId + "/like")
        .then(function (feed) {

            setLikeButton(button, feed);
        })
        .catch(function (error) {

            console.error("좋아요 오류:", error);
            alert(error.message);
        });
}


function deleteFeed(feedId, card, byAdmin) {

    const message = byAdmin
        ? "관리자 권한으로 다른 회원의 글을 삭제할까요? 댓글도 함께 지워집니다."
        : "이 글을 삭제할까요? 댓글도 함께 지워집니다.";

    if (!confirm(message)) {
        return;
    }

    sendJson("DELETE", "/api/feeds/" + feedId)
        .then(function () {

            card.remove();
        })
        .catch(function (error) {

            console.error("피드 삭제 오류:", error);
            alert(error.message);
        });
}


/* =========================================================
   댓글 (버튼을 누르면 열고 닫는다)
   ========================================================= */

function toggleComments(feedId, card) {

    const opened = card.querySelector(".comment-box");

    if (opened) {
        opened.remove();
        return;
    }

    const box = document.createElement("div");
    box.classList.add("comment-box");

    const list = document.createElement("div");
    list.classList.add("comment-list");

    const input = document.createElement("input");
    input.type = "text";
    input.classList.add("comment-input");
    input.placeholder = "댓글을 입력하세요";
    input.maxLength = 500;

    const addButton = document.createElement("button");
    addButton.type = "button";
    addButton.classList.add("comment-add-btn");
    addButton.textContent = "등록";

    addButton.addEventListener("click", function () {
        addComment(feedId, input, list, card);
    });

    input.addEventListener("keydown", function (event) {

        // 한글 조합 중 Enter는 무시
        if (event.key === "Enter" && !event.isComposing) {
            event.preventDefault();
            addComment(feedId, input, list, card);
        }
    });

    const form = document.createElement("div");
    form.classList.add("comment-form");
    form.appendChild(input);
    form.appendChild(addButton);

    box.appendChild(list);
    box.appendChild(form);

    card.appendChild(box);

    loadComments(feedId, list, card);
}


function loadComments(feedId, list, card) {

    fetchJson("/api/feeds/" + feedId + "/comments")
        .then(function (comments) {

            renderComments(comments, feedId, list, card);
        })
        .catch(function (error) {

            console.error("댓글 조회 오류:", error);
        });
}


function renderComments(comments, feedId, list, card) {

    list.textContent = "";

    comments.forEach(function (comment) {
        list.appendChild(createCommentItem(comment, feedId, list, card));
    });

    updateCommentCount(list, card);
}


/* 댓글 버튼의 숫자 / 빈 목록 안내를 지금 보이는 댓글 수에 맞춘다 */
function updateCommentCount(list, card) {

    const count = list.querySelectorAll(".comment-item").length;

    if (count === 0) {
        list.textContent = "첫 댓글을 남겨보세요.";
    }

    const commentButton = card.querySelector(".feed-comment-btn");

    if (commentButton) {
        commentButton.textContent = "댓글 " + count;
    }
}


function createCommentItem(comment, feedId, list, card) {

    const item = document.createElement("div");
    item.classList.add("comment-item");

    const nickname = document.createElement("span");
    nickname.classList.add("comment-nickname");
    nickname.textContent = comment.nickname;

    const content = document.createElement("span");
    content.classList.add("comment-content");
    content.textContent = comment.content;

    item.appendChild(nickname);
    item.appendChild(content);

    const mine = Number(comment.userId) === Number(userId);

    // 내 댓글이면 수정
    if (mine) {

        const editButton = document.createElement("button");
        editButton.type = "button";
        editButton.classList.add("comment-edit-btn");
        editButton.textContent = "수정";

        editButton.addEventListener("click", function () {
            startEditComment(comment, item, feedId, list, card);
        });

        item.appendChild(editButton);
    }

    // 내 댓글이거나 관리자면 삭제
    if (mine || isAdmin) {

        const deleteButton = document.createElement("button");
        deleteButton.type = "button";
        deleteButton.classList.add("comment-delete-btn");
        deleteButton.textContent = "×";
        deleteButton.title = mine ? "삭제" : "관리자 삭제";

        deleteButton.addEventListener("click", function () {

            if (!mine && !confirm("관리자 권한으로 이 댓글을 삭제할까요?")) {
                return;
            }

            deleteComment(comment.id, item, list, card);
        });

        item.appendChild(deleteButton);
    }

    return item;
}


/* 댓글 한 줄을 입력창으로 바꾼다 */
function startEditComment(comment, item, feedId, list, card) {

    // 이미 수정 중이면 다시 만들지 않는다
    if (item.querySelector(".comment-edit-input")) {
        return;
    }

    const input = document.createElement("input");
    input.type = "text";
    input.classList.add("comment-edit-input");
    input.value = comment.content;
    input.maxLength = 500;

    const saveButton = document.createElement("button");
    saveButton.type = "button";
    saveButton.classList.add("comment-save-btn");
    saveButton.textContent = "저장";

    const cancelButton = document.createElement("button");
    cancelButton.type = "button";
    cancelButton.classList.add("comment-cancel-btn");
    cancelButton.textContent = "취소";

    // 수정 중에는 원래 줄 대신 입력창만 보여 준다
    item.textContent = "";
    item.appendChild(input);
    item.appendChild(saveButton);
    item.appendChild(cancelButton);

    input.focus();

    saveButton.addEventListener("click", function () {
        updateComment(comment.id, input.value, item, feedId, list, card);
    });

    cancelButton.addEventListener("click", function () {
        // 고치지 않고 원래 줄로 되돌린다
        item.replaceWith(createCommentItem(comment, feedId, list, card));
    });

    input.addEventListener("keydown", function (event) {

        // 한글 조합 중 Enter는 무시
        if (event.key === "Enter" && !event.isComposing) {
            event.preventDefault();
            updateComment(comment.id, input.value, item, feedId, list, card);
        }
    });
}


/* PUT → 수정한 댓글 하나로 그 줄만 바꾼다 */
function updateComment(commentId, content, item, feedId, list, card) {

    if (content.trim() === "") {
        return;
    }

    sendJson("PUT", "/api/feeds/comments/" + commentId, { content: content })
    .then(function (comment) {

        item.replaceWith(createCommentItem(comment, feedId, list, card));
    })
    .catch(function (error) {

        console.error("댓글 수정 오류:", error);
        alert(error.message);
    });
}


/* POST → 201 방금 쓴 댓글 하나를 목록 끝에 붙인다 */
function addComment(feedId, input, list, card) {

    const content = input.value.trim();

    if (content === "") {
        return;
    }

    sendJson("POST", "/api/feeds/" + feedId + "/comments", { content: content })
    .then(function (comment) {

        input.value = "";

        // 첫 댓글이면 "첫 댓글을 남겨보세요." 안내를 지운다
        if (!list.querySelector(".comment-item")) {
            list.textContent = "";
        }

        list.appendChild(createCommentItem(comment, feedId, list, card));
        updateCommentCount(list, card);
    })
    .catch(function (error) {

        console.error("댓글 작성 오류:", error);
        alert(error.message);
    });
}


/* DELETE → 204 그 줄만 지운다 */
function deleteComment(commentId, item, list, card) {

    sendJson("DELETE", "/api/feeds/comments/" + commentId)
        .then(function () {

            item.remove();
            updateCommentCount(list, card);
        })
        .catch(function (error) {

            console.error("댓글 삭제 오류:", error);
            alert(error.message);
        });
}


/* =========================================================
   관리자: 주간 인기 보상 수동 실행
   POST /api/admin/rewards/weekly-feed?week=last|current
   (버튼은 관리자에게만 보이고, 권한 확인은 서버가 한다)
   ========================================================= */

document.addEventListener("click", function (event) {

    const button =
        event.target.closest(".admin-reward-btn");

    if (!button) {
        return;
    }

    const week = button.dataset.week;

    const label = week === "current"
        ? "이번 주 지금까지"
        : "지난주";

    if (!confirm(label + " 피드 좋아요 1등에게 골드 7일권을 지급할까요?\n(이미 받은 회원은 건너뜁니다)")) {
        return;
    }

    button.disabled = true;

    sendJson("POST", "/api/admin/rewards/weekly-feed?week=" + week)
        .then(function (result) {

            if (result.winners.length === 0) {
                alert("대상이 없습니다. (좋아요 " + result.minLikes + "개 이상인 1등 없음)");
                return;
            }

            const winners = result.winners
                .map(function (winner) {
                    return "회원 " + winner.userId + " (좋아요 " + winner.likeCount + "개)";
                })
                .join("\n");

            alert(
                "1등\n" + winners + "\n\n" +
                "지급: " + result.rewardedUserIds.length + "명\n" +
                "이미 받음: " + result.alreadyRewardedUserIds.length + "명\n" +
                "실패: " + result.failedUserIds.length + "명"
            );
        })
        .catch(function (error) {

            console.error(error);
            alert(error.message);
        })
        .finally(function () {

            button.disabled = false;
        });
});
