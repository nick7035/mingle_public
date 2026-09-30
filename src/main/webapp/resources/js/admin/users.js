/* =========================================================
   회원 관리 (관리자)
   - 목록 / 검색 : GET    /api/admin/users?keyword=&page=  (PageResponse<AdminUserResponse>)
   - 완전 삭제   : DELETE /api/admin/users/{userId}        → 지운 회원
   - 스와이프 초기화 (회원 한 명 / 테스트 계정 전체) : 아래 "스와이프 초기화" 참고

   검색어 / 페이지는 주소(?keyword=&page=)에도 남겨 새로고침해도 그대로 보이게 한다
   ========================================================= */

const ADMIN_USER_API = "/api/admin/users";

const userState = {
    keyword: "",
    page: 1
};


document.addEventListener("DOMContentLoaded", function () {

    const params = new URLSearchParams(location.search);

    userState.keyword = params.get("keyword") || "";
    userState.page = Math.max(1, Number(params.get("page")) || 1);

    const form = document.getElementById("userSearchForm");
    form.elements["keyword"].value = userState.keyword;

    form.addEventListener("submit", function (event) {
        event.preventDefault();
        loadUsers(form.elements["keyword"].value.trim(), 1);
    });

    document.getElementById("prevPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadUsers(userState.keyword, userState.page - 1);
    });

    document.getElementById("nextPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadUsers(userState.keyword, userState.page + 1);
    });

    loadUsers(userState.keyword, userState.page);
});


function loadUsers(keyword, page) {

    userState.keyword = keyword;
    userState.page = page;

    let query = "?page=" + page;

    if (keyword) {
        query += "&keyword=" + encodeURIComponent(keyword);
    }

    history.replaceState(null, "", location.pathname + query);

    fetchJson(ADMIN_USER_API + query)
        .then(renderUsers)
        .catch(function (error) {

            showResultMessage("userResult", error.message, false);
        });
}


function renderUsers(data) {

    document.getElementById("userCount").textContent = data.totalCount + "명";

    const body = document.getElementById("userTableBody");
    body.innerHTML = "";

    data.items.forEach(function (user) {
        body.appendChild(createUserRow(user));
    });

    document.getElementById("userEmpty").hidden = data.items.length > 0;

    // 페이지 이동
    document.getElementById("userPages").hidden = data.items.length === 0;
    document.getElementById("currentPage").textContent = data.page;
    document.getElementById("prevPage").hidden = data.page <= 1;
    document.getElementById("nextPage").hidden = !data.hasNext;
}


/* 회원 한 줄 (이메일 / 닉네임은 사용자가 입력한 값이라 textContent로 넣는다) */
function createUserRow(user) {

    const row = document.createElement("tr");

    row.appendChild(cell(String(user.userId)));

    const nameCell = cell(user.email);
    nameCell.appendChild(document.createElement("br"));
    nameCell.appendChild(span("admin-sub", user.nickname));

    if (user.kakao) {
        nameCell.appendChild(span("admin-badge kakao", "카카오"));
    }
    if (user.admin) {
        nameCell.appendChild(span("admin-badge", "관리자"));
    }
    row.appendChild(nameCell);

    const statusCell = cell("");
    if (!user.admin && user.status !== "WITHDRAWN") {
        const statusSelect = document.createElement("select");
        statusSelect.className = "admin-status-select";
        statusSelect.setAttribute("aria-label", user.email + " 상태");

        ["ACTIVE", "BANNED", "WITHDRAWN"].forEach(function (status) {
            const option = document.createElement("option");
            option.value = status;
            option.textContent = status;
            statusSelect.appendChild(option);
        });

        if (user.status === "PAUSED") {
            const currentStatus = document.createElement("option");
            currentStatus.value = user.status;
            currentStatus.textContent = user.status;
            currentStatus.hidden = true;
            statusSelect.insertBefore(currentStatus, statusSelect.firstChild);
        }

        statusSelect.value = user.status;
        statusSelect.addEventListener("change", function () {
            updateUserStatus(user, statusSelect);
        });
        statusCell.appendChild(statusSelect);
    } else {
        statusCell.textContent = user.status;
    }
    row.appendChild(statusCell);

    const dateCell = cell(formatDateTime(user.createdAt).slice(0, 10));
    dateCell.appendChild(document.createElement("br"));
    dateCell.appendChild(span("admin-sub", formatDateTime(user.lastLoginAt)));
    row.appendChild(dateCell);

    const actionCell = cell("");

    // 관리자는 삭제할 수 없다 (서버에서도 막는다)
    if (!user.admin) {

        const resetButton = document.createElement("button");
        resetButton.type = "button";
        resetButton.className = "admin-swipe-btn";
        resetButton.textContent = "스와이프 초기화";

        resetButton.addEventListener("click", function () {
            toggleSwipePanel(user, row, resetButton);
        });

        actionCell.appendChild(resetButton);

        const button = document.createElement("button");
        button.type = "button";
        button.className = "danger-btn";
        button.textContent = "삭제";

        button.addEventListener("click", function () {
            deleteUser(user, button);
        });

        actionCell.appendChild(button);
    }
    row.appendChild(actionCell);

    return row;
}


