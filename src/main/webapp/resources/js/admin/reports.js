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

const REPORT_STATUS_LABEL = {
    PENDING: "대기",
    RESOLVED: "처리 완료",
    REJECTED: "반려"
};

const REPORT_TARGET_LABEL = {
    USER: "회원",
    MESSAGE: "메시지",
    FEED: "피드",
    COMMENT: "댓글"
};

const reportState = {
    status: "",
    severity: "",
    page: 1
};

let reportRequestSequence = 0;


document.addEventListener("DOMContentLoaded", function () {

    const params = new URLSearchParams(location.search);

    reportState.status = params.get("status") || "";
    reportState.severity = params.get("severity") || "";
    reportState.page = Math.max(1, Number(params.get("page")) || 1);

    document.querySelectorAll(".report-status-filter a").forEach(function (link) {

        link.addEventListener("click", function (event) {
            event.preventDefault();
            loadReports(link.dataset.status, reportState.severity, 1);
        });
    });

    document.querySelectorAll(".report-severity-card").forEach(function (button) {
        button.addEventListener("click", function () {
            const severity = reportState.severity === button.dataset.severity ? "" : button.dataset.severity;
            loadReports("", severity, 1, true);
        });
    });

    document.getElementById("prevPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadReports(reportState.status, reportState.severity, reportState.page - 1);
    });

    document.getElementById("nextPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadReports(reportState.status, reportState.severity, reportState.page + 1);
    });

    loadReports(reportState.status, reportState.severity, reportState.page);
});


function loadReports(status, severity, page, scrollToList) {

    reportState.status = status;
    reportState.severity = severity;
    reportState.page = page;
    const requestSequence = ++reportRequestSequence;

    let query = "?page=" + page;

    if (status) {
        query += "&status=" + encodeURIComponent(status);
    }

    if (severity) {
        query += "&severity=" + encodeURIComponent(severity);
    }

    history.replaceState(null, "", location.pathname + query);

    fetchJson(ADMIN_REPORT_API + query)
        .then(function (data) {
            if (requestSequence !== reportRequestSequence) {
                return;
            }

            renderReports(data);

            if (scrollToList) {
                document.getElementById("reportList").scrollIntoView({ behavior: "smooth", block: "start" });
            }
        })
        .catch(function (error) {
            if (requestSequence !== reportRequestSequence) {
                return;
            }
            showResultMessage("reportResult", error.message, false);
        });
}


