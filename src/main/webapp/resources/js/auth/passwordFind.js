/* =========================================================
   비밀번호 찾기 (POST /api/auth/password/temp → { tempPassword })

   휴대폰 본인인증(identityVerify.js)을 마친 뒤, 이메일 + 인증한 번호가
   가입 정보와 맞으면 입력 화면을 숨기고 임시 비밀번호를 보여 준다.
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
    const phoneInput = form.elements["phone"];

    result.hidden = true;

    // identityVerify.js가 인증을 마치면 "true"로 바꾼다 (서버도 세션으로 다시 확인한다)
    if (phoneInput.dataset.verified !== "true") {
        result.textContent = "휴대폰 본인인증을 먼저 완료해 주세요.";
        result.className = "auth-error";
        result.hidden = false;
        return;
    }

    button.disabled = true;

    fetch(contextPath + "/api/auth/password/temp", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
            email: form.elements["email"].value.trim(),
            phone: phoneInput.value.replace(/[^0-9]/g, "")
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
