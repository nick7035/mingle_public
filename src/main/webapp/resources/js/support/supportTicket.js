/* =========================================================
   고객 문의 카드 (회원 / 관리자 화면 공용)

   createTicketCard(ticket, admin)
   - ticket : SupportTicketResponse { id, nickname, email, categoryName, title, content,
                                      resolved, answer, answeredAt, createdAt }
   - admin  : true면 번호 / 작성자를 보여 주고, 답변칸은 화면(supportAdmin.js)이 붙인다

   사용자가 쓴 글이라 모두 textContent로 넣는다 (HTML로 해석하지 않음)
   날짜는 common.js의 formatDateTime
   ========================================================= */

function createTicketCard(ticket, admin) {

    const card = element("div", "ticket");
    card.classList.toggle("resolved", ticket.resolved);

    const head = element("div", "ticket-head");
    head.appendChild(element("span", "ticket-category", ticket.categoryName));
    head.appendChild(element("span", "ticket-status", ticket.resolved ? "답변 완료" : "답변 대기"));
    card.appendChild(head);

    card.appendChild(element("div", "ticket-title",
        admin ? "#" + ticket.id + " " + ticket.title : ticket.title));

    if (admin) {
        card.appendChild(element("div", "ticket-writer",
            ticket.nickname + " (" + ticket.email + ") · " + formatDateTime(ticket.createdAt)));
    }

    card.appendChild(element("div", "ticket-content", ticket.content));

    if (!admin) {

        card.appendChild(element("div", "ticket-date", formatDateTime(ticket.createdAt)));

        if (ticket.resolved) {

            const answer = element("div", "ticket-answer");
            answer.appendChild(element("div", "ticket-answer-label", "답변 · " + formatDateTime(ticket.answeredAt)));
            answer.appendChild(document.createTextNode(ticket.answer));

            card.appendChild(answer);
        }
    }

    return card;
}


function element(tag, className, text) {

    const el = document.createElement(tag);

    if (className) {
        el.className = className;
    }
    if (text !== undefined && text !== null) {
        el.textContent = text;
    }
    return el;
}

