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

// 댓글을 다 그린 뒤 강조할 댓글 (/feeds?feedId=&commentId=, 관리자 신고 화면에서 들어올 때)
let noticeCommentId = null;

// 지금 보고 있는 탭 (feed-tabs 버튼의 data-category / data-mine)
let currentTabCategory = "";
let currentTabMine = false;

// 탭을 바꿀 때마다 새로 만든다 (createPagedLoader가 page/hasNext를 안에 들고 있어서)
let loadFeeds = null;
let feedBanReasonsPromise = null;
let feedBanTarget = null;

const ADMIN_DELETED_FEED_MESSAGE = "관리자에 의해 삭제된 게시물입니다";
const REPORT_HIDDEN_FEED_MESSAGE = "커뮤니티 운영 기준 위반으로 신고되어 숨겨진 게시물입니다.";
const ADMIN_DELETED_COMMENT_MESSAGE = "관리자에 의해 삭제된 댓글입니다";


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
            // 관리자 신고 화면의 "댓글 보기"는 &commentId= 를 붙여 그 댓글까지 내려가 강조한다
            const params = new URLSearchParams(location.search);
            const noticeFeedId = params.get("feedId");

            if (noticeFeedId) {
                openNoticeFeed(noticeFeedId, params.get("commentId"));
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

    document.getElementById("feedBanCloseBtn")
        .addEventListener("click", closeFeedBanModal);

    document.getElementById("feedBanCancelBtn")
        .addEventListener("click", closeFeedBanModal);

    document.getElementById("feedBanModal")
        .addEventListener("click", function (event) {

            if (event.target === this) {
                closeFeedBanModal();
            }
        });

    document.getElementById("feedBanForm")
        .addEventListener("submit", submitFeedBan);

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

function openFeedBanModal(targetUserId, nickname, target) {

    feedBanTarget = target;
    document.getElementById("feedBanUserId").value = targetUserId;
    document.getElementById("feedBanTarget").textContent = nickname + " 회원을 정지합니다.";
    document.getElementById("feedBanReason").value = "";
    document.getElementById("feedBanDuration").value = "1";
    document.getElementById("feedBanModal").classList.add("show");

    loadFeedBanReasons().catch(function (error) {
        closeFeedBanModal();
        alert("정지 사유를 불러오지 못했습니다. " + error.message);
    });
}

function loadFeedBanReasons() {

    const select = document.getElementById("feedBanReason");

    if (!feedBanReasonsPromise) {
        select.disabled = true;
        feedBanReasonsPromise = fetchJson("/api/reports/reasons")
            .then(function (reasons) {
                reasons.forEach(function (reason) {
                    const option = document.createElement("option");
                    option.value = reason.name;
                    option.textContent = reason.name;
                    select.appendChild(option);
                });
                select.disabled = false;
            })
            .catch(function (error) {
                feedBanReasonsPromise = null;
                select.disabled = false;
                throw error;
            });
    }

    return feedBanReasonsPromise;
}

function closeFeedBanModal() {
    document.getElementById("feedBanModal").classList.remove("show");
}

function submitFeedBan(event) {

    event.preventDefault();

    const button = document.getElementById("feedBanSubmitBtn");
    const target = feedBanTarget;
    const duration = document.getElementById("feedBanDuration").value;
    const payload = {
        userId: Number(document.getElementById("feedBanUserId").value),
        banReason: document.getElementById("feedBanReason").value,
        banDuration: duration === "PERMANENT" ? null : Number(duration),
        feedId: target.feedId || null,
        commentId: target.commentId || null
    };

    button.disabled = true;

    sendJson("POST", "/api/admin/users/ban", payload)
        .then(function () {
            applyFeedBanContent(target);
            feedBanTarget = null;
            closeFeedBanModal();
            alert("회원 정지를 적용했습니다.");
        })
        .catch(function (error) {
            alert(error.message);
        })
        .then(function () {
            button.disabled = false;
        });
}

function applyFeedBanContent(target) {

    const card = findFeedCard(target.feedId);
    if (!card) {
        return;
    }

    if (target.comment) {
        const list = card.querySelector(".comment-list");
        const item = list && list.querySelector('.comment-item[data-comment-id="' + target.commentId + '"]');
        if (!item) {
            return;
        }

        const thread = item.closest(".comment-thread");
        item.replaceWith(createCommentItem(Object.assign({}, target.comment, {
            deleted: true,
            adminDeleted: true,
            content: null
        }), target.feedId, list, card));
        updateReplyToggle(thread);
        updateCommentCount(list, card);
        return;
    }

    card.dataset.adminDeleted = "true";

    const likeButton = card.querySelector(".feed-like-btn");
    if (likeButton && likeButton.dataset.liked !== "true") {
        likeButton.disabled = true;
    }

    [".comment-form", ".comment-reply-bar", ".comment-reply-btn"].forEach(function (selector) {
        card.querySelectorAll(selector).forEach(function (element) {
            element.remove();
        });
    });

    const title = card.querySelector(".feed-title");
    const content = card.querySelector(".feed-content");
    if (title) {
        title.remove();
    }
    if (content) {
        content.textContent = ADMIN_DELETED_FEED_MESSAGE;
        content.classList.add("feed-admin-deleted");
    }

    const writer = card.querySelector("button.feed-writer");
    if (writer) {
        const label = document.createElement("span");
        label.className = "feed-writer";
        label.textContent = writer.textContent;
        writer.replaceWith(label);
    }

    [".feed-image", ".meetup-box", ".feed-actions"].forEach(function (selector) {
        const element = card.querySelector(selector);
        if (element) {
            element.remove();
        }
    });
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
function openNoticeFeed(feedId, commentId) {

    fetchJson("/api/feeds/" + feedId)
        .then(function (feed) {

            let card = findFeedCard(feed.id);

            if (!card) {
                card = createFeedCard(feed);
                document.getElementById("feedList").prepend(card);
            }

            card.classList.add("highlight");

            // 댓글은 불러온 뒤에 그려지므로 renderComments가 끝나면 강조한다
            noticeCommentId = commentId || null;

            if (!card.querySelector(".comment-box")) {
                toggleComments(feed.id, card);
            } else if (noticeCommentId) {
                highlightNoticeComment(card);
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


/* /feeds?feedId=&commentId= 로 들어왔을 때 그 댓글까지 내려가 잠깐 강조 (답글이면 접힌 답글을 편다) */
function highlightNoticeComment(container) {

    const item = container.querySelector('.comment-item[data-comment-id="' + noticeCommentId + '"]');

    noticeCommentId = null;

    if (!item) {
        return;
    }

    const repliesBox = item.closest(".comment-replies");

    if (repliesBox && repliesBox.hidden) {
        repliesBox.hidden = false;
        updateReplyToggle(repliesBox.closest(".comment-thread"));
    }

    item.scrollIntoView({ behavior: "smooth", block: "center" });
    item.classList.add("notice-flash");

    setTimeout(function () {
        item.classList.remove("notice-flash");
    }, 3000);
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
    card.dataset.adminDeleted = String(feed.adminDeleted);


    /* 윗줄: 작성자 / 카테고리 / 삭제 */

    const top = document.createElement("div");
    top.classList.add("feed-top");

    const writer = document.createElement(isAdmin && !feed.adminDeleted && Number(feed.userId) !== Number(userId) ? "button" : "span");
    writer.classList.add("feed-writer");
    writer.textContent = feed.nickname;

    if (writer.tagName === "BUTTON") {
        writer.type = "button";
        writer.title = "회원 정지";
        writer.addEventListener("click", function () {
            openFeedBanModal(feed.userId, feed.nickname, { feedId: feed.id });
        });
    }

    const category = document.createElement("span");
    category.classList.add("feed-category");
    category.textContent = CATEGORY_NAMES[feed.category] || feed.category;

    top.appendChild(writer);
    top.appendChild(category);

    const mine = Number(feed.userId) === Number(userId);
    const canDeleteReportHidden = isAdmin && feed.reportHidden;

    // 내 글이면 수정 / 삭제, 관리자는 남의 글도 삭제만 (수정은 작성자만)
    if ((!feed.adminDeleted && (mine || isAdmin)) || canDeleteReportHidden) {

        const actions = document.createElement("span");
        actions.classList.add("feed-actions");

        if (mine && !feed.adminDeleted) {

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
        deleteButton.textContent = canDeleteReportHidden || !mine ? "삭제(관리자)" : "삭제";

        deleteButton.addEventListener("click", function () {
            deleteFeed(feed.id, card, canDeleteReportHidden || !mine);
        });

        actions.appendChild(deleteButton);

        top.appendChild(actions);
    }

    // 남의 글에는 ⋯ 메뉴 (관심없음 / 신고)
    if (!mine) {
        top.appendChild(createFeedMenu(feed, card));
    }

    /* 제목 / 내용 / 사진 */

    card.appendChild(top);

    if (feed.adminDeleted) {
        const removed = document.createElement("div");
        removed.classList.add("feed-admin-deleted");
        removed.textContent = feed.reportHidden
            ? REPORT_HIDDEN_FEED_MESSAGE
            : ADMIN_DELETED_FEED_MESSAGE;
        card.appendChild(removed);
    } else {
        const title = document.createElement("div");
        title.classList.add("feed-title");
        title.textContent = feed.title;

        const content = document.createElement("div");
        content.classList.add("feed-content");
        content.textContent = feed.content;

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
    }


    /* 아랫줄: 좋아요 / 댓글 / 시각 */

    const bottom = document.createElement("div");
    bottom.classList.add("feed-bottom");

    const likeButton = document.createElement("button");
    likeButton.type = "button";
    likeButton.classList.add("feed-like-btn");
    setLikeButton(likeButton, feed);
    likeButton.disabled = feed.adminDeleted && !feed.liked;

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

/* =========================================================
   남의 글 ⋯ 메뉴 (관심없음)
   ========================================================= */

function createFeedMenu(feed, card) {

    const menu = document.createElement("span");
    menu.classList.add("feed-menu");

    const toggle = document.createElement("button");
    toggle.type = "button";
    toggle.classList.add("feed-menu-btn");
    toggle.title = "더보기";
    toggle.textContent = "⋯";

    const dropdown = document.createElement("div");
    dropdown.classList.add("feed-menu-dropdown");
    dropdown.hidden = true;

    dropdown.appendChild(createFeedMenuItem("관심없음", false, function () {
        hideFeed(feed.id, card);
    }));

    dropdown.appendChild(createFeedMenuItem("🚨 신고", true, function () {
        openFeedReportModal(feed.id);
    }));

    toggle.addEventListener("click", function (event) {

        // 바깥을 누르면 닫는 리스너가 바로 닫지 않게 막는다
        event.stopPropagation();

        const willOpen = dropdown.hidden;

        closeFeedMenus();
        dropdown.hidden = !willOpen;
    });

    menu.appendChild(toggle);
    menu.appendChild(dropdown);

    return menu;
}


function createFeedMenuItem(label, danger, onClick) {

    const item = document.createElement("button");
    item.type = "button";
    item.classList.add("feed-menu-item");
    item.classList.toggle("danger", danger);
    item.textContent = label;

    item.addEventListener("click", function () {
        closeFeedMenus();
        onClick();
    });

    return item;
}


function closeFeedMenus() {

    document.querySelectorAll(".feed-menu-dropdown").forEach(function (dropdown) {
        dropdown.hidden = true;
    });
}


/* 관심없음 PUT /api/feeds/{feedId}/hidden → 카드를 뺀다 */
function hideFeed(feedId, card) {

    sendJson("PUT", "/api/feeds/" + feedId + "/hidden")
        .then(function () {
            removeFeedCard(card);
        })
        .catch(function (error) {

            console.error("관심없음 오류:", error);
            alert(error.message);
        });
}


function removeFeedCard(card) {

    card.remove();

    const list = document.getElementById("feedList");

    if (!list.querySelector(".feed-card") && document.getElementById("feedMoreBtn").hidden) {
        list.textContent = "아직 올라온 글이 없습니다.";
    }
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
    box.appendChild(list);

    if (card.dataset.adminDeleted === "true") {
        card.appendChild(box);
        loadComments(feedId, list, card);
        return;
    }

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

    // "답글 달기"를 누르면 입력창 위에 뜨는 줄 (누구에게 답글을 다는지 + 취소)
    const replyBar = document.createElement("div");
    replyBar.classList.add("comment-reply-bar");
    replyBar.hidden = true;

    const replyTarget = document.createElement("span");
    replyTarget.classList.add("comment-reply-target");

    const replyCancel = document.createElement("button");
    replyCancel.type = "button";
    replyCancel.classList.add("comment-reply-cancel");
    replyCancel.textContent = "✕ 취소";

    replyCancel.addEventListener("click", function () {
        cancelReply(box);
    });

    replyBar.appendChild(replyTarget);
    replyBar.appendChild(replyCancel);

    box.appendChild(replyBar);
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


/* 댓글마다 한 묶음(.comment-thread): 원 댓글 + 접힌 답글 + "답글 N개 보기" */
function renderComments(comments, feedId, list, card) {

    list.textContent = "";

    // 답글은 parentId(원 댓글 id)로 묶는다 (답글은 한 단계만)
    const repliesByParent = {};

    comments.forEach(function (comment) {

        if (comment.parentId) {
            (repliesByParent[comment.parentId] = repliesByParent[comment.parentId] || []).push(comment);
        }
    });

    comments.forEach(function (comment) {

        if (!comment.parentId) {
            list.appendChild(createCommentThread(comment, repliesByParent[comment.id] || [], feedId, list, card));
        }
    });

    updateCommentCount(list, card);

    if (noticeCommentId) {
        highlightNoticeComment(list);
    }
}


function createCommentThread(comment, replies, feedId, list, card) {

    const thread = document.createElement("div");
    thread.classList.add("comment-thread");
    thread.dataset.commentId = comment.id;

    // 답글 입력창 위 "@닉네임 님에게 답글 남기는 중" (삭제된 댓글이면 비워 둔다)
    if (!comment.deleted) {
        thread.dataset.nickname = comment.nickname;
    }

    const repliesBox = document.createElement("div");
    repliesBox.classList.add("comment-replies");
    repliesBox.hidden = true;

    replies.forEach(function (reply) {
        repliesBox.appendChild(createCommentItem(reply, feedId, list, card));
    });

    const toggle = document.createElement("button");
    toggle.type = "button";
    toggle.classList.add("comment-replies-toggle");

    toggle.addEventListener("click", function () {
        repliesBox.hidden = !repliesBox.hidden;
        updateReplyToggle(thread);
    });

    thread.appendChild(createCommentItem(comment, feedId, list, card));
    thread.appendChild(repliesBox);
    thread.appendChild(toggle);

    updateReplyToggle(thread);

    return thread;
}


/* "답글 N개 보기" / "답글 숨기기" (답글이 없으면 숨긴다) */
function updateReplyToggle(thread) {

    const repliesBox = thread.querySelector(".comment-replies");
    const toggle = thread.querySelector(".comment-replies-toggle");
    const count = repliesBox.querySelectorAll(".comment-item").length;

    toggle.hidden = count === 0;
    toggle.textContent = repliesBox.hidden ? "답글 " + count + "개 보기" : "답글 숨기기";
}


/* 댓글 버튼의 숫자 / 빈 목록 안내를 지금 보이는 댓글 수에 맞춘다 (답글 포함, 삭제된 댓글 제외) */
function updateCommentCount(list, card) {

    const count = list.querySelectorAll(".comment-item:not(.deleted)").length;

    if (!list.querySelector(".comment-thread") && card.dataset.adminDeleted !== "true") {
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
    item.dataset.commentId = comment.id;

    // 답글이 남아 있어 자리만 지키는 댓글
    if (comment.deleted) {

        item.classList.add("deleted");
        item.dataset.commentId = comment.id;

        const deletedText = document.createElement("span");
        deletedText.classList.add("comment-deleted");
        deletedText.textContent = comment.adminDeleted
            ? ADMIN_DELETED_COMMENT_MESSAGE
            : "삭제된 댓글입니다.";

        item.appendChild(deletedText);
        return item;
    }

    // 닉네임을 누르면 그 묶음에 답글을 달면서 "@닉네임 "을 입력창에 넣는다
    const nickname = document.createElement("button");
    nickname.type = "button";
    nickname.classList.add("comment-nickname");
    nickname.textContent = comment.nickname;
    const mine = Number(comment.userId) === Number(userId);
    const adminCanBan = isAdmin && !mine;
    nickname.title = adminCanBan ? "회원 정지" : "@" + comment.nickname + " 언급하기";

    nickname.addEventListener("click", function () {
        if (adminCanBan) {
            openFeedBanModal(comment.userId, comment.nickname, {
                feedId: comment.feedId,
                commentId: comment.id,
                comment: comment
            });
        } else {
            mentionInReply(comment.nickname, item.closest(".comment-thread"), card);
        }
    });

    const content = document.createElement("span");
    content.classList.add("comment-content");
    fillCommentContent(content, comment.content);

    item.appendChild(nickname);
    item.appendChild(content);

    // 답글은 원 댓글에만 (답글에 답글은 닉네임을 눌러 언급한다)
    if (!comment.parentId && card.dataset.adminDeleted !== "true") {

        const replyButton = document.createElement("button");
        replyButton.type = "button";
        replyButton.classList.add("comment-reply-btn");
        replyButton.textContent = "답글 달기";

        replyButton.addEventListener("click", function () {
            startReply(item.closest(".comment-thread"), card);
        });

        item.appendChild(replyButton);
    }

    // 남의 댓글은 오른쪽 클릭 → "댓글 신고" 메뉴
    if (!mine) {

        item.classList.add("reportable");

        item.addEventListener("contextmenu", function (event) {
            event.preventDefault();
            showCommentContextMenu(event.clientX, event.clientY, comment);
        });

        // 휴대폰: 오른쪽 클릭이 없으므로 길게 누르면 같은 메뉴
        addLongPress(item, function (x, y) {
            showCommentContextMenu(x, y, comment);
        });
    }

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

            deleteComment(comment, item, list, card);
        });

        item.appendChild(deleteButton);
    }

    return item;
}


/* =========================================================
   댓글 오른쪽 클릭 메뉴 (남의 댓글만, 지금은 "댓글 신고" 하나)
   화면에 메뉴는 하나만 두고 위치와 대상 댓글만 바꿔 쓴다.
   바깥 클릭 / 스크롤 / Esc / 창 크기 변경이면 닫는다.
   ========================================================= */

let commentContextMenu = null;
let commentContextTarget = null;

function showCommentContextMenu(x, y, comment) {

    if (!commentContextMenu) {
        commentContextMenu = createCommentContextMenu();
    }

    commentContextTarget = comment;

    const menu = commentContextMenu;
    menu.hidden = false;

    // 화면 밖으로 나가지 않게 오른쪽 / 아래 끝이면 안쪽으로 붙인다
    const left = Math.min(x, window.innerWidth - menu.offsetWidth - 8);
    const top = Math.min(y, window.innerHeight - menu.offsetHeight - 8);

    menu.style.left = Math.max(8, left) + "px";
    menu.style.top = Math.max(8, top) + "px";

    menu.querySelector("button").focus();
}


/*
   길게 누르기 (터치 화면)
   - 0.5초 동안 손가락을 거의 움직이지 않으면 onLongPress(x, y)
   - 움직이면(스크롤) 취소
   - 길게 누른 뒤 손을 떼면 그 터치의 click은 막는다 (닉네임 / 답글 버튼이 눌리지 않게)
   안드로이드 크롬은 길게 누르면 contextmenu도 보내지만, 같은 메뉴를 같은 자리에 여는 거라 문제없다.
*/
const LONG_PRESS_MS = 500;
const LONG_PRESS_MOVE_LIMIT = 10;

function addLongPress(element, onLongPress) {

    let timer = null;
    let startX = 0;
    let startY = 0;
    let fired = false;

    function cancel() {
        clearTimeout(timer);
        timer = null;
    }

    element.addEventListener("touchstart", function (event) {

        if (event.touches.length !== 1) {
            cancel();
            return;
        }

        const touch = event.touches[0];
        startX = touch.clientX;
        startY = touch.clientY;
        fired = false;

        cancel();
        timer = setTimeout(function () {
            timer = null;
            fired = true;
            onLongPress(startX, startY);
        }, LONG_PRESS_MS);

    }, { passive: true });

    element.addEventListener("touchmove", function (event) {

        const touch = event.touches[0];

        if (Math.abs(touch.clientX - startX) > LONG_PRESS_MOVE_LIMIT
                || Math.abs(touch.clientY - startY) > LONG_PRESS_MOVE_LIMIT) {
            cancel();
        }
    }, { passive: true });

    element.addEventListener("touchend", function (event) {

        cancel();

        if (fired) {
            event.preventDefault();
        }
    });

    element.addEventListener("touchcancel", cancel);
}


function hideCommentContextMenu() {

    if (commentContextMenu) {
        commentContextMenu.hidden = true;
    }
    commentContextTarget = null;
}


function createCommentContextMenu() {

    const menu = document.createElement("div");
    menu.classList.add("comment-context-menu");
    menu.setAttribute("role", "menu");
    menu.hidden = true;

    const reportButton = document.createElement("button");
    reportButton.type = "button";
    reportButton.setAttribute("role", "menuitem");
    reportButton.textContent = "🚨 댓글 신고";

    reportButton.addEventListener("click", function () {

        const comment = commentContextTarget;
        hideCommentContextMenu();

        if (!comment) {
            return;
        }

        // 댓글마다 따로 신고된다 (작성자 확인과 댓글 앞부분 기록은 서버가 한다)
        openReportModal("/api/comments/" + comment.id + "/reports");
    });

    menu.appendChild(reportButton);
    document.body.appendChild(menu);

    // 메뉴 바깥을 누르면 닫는다 (메뉴 안 클릭은 버튼이 처리)
    document.addEventListener("mousedown", function (event) {
        if (!menu.hidden && !menu.contains(event.target)) {
            hideCommentContextMenu();
        }
    });

    document.addEventListener("keydown", function (event) {
        if (event.key === "Escape") {
            hideCommentContextMenu();
        }
    });

    window.addEventListener("scroll", hideCommentContextMenu, true);
    window.addEventListener("resize", hideCommentContextMenu);

    return menu;
}


/* "@닉네임"은 강조해서 보여 준다 (서버의 언급 규칙과 같게 공백 전까지, 나머지는 그대로 글자로) */
function fillCommentContent(element, text) {

    element.textContent = "";

    (text || "").split(/(@\S+)/).forEach(function (part) {

        if (part.charAt(0) === "@" && part.length > 1) {

            const mention = document.createElement("span");
            mention.classList.add("comment-mention");
            mention.textContent = part;

            element.appendChild(mention);

        } else if (part) {
            element.appendChild(document.createTextNode(part));
        }
    });
}


/* "답글 달기" → 이 묶음의 원 댓글에 답글, 입력창 위에 대상을 보여 준다 */
function startReply(thread, card) {

    const box = card.querySelector(".comment-box");
    const input = box.querySelector(".comment-input");
    const rootNickname = thread.dataset.nickname;

    box.dataset.replyTo = thread.dataset.commentId;
    box.querySelector(".comment-reply-target").textContent = rootNickname
            ? "@" + rootNickname + " 님에게 답글 남기는 중"
            : "답글 남기는 중";
    box.querySelector(".comment-reply-bar").hidden = false;

    input.placeholder = "답글을 입력하세요";
    input.focus();
}


/* 닉네임 클릭 → 그 묶음에 답글을 달면서 입력창 끝에 "@닉네임 "을 넣는다 (이미 있으면 그대로) */
function mentionInReply(nickname, thread, card) {

    startReply(thread, card);

    const input = card.querySelector(".comment-input");
    const mention = "@" + nickname + " ";

    if ((input.value + " ").indexOf(mention) === -1) {

        const needsSpace = input.value !== "" && !/\s$/.test(input.value);
        input.value = input.value + (needsSpace ? " " : "") + mention;
    }

    input.focus();
    input.setSelectionRange(input.value.length, input.value.length);
}


/* 답글 쓰기를 그만두고 일반 댓글 입력으로 돌아간다 */
function cancelReply(box) {

    delete box.dataset.replyTo;
    box.querySelector(".comment-reply-bar").hidden = true;
    box.querySelector(".comment-input").placeholder = "댓글을 입력하세요";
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


/* POST → 201 방금 쓴 댓글은 목록 끝에, 답글은 원 댓글의 답글 끝에 붙인다 */
function addComment(feedId, input, list, card) {

    const content = input.value.trim();

    if (content === "") {
        return;
    }

    const box = card.querySelector(".comment-box");
    const body = { content: content };

    if (box.dataset.replyTo) {
        body.parentId = Number(box.dataset.replyTo);
    }

    sendJson("POST", "/api/feeds/" + feedId + "/comments", body)
    .then(function (comment) {

        input.value = "";
        cancelReply(box);

        if (comment.parentId) {

            const thread = list.querySelector('.comment-thread[data-comment-id="' + comment.parentId + '"]');

            // 그 사이 원 댓글이 목록에서 사라졌으면 새로 불러온다
            if (!thread) {
                loadComments(feedId, list, card);
                return;
            }

            const repliesBox = thread.querySelector(".comment-replies");
            repliesBox.appendChild(createCommentItem(comment, feedId, list, card));
            repliesBox.hidden = false;

            updateReplyToggle(thread);
            updateCommentCount(list, card);
            return;
        }

        // 첫 댓글이면 "첫 댓글을 남겨보세요." 안내를 지운다
        if (!list.querySelector(".comment-thread")) {
            list.textContent = "";
        }

        list.appendChild(createCommentThread(comment, [], feedId, list, card));
        updateCommentCount(list, card);
    })
    .catch(function (error) {

        console.error("댓글 작성 오류:", error);
        alert(error.message);
    });
}


/*
   DELETE → 204 (서버와 같은 규칙으로 화면을 맞춘다)
   - 답글이 달린 댓글 : "삭제된 댓글입니다."로 바꾼다
   - 답글 : 그 줄만 지우고, 삭제된 원 댓글에 남은 답글이 없으면 묶음째 지운다
*/
function deleteComment(comment, item, list, card) {

    sendJson("DELETE", "/api/feeds/comments/" + comment.id)
        .then(function () {

            const thread = item.closest(".comment-thread");
            const repliesBox = thread.querySelector(".comment-replies");

            if (!comment.parentId) {

                if (repliesBox.querySelector(".comment-item")) {
                    delete thread.dataset.nickname;
                    item.replaceWith(createCommentItem(
                            Object.assign({}, comment, { deleted: true, content: null }), comment.feedId, list, card));
                } else {
                    thread.remove();
                }

            } else {

                item.remove();

                const rootDeleted = thread.firstElementChild.classList.contains("deleted");

                if (rootDeleted && !repliesBox.querySelector(".comment-item")) {
                    thread.remove();
                } else {
                    updateReplyToggle(thread);
                }
            }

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

    // 메뉴 바깥을 누르거나 Esc를 누르면 닫는다 
    document.addEventListener("click", closeFeedMenus); 
            
    document.addEventListener("keydown", function (event) {

        if (event.key === "Escape") {   
            closeFeedMenus();   
        }   
});      

    // 신고가 접수된 글은 내 피드에서 바로 뺀다 (서버도 숨김 처리한다)
    document.addEventListener("report:feed", function (event) {

    const card = findFeedCard(event.detail.feedId);

        if (card) {
            removeFeedCard(card);
        }
});
