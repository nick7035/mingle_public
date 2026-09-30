<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>관리자</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/auth.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/support.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/admin.css">    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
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
        <h1>관리자 페이지</h1>

        <!-- 차트 기간 (dashboard.js가 GET /api/admin/stats?days=로 다시 불러온다) -->
        <div class="admin-period" role="group" aria-label="차트 기간">
            <button type="button" data-days="7">7일</button>
            <button type="button" data-days="14" class="active">14일</button>
            <button type="button" data-days="30">30일</button>
        </div>
    </div>

    <p id="statsError" class="admin-stats-error" hidden></p>


    <!-- ================= 숫자 카드 (누르면 해당 관리 화면) ================= -->
    <div class="admin-kpis">

        <a class="admin-kpi" href="${pageContext.request.contextPath}/admin/users">
            <span class="admin-kpi-label">오늘 신규 가입</span>
            <span class="admin-kpi-value" id="kpiSignups">-</span>
            <span class="admin-kpi-sub" id="kpiSignupsSub"></span>
        </a>

        <div class="admin-kpi">
            <span class="admin-kpi-label">오늘 매칭</span>
            <span class="admin-kpi-value" id="kpiMatches">-</span>
            <span class="admin-kpi-sub" id="kpiMatchesSub"></span>
        </div>

        <a class="admin-kpi" href="${pageContext.request.contextPath}/admin/payments">
            <span class="admin-kpi-label">이번 달 구독 매출</span>
            <span class="admin-kpi-value" id="kpiRevenue">-</span>
            <span class="admin-kpi-sub" id="kpiRevenueSub"></span>
        </a>

        <a class="admin-kpi" href="${pageContext.request.contextPath}/admin/users">
            <span class="admin-kpi-label">지금 접속 중</span>
            <span class="admin-kpi-value" id="kpiOnline">-</span>
            <span class="admin-kpi-sub" id="kpiOnlineSub"></span>
        </a>

        <a class="admin-kpi" id="kpiReportsCard" href="${pageContext.request.contextPath}/admin/reports">
            <span class="admin-kpi-label">처리 대기 신고</span>
            <span class="admin-kpi-value" id="kpiReports">-</span>
            <span class="admin-kpi-pill" id="kpiReportsPill" hidden>확인 필요</span>
        </a>

        <a class="admin-kpi" id="kpiTicketsCard" href="${pageContext.request.contextPath}/admin/support">
            <span class="admin-kpi-label">답변 대기 문의</span>
            <span class="admin-kpi-value" id="kpiTickets">-</span>
            <span class="admin-kpi-pill warn" id="kpiTicketsPill" hidden>대기 중</span>
        </a>

    </div>


    <!-- ================= 차트 ================= -->
    <div class="admin-charts">

        <section class="admin-chart">
            <h4>신규 가입</h4>
            <p class="admin-chart-cap" id="signupCap"></p>
            <div class="admin-chart-plot" id="signupChart"></div>
        </section>

        <section class="admin-chart">
            <h4>매칭</h4>
            <p class="admin-chart-cap" id="matchCap"></p>
            <div class="admin-chart-plot" id="matchChart"></div>
        </section>

        <section class="admin-chart">
            <h4>구독 등급 분포</h4>
            <p class="admin-chart-cap" id="tierCap"></p>
            <div class="admin-tier-bars" id="tierBars"></div>
            <p class="admin-chart-cap admin-tier-payments" id="paymentCap"></p>
        </section>

    </div>


    <h2 class="admin-section-title admin-menu-title">메뉴</h2>

    <div class="admin-dashboard-links">

        <a class="admin-dashboard-card" href="${pageContext.request.contextPath}/admin/reports">
            <span class="admin-dashboard-icon">🚩</span>
            <span>신고 관리 <span class="admin-count-badge" id="reportsBadge" hidden></span></span>
        </a>

        <a class="admin-dashboard-card" href="${pageContext.request.contextPath}/admin/support">
            <span class="admin-dashboard-icon">🎧</span>
            <span>문의 관리 <span class="admin-count-badge" id="ticketsBadge" hidden></span></span>
        </a>

        <a class="admin-dashboard-card" href="${pageContext.request.contextPath}/admin/users">
            <span class="admin-dashboard-icon">👤</span>
            <span>회원 관리</span>
        </a>

        <!-- 공지 작성 + 보낸 공지 목록 -->
        <a class="admin-dashboard-card" href="${pageContext.request.contextPath}/admin/notices">
            <span class="admin-dashboard-icon">📢</span>
            <span>공지사항 관리</span>
        </a>

        <a class="admin-dashboard-card" href="${pageContext.request.contextPath}/admin/billing">
            <span class="admin-dashboard-icon">₩</span>
            <span>상품 관리</span>
        </a>

        <!-- 오래된 알림 / 끝난 채팅 / 더미 회원 등 정리 -->
        <a class="admin-dashboard-card" href="${pageContext.request.contextPath}/admin/database">
            <span class="admin-dashboard-icon">🗄️</span>
            <span>데이터 정리</span>
        </a>

    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/admin/adminCharts.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/admin/dashboard.js"></script>

</body>
</html>
