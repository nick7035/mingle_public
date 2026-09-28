/* =========================================================
   이메일 로그인 (POST /api/auth/login → { userId, restored })

   성공하면 서버 세션에 로그인되고,
   휴면 / 탈퇴에서 복구되었으면 프로필(안내 문구), 아니면 추천 화면으로 간다.
   로그인 전 화면이라 common.js를 쓰지 않는다.
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    const form = document.getElementById("loginForm");

    form.addEventListener("submit", function (event) {
        event.preventDefault();
        login(form);
    });
});


function login(form) {

    const button = document.getElementById("loginBtn");
    const result = document.getElementById("loginResult");

    button.disabled = true;

    fetch(contextPath + "/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
            email: form.elements["email"].value.trim(),
            password: form.elements["password"].value
        })
    })
    .then(function (response) {

        return response.json()
            .catch(function () {
                return {};
            })
            .then(function (data) {

                if (!response.ok) {
                    throw new Error(data.message || "로그인하지 못했습니다. (" + response.status + ")");
                }
                return data;
            });
    })
    .then(function (data) {

        location.href = contextPath + (data.restored ? "/profile" : "/users/list");
    })
    .catch(function (error) {

        form.elements["password"].value = "";

        result.textContent = error.message;
        result.className = "auth-error";
        result.hidden = false;

        button.disabled = false;
    });
}
