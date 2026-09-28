/* =========================================================
   환경설정 화면 (profile.js에서 옮겨 온 계정 관리)

   - 상태 조회 (카카오 계정 여부 / 휴면 여부) : GET /api/profile
   - 비밀번호 변경 / 휴면 / 탈퇴             : /api/account
   요청은 common.js의 sendJson, fetchJson
   ========================================================= */

const PROFILE_API = "/api/profile";
const ACCOUNT_API = "/api/account";


document.addEventListener("DOMContentLoaded", function () {

    document.getElementById("passwordForm").addEventListener("submit", function (event) {
        event.preventDefault();
        changePassword(this);
    });

    document.getElementById("pauseBtn").addEventListener("click", pauseAccount);
    document.getElementById("unpauseBtn").addEventListener("click", unpauseAccount);
    document.getElementById("withdrawBtn").addEventListener("click", withdrawAccount);

    loadAccountStatus();
});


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