function renderReports(data) {

    document.querySelectorAll(".report-status-filter a").forEach(function (link) {
        link.classList.toggle("active", link.dataset.status === reportState.status);
    });
    document.querySelectorAll(".report-severity-card").forEach(function (button) {
        button.classList.toggle("active", button.dataset.severity === reportState.severity);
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
    card.classList.add("report-ticket", "severity-" + String(report.severity || "MANUAL").toLowerCase());

    const head = element("div", "ticket-head");
    const category = element("span", "ticket-category");
    category.appendChild(element("strong", "report-level", report.severityName || "운영자 재량"));
    category.appendChild(document.createTextNode(" · " + report.reasonName));
    head.appendChild(category);
    head.appendChild(element("span", "ticket-status", REPORT_STATUS_LABEL[report.status] || report.status));
    card.appendChild(head);

    card.appendChild(element("div", "ticket-title",
        "#" + report.id + " " + report.targetNickname + "님 신고"));

    const moderation = element("div", "report-moderation-badge",
        "누적 경고: " + report.warningCount + "회 / 최근 3개월 정지: " + report.totalSuspensionDays + "일"
        + (report.targetPermanentlyBanned ? " · 현재 영구 정지" : ""));
    card.appendChild(moderation);

    card.appendChild(element("div", "ticket-writer",
        "접수 경로: " + (REPORT_TARGET_LABEL[report.targetType] || "회원")
        + " · 신고자: " + report.reporterNickname + " · " + formatDateTime(report.createdAt)));

    if (report.targetContentState) {
        card.appendChild(createReportTarget(report));
    }

    card.appendChild(element("div", "report-guidance", report.severityGuidance || "증빙을 확인한 뒤 운영자가 판단"));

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


/*
   피드 글 / 댓글 신고의 신고된 글 미리보기 + 바로가기 (새 탭)
   /feeds?feedId= 는 그 글을 맨 위에 댓글을 연 채로 보여 주고, &commentId= 가 있으면 그 댓글까지 내려가 강조한다
*/
function createReportTarget(report) {

    const isComment = report.targetType === "COMMENT";
    const state = report.targetContentState;

    const box = element("div", "report-target");
    const body = element("div", "report-target-body");

    let label = (isComment ? "신고된 댓글" : "신고된 게시물 #" + report.targetContentId);

    if (isComment && report.targetFeedId) {
        label += " · 게시물 #" + report.targetFeedId
            + (report.targetFeedTitle ? " \"" + report.targetFeedTitle + "\"" : " (관리자 삭제됨)");
    }

    body.appendChild(element("span", "report-target-label", label));

    const preview = {
        VISIBLE: report.targetPreview,
        ADMIN_DELETED: "관리자 삭제됨",
        DELETED: isComment ? "작성자가 삭제한 댓글입니다" : "작성자가 삭제한 글입니다"
    }[state];

    const text = element("span", "report-target-text", preview || "");
    text.classList.toggle("removed", state !== "VISIBLE");
    body.appendChild(text);

    box.appendChild(body);

    // 작성자가 지운 글 / 댓글은 갈 곳이 없다 (관리자 삭제는 피드에 "관리자에 의해 삭제" 자리가 남아 있다)
    if (state !== "DELETED" && report.targetFeedId) {

        const link = element("a", "report-target-link", isComment ? "댓글 보기 ↗" : "피드에서 보기 ↗");
        link.href = contextPath + "/feeds?feedId=" + report.targetFeedId
            + (isComment ? "&commentId=" + report.targetContentId : "");
        link.target = "_blank";
        link.rel = "noopener";
        box.appendChild(link);
    }

    return box;
}


/* 대기 중인 신고의 처리 버튼 (해결 / 반려, 해결할 때 정지 여부 선택) */
function createReportActions(report) {

    const wrap = element("form", "ticket-answer-form report-actions");
    const recommendedBanDays = {
        LEVEL_1: "1",
        LEVEL_2: "30",
        LEVEL_3: "",
        MANUAL: "7"
    }[report.severity] || "7";

    const banLabel = element("label", "report-ban-check");
    const banCheck = document.createElement("input");
    banCheck.type = "checkbox";
    banCheck.name = "banTarget";
    banLabel.appendChild(banCheck);
    // 피드 글 / 댓글 신고는 정지하면 그 글 / 댓글도 "관리자에 의해 삭제"로 바뀐다
    const contentReport = report.targetContentId
        && (report.targetType === "FEED" || report.targetType === "COMMENT");
    banLabel.appendChild(document.createTextNode(" 신고당한 회원 정지"
        + (contentReport ? (report.targetType === "FEED" ? " (게시물 삭제)" : " (댓글 삭제)") : "")));

    // 정지 기간 (정지에 체크해야 고를 수 있다, 값이 ""이면 영구 정지)
    const banDays = element("select", "report-ban-days");
    banDays.name = "banDays";
    banDays.disabled = true;

    BAN_DAY_OPTIONS.forEach(function (option) {

        const item = element("option", null, option.label);
        item.value = option.value;
        item.selected = option.value === recommendedBanDays;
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

            loadReports(reportState.status, reportState.severity, reportState.page);
        })
        .catch(function (error) {

            showResultMessage("reportResult", error.message, false);
            buttons.forEach(function (button) { button.disabled = false; });
        });
}
