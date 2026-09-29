/* =========================================================
   관리자 홈 대시보드 (admin/dashboard.jsp)

   GET /api/admin/stats?days= → AdminStatsResponse
     숫자 카드 : 오늘 가입 / 오늘 매칭 / 이번 달 매출 / 지금 접속 중 / 대기 신고 / 대기 문의
     차트      : 날짜별 가입(선) / 날짜별 매칭(막대) / 구독 등급 분포
   기간 버튼(7 / 14 / 30일)을 누르면 다시 불러온다
   ========================================================= */

const STATS_API = "/api/admin/stats";

/* 차트 그리기 영역 (viewBox 기준, 화면 폭에 맞춰 늘어난다) */
const CHART = {
    width: 320,
    height: 150,
    left: 28,
    right: 10,
    top: 20,
    bottom: 20
};

const SVG_NS = "http://www.w3.org/2000/svg";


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
            renderLineChart(document.getElementById("signupChart"), stats.signups, "명");
            renderBarChart(document.getElementById("matchChart"), stats.matches, "건");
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


function formatNumber(value) {
    return Number(value || 0).toLocaleString("ko-KR");
}


/* =========================================================
   차트 공통 (x: 날짜, y: 0부터 보기 좋은 최댓값까지 3칸)
   ========================================================= */

function createSvg(label) {

    const svg = document.createElementNS(SVG_NS, "svg");

    svg.setAttribute("viewBox", "0 0 " + CHART.width + " " + CHART.height);
    svg.setAttribute("role", "img");
    svg.setAttribute("aria-label", label);
    svg.classList.add("admin-chart-svg");

    return svg;
}


function svgEl(name, attributes, className) {

    const element = document.createElementNS(SVG_NS, name);

    Object.keys(attributes).forEach(function (key) {
        element.setAttribute(key, attributes[key]);
    });

    if (className) {
        element.setAttribute("class", className);
    }

    return element;
}


/* 1 / 2 / 5 × 10^n 단위로 올린 최댓값 (눈금 3칸) */
function niceMax(max) {

    const raw = Math.max(max, 3) / 3;
    const power = Math.pow(10, Math.floor(Math.log10(raw)));
    const step = [1, 2, 5, 10].map(function (n) { return n * power; })
        .find(function (n) { return n >= raw; });

    return step * 3;
}


function plotWidth() {
    return CHART.width - CHART.left - CHART.right;
}


function plotHeight() {
    return CHART.height - CHART.top - CHART.bottom;
}


function yFor(value, max) {
    return CHART.top + plotHeight() * (1 - value / max);
}


/* "2026-09-29" → "9/29" */
function shortDate(date) {

    const parts = date.split("-");

    return Number(parts[1]) + "/" + Number(parts[2]);
}


/* 가로 눈금선 + y 값 + x 날짜(처음 / 가운데 / 끝) */
function drawAxes(svg, counts, max) {

    for (let i = 0; i <= 3; i++) {

        const value = max * i / 3;
        const y = yFor(value, max);

        svg.appendChild(svgEl("line", {
            x1: CHART.left, x2: CHART.width - CHART.right, y1: y, y2: y
        }, "chart-grid"));

        const label = svgEl("text", { x: CHART.left - 6, y: y + 3, "text-anchor": "end" }, "chart-label");
        label.textContent = formatNumber(value);
        svg.appendChild(label);
    }

    const last = counts.length - 1;
    const middle = Math.floor(last / 2);

    [[0, "start"], [middle, "middle"], [last, "end"]].forEach(function (tick) {

        const index = tick[0];
        const x = CHART.left + plotWidth() * (last === 0 ? 0.5 : index / last);

        const label = svgEl("text", {
            x: x, y: CHART.height - 4, "text-anchor": tick[1]
        }, "chart-label");

        label.textContent = shortDate(counts[index].date);
        svg.appendChild(label);
    });
}


/* 마우스를 올린 날짜의 값 (hover 영역은 하루 폭 전체) */
function addHoverTargets(svg, container, counts, unit, xFor, onHover) {

    const tooltip = getTooltip(container);
    const slot = plotWidth() / counts.length;

    counts.forEach(function (count, index) {

        const target = svgEl("rect", {
            x: xFor(index) - slot / 2,
            y: CHART.top,
            width: slot,
            height: plotHeight(),
            fill: "transparent"
        }, "chart-hit");

        target.addEventListener("mouseenter", function () {

            tooltip.textContent = shortDate(count.date) + " · " + formatNumber(count.count) + unit;
            tooltip.hidden = false;

            const box = svg.getBoundingClientRect();
            const scale = box.width / CHART.width;
            const left = xFor(index) * scale;

            tooltip.style.left = Math.min(Math.max(left, 40), box.width - 40) + "px";
            tooltip.style.top = (yFor(count.count, onHover.max) * scale - 34) + "px";

            onHover.show(index);
        });

        target.addEventListener("mouseleave", function () {

            tooltip.hidden = true;
            onHover.hide(index);
        });

        svg.appendChild(target);
    });
}


