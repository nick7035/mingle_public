/* =========================================================
   알림함 (안 읽은 알림만)

   GET /api/notifications?lastId= → 안 읽은 알림 (최근 순, 서버가 정한 개수씩)
   아래로 스크롤하면 마지막으로 받은 id보다 오래된 것을 이어서 받는다.

   화면에 보여 준 운영 알림 / 피드 댓글 / 피드 좋아요(SYSTEM / FEED / FEED_LIKE)는 바로 읽음 처리한다.
   → 다음에 알림함을 열면 목록에서 빠진다.
   좋아요 / 매칭 / 채팅은 각자 보는 곳에서 읽음 처리한다.
   (좋아요 = 채팅 목록을 열 때, 매칭 / 채팅 = 그 채팅방을 열 때)
   ========================================================= */

const NOTIFICATION_ICONS = {
    SYSTEM: "🎁",
    LIKE: "♥",
    FEED: "📝",
    FEED_LIKE: "❤",
    MATCH: "💬",
    CHAT: "✉"
};

// 알림함에서 바로 읽음 처리하는 종류 (서버 updateNotificationsRead와 같은 값)
const READ_ON_VIEW_TYPES = ["SYSTEM", "FEED", "FEED_LIKE"];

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
    initNotificationScroll();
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

            readViewedNotifications(notifications);
        })
        .catch(function (error) {

            console.error("알림 조회 오류:", error);
        })
        .finally(function () {

            loadingNotifications = false;
        });
}


/* 화면 아래에 가까워지면 다음 페이지 */
function initNotificationScroll() {

    window.addEventListener("scroll", function () {

        const bottom =
            window.innerHeight + window.scrollY >= document.body.offsetHeight - 100;

        if (bottom) {
            loadNotifications();
        }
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

    const time =
        document.createElement("div");

    time.classList.add("notification-item-time");
    time.textContent = formatDate(notification.createdAt) + " " + formatTime(notification.createdAt);

    body.appendChild(content);
    body.appendChild(time);

    item.appendChild(icon);
    item.appendChild(body);

    const link =
        getNotificationLink(notification);

    if (link) {

        item.classList.add("clickable");

        item.addEventListener("click", function () {
            location.href = link;
        });
    }

    return item;
}


/* 눌렀을 때 갈 곳 (MATCH / CHAT은 채팅방, LIKE는 받은 좋아요가 있는 채팅 목록, FEED / FEED_LIKE는 그 글, SYSTEM은 없음) */
function getNotificationLink(notification) {

    if ((notification.type === "MATCH" || notification.type === "CHAT") && notification.targetId) {
        return contextPath + "/chat/room?matchId=" + notification.targetId;
    }

    if (notification.type === "LIKE") {
        return contextPath + "/chat/list";
    }

    if ((notification.type === "FEED" || notification.type === "FEED_LIKE") && notification.targetId) {
        return contextPath + "/feeds?feedId=" + notification.targetId;
    }

    return null;
}


/* =========================================================
   보여 준 알림 읽음 PUT /api/notifications/read { ids }
   ========================================================= */

function readViewedNotifications(notifications) {

    const ids = notifications
        .filter(function (notification) {
            return READ_ON_VIEW_TYPES.indexOf(notification.type) >= 0;
        })
        .map(function (notification) {
            return notification.id;
        });

    if (ids.length === 0) {
        return;
    }

    sendJson("PUT", "/api/notifications/read", { ids: ids })
        .then(function () {

            loadNotificationSummary();
        })
        .catch(function (error) {

            console.error("알림 읽음 처리 오류:", error);
        });
}
