/* =========================================================
   데이터 정리 (관리자)
   - 테이블 현황 : GET  /api/admin/cleanup/tables       → [{ group, table, rows }]  (rows -1 = 없는 테이블)
   - 작업 목록   : GET  /api/admin/cleanup/tasks        → [CleanupTaskResponse]
   - 미리보기    : GET  /api/admin/cleanup/tasks/{key}?days=  → CleanupTaskResponse (+ rows)
   - 정리 실행   : POST /api/admin/cleanup/tasks/{key}  { days, confirm: "삭제" } → { deleted }
   - 정리 기록   : GET  /api/admin/cleanup/logs         → [CleanupLogResponse]

   DB 값(알림 내용, 문의 제목 등)은 사용자가 입력한 값이라 textContent로 넣는다
   ========================================================= */

const CLEANUP_API = "/api/admin/cleanup";
const CONFIRM_TEXT = "삭제";


document.addEventListener("DOMContentLoaded", function () {

    document.getElementById("tableRefresh").addEventListener("click", loadTables);

    loadTables();
    loadTasks();
    loadLogs();
});


function showCleanupError(error) {
    showResultMessage("cleanupResult", error.message, false);
}


/* ================= 테이블 현황 ================= */

function loadTables() {

    const button = document.getElementById("tableRefresh");
    button.disabled = true;

    fetchJson(CLEANUP_API + "/tables")
        .then(function (tables) {

            renderTables(tables);
            document.getElementById("tableCheckedAt").textContent = formatDateTime(Date.now()) + " 기준";
        })
        .catch(showCleanupError)
        .finally(function () {
            button.disabled = false;
        });
}


function renderTables(tables) {

    const box = document.getElementById("tableGroups");
    box.innerHTML = "";

    const groups = {};

    tables.forEach(function (item) {

        if (!groups[item.group]) {

            const group = el("div", "admin-db-group");
            group.appendChild(el("h4", "", item.group));
            groups[item.group] = el("ul", "");
            group.appendChild(groups[item.group]);
            box.appendChild(group);
        }

        const row = el("li", item.rows < 0 ? "missing" : "");
        row.appendChild(el("code", "", item.table));
        row.appendChild(el("span", "", item.rows < 0 ? "없음" : item.rows.toLocaleString("ko-KR")));
        groups[item.group].appendChild(row);
    });
}


/* ================= 정리 작업 ================= */

function loadTasks() {

    fetchJson(CLEANUP_API + "/tasks")
        .then(function (tasks) {

            const box = document.getElementById("taskList");
            box.innerHTML = "";

            tasks.forEach(function (task) {
                box.appendChild(createTaskRow(task));
            });
        })
        .catch(showCleanupError);
}


function createTaskRow(task) {

    const row = el("div", "admin-db-task");

    // 왼쪽: 이름 / 기준일 / 설명 / 테이블
    const info = el("div", "admin-db-task-info");

    const title = el("div", "admin-db-task-title");
    title.appendChild(el("strong", "", task.name));

    let daySelect = null;

    if (task.dayOptions.length > 0) {

        daySelect = document.createElement("select");
        daySelect.className = "report-ban-days";
        daySelect.setAttribute("aria-label", task.name + " 기준일");

        task.dayOptions.forEach(function (days) {

            const option = document.createElement("option");
            option.value = days;
            option.textContent = days + "일 지난 것";
            option.selected = days === task.days;
            daySelect.appendChild(option);
        });

        title.appendChild(daySelect);
    }

    title.appendChild(el("span", task.danger ? "admin-db-pill warn" : "admin-db-pill",
            task.danger ? "되돌릴 수 없음 · 큰 작업" : "정리 대상"));

    info.appendChild(title);
    info.appendChild(el("p", "admin-db-task-desc", task.description));
    info.appendChild(el("code", "admin-db-task-tables", task.tables));
    row.appendChild(info);

    // 가운데: 지울 행 수
    const count = el("div", "admin-db-count");
    const countNumber = el("b", "");
    count.appendChild(countNumber);
    count.appendChild(el("small", "", task.key === "DUMMY_USERS" ? "지울 회원" : "지울 행"));
    row.appendChild(count);

    // 오른쪽: 미리보기 / 정리
    const actions = el("div", "admin-db-actions");
    const previewButton = el("button", "admin-db-btn", "미리보기");
    const runButton = el("button", "admin-db-btn danger", "정리");
    previewButton.type = "button";
    runButton.type = "button";
    actions.appendChild(previewButton);
    actions.appendChild(runButton);
    row.appendChild(actions);

    // 아래: 미리보기 표 / 확인 칸 (한 번에 하나만)
    const detail = el("div", "admin-db-detail");
    detail.hidden = true;
    row.appendChild(detail);

    const state = { days: task.days, count: task.count };

    function setCount(value) {

        state.count = value;
        countNumber.textContent = value.toLocaleString("ko-KR");
        count.classList.toggle("zero", value === 0);
        previewButton.disabled = value === 0;
        runButton.disabled = value === 0;
    }

    setCount(task.count);

    function closeDetail() {
        detail.hidden = true;
        detail.innerHTML = "";
    }

    // 기준일을 바꾸면 수를 다시 센다 (열려 있던 미리보기 / 확인 칸은 닫는다)
    if (daySelect) {

        daySelect.addEventListener("change", function () {

            state.days = Number(daySelect.value);
            closeDetail();

            fetchPreview(task.key, state.days)
                .then(function (data) { setCount(data.count); })
                .catch(showCleanupError);
        });
    }

    previewButton.addEventListener("click", function () {

        if (!detail.hidden && detail.dataset.mode === "preview") {
            closeDetail();
            return;
        }

        previewButton.disabled = true;

        fetchPreview(task.key, state.days)
            .then(function (data) {

                setCount(data.count);
                detail.innerHTML = "";
                detail.dataset.mode = "preview";
                detail.appendChild(createPreviewTable(data));
                detail.hidden = false;
            })
            .catch(showCleanupError)
            .finally(function () {
                previewButton.disabled = state.count === 0;
            });
    });

    runButton.addEventListener("click", function () {

        closeDetail();
        detail.dataset.mode = "confirm";
        detail.appendChild(createConfirmBox(task, state, function (deleted) {

            closeDetail();
            showResultMessage("cleanupResult",
                    task.name + ": " + deleted.toLocaleString("ko-KR") + (task.key === "DUMMY_USERS" ? "명" : "행") + "을 지웠습니다.", true);

            // 지운 뒤의 수 / 테이블 현황 / 기록을 다시 불러온다
            fetchPreview(task.key, state.days)
                .then(function (data) { setCount(data.count); })
                .catch(showCleanupError);
            loadTables();
            loadLogs();

        }, closeDetail));
        detail.hidden = false;
        detail.querySelector("input").focus();
    });

    return row;
}


