/* =========================================================
   환경설정 화면 (profile.js에서 옮겨 온 계정 관리)

   - 상태 조회 (카카오 계정 여부 / 휴면 여부) : GET /api/profile
   - 비밀번호 변경 / 휴면 / 탈퇴             : /api/account
   요청은 common.js의 sendJson, fetchJson
   ========================================================= */

const PROFILE_API = "/api/profile";
const ACCOUNT_API = "/api/account";
const BLOCK_API = "/api/blocks";


document.addEventListener("DOMContentLoaded", function () {

    document.getElementById("passwordForm").addEventListener("submit", function (event) {
        event.preventDefault();
        changePassword(this);
    });

    document.getElementById("pauseBtn").addEventListener("click", pauseAccount);
    document.getElementById("unpauseBtn").addEventListener("click", unpauseAccount);
    document.getElementById("withdrawBtn").addEventListener("click", withdrawAccount);

    document.getElementById("hideActivityToggle").addEventListener("change", function () {
        saveHideActivity(this);
    });

    // 차단 해제 버튼 (목록을 다시 그려도 동작하도록 부모에서 받는다)
    document.getElementById("blockedList").addEventListener("click", function (event) {

        const button = event.target.closest(".unblock-btn");

        if (!button) {
            return;
        }

        const item = button.closest(".blocked-item");

        unblockUser(item.dataset.userId, item.dataset.nickname, button);
    });

    loadAccountStatus();
    loadActivitySetting();
    loadBlockedUsers();
});


/* =========================================================
   접속 상태 숨기기 (골드 이상)
   GET /api/account/activity → { hidden, available }
   PUT /api/account/activity   { hidden } (켜기는 골드 이상, 아니면 403)

   구독이 끝나 켜 둔 값이 적용되지 않는 경우에도 끌 수는 있게 둔다
   ========================================================= */

function loadActivitySetting() {

    fetchJson(ACCOUNT_API + "/activity")
        .then(renderActivitySetting)
        .catch(function (error) {

            console.error("접속 상태 설정 오류:", error);
        });
}


function renderActivitySetting(setting) {

    const toggle = document.getElementById("hideActivityToggle");

    toggle.checked = setting.hidden && setting.available;
    toggle.disabled = !setting.available;

    document.getElementById("hideActivityLocked").hidden = setting.available;
}


function saveHideActivity(toggle) {

    const hidden = toggle.checked;
    const box = document.getElementById("hideActivityResult");

    toggle.disabled = true;

    sendJson("PUT", ACCOUNT_API + "/activity", { hidden: hidden })
        .then(function () {

            box.textContent = hidden
                ? "이제 다른 회원에게 접속 상태가 보이지 않아요."
                : "다시 접속 상태가 보여요.";
            box.className = "settings-message";
            box.hidden = false;
        })
        .catch(function (error) {

            toggle.checked = !hidden;

            if (error.status === 403) {
                confirmSubscription(error.message);
                return;
            }

            box.textContent = error.message;
            box.className = "settings-error";
            box.hidden = false;
        })
        .finally(function () {

            loadActivitySetting();
        });
}


function loadAccountStatus() {

    fetchJson(PROFILE_API)
        .then(function (profile) {

            document.getElementById("kakaoPasswordGuide").hidden = !profile.kakaoAccount;
            document.getElementById("passwordForm").hidden = profile.kakaoAccount;

            const paused = profile.status === "PAUSED";
            document.getElementById("pausedBox").hidden = !paused;
            document.getElementById("activeBox").hidden = paused;
        })
        .catch(function (error) {

            console.error("계정 상태 오류:", error);
        });
}


function showResult(message, success) {

    const box = document.getElementById("accountResult");

    box.textContent = message;
    box.className = success ? "settings-message" : "settings-error";
    box.hidden = false;
}


