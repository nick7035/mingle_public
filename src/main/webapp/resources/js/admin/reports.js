/* =========================================================
   신고 관리 (관리자)
   - 목록 : GET /api/admin/reports?status=&page=  (PageResponse)
   - 처리 : PUT /api/admin/reports/{id}          { status, banTarget, banDays }
            banDays는 정지 기간(일), null이면 영구 정지

   필터 / 페이지는 주소(?status=&page=)에도 남겨 새로고침해도 그대로 보이게 한다
   ========================================================= */

const ADMIN_REPORT_API = "/api/admin/reports";

// 정지 기간 (서버는 1 ~ ReportService.MAX_BAN_DAYS일 또는 영구를 받는다)
const BAN_DAY_OPTIONS = [
    { value: "1", label: "1일" },
    { value: "3", label: "3일" },
    { value: "7", label: "7일" },
    { value: "30", label: "30일" },
    { value: "", label: "영구 정지" }
];

const DEFAULT_BAN_DAYS = "7";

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

    // 정지 기간 (정지에 체크해야 고를 수 있다, 값이 ""이면 영구 정지)
    const banDays = element("select", "report-ban-days");
    banDays.name = "banDays";
    banDays.disabled = true;

    BAN_DAY_OPTIONS.forEach(function (option) {

        const item = element("option", null, option.label);
        item.value = option.value;
        item.selected = option.value === DEFAULT_BAN_DAYS;
        banDays.appendChild(item);
    });

    banCheck.addEventListener("change", function () {
        banDays.disabled = !banCheck.checked;
    });

    const banWrap = element("div", "report-ban");
    banWrap.appendChild(banLabel);
    banWrap.appendChild(banDays);
    wrap.appendChild(banWrap);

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
        processReport(report.id, "RESOLVED", banCheck.checked,
            banDays.value ? Number(banDays.value) : null, [resolveBtn, rejectBtn]);
    });

    rejectBtn.addEventListener("click", function () {
        processReport(report.id, "REJECTED", false, null, [resolveBtn, rejectBtn]);
    });

    return wrap;
}


function processReport(reportId, status, banTarget, banDays, buttons) {

    buttons.forEach(function (button) { button.disabled = true; });

    sendJson("PUT", ADMIN_REPORT_API + "/" + reportId,
            { status: status, banTarget: banTarget, banDays: banTarget ? banDays : null })
        .then(function () {

            const banText = !banTarget ? ""
                : " (" + (banDays ? banDays + "일 정지" : "영구 정지") + ")";

            showResultMessage("reportResult",
                "#" + reportId + " 신고를 " + REPORT_STATUS_LABEL[status] + " 처리했습니다." + banText, true);

            loadReports(reportState.status, reportState.page);
        })
        .catch(function (error) {

            showResultMessage("reportResult", error.message, false);
            buttons.forEach(function (button) { button.disabled = false; });
        });
}
