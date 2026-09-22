/* =========================================================
   사이드바의 "알림 및 공지사항" / "고객센터"를 모달로 연다
   (standalone /notifications, /support 화면과 같은 API를 쓴다)
   ========================================================= */

function openModal(modalId) {
    document.getElementById(modalId).classList.add("show");
}

function closeModal(modalId) {
    document.getElementById(modalId).classList.remove("show");
}


/* =========================================================
   알림 및 공지사항 (안 읽은 알림만, notification/notificationList.js와 같은 규칙)
   ========================================================= */

const MODAL_NOTIFICATION_ICONS = {
    SYSTEM: "🎁",
    LIKE: "♥",
    FEED: "📝",
    FEED_LIKE: "❤",
    MATCH: "💬"
};

let modalLastNotificationId = 0;
let modalLoadingNotifications = false;
let modalHasMoreNotifications = true;
let modalNotificationsLoadedOnce = false;


function openNotificationModal() {

    openModal("notificationModal");

    // 한 번 불러온 뒤로는 다시 열 때마다 새로 불러오지 않는다 (읽어서 빠진 목록이 유지됨)
    if (!modalNotificationsLoadedOnce) {
        loadModalNotifications();
    }
}


function loadModalNotifications() {

    if (modalLoadingNotifications || !modalHasMoreNotifications) {
        return;
    }

    modalLoadingNotifications = true;

    fetchJson("/api/notifications?lastId=" + modalLastNotificationId)
        .then(function (notifications) {

            modalNotificationsLoadedOnce = true;

            const list = document.getElementById("modalNotificationList");

            notifications.forEach(function (notification) {
                list.appendChild(createModalNotificationItem(notification));
            });

            if (notifications.length > 0) {
                modalLastNotificationId = notifications[notifications.length - 1].id;
            }

            modalHasMoreNotifications = notifications.length >= 20;

            if (!list.querySelector(".modal-notification-item")) {

                const empty = document.createElement("p");
                empty.classList.add("modal-notification-empty");
                empty.textContent = "새 알림이 없습니다.";

                list.appendChild(empty);
            }
        })
        .catch(function (error) {

            console.error("알림 조회 오류:", error);
        })
        .finally(function () {

            modalLoadingNotifications = false;
        });
}


function createModalNotificationItem(notification) {

    const item = document.createElement("div");
    item.classList.add("modal-notification-item");

    const icon = document.createElement("div");
    icon.classList.add("modal-notification-icon");
    icon.textContent = MODAL_NOTIFICATION_ICONS[notification.type] || "🔔";

    const body = document.createElement("div");
    body.classList.add("modal-notification-body");

    const content = document.createElement("div");
    content.classList.add("modal-notification-content");
    content.textContent = notification.content;

    const time = document.createElement("div");
    time.classList.add("modal-notification-time");
    time.textContent = formatDate(notification.createdAt) + " " + formatTime(notification.createdAt);

    if (notification.read) {
        item.classList.add("read");
        time.textContent += " · 읽음";
    }

    body.appendChild(content);
    body.appendChild(time);

    const deleteBtn = document.createElement("button");
    deleteBtn.type = "button";
    deleteBtn.classList.add("modal-notification-delete");
    deleteBtn.setAttribute("aria-label", "알림 삭제");
    deleteBtn.textContent = "✕";

    deleteBtn.addEventListener("click", function (event) {
        event.stopPropagation();
        deleteModalNotification(notification, item);
    });

    item.appendChild(icon);
    item.appendChild(body);
    item.appendChild(deleteBtn);

    item.addEventListener("click", function () {
        openModalNotification(notification, item);
    });

    return item;
}


function showModalNotificationEmpty() {

    const list = document.getElementById("modalNotificationList");

    if (list.querySelector(".modal-notification-item")) {
        return;
    }

    const empty = document.createElement("p");
    empty.classList.add("modal-notification-empty");
    empty.textContent = "새 알림이 없습니다.";

    list.appendChild(empty);
}


/* × 버튼: 알림을 완전히 지운다 (DELETE /api/notifications/{id}) */
function deleteModalNotification(notification, item) {

    sendJson("DELETE", "/api/notifications/" + notification.id)
        .then(function () {

            item.remove();
            showModalNotificationEmpty();
            loadNotificationSummary();
        })
        .catch(function (error) {

            console.error("알림 삭제 오류:", error);
        });
}


function getModalNotificationLink(notification) {

    if (notification.type === "MATCH" && notification.targetId) {
        return chatRoomUrl(notification.targetId);
    }

    if (notification.type === "LIKE") {
        return chatListUrl();
    }

    if ((notification.type === "FEED" || notification.type === "FEED_LIKE") && notification.targetId) {
        return feedUrl(notification.targetId);
    }

    if (notification.type === "SYSTEM" && notification.targetId) {
        return contextPath + "/support";
    }

    return null;
}


