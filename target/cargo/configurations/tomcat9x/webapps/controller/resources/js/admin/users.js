/* =========================================================
   회원 관리 (관리자)
   - 목록 / 검색 : GET    /api/admin/users?keyword=&page=  (PageResponse<AdminUserResponse>)
   - 완전 삭제   : DELETE /api/admin/users/{userId}        → 지운 회원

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

    row.appendChild(cell(user.status));

    const dateCell = cell(formatDateTime(user.createdAt).slice(0, 10));
    dateCell.appendChild(document.createElement("br"));
    dateCell.appendChild(span("admin-sub", formatDateTime(user.lastLoginAt)));
    row.appendChild(dateCell);

    const actionCell = cell("");

    // 관리자는 삭제할 수 없다 (서버에서도 막는다)
    if (!user.admin) {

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
