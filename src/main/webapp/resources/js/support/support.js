/* =========================================================
   고객 문의 (회원)
   - 분류      : GET  /api/support/categories
   - 내 문의   : GET  /api/support/tickets
   - 문의 작성 : POST /api/support/tickets → 성공하면 폼을 비우고 목록을 다시 불러온다
   ========================================================= */

const SUPPORT_API = "/api/support/tickets";


document.addEventListener("DOMContentLoaded", function () {

    const form = document.getElementById("ticketForm");

    form.addEventListener("submit", function (event) {
        event.preventDefault();
        createTicket(form);
    });

    loadCategories();
    loadMyTickets();
});


function loadCategories() {

    fetchJson("/api/support/categories")
        .then(function (categories) {

            const select = document.getElementById("category");

            categories.forEach(function (category) {

                const option = document.createElement("option");
                option.value = category.code;
                option.textContent = category.name;

                select.appendChild(option);
            });
        })
        .catch(function (error) {

            console.error("문의 분류 오류:", error);
        });
}


function loadMyTickets() {

    fetchJson(SUPPORT_API)
        .then(function (tickets) {

            const list = document.getElementById("ticketList");
            list.innerHTML = "";

            tickets.forEach(function (ticket) {
                list.appendChild(createTicketCard(ticket, false));
            });

            document.getElementById("ticketEmpty").hidden = tickets.length > 0;
        })
        .catch(function (error) {

            console.error("문의 목록 오류:", error);
        });
}


function createTicket(form) {

    const button = document.getElementById("ticketSubmitBtn");
    button.disabled = true;

    sendJson("POST", SUPPORT_API, {
        category: form.elements["category"].value,
        title: form.elements["title"].value.trim(),
        content: form.elements["content"].value.trim()
    })
    .then(function () {

        form.reset();
        showResultMessage("ticketResult", "문의를 접수했습니다. 답변이 등록되면 알림으로 알려 드릴게요.", true);

        loadMyTickets();
    })
    .catch(function (error) {

        // 입력한 내용은 그대로 둔다
        showResultMessage("ticketResult", error.message, false);
    })
    .finally(function () {

        button.disabled = false;
    });
}
