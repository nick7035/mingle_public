/* =========================================================
   문의 관리 (관리자)
   - 목록 : GET /api/admin/support/tickets?status=&page=  (PageResponse)
   - 답변 : PUT /api/admin/support/tickets/{id}/answer   { answer }

   필터 / 페이지는 주소(?status=&page=)에도 남겨 새로고침해도 그대로 보이게 한다
   ========================================================= */

const ADMIN_SUPPORT_API = "/api/admin/support/tickets";

const supportState = {
    status: "",
    page: 1
};


document.addEventListener("DOMContentLoaded", function () {

    const params = new URLSearchParams(location.search);

    supportState.status = params.get("status") || "";
    supportState.page = Math.max(1, Number(params.get("page")) || 1);

    document.querySelectorAll(".ticket-filter a").forEach(function (link) {

        link.addEventListener("click", function (event) {
            event.preventDefault();
            loadTickets(link.dataset.status, 1);
        });
    });

    document.getElementById("prevPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadTickets(supportState.status, supportState.page - 1);
    });

    document.getElementById("nextPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadTickets(supportState.status, supportState.page + 1);
    });

    loadTickets(supportState.status, supportState.page);
});


function loadTickets(status, page) {

    supportState.status = status;
    supportState.page = page;

    let query = "?page=" + page;

    if (status) {
        query += "&status=" + encodeURIComponent(status);
    }

    history.replaceState(null, "", location.pathname + query);

    fetchJson(ADMIN_SUPPORT_API + query)
        .then(renderTickets)
        .catch(function (error) {

            showResultMessage("supportResult", error.message, false);
        });
}


function renderTickets(data) {

    document.querySelectorAll(".ticket-filter a").forEach(function (link) {
        link.classList.toggle("active", link.dataset.status === supportState.status);
    });

    document.getElementById("ticketCount").textContent = data.totalCount + "건";

    const list = document.getElementById("ticketList");
    list.innerHTML = "";

    data.items.forEach(function (ticket) {

        const card = createTicketCard(ticket, true);
        card.appendChild(createAnswerForm(ticket));

        list.appendChild(card);
    });

    document.getElementById("ticketEmpty").hidden = data.items.length > 0;

    // 페이지 이동
    document.getElementById("ticketPages").hidden = data.items.length === 0;
    document.getElementById("currentPage").textContent = data.page;
    document.getElementById("prevPage").hidden = data.page <= 1;
    document.getElementById("nextPage").hidden = !data.hasNext;
}


/* 답변칸 (이미 답변했으면 고쳐 쓸 수 있고, 알림은 처음 한 번만 간다) */
function createAnswerForm(ticket) {

    const form = element("form", "ticket-answer-form");

    const textarea = document.createElement("textarea");
    textarea.name = "answer";
    textarea.rows = 3;
    textarea.maxLength = 1000;
    textarea.placeholder = "답변 (1000자까지)";
    textarea.required = true;
    textarea.value = ticket.answer || "";

    const button = document.createElement("button");
    button.type = "submit";
    button.textContent = ticket.resolved ? "답변 수정" : "답변 등록";

    form.appendChild(textarea);
    form.appendChild(button);

    form.addEventListener("submit", function (event) {

        event.preventDefault();
        button.disabled = true;

        sendJson("PUT", ADMIN_SUPPORT_API + "/" + ticket.id + "/answer", { answer: textarea.value.trim() })
            .then(function () {

                showResultMessage("supportResult", "#" + ticket.id + " 답변을 등록했습니다.", true);

                // 상태가 바뀌었으니 목록을 다시 불러온다 (답변 대기 필터면 목록에서 빠진다)
                loadTickets(supportState.status, supportState.page);
            })
            .catch(function (error) {

                showResultMessage("supportResult", error.message, false);
                button.disabled = false;
            });
    });

    return form;
}
