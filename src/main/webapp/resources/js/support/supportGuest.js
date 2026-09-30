/* =========================================================
   로그인 전 고객센터 (POST /api/support/guest/tickets → 201)

   정지된 회원처럼 로그인할 수 없는 사람이 이메일을 남기고 문의한다.
   접수되면 입력 화면을 숨기고 완료 안내를 보여 준다.
   로그인 전 화면이라 common.js를 쓰지 않는다.
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    const form = document.getElementById("supportGuestForm");
    const content = form.elements["content"];
    const count = document.getElementById("contentCount");

    content.addEventListener("input", function () {
        count.textContent = content.value.length;
    });

    form.addEventListener("submit", function (event) {
        event.preventDefault();
        sendGuestTicket(form);
    });
});


function sendGuestTicket(form) {

    const button = document.getElementById("supportGuestBtn");
    const result = document.getElementById("supportGuestResult");

    button.disabled = true;
    result.hidden = true;

    fetch(contextPath + "/api/support/guest/tickets", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
            category: form.elements["category"].value,
            email: form.elements["email"].value.trim(),
            content: form.elements["content"].value.trim()
        })
    })
    .then(function (response) {

        if (response.ok) {
            return;
        }

        return response.json()
            .catch(function () {
                return {};
            })
            .then(function (data) {
                throw new Error(data.message || "문의를 보내지 못했습니다. (" + response.status + ")");
            });
    })
    .then(function () {

        document.getElementById("writeStep").hidden = true;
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