function openModalNotification(notification, item) {

    const link = getModalNotificationLink(notification);

    sendJson("PUT", "/api/notifications/" + notification.id + "/read")
        .catch(function (error) {

            console.error("알림 읽음 처리 오류:", error);
        })
        .then(function () {

            if (link) {
                location.href = link;
                return;
            }

            // 읽어도 목록에서 빼지 않고 읽음 표시만 한다 (지우려면 × 버튼)
            if (!item.classList.contains("read")) {

                item.classList.add("read");
                item.querySelector(".modal-notification-time").textContent += " · 읽음";
            }

            loadNotificationSummary();
        });
}


/* 아래로 스크롤하면 이전 알림 이어서 (모달 안 스크롤에서만 동작) */
function initModalNotificationScroll() {

    const body = document.getElementById("modalNotificationBody");

    if (!body) {
        return;
    }

    body.addEventListener("scroll", function () {

        if (this.scrollTop + this.clientHeight >= this.scrollHeight - 80) {
            loadModalNotifications();
        }
    });
}


/* =========================================================
   고객센터 (분류 / 문의 작성 / 내 문의, support/support.js와 같은 API)
   ========================================================= */

const MODAL_SUPPORT_API = "/api/support/tickets";

let modalSupportLoadedOnce = false;


function openSupportModal() {

    openModal("supportModal");

    if (!modalSupportLoadedOnce) {

        modalSupportLoadedOnce = true;
        loadModalSupportCategories();
        loadModalMyTickets();
    }
}


function loadModalSupportCategories() {

    fetchJson("/api/support/categories")
        .then(function (categories) {

            const select = document.getElementById("modalCategory");

            categories.forEach(function (category) {

                const option = document.createElement("option");
                option.value = category.code;
                option.textContent = category.name;

                select.appendChild(option);
            });
        })
        .catch(function (error) {

            console.error("문의 분류 오류:", error);
        });
}


function loadModalMyTickets() {

    fetchJson(MODAL_SUPPORT_API)
        .then(function (tickets) {

            const list = document.getElementById("modalTicketList");

            list.querySelectorAll(".ticket").forEach(function (card) {
                card.remove();
            });

            // createTicketCard는 support/supportTicket.js가 정의한다 (회원/관리자 화면 공용)
            tickets.forEach(function (ticket) {
                list.appendChild(createTicketCard(ticket, false));
            });

            document.getElementById("modalTicketEmpty").hidden = tickets.length > 0;
        })
        .catch(function (error) {

            console.error("문의 목록 오류:", error);
        });
}


function createModalTicket(form) {

    const button = document.getElementById("modalTicketSubmitBtn");
    button.disabled = true;

    sendJson("POST", MODAL_SUPPORT_API, {
        category: form.elements["category"].value,
        title: form.elements["title"].value.trim(),
        content: form.elements["content"].value.trim()
    })
        .then(function () {

            form.reset();
            showModalTicketResult("문의를 접수했습니다. 답변이 등록되면 알림으로 알려 드릴게요.", true);

            loadModalMyTickets();
        })
        .catch(function (error) {

            showModalTicketResult(error.message, false);
        })
        .finally(function () {

            button.disabled = false;
        });
}


function showModalTicketResult(message, success) {

    const box = document.getElementById("modalTicketResult");

    box.textContent = message;
    box.classList.toggle("success", success);
    box.classList.toggle("error", !success);
    box.hidden = false;
}


/* =========================================================
   전체 메시지 보기 (메시지가 있는 대화 전체 + 새로운 매칭)
   ========================================================= */

let allMessagesLoadedOnce = false;
let allMessagesLoading = false;
let allMessagesHasMore = true;
let allMessagesPage = 0;


function openAllMessagesModal() {

    openModal("allMessagesModal");

    if (!allMessagesLoadedOnce) {

        allMessagesLoadedOnce = true;
        loadAllMessages();
        loadNewMatches();
    }
}


function loadAllMessages() {

    if (allMessagesLoading || !allMessagesHasMore) {
        return;
    }

    allMessagesLoading = true;

    fetchJson("/api/chats?section=MESSAGES&page=" + (allMessagesPage + 1))
        .then(function (data) {

            const list = document.getElementById("allMessagesList");

            data.items.forEach(function (match) {
                list.appendChild(createAllMessagesItem(match));
            });

            allMessagesPage = data.page;
            allMessagesHasMore = data.hasNext;

            document.getElementById("allMessagesEmpty").hidden =
                list.querySelector(".all-messages-item") !== null;
        })
        .catch(function (error) {

            console.error("전체 메시지 조회 오류:", error);
        })
        .finally(function () {

            allMessagesLoading = false;
        });
}