function getTooltip(container) {

    let tooltip = container.querySelector(".chart-tooltip");

    if (!tooltip) {
        tooltip = document.createElement("div");
        tooltip.classList.add("chart-tooltip");
        tooltip.hidden = true;
        container.appendChild(tooltip);
    }

    return tooltip;
}


/* =========================================================
   선 차트 (신규 가입)
   ========================================================= */

function renderLineChart(container, counts, unit) {

    container.innerHTML = "";

    const max = niceMax(Math.max.apply(null, counts.map(function (c) { return c.count; })));
    const last = counts.length - 1;

    const xFor = function (index) {
        return CHART.left + plotWidth() * (index / last);
    };

    const svg = createSvg("최근 " + counts.length + "일 하루 가입자 수, 오늘 " + counts[last].count + unit);

    drawAxes(svg, counts, max);

    const points = counts.map(function (count, index) {
        return xFor(index) + "," + yFor(count.count, max);
    });

    svg.appendChild(svgEl("path", {
        d: "M" + points.join(" L") +
           " L" + xFor(last) + "," + yFor(0, max) +
           " L" + xFor(0) + "," + yFor(0, max) + " Z"
    }, "chart-area"));

    svg.appendChild(svgEl("path", { d: "M" + points.join(" L") }, "chart-line"));

    // 오늘 값 강조
    const endY = yFor(counts[last].count, max);

    svg.appendChild(svgEl("circle", { cx: xFor(last), cy: endY, r: 4 }, "chart-point"));

    const endLabel = svgEl("text", { x: xFor(last) - 6, y: endY - 8, "text-anchor": "end" }, "chart-value");
    endLabel.textContent = formatNumber(counts[last].count);
    svg.appendChild(endLabel);

    // 마우스를 올린 날의 점
    const hoverPoint = svgEl("circle", { cx: 0, cy: 0, r: 4 }, "chart-point chart-hover-point");
    hoverPoint.style.display = "none";
    svg.appendChild(hoverPoint);

    addHoverTargets(svg, container, counts, unit, xFor, {
        max: max,
        show: function (index) {
            hoverPoint.setAttribute("cx", xFor(index));
            hoverPoint.setAttribute("cy", yFor(counts[index].count, max));
            hoverPoint.style.display = "";
        },
        hide: function () {
            hoverPoint.style.display = "none";
        }
    });

    container.appendChild(svg);
}


/* =========================================================
   막대 차트 (매칭)
   ========================================================= */

function renderBarChart(container, counts, unit) {

    container.innerHTML = "";

    const max = niceMax(Math.max.apply(null, counts.map(function (c) { return c.count; })));
    const last = counts.length - 1;
    const slot = plotWidth() / counts.length;
    const barWidth = Math.max(Math.min(slot - 2, 16), 2);

    const xFor = function (index) {
        return CHART.left + slot * index + slot / 2;
    };

    const svg = createSvg("최근 " + counts.length + "일 하루 매칭 수, 오늘 " + counts[last].count + unit);

    drawAxes(svg, counts, max);

    const bars = counts.map(function (count, index) {

        const top = yFor(count.count, max);

        const bar = svgEl("rect", {
            x: xFor(index) - barWidth / 2,
            y: top,
            width: barWidth,
            height: yFor(0, max) - top,
            rx: Math.min(3, barWidth / 2)
        }, index === last ? "chart-bar today" : "chart-bar");

        svg.appendChild(bar);

        return bar;
    });

    const endLabel = svgEl("text", {
        x: xFor(last), y: yFor(counts[last].count, max) - 6, "text-anchor": "middle"
    }, "chart-value");

    endLabel.textContent = formatNumber(counts[last].count);
    svg.appendChild(endLabel);

    addHoverTargets(svg, container, counts, unit, xFor, {
        max: max,
        show: function (index) {
            bars[index].classList.add("hover");
        },
        hide: function (index) {
            bars[index].classList.remove("hover");
        }
    });

    container.appendChild(svg);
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
