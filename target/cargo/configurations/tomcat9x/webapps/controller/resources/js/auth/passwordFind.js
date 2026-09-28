/* =========================================================
   비밀번호 찾기 (POST /api/auth/password/temp → { tempPassword })

   이메일 + 닉네임이 맞으면 입력 화면을 숨기고 임시 비밀번호를 보여 준다.
   로그인 전 화면이라 common.js를 쓰지 않는다.
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    const form = document.getElementById("passwordFindForm");

    form.addEventListener("submit", function (event) {
        event.preventDefault();
        findPassword(form);
    });
});


function findPassword(form) {

    const button = document.getElementById("passwordFindBtn");
    const result = document.getElementById("passwordFindResult");

    button.disabled = true;
    result.hidden = true;

    fetch(contextPath + "/api/auth/password/temp", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
            email: form.elements["email"].value.trim(),
            nickname: form.elements["nickname"].value.trim()
        })
    })
    .then(function (response) {

        return response.json()
            .catch(function () {
                return {};
            })
            .then(function (data) {

                if (!response.ok) {
                    throw new Error(data.message || "비밀번호를 찾지 못했습니다. (" + response.status + ")");
                }
                return data;
            });
    })
    .then(function (data) {

        document.getElementById("tempPassword").textContent = data.tempPassword;
        document.getElementById("findStep").hidden = true;
        document.getElementById("doneStep").hidden = false;
    })
    .catch(function (error) {

        result.textContent = error.message;
        result.className = "auth-error";
        result.hidden = false;
    })
    .finally(function () {

        button.disabled = false;
    });
}
