/* =========================================================
   관리자 홈 대시보드 (admin/dashboard.jsp)

   GET /api/admin/stats?days= → AdminStatsResponse
     숫자 카드 : 오늘 가입 / 오늘 매칭 / 이번 달 매출 / 지금 접속 중 / 대기 신고 / 대기 문의
     차트      : 날짜별 가입(선) / 날짜별 매칭(막대) / 구독 등급 분포
   기간 버튼(7 / 14 / 30일)을 누르면 다시 불러온다
   ========================================================= */

const STATS_API = "/api/admin/stats";


document.addEventListener("DOMContentLoaded", function () {

    document.querySelectorAll(".admin-period button").forEach(function (button) {

        button.addEventListener("click", function () {

            document.querySelectorAll(".admin-period button").forEach(function (other) {
                other.classList.toggle("active", other === button);
            });

            loadStats(Number(button.dataset.days));
        });
    });

    loadStats(14);
});


function loadStats(days) {

    fetchJson(STATS_API + "?days=" + days)
        .then(function (stats) {

            document.getElementById("statsError").hidden = true;

            renderKpis(stats);
            // 차트는 adminCharts.js
            renderLineChart(document.getElementById("signupChart"), toPoints(stats.signups), {
                label: "최근 " + stats.days + "일 하루 가입자 수",
                format: function (v) { return formatNumber(v) + "명"; },
                axis: formatNumber
            });

            renderBarChart(document.getElementById("matchChart"), toPoints(stats.matches), {
                label: "최근 " + stats.days + "일 하루 매칭 수",
                format: function (v) { return formatNumber(v) + "건"; },
                axis: formatNumber
            });
            renderTiers(stats);

            document.getElementById("signupCap").textContent = "최근 " + stats.days + "일 · 하루 가입자 수";
            document.getElementById("matchCap").textContent = "최근 " + stats.days + "일 · 하루 매칭 수";
        })
        .catch(function (error) {

            console.error("통계 조회 오류:", error);

            const box = document.getElementById("statsError");
            box.textContent = "통계를 불러오지 못했습니다. " + error.message;
            box.hidden = false;
        });
}


/* =========================================================
   숫자 카드
   ========================================================= */

function renderKpis(stats) {

    setText("kpiSignups", formatNumber(stats.todaySignups));
    setDelta("kpiSignupsSub", stats.todaySignups - stats.yesterdaySignups, "명");

    setText("kpiMatches", formatNumber(stats.todayMatches));
    setDelta("kpiMatchesSub", stats.todayMatches - stats.yesterdayMatches, "건");

    setText("kpiRevenue", "₩" + formatNumber(stats.monthRevenue));
    setText("kpiRevenueSub", "결제 " + formatNumber(stats.monthPaymentCount) + "건");

    setText("kpiOnline", formatNumber(stats.onlineCount));
    setText("kpiOnlineSub", "전체 활성 회원 " + formatNumber(stats.activeUserCount) + "명");

    setPending("kpiReports", "kpiReportsPill", "kpiReportsCard", "reportsBadge", stats.pendingReports);
    setPending("kpiTickets", "kpiTicketsPill", "kpiTicketsCard", "ticketsBadge", stats.pendingTickets);
}


function setText(id, text) {
    document.getElementById(id).textContent = text;
}


/* 어제와 비교 (▲ 늘었음 / ▼ 줄었음) */
function setDelta(id, delta, unit) {

    const element = document.getElementById(id);

    element.classList.toggle("up", delta > 0);
    element.classList.toggle("down", delta < 0);

    if (delta === 0) {
        element.textContent = "어제와 같음";
    } else {
        element.textContent = (delta > 0 ? "▲ " : "▼ ") + "어제보다 " + formatNumber(Math.abs(delta)) + unit;
    }
}


/* 대기 건수가 있으면 카드 강조 + 아래 메뉴 카드에 배지 */
function setPending(valueId, pillId, cardId, badgeId, count) {

    setText(valueId, formatNumber(count));

    document.getElementById(pillId).hidden = count === 0;
    document.getElementById(cardId).classList.toggle("alert", count > 0);

    const badge = document.getElementById(badgeId);
    badge.textContent = count;
    badge.hidden = count === 0;
}


/* DailyCount[] → 차트 점 */
function toPoints(counts) {

    return counts.map(function (c) {
        return { key: c.date, value: c.count };
    });
}


function formatNumber(value) {
    return Number(value || 0).toLocaleString("ko-KR");
}


/* =========================================================
   구독 등급 분포 (가로 막대, 무료 → 골드 → 플래티넘)
   ========================================================= */

function renderTiers(stats) {

    const box = document.getElementById("tierBars");
    box.innerHTML = "";

    const total = stats.activeUserCount;

    document.getElementById("tierCap").textContent = "활성 회원 " + formatNumber(total) + "명 기준";

    ["BASIC", "GOLD", "PLATINUM"].forEach(function (tier) {

        const found = stats.tiers.find(function (t) { return t.tier === tier; });
        const count = found ? found.count : 0;
        const percent = total > 0 ? Math.round(count * 100 / total) : 0;

        const row = document.createElement("div");
        row.classList.add("admin-tier-row", "tier-" + tier.toLowerCase());

        const name = document.createElement("span");
        name.textContent = TIER_NAMES[tier];

        const track = document.createElement("div");
        track.classList.add("admin-tier-track");

        const fill = document.createElement("div");
        fill.classList.add("admin-tier-fill");
        fill.style.width = (total > 0 ? count * 100 / total : 0) + "%";

        track.appendChild(fill);

        const value = document.createElement("span");
        value.classList.add("admin-tier-value");
        value.textContent = formatNumber(count) + " · " + percent + "%";

        row.appendChild(name);
        row.appendChild(track);
        row.appendChild(value);

        box.appendChild(row);
    });

    const payments = stats.monthPayments
        .filter(function (p) { return p.count > 0; })
        .map(function (p) { return (TIER_NAMES[p.tier] || p.tier) + " " + formatNumber(p.count); });

    document.getElementById("paymentCap").textContent =
        "이번 달 결제 " + formatNumber(stats.monthPaymentCount) + "건" +
        (payments.length > 0 ? " · " + payments.join(" / ") : "");
}
