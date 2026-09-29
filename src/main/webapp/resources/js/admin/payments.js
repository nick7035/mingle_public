/* =========================================================
   관리자 결제 내역 (admin/payments.jsp)

   GET /api/admin/payments?period=&keyword=&page= → AdminPaymentsResponse
     숫자 카드 : 매출(지난 기간 대비) / 결제 건수 / 결제한 회원 / 평균 금액 (0원 보상 지급 제외)
     차트      : 일별 매출 (전체 기간이면 월별) / 등급별
     표        : 결제 최신순 (보상 지급 포함)

   기간 / 검색어 / 페이지는 주소(?period=&keyword=&page=)에도 남긴다
   ========================================================= */

const ADMIN_PAYMENT_API = "/api/admin/payments";

const PERIOD_NAMES = {
    THIS_MONTH: "이번 달",
    LAST_MONTH: "지난달",
    LAST_30_DAYS: "최근 30일",
    ALL: "전체"
};

/* 비교 대상 기간 이름 (매출 카드 아래) */
const PREVIOUS_NAMES = {
    THIS_MONTH: "지난달 같은 기간",
    LAST_MONTH: "전달",
    LAST_30_DAYS: "그 전 30일"
};

const SUBSCRIPTION_STATUS = {
    ACTIVE: { text: "이용 중", className: "live" },
    CANCELLED: { text: "해지 예약", className: "" },
    EXPIRED: { text: "만료", className: "" }
};

const paymentState = {
    period: "THIS_MONTH",
    keyword: "",
    page: 1
};


document.addEventListener("DOMContentLoaded", function () {

    const params = new URLSearchParams(location.search);

    paymentState.period = PERIOD_NAMES[params.get("period")] ? params.get("period") : "THIS_MONTH";
    paymentState.keyword = params.get("keyword") || "";
    paymentState.page = Math.max(1, Number(params.get("page")) || 1);

    document.querySelectorAll(".admin-period button").forEach(function (button) {

        button.classList.toggle("active", button.dataset.period === paymentState.period);

        button.addEventListener("click", function () {
            loadPayments(button.dataset.period, paymentState.keyword, 1);
        });
    });

    const form = document.getElementById("paymentSearchForm");
    form.elements["keyword"].value = paymentState.keyword;

    form.addEventListener("submit", function (event) {
        event.preventDefault();
        loadPayments(paymentState.period, form.elements["keyword"].value.trim(), 1);
    });

    document.getElementById("prevPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadPayments(paymentState.period, paymentState.keyword, paymentState.page - 1);
    });

    document.getElementById("nextPage").addEventListener("click", function (event) {
        event.preventDefault();
        loadPayments(paymentState.period, paymentState.keyword, paymentState.page + 1);
    });

    loadPayments(paymentState.period, paymentState.keyword, paymentState.page);
});


function loadPayments(period, keyword, page) {

    paymentState.period = period;
    paymentState.keyword = keyword;
    paymentState.page = page;

    document.querySelectorAll(".admin-period button").forEach(function (button) {
        button.classList.toggle("active", button.dataset.period === period);
    });

    let query = "?period=" + period + "&page=" + page;

    if (keyword) {
        query += "&keyword=" + encodeURIComponent(keyword);
    }

    history.replaceState(null, "", location.pathname + query);

    fetchJson(ADMIN_PAYMENT_API + query)
        .then(function (data) {

            document.getElementById("paymentError").hidden = true;

            renderPaymentKpis(data);
            renderPaymentChart(data);
            renderPaymentTiers(data);
            renderPaymentTable(data.payments);
        })
        .catch(function (error) {

            console.error("결제 내역 조회 오류:", error);

            const box = document.getElementById("paymentError");
            box.textContent = "결제 내역을 불러오지 못했습니다. " + error.message;
            box.hidden = false;
        });
}


/* =========================================================
   숫자 카드
   ========================================================= */

function renderPaymentKpis(data) {

    setPayText("payRevenue", won(data.revenue));

    const revenueSub = document.getElementById("payRevenueSub");
    revenueSub.classList.remove("up", "down");

    if (data.previousRevenue === null || data.previousRevenue === undefined) {
        revenueSub.textContent = PERIOD_NAMES[data.period] + " 전체";
    } else {
        const delta = data.revenue - data.previousRevenue;

        revenueSub.classList.toggle("up", delta > 0);
        revenueSub.classList.toggle("down", delta < 0);
        revenueSub.textContent = (delta === 0)
            ? PREVIOUS_NAMES[data.period] + "와 같음"
            : (delta > 0 ? "▲ " : "▼ ") + PREVIOUS_NAMES[data.period] + "보다 " + won(Math.abs(delta));
    }

    setPayText("payCount", number(data.paymentCount));
    setPayText("payCountSub", data.rewardCount > 0 ? "보상 지급 " + number(data.rewardCount) + "건 제외" : "");

    setPayText("payPayers", number(data.payerCount));
    setPayText("payPayersSub", data.repeatPayerCount > 0 ? "두 번 이상 결제 " + number(data.repeatPayerCount) + "명" : "");

    setPayText("payAverage", won(data.averageAmount));
}


function setPayText(id, text) {
    document.getElementById(id).textContent = text;
}


