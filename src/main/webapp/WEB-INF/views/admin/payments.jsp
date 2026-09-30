<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>결제 내역</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/auth.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/support.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/admin.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body class="has-header">

<!-- 상단 메뉴 (채팅 빨간 점 / 알림 배지는 common.js가 채운다) -->
<header class="page-header">

    <button type="button" class="back-btn" data-back>←</button>
    <h2>관리자</h2>

    <nav class="header-nav">
        <a class="logout-link chat-link" href="${pageContext.request.contextPath}/chats">💬 채팅<span class="chat-dot" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/profile">내 프로필</a>
        <a class="logout-link logout-action" href="#">로그아웃</a>
    </nav>

</header>

<div class="auth-container auth-container-admin admin-home">

    <div class="admin-home-head">
        <h1>결제 내역</h1>

        <!-- 기간 (payments.js가 GET /api/admin/payments?period=로 다시 불러온다) -->
        <div class="admin-period" role="group" aria-label="기간">
            <button type="button" data-period="THIS_MONTH" class="active">이번 달</button>
            <button type="button" data-period="LAST_MONTH">지난달</button>
            <button type="button" data-period="LAST_30_DAYS">최근 30일</button>
            <button type="button" data-period="ALL">전체</button>
        </div>
    </div>

    <p id="paymentError" class="admin-stats-error" hidden></p>

    <!-- 회원 검색 (이메일 / 닉네임) -->
    <form id="paymentSearchForm" class="admin-search">
        <input type="text" name="keyword" placeholder="이메일 또는 닉네임으로 회원 검색">
        <button type="submit">검색</button>
    </form>


    <!-- ================= 숫자 카드 (0원 보상 지급 제외) ================= -->
    <div class="admin-kpis admin-kpis-4">

        <div class="admin-kpi">
            <span class="admin-kpi-label">매출</span>
            <span class="admin-kpi-value" id="payRevenue">-</span>
            <span class="admin-kpi-sub" id="payRevenueSub"></span>
        </div>

        <div class="admin-kpi">
            <span class="admin-kpi-label">결제 건수</span>
            <span class="admin-kpi-value" id="payCount">-</span>
            <span class="admin-kpi-sub" id="payCountSub"></span>
        </div>

        <div class="admin-kpi">
            <span class="admin-kpi-label">결제한 회원</span>
            <span class="admin-kpi-value" id="payPayers">-</span>
            <span class="admin-kpi-sub" id="payPayersSub"></span>
        </div>

        <div class="admin-kpi">
            <span class="admin-kpi-label">평균 결제 금액</span>
            <span class="admin-kpi-value" id="payAverage">-</span>
            <span class="admin-kpi-sub">업그레이드 차액 포함</span>
        </div>

    </div>


    <!-- ================= 차트 ================= -->
    <div class="admin-charts admin-charts-2">

        <section class="admin-chart">
            <h4 id="payChartTitle">일별 매출</h4>
            <p class="admin-chart-cap" id="payChartCap"></p>
            <div class="admin-chart-plot" id="payChart"></div>
            <p class="admin-chart-cap" id="payChartEmpty" hidden>이 기간에는 결제가 없습니다.</p>
        </section>

        <section class="admin-chart">
            <h4>등급별</h4>
            <p class="admin-chart-cap">이 기간 결제 기준</p>
            <div class="admin-tier-bars" id="payTiers"></div>
        </section>

    </div>


    <!-- ================= 결제 표 (최신순, 보상 지급 포함) ================= -->
    <div class="ticket-filter">
        <span class="ticket-count" id="paymentCount"></span>
    </div>

    <div class="admin-table-wrap">
        <table class="admin-table admin-payment-table">
            <thead>
                <tr>
                    <th>결제일시</th>
                    <th>회원</th>
                    <th>상품</th>
                    <th class="num">금액</th>
                    <th>결제 방법</th>
                    <th>이용 기간</th>
                    <th>상태</th>
                </tr>
            </thead>
            <tbody id="paymentTableBody"></tbody>
        </table>
    </div>

    <p id="paymentEmpty" class="auth-guide" hidden>결제 내역이 없습니다.</p>

    <div class="ticket-pages" id="paymentPages" hidden>
        <a href="#" id="prevPage">이전</a>
        <span id="currentPage"></span>
        <a href="#" id="nextPage">다음</a>
    </div>

    <div class="auth-links">
        <a href="${pageContext.request.contextPath}/admin">관리자 홈</a>
        <a href="${pageContext.request.contextPath}/admin/billing">상품 관리</a>
        <a href="${pageContext.request.contextPath}/admin/users">회원 관리</a>
    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/admin/adminCharts.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/admin/payments.js"></script>

</body>
</html>