function createAllMessagesItem(match) {

    const item = document.createElement("a");

    item.classList.add("all-messages-item");
    item.classList.toggle("unread", match.unreadCount > 0);
    item.href = chatRoomUrl(match.matchId);
    item.dataset.nickname = (match.nickname || "").toLowerCase();

    const avatar = document.createElement("div");
    avatar.classList.add("all-messages-avatar");

    const image = document.createElement("img");
    image.src = avatarUrl(match.photoUrl, match.nickname);
    image.alt = match.nickname || "프로필";

    avatar.appendChild(image);

    if (match.unreadCount > 0 || match.newMatch) {

        const dot = document.createElement("span");
        dot.classList.add("avatar-dot");

        avatar.appendChild(dot);
    }

    const text = document.createElement("div");
    text.classList.add("all-messages-text");

    const nameRow = document.createElement("div");
    nameRow.classList.add("all-messages-name");

    const name = document.createElement("span");
    name.textContent = match.nickname || "";

    const time = document.createElement("span");
    time.classList.add("all-messages-time");
    time.textContent = match.lastMessageAt ? formatTime(match.lastMessageAt) : "";

    nameRow.appendChild(name);
    nameRow.appendChild(time);

    const preview = document.createElement("div");
    preview.classList.add("all-messages-preview");
    preview.textContent = match.newMatch
        ? "매칭 성사! 인사를 건네보세요"
        : (match.lastMessage || "");

    text.appendChild(nameRow);
    text.appendChild(preview);

    item.appendChild(avatar);
    item.appendChild(text);

    // 클릭하면 이 모달을 닫고 옆에 채팅 패널을 연다 (discoverChat.js)
    item.addEventListener("click", function (event) {

        event.preventDefault();
        closeModal("allMessagesModal");

        if (typeof openChatPanel === "function") {
            openChatPanel(match.matchId, match.nickname, match.photoUrl);
        } else {
            location.href = chatRoomUrl(match.matchId);
        }
    });

    return item;
}


/* 스크롤하면 이어서 (모달 안 스크롤 리스트 안에서만) */
function initAllMessagesScroll() {

    const list = document.getElementById("allMessagesList");

    if (!list) {
        return;
    }

    list.addEventListener("scroll", function () {

        if (this.scrollTop + this.clientHeight >= this.scrollHeight - 60) {
            loadAllMessages();
        }
    });
}


function loadNewMatches() {

    fetchJson("/api/chats?section=NEW&page=1")
        .then(function (data) {

            const list = document.getElementById("newMatchesList");
            const divider = document.getElementById("newMatchesDivider");

            data.items.forEach(function (match) {
                list.appendChild(createNewMatchItem(match));
            });

            divider.hidden = data.items.length === 0;
        })
        .catch(function (error) {

            console.error("새로운 매칭 조회 오류:", error);
        });
}


function createNewMatchItem(match) {

    const item = document.createElement("div");
    item.classList.add("new-match-item");

    const avatar = document.createElement("div");
    avatar.classList.add("new-match-avatar");

    const image = document.createElement("img");
    image.src = avatarUrl(match.photoUrl, match.nickname);
    image.alt = match.nickname || "프로필";

    avatar.appendChild(image);

    if (match.unseen) {

        const dot = document.createElement("span");
        dot.classList.add("avatar-dot");

        avatar.appendChild(dot);
    }

    const name = document.createElement("div");
    name.classList.add("new-match-name");
    name.textContent = match.nickname || "";

    item.appendChild(avatar);
    item.appendChild(name);

    item.addEventListener("click", function () {

        closeModal("allMessagesModal");

        if (typeof openChatPanel === "function") {
            openChatPanel(match.matchId, match.nickname, match.photoUrl);
        } else {
            location.href = chatRoomUrl(match.matchId);
        }
    });

    return item;
}


/* 이름으로 필터 (지금까지 불러온 것 안에서만, 클라이언트 쪽 검색) */
function initAllMessagesSearch() {

    const input = document.getElementById("allMessagesSearch");

    if (!input) {
        return;
    }

    input.addEventListener("input", function () {

        const keyword = input.value.trim().toLowerCase();

        document.querySelectorAll("#allMessagesList .all-messages-item").forEach(function (item) {

            item.hidden = keyword !== "" && !item.dataset.nickname.includes(keyword);
        });
    });
}


/* =========================================================
   초기화
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    const supportBtn = document.getElementById("openSupportModalBtn");
    const notificationBtn = document.getElementById("openNotificationModalBtn");
    const allMessagesBtn = document.getElementById("openAllMessagesBtn");

    if (supportBtn) {

        supportBtn.addEventListener("click", function (event) {
            event.preventDefault();
            openSupportModal();
        });
    }

    if (notificationBtn) {

        notificationBtn.addEventListener("click", function (event) {
            event.preventDefault();
            openNotificationModal();
        });
    }

    if (allMessagesBtn) {

        allMessagesBtn.addEventListener("click", function (event) {
            event.preventDefault();
            location.href = chatListUrl();
        });
    }

    document.querySelectorAll("[data-close-modal]").forEach(function (button) {

        button.addEventListener("click", function () {
            closeModal(button.dataset.closeModal);
        });
    });

    // 모달 바깥쪽을 클릭하면 닫기
    document.querySelectorAll(".app-modal").forEach(function (modal) {

        modal.addEventListener("click", function (event) {

            if (event.target === modal) {
                modal.classList.remove("show");
            }
        });
    });

    const ticketForm = document.getElementById("modalTicketForm");

    if (ticketForm) {

        ticketForm.addEventListener("submit", function (event) {
            event.preventDefault();
            createModalTicket(ticketForm);
        });
    }

    initModalNotificationScroll();
    initAllMessagesScroll();
    initAllMessagesSearch();
});
