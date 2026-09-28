/* =========================================================
   신고 관리 (관리자)
   - 목록 : GET /api/admin/reports?status=&page=  (PageResponse)
   - 처리 : PUT /api/admin/reports/{id}          { status, banTarget }

   필터 / 페이지는 주소(?status=&page=)에도 남겨 새로고침해도 그대로 보이게 한다
   ========================================================= */

const ADMIN_REPORT_API = "/api/admin/reports";

const REPORT_STATUS_LABEL = {
    PENDING: "대기",
    RESOLVED: "처리 완료",
    REJECTED: "반려"
};

const reportState = {
    status: "",
    page: 1
};


document.addEventListener("DOMContentLoaded", function () {

    const params = new URLSearchParams(location.search);

    reportState.status = params.get("status") || "";
    reportState.page = Math.max(1, Number(params.get("page")) || 1);

    document.querySelectorAll(".ticket-filter a").forEach(function (link) {

        link.addEventListener("click", function (event) {
            event.preventDefault();
            loadReports(link.dataset.status, 1);
        });
    });

    document.getElementById("prevPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadReports(reportState.status, reportState.page - 1);
    });

    document.getElementById("nextPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadReports(reportState.status, reportState.page + 1);
    });

    loadReports(reportState.status, reportState.page);
});


function loadReports(status, page) {

    reportState.status = status;
    reportState.page = page;

    let query = "?page=" + page;

    if (status) {
        query += "&status=" + encodeURIComponent(status);
    }

    history.replaceState(null, "", location.pathname + query);

    fetchJson(ADMIN_REPORT_API + query)
        .then(renderReports)
        .catch(function (error) {

            showResultMessage("reportResult", error.message, false);
        });
}


function renderReports(data) {

    document.querySelectorAll(".ticket-filter a").forEach(function (link) {
        link.classList.toggle("active", link.dataset.status === reportState.status);
    });

    document.getElementById("reportCount").textContent = data.totalCount + "건";

    const list = document.getElementById("reportList");
    list.innerHTML = "";

    data.items.forEach(function (report) {
        list.appendChild(createReportCard(report));
    });

    document.getElementById("reportEmpty").hidden = data.items.length > 0;

    // 페이지 이동
    document.getElementById("reportPages").hidden = data.items.length === 0;
    document.getElementById("currentPage").textContent = data.page;
    document.getElementById("prevPage").hidden = data.page <= 1;
    document.getElementById("nextPage").hidden = !data.hasNext;
}


function createReportCard(report) {

    const card = element("div", "ticket");
    card.classList.toggle("resolved", !report.pending);

    const head = element("div", "ticket-head");
    head.appendChild(element("span", "ticket-category", report.reasonName));
    head.appendChild(element("span", "ticket-status", REPORT_STATUS_LABEL[report.status] || report.status));
    card.appendChild(head);

    card.appendChild(element("div", "ticket-title",
        "#" + report.id + " " + report.targetNickname + "님 신고"));

    card.appendChild(element("div", "ticket-writer",
        "신고자: " + report.reporterNickname + " · " + formatDateTime(report.createdAt)));

    if (report.detail) {
        card.appendChild(element("div", "ticket-content", report.detail));
    }

    if (report.pending) {
        card.appendChild(createReportActions(report));
    } else if (report.processedAt) {
        card.appendChild(element("div", "ticket-date", "처리 · " + formatDateTime(report.processedAt)));
    }

    return card;
}


/* 대기 중인 신고의 처리 버튼 (해결 / 반려, 해결할 때 정지 여부 선택) */
function createReportActions(report) {

    const wrap = element("form", "ticket-answer-form report-actions");

    const banLabel = element("label", "report-ban-check");
    const banCheck = document.createElement("input");
    banCheck.type = "checkbox";
    banCheck.name = "banTarget";
    banLabel.appendChild(banCheck);
    banLabel.appendChild(document.createTextNode(" 신고당한 회원 정지"));
    wrap.appendChild(banLabel);

    const buttons = element("div", "report-action-buttons");

    const resolveBtn = document.createElement("button");
    resolveBtn.type = "submit";
    resolveBtn.className = "report-resolve-btn";
    resolveBtn.textContent = "해결 처리";

    const rejectBtn = document.createElement("button");
    rejectBtn.type = "button";
    rejectBtn.className = "report-reject-btn";
    rejectBtn.textContent = "반려";

    buttons.appendChild(resolveBtn);
    buttons.appendChild(rejectBtn);
    wrap.appendChild(buttons);

    wrap.addEventListener("submit", function (event) {
        event.preventDefault();
        processReport(report.id, "RESOLVED", banCheck.checked, [resolveBtn, rejectBtn]);
    });

    rejectBtn.addEventListener("click", function () {
        processReport(report.id, "REJECTED", false, [resolveBtn, rejectBtn]);
    });

    return wrap;
}


function processReport(reportId, status, banTarget, buttons) {

    buttons.forEach(function (button) { button.disabled = true; });

    sendJson("PUT", ADMIN_REPORT_API + "/" + reportId, { status: status, banTarget: banTarget })
        .then(function () {

            showResultMessage("reportResult",
                "#" + reportId + " 신고를 " + REPORT_STATUS_LABEL[status] + " 처리했습니다.", true);

            loadReports(reportState.status, reportState.page);
        })
        .catch(function (error) {

            showResultMessage("reportResult", error.message, false);
            buttons.forEach(function (button) { button.disabled = false; });
        });
}
