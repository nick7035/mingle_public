/* =========================================================
   회원가입 / 카카오 가입 (JSON으로 보내고 성공하면 이동)

   화면에 필요한 것
   - #signupForm, #signupBtn, #signupResult
   - contextPath, signupApi(보낼 API), signupDoneUrl(성공 후 이동할 곳) 전역 변수
   - #interestList (관심사 체크박스, GET /api/interests)
   - profileForm.js (readProfileForm, renderInterests, showFormResult)

   로그인 전 화면이라 common.js를 쓰지 않는다 (로그인하지 않으면 로그인 화면으로 보내기 때문)
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    const form = document.getElementById("signupForm");

    form.addEventListener("submit", function (event) {
        event.preventDefault();
        signup(form);
    });

    renderInterests([]);
});


function signup(form) {

    const phoneField = form.elements["phone"];
    if (phoneField && phoneField.dataset.verified !== "true") {
        showFormResult("signupResult", "휴대폰 본인인증을 완료해 주세요.", false);
        return;
    }

    const minInterests = (typeof INTEREST_MIN_COUNT === "number") ? INTEREST_MIN_COUNT : 3;
    const checkedInterests = form.querySelectorAll(
        "input[name='interestIds']:checked, input[name='customInterestNames']:checked"
    ).length;

    if (checkedInterests < minInterests) {
        showFormResult("signupResult", "관심사를 " + minInterests + "개 이상 선택해 주세요.", false);
        return;
    }

    const button = document.getElementById("signupBtn");
    button.disabled = true;

    fetch(contextPath + signupApi, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(readProfileForm(form))
    })
    .then(function (response) {

        if (response.ok) {
            location.href = contextPath + signupDoneUrl;
            return;
        }

        return response.json()
            .catch(function () {
                return {};
            })
            .then(function (data) {
                throw new Error(data.message || "가입하지 못했습니다. (" + response.status + ")");
            });
    })
    .catch(function (error) {

        // 비밀번호는 다시 입력하게 비운다
        ["password", "passwordConfirm"].forEach(function (name) {
            if (form.elements[name]) {
                form.elements[name].value = "";
            }
        });

        showFormResult("signupResult", error.message, false);
        button.disabled = false;
    });
}
