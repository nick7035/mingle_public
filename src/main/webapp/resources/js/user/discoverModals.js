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
    NOTICE: "📢",
    LIKE: "♥",
    FEED: "📝",
    FEED_LIKE: "❤",
    MATCH: "💬",
    GROUP_CHAT: "👥"
};

let modalLastNotificationId = 0;
let modalLoadingNotifications = false;
let modalHasMoreNotifications = true;
let modalNotificationsLoadedOnce = false;


/* refresh : 새 알림이 왔을 때(토스트 클릭) 목록을 처음부터 다시 불러온다 */
function openNotificationModal(refresh) {

    openModal("notificationModal");

    if (refresh && modalNotificationsLoadedOnce && !modalLoadingNotifications) {

        document.getElementById("modalNotificationList").innerHTML = "";

        modalLastNotificationId = 0;
        modalHasMoreNotifications = true;
        modalNotificationsLoadedOnce = false;
    }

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

    // 공지는 제목 앞에 [공지] (누르면 팝업으로 내용)
    if (notification.type === "NOTICE") {

        item.classList.add("notice");

        const tag = document.createElement("span");
        tag.classList.add("modal-notification-notice-tag");
        tag.textContent = "[공지] ";

        content.prepend(tag);
    }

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

    if (notification.type === "GROUP_CHAT" && notification.targetId) {
        return groupChatUrl(notification.targetId);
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

            // 공지는 제목 / 내용을 팝업으로 (common.js, 알림 모달 위에 뜬다)
            if (notification.type === "NOTICE") {
                openNoticePopup(notification.targetId);
            }

            // 문의 답변 알림(targetId = 문의 id) → 고객센터 모달의 내 문의
            if (notification.type === "SYSTEM" && notification.targetId) {
                closeModal("notificationModal");
                openSupportModal();
            }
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
   초기화
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    const supportBtn = document.getElementById("openSupportModalBtn");
    const notificationBtn = document.getElementById("openNotificationModalBtn");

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

    // 옛 /notifications, /support 주소나 모달이 없는 화면의 토스트에서 오면
    // ?openNotifications / ?openSupport 가 붙어 온다 (NotificationController / SupportController / common.js)
    const params = new URLSearchParams(location.search);

    if (params.has("openNotifications") && document.getElementById("notificationModal")) {

        history.replaceState(null, "", location.pathname);
        openNotificationModal();

    } else if (params.has("openSupport") && document.getElementById("supportModal")) {

        history.replaceState(null, "", location.pathname);
        openSupportModal();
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
});
