/* =========================================================
   신고하기 (공용 모달)

   신고 주소를 넘겨서 연다. 주소가 곧 신고 종류이고, 신고당한 회원은 서버가 찾는다.
       openReportModal("/api/users/" + userId + "/reports")              스와이프 카드에서 회원 신고
       openReportModal("/api/chats/" + matchId + "/reports", matchId)    채팅에서 신고 (상대를 함께 차단)
       openReportModal("/api/feeds/" + feedId + "/reports")              피드 글 신고
       openReportModal("/api/comments/" + commentId + "/reports")        댓글 신고
   본문은 { reason, detail }만 보낸다.
   글 / 댓글은 하나씩 따로 신고할 수 있고, 회원 / 채팅은 회원당 한 번이다 (서버가 확인)
   마크업은 include/reportModal.jsp, 스타일은 resources/css/report.css
   ========================================================= */

let reportPath = null;
let reportReasonsLoaded = false;

/* 채팅에서 신고했을 때만: 신고가 끝나면 그 방을 읽기 전용으로 바꾸라고 알린다 (report:blocked) */
let reportBlockedMatchId = null;

<<<<<<< HEAD
/* 피드 글 신고(openFeedReportModal)일 때만: 신고가 끝나면 그 글 카드를 피드에서 빼라고 알린다 (report:feed) */
=======
/* 피드 글을 신고했을 때만: 신고가 끝나면 그 글 카드를 빼라고 알린다 (report:feed) */
>>>>>>> d655cdbd1f06a8586c4ffdb1ced233d96693bdcd
let reportFeedId = null;

function openReportModal(path, blockedMatchId) {

    reportPath = path;
    reportBlockedMatchId = blockedMatchId || null;
    reportFeedId = null;
    document.getElementById("reportForm").reset();

    const result = document.getElementById("reportResult");
    result.hidden = true;

    if (!reportReasonsLoaded) {
        loadReportReasons();
    }

    document.getElementById("reportModal").classList.add("show");
}

// 피드 글 신고 (서버가 신고한 글을 신고한 사람의 피드에서도 숨기고, 화면은 그 카드를 바로 뺀다)
function openFeedReportModal(feedId) {

    openReportModal("/api/feeds/" + feedId + "/reports");
    reportFeedId = feedId;
}


function closeReportModal() {
    document.getElementById("reportModal").classList.remove("show");
}


function loadReportReasons() {

    fetchJson("/api/reports/reasons")
        .then(function (reasons) {

            reportReasonsLoaded = true;

            const select = document.getElementById("reportReason");

            reasons.forEach(function (reason) {

                const option = document.createElement("option");
                option.value = reason.code;
                option.textContent = reason.name;

                select.appendChild(option);
            });
        })
        .catch(function (error) {
            console.error("신고 사유 조회 오류:", error);
        });
}


function submitReport(form) {

    const button = document.getElementById("reportSubmitBtn");
    button.disabled = true;

    sendJson("POST", reportPath, {
        reason: form.elements["reason"].value,
        detail: form.elements["detail"].value.trim()
    })
        .then(function () {

            showReportResult("신고가 접수되었습니다. 확인 후 조치할게요.", true);

            // 채팅방에서 신고했다면 서버에서 차단도 함께 됐으므로, 그 방을 읽기 전용으로 바꾸라고 알린다
            if (reportBlockedMatchId !== null) {
                document.dispatchEvent(new CustomEvent("report:blocked", {
                    detail: { matchId: reportBlockedMatchId }
                }));
            }

            // 피드 글을 신고했다면 그 글 카드(피드)를 바로 뺀다
            if (reportFeedId !== null) {
                document.dispatchEvent(new CustomEvent("report:feed", {
                    detail: { feedId: reportFeedId }
                }));
            }

            setTimeout(closeReportModal, 1200);
        })
        .catch(function (error) {

            showReportResult(error.message, false);
        })
        .finally(function () {
            button.disabled = false;
        });
}


function showReportResult(message, success) {

    const box = document.getElementById("reportResult");

    box.textContent = message;
    box.classList.toggle("success", success);
    box.classList.toggle("error", !success);
    box.hidden = false;
}


document.addEventListener("DOMContentLoaded", function () {

    const form = document.getElementById("reportForm");

    if (form) {

        form.addEventListener("submit", function (event) {
            event.preventDefault();
            submitReport(form);
        });
    }

    const closeBtn = document.getElementById("reportModalCloseBtn");

    if (closeBtn) {
        closeBtn.addEventListener("click", closeReportModal);
    }

    const modal = document.getElementById("reportModal");

    if (modal) {

        modal.addEventListener("click", function (event) {

            if (event.target === modal) {
                closeReportModal();
            }
        });
    }
});
