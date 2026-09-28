/* =========================================================
   알림함 (안 읽은 알림만)

   GET /api/notifications?lastId= → 안 읽은 알림 (최근 순, 서버가 정한 개수씩)
   아래로 스크롤하면 마지막으로 받은 id보다 오래된 것을 이어서 받는다.

   알림은 눌렀을 때만 읽음 처리한다 (PUT /api/notifications/{id}/read).
   → 갈 곳이 있으면 그 화면으로, 없으면(운영 알림) 목록에서 바로 뺀다.
   알림함을 거치지 않고 채팅방 / 채팅 목록 / 피드 글을 직접 열어도 그 화면이 읽음 처리한다.
   ========================================================= */

const NOTIFICATION_ICONS = {
    SYSTEM: "🎁",
    NOTICE: "📢",
    LIKE: "♥",
    FEED: "📝",
    FEED_LIKE: "❤",
    MATCH: "💬"
};

// 마지막으로 받은 알림 id (0이면 아직 못 받음)
let lastNotificationId = 0;

let loadingNotifications = false;

let hasMoreNotifications = true;


document.addEventListener("DOMContentLoaded", function () {

    // 로그인하지 않았으면 common.js가 로그인 화면으로 보냄
    if (!userId) {
        return;
    }

    loadNotifications();
    onScrollToBottom(loadNotifications);
});


/* =========================================================
   목록
   ========================================================= */

function loadNotifications() {

    if (loadingNotifications || !hasMoreNotifications) {
        return;
    }

    loadingNotifications = true;

    fetchJson("/api/notifications?lastId=" + lastNotificationId)
        .then(function (notifications) {

            const list = document.getElementById("notificationList");

            notifications.forEach(function (notification) {
                list.appendChild(createNotificationItem(notification));
            });

            if (notifications.length > 0) {
                lastNotificationId = notifications[notifications.length - 1].id;
            }

            // 서버가 한 번에 주는 개수(20)보다 적게 왔으면 더 없다
            hasMoreNotifications = notifications.length >= 20;

            if (!list.querySelector(".notification-item")) {
                list.textContent = "새 알림이 없습니다.";
            }

        })
        .catch(function (error) {

            console.error("알림 조회 오류:", error);
        })
        .finally(function () {

            loadingNotifications = false;
        });
}


function createNotificationItem(notification) {

    const item =
        document.createElement("div");

    item.classList.add("notification-item");


    const icon =
        document.createElement("div");

    icon.classList.add("notification-item-icon");
    icon.textContent = NOTIFICATION_ICONS[notification.type] || "🔔";

    const body =
        document.createElement("div");

    body.classList.add("notification-item-body");

    const content =
        document.createElement("div");

    content.classList.add("notification-item-content");
    content.textContent = notification.content;

    // 공지는 제목 앞에 [공지] (누르면 팝업으로 내용)
    if (notification.type === "NOTICE") {

        item.classList.add("notice");

        const tag = document.createElement("span");
        tag.classList.add("notification-notice-tag");
        tag.textContent = "[공지] ";

        content.prepend(tag);
    }

    const time =
        document.createElement("div");

    time.classList.add("notification-item-time");
    time.textContent = formatDate(notification.createdAt) + " " + formatTime(notification.createdAt);

    if (notification.read) {
        item.classList.add("read");
        time.textContent += " · 읽음";
    }

    body.appendChild(content);
    body.appendChild(time);

    const deleteBtn =
        document.createElement("button");

    deleteBtn.type = "button";
    deleteBtn.classList.add("notification-item-delete");
    deleteBtn.setAttribute("aria-label", "알림 삭제");
    deleteBtn.textContent = "✕";

    deleteBtn.addEventListener("click", function (event) {
        event.stopPropagation();
        deleteNotification(notification, item);
    });

    item.appendChild(icon);
    item.appendChild(body);
    item.appendChild(deleteBtn);

    item.classList.add("clickable");

    item.addEventListener("click", function () {
        openNotification(notification, item);
    });

    return item;
}


/* 눌렀을 때 갈 곳 (MATCH는 채팅방, LIKE는 받은 좋아요가 있는 채팅 목록, FEED / FEED_LIKE는 그 글, SYSTEM은 없음) */
function getNotificationLink(notification) {

    if (notification.type === "MATCH" && notification.targetId) {
        return chatRoomUrl(notification.targetId);
    }

    if (notification.type === "LIKE") {
        return chatListUrl();
    }

    if ((notification.type === "FEED" || notification.type === "FEED_LIKE") && notification.targetId) {
        return feedUrl(notification.targetId);
    }

    // 운영 알림 중 고객 문의 답변 (targetId = 문의 번호)
    if (notification.type === "SYSTEM" && notification.targetId) {
        return contextPath + "/support";
    }

    return null;
}


/* =========================================================
   알림 누름 → 읽음 처리 후 이동
   PUT /api/notifications/{id}/read
   읽음 처리가 실패해도 이동은 한다 (알림은 다음에 다시 보인다)
   ========================================================= */

function openNotification(notification, item) {

    const link =
        getNotificationLink(notification);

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
                item.querySelector(".notification-item-time").textContent += " · 읽음";
            }

            loadNotificationSummary();

            // 공지는 제목 / 내용을 팝업으로 (common.js)
            if (notification.type === "NOTICE") {
                openNoticePopup(notification.targetId);
            }
        });
}


/* × 버튼: 알림을 완전히 지운다 (DELETE /api/notifications/{id}) */
function deleteNotification(notification, item) {

    sendJson("DELETE", "/api/notifications/" + notification.id)
        .then(function () {

            item.remove();

            const list = document.getElementById("notificationList");

            if (!list.querySelector(".notification-item")) {
                list.textContent = "새 알림이 없습니다.";
            }

            loadNotificationSummary();
        })
        .catch(function (error) {

            console.error("알림 삭제 오류:", error);
        });
}