function changePassword(form) {

    const body = {
        currentPassword: form.elements["currentPassword"].value,
        newPassword: form.elements["newPassword"].value,
        newPasswordConfirm: form.elements["newPasswordConfirm"].value
    };

    sendJson("PUT", ACCOUNT_API + "/password", body)
        .then(function () {

            form.reset();
            showResult("비밀번호를 바꿨습니다.", true);
        })
        .catch(function (error) {

            showResult(error.message, false);
        });
}


function pauseAccount() {

    if (!confirm("휴면으로 바꿀까요? 다른 회원의 추천에 보이지 않게 됩니다.")) {
        return;
    }

    sendJson("PUT", ACCOUNT_API + "/pause")
        .then(function () {
            loadAccountStatus();
        })
        .catch(function (error) {
            alert(error.message);
        });
}


function unpauseAccount() {

    sendJson("DELETE", ACCOUNT_API + "/pause")
        .then(function () {
            loadAccountStatus();
        })
        .catch(function (error) {
            alert(error.message);
        });
}

/* =========================================================
   차단 유저 설정 (GET /api/blocks, DELETE /api/blocks/{userId})
   ========================================================= */

function loadBlockedUsers() {

    fetchJson(BLOCK_API)
        .then(function (users) {
            renderBlockedUsers(users);
        })
        .catch(function (error) {

            console.error("차단 목록 오류:", error);
            showBlockResult("차단 목록을 불러오지 못했어요.", false);
        });
}


function renderBlockedUsers(users) {

    const list = document.getElementById("blockedList");

    list.innerHTML = "";

    document.getElementById("blockedEmpty").hidden = users.length > 0;

    users.forEach(function (user) {

        const nickname = user.nickname || "알 수 없는 회원";

        const item = document.createElement("li");
        item.className = "blocked-item";
        item.dataset.userId = user.userId;
        item.dataset.nickname = nickname;

        const photo = document.createElement("img");
        photo.className = "blocked-photo";
        photo.alt = "";
        photo.src = avatarUrl(user.photoUrl, nickname);

        const info = document.createElement("div");
        info.className = "blocked-info";

        const name = document.createElement("div");
        name.className = "blocked-name";
        name.textContent = nickname;
        info.appendChild(name);

        const blockedAt = user.blockedAt ? new Date(user.blockedAt) : null;

        if (blockedAt && !isNaN(blockedAt.getTime())) {

            const date = document.createElement("div");
            date.className = "blocked-date";
            date.textContent = blockedAt.toLocaleDateString("ko-KR") + " 차단";
            info.appendChild(date);
        }

        const button = document.createElement("button");
        button.type = "button";
        button.className = "secondary-btn unblock-btn";
        button.textContent = "차단 해제";

        item.appendChild(photo);
        item.appendChild(info);
        item.appendChild(button);
        list.appendChild(item);
    });
}


function unblockUser(targetUserId, nickname, button) {

    if (!confirm(nickname + "님의 차단을 해제할까요?")) {
        return;
    }

    button.disabled = true;

    sendJson("DELETE", BLOCK_API + "/" + targetUserId)
        .then(function () {

            showBlockResult("차단을 해제했어요.", true);
            loadBlockedUsers();
        })
        .catch(function (error) {

            button.disabled = false;
            showBlockResult(error.message, false);
        });
}


function showBlockResult(message, success) {

    const box = document.getElementById("blockResult");

    box.textContent = message;
    box.className = success ? "settings-message" : "settings-error";
    box.hidden = false;
}


/* 탈퇴하면 서버가 로그아웃시키므로 로그인 화면으로 */
function withdrawAccount() {

    if (!confirm("정말 탈퇴할까요?")) {
        return;
    }

    sendJson("DELETE", ACCOUNT_API)
        .then(function () {
            location.href = contextPath + "/login?withdrawn";
        })
        .catch(function (error) {
            console.error("탈퇴 오류:", error);
            alert(error.message);
        });
}
