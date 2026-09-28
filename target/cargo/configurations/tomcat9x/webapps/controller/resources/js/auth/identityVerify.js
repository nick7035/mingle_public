/* =========================================================
   휴대폰 본인인증 (옥토모 MO 방식)
   (WEB-INF/views/include/identityVerification.jsp와 함께 쓴다)

   - POST /api/auth/phone/start   { phone } → { code, targetNumber, expiresInSeconds }
   - POST /api/auth/phone/confirm { phone } → 204
   - 인증이 끝나야 #phone.dataset.verified가 "true"가 된다.
     signup.js는 제출 전에 이 값을 확인한다.

   페이지에 필요한 요소
   - #phone, #phoneStartBtn, #phoneVerifyBox, #phoneTargetNumber,
     #phoneVerifyCode, #phoneVerifyTimer, #phoneConfirmBtn, #phoneVerifyResult
   - contextPath 전역 변수
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    const phoneInput = document.getElementById("phone");
    const startBtn = document.getElementById("phoneStartBtn");
    const confirmBtn = document.getElementById("phoneConfirmBtn");
    const verifyBox = document.getElementById("phoneVerifyBox");
    const targetNumberEl = document.getElementById("phoneTargetNumber");
    const codeEl = document.getElementById("phoneVerifyCode");
    const timerEl = document.getElementById("phoneVerifyTimer");
    const resultEl = document.getElementById("phoneVerifyResult");

    let timerHandle = null;

    if (phoneInput && startBtn) {
        phoneInput.dataset.verified = "false";

        // 번호를 고치면 이전 인증은 무효로 본다 (다시 인증해야 제출 가능)
        phoneInput.addEventListener("input", function () {
            phoneInput.dataset.verified = "false";
            if (verifyBox) verifyBox.hidden = true;
            stopTimer();
            showPhoneResult("", null);
        });

        startBtn.addEventListener("click", function () {

            const phone = phoneInput.value.replace(/[^0-9]/g, "");

            if (!phone) {
                showPhoneResult("휴대폰 번호를 입력해 주세요.", false);
                return;
            }

            startBtn.disabled = true;

            fetch(contextPath + "/api/auth/phone/start", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ phone: phone })
            })
            .then(readJson)
            .then(function (data) {

                phoneInput.dataset.verified = "false";
                verifyBox.hidden = false;
                targetNumberEl.textContent = data.targetNumber;
                codeEl.textContent = data.code;

                startTimer(data.expiresInSeconds);
                showPhoneResult("문자를 보낸 뒤 확인 버튼을 눌러 주세요.", null);
            })
            .catch(function (error) {
                showPhoneResult(error.message, false);
            })
            .finally(function () {
                startBtn.disabled = false;
            });
        });

        confirmBtn.addEventListener("click", function () {

            const phone = phoneInput.value.replace(/[^0-9]/g, "");

            confirmBtn.disabled = true;

            fetch(contextPath + "/api/auth/phone/confirm", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ phone: phone })
            })
            .then(readJson)
            .then(function () {

                phoneInput.dataset.verified = "true";
                phoneInput.readOnly = true;
                verifyBox.hidden = true;
                stopTimer();
                showPhoneResult("휴대폰 인증이 완료됐어요.", true);
            })
            .catch(function (error) {
                showPhoneResult(error.message, false);
            })
            .finally(function () {
                confirmBtn.disabled = false;
            });
        });
    }

    function startTimer(seconds) {

        let remaining = seconds;
        renderTimer(remaining);

        timerHandle = setInterval(function () {

            remaining -= 1;

            if (remaining <= 0) {
                stopTimer();
                showPhoneResult("인증 시간이 지났습니다. 다시 시작해 주세요.", false);
                return;
            }
            renderTimer(remaining);
        }, 1000);
    }

    function stopTimer() {

        if (timerHandle) {
            clearInterval(timerHandle);
            timerHandle = null;
        }
        if (timerEl) timerEl.textContent = "";
    }

    function renderTimer(seconds) {

        const minutes = Math.floor(seconds / 60);
        const secs = seconds % 60;

        timerEl.textContent = minutes + "분 " + (secs < 10 ? "0" : "") + secs + "초";
    }

    function showPhoneResult(message, ok) {

        resultEl.textContent = message;
        resultEl.classList.toggle("ok", ok === true);
        resultEl.classList.toggle("fail", ok === false);
    }

    function readJson(response) {

        if (response.status === 204) {
            return {};
        }

        return response.json().then(function (data) {

            if (!response.ok) {
                throw new Error(data.message || "처리하지 못했습니다.");
            }
            return data;
        });
    }
});
