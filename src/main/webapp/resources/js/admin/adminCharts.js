/* =========================================================
   관리자 화면 차트 (관리자 홈 대시보드 / 결제 내역 공용)

   points = [{ key, value }]  (key는 "2026-09-29" 또는 "2026-09")
   options = {
       label  : 화면 낭독용 설명,
       format : 값 → 글자 (y축 / 끝 값 / 툴팁),
       axis   : 값 → y축 글자 (없으면 format)
   }
   renderLineChart(container, points, options)
   renderBarChart(container, points, options)

   색은 admin.css의 .admin-chart-svg 규칙이 정한다.
   ========================================================= */

const CHART = {
    width: 320,
    height: 150,
    left: 34,
    right: 10,
    top: 20,
    bottom: 20
};

const SVG_NS = "http://www.w3.org/2000/svg";


function createSvg(label) {

    const svg = document.createElementNS(SVG_NS, "svg");

    svg.setAttribute("viewBox", "0 0 " + CHART.width + " " + CHART.height);
    svg.setAttribute("role", "img");
    svg.setAttribute("aria-label", label || "");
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


/* "2026-09-29" → "9/29", "2026-09" → "26.9" */
function shortKey(key) {

    const parts = key.split("-");

    return (parts.length === 3)
        ? Number(parts[1]) + "/" + Number(parts[2])
        : parts[0].slice(2) + "." + Number(parts[1]);
}


function chartMax(points) {
    return niceMax(Math.max.apply(null, points.map(function (p) { return p.value; })));
}


/* 가로 눈금선 + y 값 + x 날짜(처음 / 가운데 / 끝) */
function drawAxes(svg, points, max, xFor, options) {

    const axis = options.axis || options.format;

    for (let i = 0; i <= 3; i++) {

        const value = max * i / 3;
        const y = yFor(value, max);

        svg.appendChild(svgEl("line", {
            x1: CHART.left, x2: CHART.width - CHART.right, y1: y, y2: y
        }, "chart-grid"));

        const label = svgEl("text", { x: CHART.left - 6, y: y + 3, "text-anchor": "end" }, "chart-label");
        label.textContent = axis(value);
        svg.appendChild(label);
    }

    const last = points.length - 1;
    const middle = Math.floor(last / 2);

    const ticks = (last === 0) ? [[0, "middle"]] : [[0, "start"], [middle, "middle"], [last, "end"]];

    ticks.forEach(function (tick) {

        const label = svgEl("text", {
            x: xFor(tick[0]), y: CHART.height - 4, "text-anchor": tick[1]
        }, "chart-label");

        label.textContent = shortKey(points[tick[0]].key);
        svg.appendChild(label);
    });
}


/* 마우스를 올린 날짜의 값 (hover 영역은 하루 폭 전체) */
function addHoverTargets(svg, container, points, max, xFor, options, onHover) {

    const tooltip = getTooltip(container);
    const slot = plotWidth() / points.length;

    points.forEach(function (point, index) {

        const target = svgEl("rect", {
            x: xFor(index) - slot / 2,
            y: CHART.top,
            width: slot,
            height: plotHeight(),
            fill: "transparent"
        }, "chart-hit");

        target.addEventListener("mouseenter", function () {

            tooltip.textContent = shortKey(point.key) + " · " + options.format(point.value);
            tooltip.hidden = false;

            const box = svg.getBoundingClientRect();
            const scale = box.width / CHART.width;

            tooltip.style.left = Math.min(Math.max(xFor(index) * scale, 50), box.width - 50) + "px";
            tooltip.style.top = (yFor(point.value, max) * scale - 34) + "px";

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


/* 선 차트 (끝 값 강조) */
function renderLineChart(container, points, options) {

    container.innerHTML = "";

    if (points.length === 0) {
        return;
    }

    const max = chartMax(points);
    const last = points.length - 1;

    const xFor = function (index) {
        return CHART.left + plotWidth() * (last === 0 ? 0.5 : index / last);
    };

    const svg = createSvg(options.label);

    drawAxes(svg, points, max, xFor, options);

    const coords = points.map(function (point, index) {
        return xFor(index) + "," + yFor(point.value, max);
    });

    svg.appendChild(svgEl("path", {
        d: "M" + coords.join(" L") +
           " L" + xFor(last) + "," + yFor(0, max) +
           " L" + xFor(0) + "," + yFor(0, max) + " Z"
    }, "chart-area"));

    svg.appendChild(svgEl("path", { d: "M" + coords.join(" L") }, "chart-line"));

    const endY = yFor(points[last].value, max);

    svg.appendChild(svgEl("circle", { cx: xFor(last), cy: endY, r: 4 }, "chart-point"));

    const endLabel = svgEl("text", { x: xFor(last) - 6, y: endY - 8, "text-anchor": "end" }, "chart-value");
    endLabel.textContent = options.format(points[last].value);
    svg.appendChild(endLabel);

    const hoverPoint = svgEl("circle", { cx: 0, cy: 0, r: 4 }, "chart-point");
    hoverPoint.style.display = "none";
    svg.appendChild(hoverPoint);

    addHoverTargets(svg, container, points, max, xFor, options, {
        show: function (index) {
            hoverPoint.setAttribute("cx", xFor(index));
            hoverPoint.setAttribute("cy", yFor(points[index].value, max));
            hoverPoint.style.display = "";
        },
        hide: function () {
            hoverPoint.style.display = "none";
        }
    });

    container.appendChild(svg);
}


/* 막대 차트 (마지막 막대 강조) */
function renderBarChart(container, points, options) {

    container.innerHTML = "";

    if (points.length === 0) {
        return;
    }

    const max = chartMax(points);
    const last = points.length - 1;
    const slot = plotWidth() / points.length;
    const barWidth = Math.max(Math.min(slot - 2, 16), 2);

    const xFor = function (index) {
        return CHART.left + slot * index + slot / 2;
    };

    const svg = createSvg(options.label);

    drawAxes(svg, points, max, xFor, options);

    const bars = points.map(function (point, index) {

        const top = yFor(point.value, max);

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
        x: Math.min(xFor(last), CHART.width - CHART.right - 2),
        y: yFor(points[last].value, max) - 6,
        "text-anchor": "end"
    }, "chart-value");

    endLabel.textContent = options.format(points[last].value);
    svg.appendChild(endLabel);

    addHoverTargets(svg, container, points, max, xFor, options, {
        show: function (index) {
            bars[index].classList.add("hover");
        },
        hide: function (index) {
            bars[index].classList.remove("hover");
        }
    });

    container.appendChild(svg);
}
