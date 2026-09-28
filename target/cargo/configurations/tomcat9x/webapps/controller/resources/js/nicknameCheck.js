/* =========================================================
   닉네임 중복 확인 (회원가입 / 카카오 가입 / 프로필 수정)

   GET /api/auth/nickname-check?nickname= → { available, message }
   로그인 없이도 부를 수 있고, 로그인한 상태면 지금 내 닉네임은 사용 가능으로 나온다.
   최종 확인은 가입 / 저장할 때 서버가 다시 한다.

   페이지에 필요한 요소
   - #nickname            닉네임 입력칸
   - #nicknameCheckBtn    확인 버튼
   - #nicknameCheckResult 결과 문구
   - contextPath 전역 변수
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    const input = document.getElementById("nickname");
    const button = document.getElementById("nicknameCheckBtn");
    const result = document.getElementById("nicknameCheckResult");

    if (!input || !button || !result) {
        return;
    }

    // 닉네임을 고치면 이전 확인 결과는 지운다
    input.addEventListener("input", function () {
        showResult(result, "", null);
    });

    button.addEventListener("click", function () {

        const nickname = input.value.trim();

        if (nickname === "") {
            showResult(result, "닉네임을 입력해 주세요.", false);
            return;
        }

        button.disabled = true;

        fetch(contextPath + "/api/auth/nickname-check?nickname=" + encodeURIComponent(nickname))
            .then(function (response) {

                return response.json().then(function (data) {

                    if (!response.ok) {
                        throw new Error(data.message || "확인하지 못했습니다.");
                    }
                    return data;
                });
            })
            .then(function (data) {

                showResult(result, data.message, data.available);
            })
            .catch(function (error) {

                showResult(result, error.message, false);
            })
            .finally(function () {

                button.disabled = false;
            });
    });
});


function showResult(element, message, available) {

    element.textContent = message;
    element.classList.toggle("ok", available === true);
    element.classList.toggle("fail", available === false);
}
