/* =========================================================
   신고하기 (공용 모달)

   채팅 나가기 옆 / 스와이프 프로필 오른쪽 위 신고 버튼에서
       openReportModal(targetUserId)             매칭 밖(스와이프)에서 신고
       openReportModal(targetUserId, matchId)    채팅에서 신고 (신고 내역에 대화가 남는다)
   마크업은 include/reportModal.jsp, 스타일은 resources/css/report.css
   ========================================================= */

let reportTargetUserId = null;
let reportMatchId = null;
let reportReasonsLoaded = false;
let reportType = -1;
let reportFeedId = null;

function openReportModal(targetUserId, matchId,targetType) {

    reportTargetUserId = targetUserId;
    reportMatchId = matchId || null;
    reportType = targetType || -1;
    reportFeedId = null;
    document.getElementById("reportForm").reset();

    const result = document.getElementById("reportResult");
    result.hidden = true;

    if (!reportReasonsLoaded) {
        loadReportReasons();
    }

    document.getElementById("reportModal").classList.add("show");
}

// 피드 글 신고 (서버가 신고한 글을 신고한 사람의 피드에서도 숨긴다)
function openFeedReportModal(feedId) {

    openReportModal(null, null, 2);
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

    sendJson("POST", "/api/reports", {
        targetUserId: reportTargetUserId || 0,
        feedId: reportFeedId,
        reportType: reportType,
        reason: form.elements["reason"].value,
        detail: form.elements["detail"].value.trim(),
        matchId: reportMatchId
    })
        .then(function () {

            showReportResult("신고가 접수되었습니다. 확인 후 조치할게요.", true);

        

            // 채팅방에서 신고했다면 서버에서 차단도 함께 됐으므로, 그 방을 읽기 전용으로 바꾸라고 알린다
            if (reportMatchId !== null) {
                document.dispatchEvent(new CustomEvent("report:blocked", {
                    detail: { matchId: reportMatchId }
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