function fetchPreview(key, days) {

    const query = days ? "?days=" + days : "";
    return fetchJson(CLEANUP_API + "/tasks/" + key + query);
}


/* 미리보기 표 (날짜 열은 *_at, 서버가 숫자로 보낸다) */
function createPreviewTable(data) {

    const box = el("div", "");
    const scroll = el("div", "admin-db-scroll");
    const table = el("table", "admin-table");

    const headRow = document.createElement("tr");
    data.columns.forEach(function (column) {
        headRow.appendChild(el("th", "", column));
    });
    table.appendChild(el("thead", "")).appendChild(headRow);

    const body = el("tbody", "");

    data.rows.forEach(function (row) {

        const tr = document.createElement("tr");

        data.columns.forEach(function (column) {

            const value = row[column];
            let text = (value === null || value === undefined) ? "" : String(value);

            if (column.endsWith("_at") && text) {
                text = formatDateTime(value);
            }
            tr.appendChild(el("td", "", text));
        });

        body.appendChild(tr);
    });

    table.appendChild(body);
    scroll.appendChild(table);
    box.appendChild(scroll);

    box.appendChild(el("p", "admin-sub admin-db-note",
            "앞 " + data.rows.length + "행만 보여줍니다 · 전체 " + data.count.toLocaleString("ko-KR") + "행"));

    return box;
}


/* 확인 칸 ("삭제"를 입력해야 실행 버튼이 켜진다, 서버도 같은 문구를 확인한다) */
function createConfirmBox(task, state, onDone, onCancel) {

    const box = el("div", "admin-db-confirm");
    const unit = task.key === "DUMMY_USERS" ? "명" : "행";

    const text = el("p", "");
    text.appendChild(el("b", "", state.count.toLocaleString("ko-KR") + unit));
    text.appendChild(document.createTextNode("을 지웁니다. 계속하려면 "));
    text.appendChild(el("b", "", CONFIRM_TEXT));
    text.appendChild(document.createTextNode("를 입력하세요."));
    box.appendChild(text);

    const input = document.createElement("input");
    input.type = "text";
    input.id = "confirm-" + task.key;
    input.placeholder = CONFIRM_TEXT;
    input.autocomplete = "off";
    box.appendChild(input);

    const goButton = el("button", "admin-db-btn danger", "정리 실행");
    goButton.type = "button";
    goButton.disabled = true;
    box.appendChild(goButton);

    const cancelButton = el("button", "admin-db-btn", "취소");
    cancelButton.type = "button";
    cancelButton.addEventListener("click", onCancel);
    box.appendChild(cancelButton);

    input.addEventListener("input", function () {
        goButton.disabled = input.value.trim() !== CONFIRM_TEXT;
    });

    goButton.addEventListener("click", function () {

        goButton.disabled = true;
        goButton.textContent = "정리 중…";

        sendJson("POST", CLEANUP_API + "/tasks/" + task.key, {
            days: state.days || null,
            confirm: input.value.trim()
        })
            .then(function (result) {
                onDone(result.deleted);
            })
            .catch(function (error) {

                showCleanupError(error);
                goButton.textContent = "정리 실행";
                goButton.disabled = false;
            });
    });

    return box;
}


/* ================= 정리 기록 ================= */

function loadLogs() {

    fetchJson(CLEANUP_API + "/logs")
        .then(function (logs) {

            const list = document.getElementById("logList");
            list.innerHTML = "";

            logs.forEach(function (log) {

                const item = document.createElement("li");
                item.appendChild(el("time", "", formatDateTime(log.createdAt)));

                const name = log.taskName + (log.days ? " (" + log.days + "일)" : "") + " · " + (log.adminEmail || "지워진 관리자");
                item.appendChild(el("span", "", name));
                item.appendChild(el("span", "admin-db-log-count", "−" + log.deletedCount.toLocaleString("ko-KR")));

                list.appendChild(item);
            });

            document.getElementById("logEmpty").hidden = logs.length > 0;
            list.hidden = logs.length === 0;
        })
        .catch(showCleanupError);
}


function el(tag, className, text) {

    const node = document.createElement(tag);

    if (className) {
        node.className = className;
    }
    if (text !== undefined) {
        node.textContent = text;
    }
    return node;
}
