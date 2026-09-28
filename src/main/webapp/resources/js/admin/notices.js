/* =========================================================
   공지사항 관리 (관리자)
   - 작성 : POST   /api/admin/notices { title, content } → 공지 (sentCount = 보낸 회원 수)
   - 목록 : GET    /api/admin/notices?page=              (PageResponse, 최신순)
   - 삭제 : DELETE /api/admin/notices/{id}               (회원 알림함의 그 공지 알림도 함께)

   페이지는 주소(?page=)에도 남겨 새로고침해도 그대로 보이게 한다
   element()는 support/supportTicket.js, formatDateTime()은 common.js
   ========================================================= */

const ADMIN_NOTICE_API = "/api/admin/notices";

let noticePage = 1;


document.addEventListener("DOMContentLoaded", function () {

    noticePage = Math.max(1, Number(new URLSearchParams(location.search).get("page")) || 1);

    initNoticeForm();

    document.getElementById("prevPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadNotices(noticePage - 1);
    });

    document.getElementById("nextPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadNotices(noticePage + 1);
    });

    loadNotices(noticePage);
});


/* =========================================================
   작성 폼 (제목 / 내용 글자 수 표시)
   ========================================================= */

function initNoticeForm() {

    const form = document.getElementById("noticeForm");
    const title = document.getElementById("noticeTitle");
    const content = document.getElementById("noticeContent");

    bindCounter(title, "noticeTitleCount");
    bindCounter(content, "noticeContentCount");

    form.addEventListener("submit", function (event) {

        event.preventDefault();

        const body = {
            title: title.value.trim(),
            content: content.value.trim()
        };

        if (!body.title || !body.content) {
            showResultMessage("noticeResult", "제목과 내용을 모두 입력해 주세요.", false);
            return;
        }

        if (!confirm("모든 회원에게 공지를 보낼까요?\n\n" + body.title)) {
            return;
        }

        const button = form.querySelector("button");
        button.disabled = true;

        sendJson("POST", ADMIN_NOTICE_API, body)
            .then(function (notice) {

                showResultMessage("noticeResult", notice.sentCount + "명에게 공지를 보냈습니다.", true);

                form.reset();
                title.dispatchEvent(new Event("input"));
                content.dispatchEvent(new Event("input"));

                loadNotices(1);
            })
            .catch(function (error) {

                showResultMessage("noticeResult", error.message, false);
            })
            .finally(function () {

                button.disabled = false;
            });
    });
}


function bindCounter(input, counterId) {

    const counter = document.getElementById(counterId);

    input.addEventListener("input", function () {
        counter.textContent = input.value.length + " / " + input.maxLength;
    });
}


/* =========================================================
   보낸 공지 목록
   ========================================================= */

function loadNotices(page) {

    noticePage = page;

    history.replaceState(null, "", location.pathname + "?page=" + page);

    fetchJson(ADMIN_NOTICE_API + "?page=" + page)
        .then(renderNotices)
        .catch(function (error) {

            showResultMessage("noticeResult", error.message, false);
        });
}


function renderNotices(data) {

    document.getElementById("noticeCount").textContent = "총 " + data.totalCount + "건";

    const list = document.getElementById("noticeList");
    list.innerHTML = "";

    data.items.forEach(function (notice) {
        list.appendChild(createNoticeCard(notice));
    });

    document.getElementById("noticeEmpty").hidden = data.items.length > 0;

    // 페이지 이동
    document.getElementById("noticePages").hidden = data.items.length === 0;
    document.getElementById("currentPage").textContent = data.page;
    document.getElementById("prevPage").hidden = data.page <= 1;
    document.getElementById("nextPage").hidden = !data.hasNext;
}


/* 제목을 누르면 내용이 펼쳐진다 */
function createNoticeCard(notice) {

    const card = element("div", "ticket admin-notice");

    const head = element("div", "ticket-head");
    head.appendChild(element("span", "ticket-category", "📢 공지"));
    head.appendChild(element("span", "ticket-status", notice.sentCount + "명에게 발송"));
    card.appendChild(head);

    const title = element("button", "admin-notice-title", notice.title);
    title.type = "button";
    title.setAttribute("aria-expanded", "false");
    card.appendChild(title);

    card.appendChild(element("div", "ticket-date", formatDateTime(notice.createdAt)));

    const body = element("div", "admin-notice-body");
    body.hidden = true;

    body.appendChild(element("div", "ticket-content", notice.content));

    const actions = element("div", "admin-notice-actions");

    const deleteBtn = element("button", "admin-notice-delete", "삭제");
    deleteBtn.type = "button";

    deleteBtn.addEventListener("click", function () {
        deleteNotice(notice, deleteBtn);
    });

    actions.appendChild(deleteBtn);
    body.appendChild(actions);
    card.appendChild(body);

    title.addEventListener("click", function () {

        body.hidden = !body.hidden;
        title.setAttribute("aria-expanded", String(!body.hidden));
        card.classList.toggle("open", !body.hidden);
    });

    return card;
}


function deleteNotice(notice, button) {

    if (!confirm("이 공지를 삭제할까요?\n회원 알림함에 있는 이 공지도 함께 사라집니다.\n\n" + notice.title)) {
        return;
    }

    button.disabled = true;

    sendJson("DELETE", ADMIN_NOTICE_API + "/" + notice.id)
        .then(function () {

            showResultMessage("noticeResult", "공지를 삭제했습니다.", true);

            // 이 페이지의 마지막 공지를 지웠으면 앞 페이지로
            const remaining = document.querySelectorAll("#noticeList .admin-notice").length - 1;
            loadNotices(remaining === 0 && noticePage > 1 ? noticePage - 1 : noticePage);
        })
        .catch(function (error) {

            showResultMessage("noticeResult", error.message, false);
            button.disabled = false;
        });
}