function deleteUser(user, button) {

    if (!confirm("회원 " + user.userId + "(" + user.email + ")을(를) 완전히 삭제할까요? 되돌릴 수 없습니다.")) {
        return;
    }

    button.disabled = true;

    sendJson("DELETE", ADMIN_USER_API + "/" + user.userId)
        .then(function (deleted) {

            showResultMessage("userResult", deleted.email + " 회원을 완전히 삭제했습니다.", true);

            // 마지막 한 명을 지워 페이지가 비면 앞 페이지로
            const lastOnPage = document.querySelectorAll("#userTableBody tr").length === 1;
            const page = (lastOnPage && userState.page > 1) ? userState.page - 1 : userState.page;

            loadUsers(userState.keyword, page);
        })
        .catch(function (error) {

            showResultMessage("userResult", error.message, false);
            button.disabled = false;
        });
}


function updateUserStatus(user, statusSelect) {

    const previousStatus = user.status;
    const nextStatus = statusSelect.value;

    const message = nextStatus === "WITHDRAWN"
        ? user.email + " 회원을 탈퇴 처리할까요? 탈퇴 후 7일이 지나면 개인정보가 마스킹됩니다."
        : user.email + " 회원 상태를 " + nextStatus + "(으)로 변경할까요?";

    if (!confirm(message)) {
        statusSelect.value = previousStatus;
        return;
    }

    statusSelect.disabled = true;

    sendJson("PUT", ADMIN_USER_API + "/" + user.userId + "/status?status=" + encodeURIComponent(nextStatus))
        .then(function () {
            showResultMessage("userResult", user.email + " 회원 상태를 변경했습니다.", true);
            loadUsers(userState.keyword, userState.page);
        })
        .catch(function (error) {
            statusSelect.value = previousStatus;
            statusSelect.disabled = false;
            showResultMessage("userResult", error.message, false);
        });
}


/* =========================================================
   스와이프 초기화 (테스트용, 매칭된 상대와의 스와이프는 서버가 남긴다)
   - 회원 한 명 : GET / DELETE /api/admin/users/{userId}/swipes?sent=&received=
                 버튼을 누르면 그 줄 아래에 패널이 펼쳐진다 (한 번에 한 줄만)
   - 테스트 계정 전체 : GET / DELETE /api/admin/users/test-swipes (한 번 더 확인)
   ========================================================= */

function toggleSwipePanel(user, row, button) {

    const opened = row.nextElementSibling && row.nextElementSibling.classList.contains("admin-swipe-panel-row");

    closeSwipePanels();

    if (opened) {
        return;
    }

    button.classList.add("on");
    row.classList.add("admin-swipe-open");

    const panelRow = document.createElement("tr");
    panelRow.className = "admin-swipe-panel-row";

    const td = document.createElement("td");
    td.colSpan = 5;

    const box = document.createElement("div");
    box.className = "admin-swipe-panel";

    const title = document.createElement("div");
    title.className = "admin-swipe-title";
    title.textContent = user.nickname + "의 스와이프 초기화";
    box.appendChild(title);

    const sentOption = createSwipeOption("보낸 스와이프",
        "좋아요 · 슈퍼 좋아요 · 넘기기를 지워 디스커버리에 모든 회원이 다시 나옵니다. 오늘의 추천도 새로 뽑습니다.", true);
    const receivedOption = createSwipeOption("받은 스와이프",
        "다른 회원이 이 회원에게 보낸 좋아요 · 넘기기. 상대 화면에도 이 회원이 다시 나옵니다.", false);

    box.appendChild(sentOption.element);
    box.appendChild(receivedOption.element);

    const foot = document.createElement("div");
    foot.className = "admin-swipe-foot";

    const result = document.createElement("span");
    result.className = "admin-swipe-result";

    const actions = document.createElement("div");
    actions.className = "admin-swipe-actions";

    const cancel = document.createElement("button");
    cancel.type = "button";
    cancel.className = "admin-swipe-btn";
    cancel.textContent = "닫기";
    cancel.addEventListener("click", closeSwipePanels);

    const go = document.createElement("button");
    go.type = "button";
    go.className = "admin-swipe-btn primary";
    go.textContent = "초기화";
    go.disabled = true;

    actions.appendChild(cancel);
    actions.appendChild(go);
    foot.appendChild(result);
    foot.appendChild(actions);
    box.appendChild(foot);

    td.appendChild(box);
    panelRow.appendChild(td);
    row.after(panelRow);

    const url = ADMIN_USER_API + "/" + user.userId + "/swipes";

    const showCounts = function (counts) {

        sentOption.setCount(counts.sent);
        receivedOption.setCount(counts.received);

        go.disabled = counts.sent === 0 && counts.received === 0;
    };

    [sentOption, receivedOption].forEach(function (option) {
        option.checkbox.addEventListener("change", function () {
            go.disabled = !sentOption.checkbox.checked && !receivedOption.checkbox.checked;
        });
    });

    fetchJson(url)
        .then(showCounts)
        .catch(function (error) {
            result.textContent = error.message;
            result.classList.add("error");
        });

    go.addEventListener("click", function () {

        go.disabled = true;
        result.classList.remove("error");

        const query = "?sent=" + sentOption.checkbox.checked + "&received=" + receivedOption.checkbox.checked;

        sendJson("DELETE", url + query)
            .then(function (deleted) {

                const parts = [];

                if (sentOption.checkbox.checked) {
                    parts.push("보낸 스와이프 " + deleted.sent + "건");
                }
                if (receivedOption.checkbox.checked) {
                    parts.push("받은 스와이프 " + deleted.received + "건");
                }

                result.textContent = "✓ " + parts.join(", ") + "을 지웠어요.";

                return fetchJson(url).then(showCounts);
            })
            .catch(function (error) {

                result.textContent = error.message;
                result.classList.add("error");
                go.disabled = false;
            });
    });
}


