/* =========================================================
   신고하기 (공용 모달)

   채팅 나가기 옆 / 스와이프 프로필 오른쪽 위 신고 버튼에서
       openReportModal(targetUserId, null, 0)          스와이프 카드에서 회원 신고
       openReportModal(targetUserId, matchId, 1)       채팅에서 신고 (신고 내역에 대화가 남는다)
       openReportModal(targetUserId, null, 2, feedId)                피드 글 신고
       openReportModal(targetUserId, null, 3, commentId, contextNote) 댓글 신고
   글 / 댓글은 id마다 따로 신고할 수 있고, 회원 / 채팅은 회원당 한 번이다 (서버가 확인)
   마크업은 include/reportModal.jsp, 스타일은 resources/css/report.css
   ========================================================= */

let reportTargetUserId = null;
let reportMatchId = null;
let reportReasonsLoaded = false;
let reportType = -1;

/* 신고한 피드 글 / 댓글 id (회원 / 채팅 신고는 null) */
let reportContentId = null;

/* 무엇을 신고했는지 관리자가 알 수 있게 내용 앞에 붙이는 설명 (예: 댓글 내용 앞부분, 댓글이 지워져도 남는다) */
let reportContextNote = "";

/*
   targetType : 0 회원 / 1 메시지 / 2 피드 / 3 댓글 (서버 ReportServiceImpl과 같은 번호)
   contentId  : 피드 글 / 댓글 신고일 때 그 id
   contextNote: 선택, 신고 내용 앞에 붙는다
*/
function openReportModal(targetUserId, matchId, targetType, contentId, contextNote) {

    reportTargetUserId = targetUserId;
    reportMatchId = matchId || null;
    // 0(회원)도 그대로 보내야 하므로 || 대신 값이 없을 때만 -1 (서버가 USER로 처리)
    reportType = (targetType === undefined || targetType === null) ? -1 : Number(targetType);
    reportContentId = (contentId === undefined || contentId === null) ? null : Number(contentId);
    reportContextNote = contextNote || "";
    document.getElementById("reportForm").reset();

    const result = document.getElementById("reportResult");
    result.hidden = true;

    if (!reportReasonsLoaded) {
        loadReportReasons();
    }

    document.getElementById("reportModal").classList.add("show");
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

    const detail = form.elements["detail"].value.trim();

    sendJson("POST", "/api/reports", {
        targetUserId: reportTargetUserId,
        reportType: reportType,
        contentId: reportContentId,
        reason: form.elements["reason"].value,
        detail: reportContextNote
            ? reportContextNote + (detail ? " · " + detail : "")
            : detail,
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
