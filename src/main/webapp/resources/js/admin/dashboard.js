/* =========================================================
   관리자 홈 - 공지사항 작성
   POST /api/admin/notifications/broadcast { content } → { sentCount }
   ========================================================= */

document.addEventListener("DOMContentLoaded", function () {

    const form = document.getElementById("noticeForm");

    if (!form) {
        return;
    }

    form.addEventListener("submit", function (event) {

        event.preventDefault();

        const textarea = form.elements["content"];
        const button = form.querySelector("button");

        const content = textarea.value.trim();

        if (!content) {
            return;
        }

        if (!confirm("모든 회원에게 공지를 보낼까요?")) {
            return;
        }

        button.disabled = true;

        sendJson("POST", "/api/admin/notifications/broadcast", { content: content })
            .then(function (result) {

                showResultMessage("noticeResult", result.sentCount + "명에게 공지를 보냈습니다.", true);
                form.reset();
            })
            .catch(function (error) {

                showResultMessage("noticeResult", error.message, false);
            })
            .finally(function () {

                button.disabled = false;
            });
    });
});
