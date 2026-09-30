<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>구독</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/sidebar.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/subscription.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/appModals.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body>

<header class="app-nav">

    <div class="app-nav-brand">
        <a class="app-logo" href="${pageContext.request.contextPath}/users/list">MINGLE</a>
        <a class="app-admin-btn admin-only" href="${pageContext.request.contextPath}/admin" hidden>관리자 페이지</a>
    </div>

    <nav class="app-nav-tabs">
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/users/list">디스커버리</a>
        <a class="app-nav-tab active" href="${pageContext.request.contextPath}/subscription">구독 관리</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/chats">메시지 · 좋아요</a>
    </nav>

    <div class="app-nav-right">

        <!-- 내 등급 조회 완료 후 common.js의 loadTierPill이 채워 준다 -->
        <span class="tier-pill" id="tierPill" hidden></span>

        <div class="app-profile-menu">

            <button type="button" class="app-profile-btn" id="profileMenuBtn">프로필</button>

            <div class="app-profile-dropdown" id="profileMenuDropdown" hidden>
                <a href="${pageContext.request.contextPath}/profile">내 정보 수정</a>
                <a href="${pageContext.request.contextPath}/settings">환경설정</a>
                <a class="logout-action" href="#">로그아웃</a>
            </div>

        </div>

    </div>

</header>

<div class="discover-layout">

    <%@ include file="/WEB-INF/views/include/sidebar.jsp" %>

    <main class="page-main">

        <div class="subscription-container">

            <header class="subscription-title">
                <a class="back-btn" data-back href="${pageContext.request.contextPath}/users/list">←</a>
                <h2>구독</h2>
            </header>


            <!-- 현재 등급 (subscription.js가 /api/subscriptions/me로 채움) -->
            <section class="tier-box" id="tierBox">
                <div class="tier-name" id="tierName">불러오는 중...</div>
                <div class="tier-period" id="tierPeriod"></div>
            </section>


            <section>
                <h3>구독 상품</h3>
                <div class="product-list" id="productList"></div>
            </section>


            <section>
                <h3>결제 내역</h3>
                <div class="history-list" id="historyList"></div>
            </section>

        </div>

    </main>

</div>


<%@ include file="/WEB-INF/views/include/appModals.jsp" %>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // PortOne 결제창 설정 (SubscriptionController가 portone.properties에서 넣어 준다)
    const PORTONE_STORE_ID = '${portoneStoreId}';
    const PORTONE_CHANNEL_KEY = '${portoneChannelKey}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/sidebar.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/support/supportTicket.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/discoverModals.js"></script>
<script src="https://cdn.portone.io/v2/browser-sdk.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/subscription/subscription.js"></script>

</body>
</html>