function number(value) {
    return Number(value || 0).toLocaleString("ko-KR");
}


function won(value) {
    return "₩" + number(value);
}


/* y축: 124500 → "12만" / 8000 → "8천" */
function shortWon(value) {

    if (value >= 10000) {
        return Math.round(value / 1000) / 10 + "만";
    }
    if (value >= 1000) {
        return Math.round(value / 100) / 10 + "천";
    }
    return String(Math.round(value));
}


/* =========================================================
   차트 (adminCharts.js)
   ========================================================= */

function renderPaymentChart(data) {

    const container = document.getElementById("payChart");
    const hasSales = data.chart.some(function (d) { return d.amount > 0; });

    document.getElementById("payChartTitle").textContent = data.monthly ? "월별 매출" : "일별 매출";
    document.getElementById("payChartCap").textContent = chartCaption(data);
    document.getElementById("payChartEmpty").hidden = hasSales;

    if (!hasSales) {
        container.innerHTML = "";
        return;
    }

    renderBarChart(container, data.chart.map(function (d) {
        return { key: d.date, value: d.amount };
    }), {
        label: PERIOD_NAMES[data.period] + " " + (data.monthly ? "월별" : "일별") + " 매출",
        format: won,
        axis: shortWon
    });
}


function chartCaption(data) {

    if (data.chart.length === 0) {
        return "";
    }

    const first = data.chart[0].date;
    const last = data.chart[data.chart.length - 1].date;

    return first === last ? first : first + " ~ " + last;
}


function renderPaymentTiers(data) {

    const box = document.getElementById("payTiers");
    box.innerHTML = "";

    const total = data.revenue;

    ["GOLD", "PLATINUM"].forEach(function (tier) {

        const found = data.tiers.find(function (t) { return t.tier === tier; });
        const count = found ? found.count : 0;
        const amount = found ? found.amount : 0;
        const percent = total > 0 ? Math.round(amount * 100 / total) : 0;

        const row = document.createElement("div");
        row.classList.add("admin-tier-row", "admin-pay-tier", "tier-" + tier.toLowerCase());

        const name = document.createElement("span");
        name.textContent = TIER_NAMES[tier];

        const track = document.createElement("div");
        track.classList.add("admin-tier-track");

        const fill = document.createElement("div");
        fill.classList.add("admin-tier-fill");
        fill.style.width = percent + "%";
        track.appendChild(fill);

        const value = document.createElement("span");
        value.classList.add("admin-tier-value");
        value.textContent = number(count) + "건 · " + won(amount) + " · " + percent + "%";

        row.appendChild(name);
        row.appendChild(track);
        row.appendChild(value);

        box.appendChild(row);
    });
}


/* =========================================================
   결제 표
   ========================================================= */

function renderPaymentTable(page) {

    document.getElementById("paymentCount").textContent = number(page.totalCount) + "건";

    const body = document.getElementById("paymentTableBody");
    body.innerHTML = "";

    page.items.forEach(function (payment) {
        body.appendChild(createPaymentRow(payment));
    });

    document.getElementById("paymentEmpty").hidden = page.items.length > 0;

    document.getElementById("paymentPages").hidden = page.items.length === 0;
    document.getElementById("currentPage").textContent = page.page;
    document.getElementById("prevPage").hidden = page.page <= 1;
    document.getElementById("nextPage").hidden = !page.hasNext;
}


/* 결제 한 줄 (이메일 / 닉네임 / 상품명은 textContent로) */
function createPaymentRow(payment) {

    const row = document.createElement("tr");
    row.classList.toggle("reward", payment.reward);

    row.appendChild(payCell(formatDateTime(payment.paidAt).slice(5, 16)));

    const userCell = payCell(payment.email);
    userCell.appendChild(document.createElement("br"));
    userCell.appendChild(payChip("admin-sub", payment.nickname || ""));
    row.appendChild(userCell);

    const productCell = payCell("");
    if (payment.tier) {
        productCell.appendChild(payChip("admin-pay-chip tier-" + payment.tier.toLowerCase(), TIER_NAMES[payment.tier]));
        productCell.appendChild(document.createTextNode(" "));
    }
    productCell.appendChild(document.createTextNode(payment.productName || ""));
    row.appendChild(productCell);

    const amountCell = payCell(won(payment.amount));
    amountCell.className = "num";
    row.appendChild(amountCell);

    const methodCell = payCell("");
    methodCell.appendChild(payment.reward
        ? payChip("admin-pay-chip reward", "보상 지급")
        : payChip("admin-pay-chip pay", "카카오페이"));
    row.appendChild(methodCell);

    row.appendChild(payCell(payment.startDate
        ? formatDateTime(payment.startDate).slice(5, 10) + " ~ " + formatDateTime(payment.endDate).slice(5, 10)
        : "-"));

    const statusCell = payCell("");
    const status = SUBSCRIPTION_STATUS[payment.subscriptionStatus];
    if (status) {
        statusCell.appendChild(payChip("admin-pay-chip state " + status.className, status.text));
    }
    row.appendChild(statusCell);

    return row;
}


function payCell(text) {

    const td = document.createElement("td");
    td.textContent = text;
    return td;
}


function payChip(className, text) {

    const el = document.createElement("span");
    el.className = className;
    el.textContent = text;
    return el;
}
