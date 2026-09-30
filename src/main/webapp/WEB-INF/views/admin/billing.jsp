<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html lang="ko">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>구독 상품 관리 | Mingle Admin</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/auth.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/support.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/admin.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/adminBilling.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>
<body class="has-header">
<header class="page-header">
    <button type="button" class="back-btn" data-back>←</button>
    <h2>구독 상품 관리</h2>
    <nav class="header-nav">
        <a class="logout-link chat-link" href="${pageContext.request.contextPath}/chats">💬 채팅<span class="chat-dot" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="logout-link notification-link" href="${pageContext.request.contextPath}/notifications">🔔 알림<span class="notification-badge" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/profile">내 프로필</a>
        <a class="logout-link logout-action" href="#">로그아웃</a>
    </nav>
</header>

<main class="billing-page auth-container auth-container-admin">
    <header class="billing-heading">
        <div>
            <p class="billing-eyebrow">ADMIN <span>/</span> BILLING</p>
            <h1>구독 상품 관리</h1>
            <p class="billing-description">상품 가격과 판매 상태를 관리합니다.</p>
            <p class="billing-storage-note">저장한 변경 사항은 구독 구매 화면에 반영됩니다.</p>
        </div>
        <a class="billing-back-link" href="${pageContext.request.contextPath}/subscription">서비스로 돌아가기 <span aria-hidden="true">↗</span></a>
    </header>

    <div id="billingMessage" class="billing-result" role="status" hidden></div>
    <section id="productList" class="billing-products" aria-label="구독 상품 목록" aria-busy="true">
        <p class="billing-loading">상품을 불러오는 중...</p>
    </section>
</main>
<script>
    const contextPath = '${pageContext.request.contextPath}';
    const userId = Number('${sessionScope.userId}') || null;
</script>
<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/admin/billing.js"></script>
</body>
</html>