/* 체크 항목 한 줄 { element, checkbox, setCount(n) } (0건이면 고를 수 없다) */
function createSwipeOption(label, description, checked) {

    const element = document.createElement("label");
    element.className = "admin-swipe-option";

    const checkbox = document.createElement("input");
    checkbox.type = "checkbox";
    checkbox.checked = checked;

    const text = document.createElement("div");

    const name = document.createElement("b");
    name.textContent = label;

    const desc = document.createElement("div");
    desc.className = "admin-sub";
    desc.textContent = description;

    text.appendChild(name);
    text.appendChild(desc);

    const count = document.createElement("span");
    count.className = "admin-swipe-count";
    count.textContent = "…";

    element.appendChild(checkbox);
    element.appendChild(text);
    element.appendChild(count);

    return {
        element: element,
        checkbox: checkbox,
        setCount: function (n) {

            count.textContent = n + "건";
            element.classList.toggle("empty", n === 0);

            checkbox.disabled = n === 0;

            if (n === 0) {
                checkbox.checked = false;
            }
        }
    };
}


function closeSwipePanels() {

    document.querySelectorAll(".admin-swipe-panel-row").forEach(function (row) {
        row.remove();
    });

    document.querySelectorAll(".admin-swipe-open").forEach(function (row) {
        row.classList.remove("admin-swipe-open");
    });

    document.querySelectorAll(".admin-swipe-btn.on").forEach(function (button) {
        button.classList.remove("on");
    });
}


/* 테스트 계정 전체: 건수를 보여 주고 한 번 더 확인 */
function askTestSwipeReset() {

    const confirmBox = document.getElementById("testSwipeConfirm");

    fetchJson(ADMIN_USER_API + "/test-swipes")
        .then(function (counts) {

            if (counts.swipes === 0) {
                showResultMessage("userResult", "지울 테스트 계정 스와이프가 없습니다.", true);
                confirmBox.hidden = true;
                return;
            }

            document.getElementById("testSwipeConfirmText").textContent =
                "정말 초기화할까요? 테스트 계정 " + counts.users + "명의 스와이프 " + counts.swipes + "건이 지워집니다.";

            confirmBox.hidden = false;
        })
        .catch(function (error) {

            showResultMessage("userResult", error.message, false);
        });
}


function resetTestSwipes() {

    const button = document.getElementById("testSwipeConfirmBtn");

    button.disabled = true;

    sendJson("DELETE", ADMIN_USER_API + "/test-swipes")
        .then(function (deleted) {

            document.getElementById("testSwipeConfirm").hidden = true;
            closeSwipePanels();

            showResultMessage("userResult",
                "테스트 계정 " + deleted.users + "명의 스와이프 " + deleted.swipes + "건을 지웠습니다.", true);
        })
        .catch(function (error) {

            showResultMessage("userResult", error.message, false);
        })
        .finally(function () {

            button.disabled = false;
        });
}


document.addEventListener("DOMContentLoaded", function () {

    document.getElementById("testSwipeResetBtn").addEventListener("click", askTestSwipeReset);

    document.getElementById("testSwipeCancelBtn").addEventListener("click", function () {
        document.getElementById("testSwipeConfirm").hidden = true;
    });

    document.getElementById("testSwipeConfirmBtn").addEventListener("click", resetTestSwipes);
});


function cell(text) {

    const td = document.createElement("td");
    td.textContent = text;
    return td;
}


function span(className, text) {

    const el = document.createElement("span");
    el.className = className;
    el.textContent = text;
    return el;
}
