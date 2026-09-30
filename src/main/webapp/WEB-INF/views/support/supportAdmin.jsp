<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>문의 관리</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/auth.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/support.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body class="has-header">

<!-- 상단 메뉴 (채팅 빨간 점 / 알림 배지는 common.js가 채운다) -->
<header class="page-header">

    <button type="button" class="back-btn" data-back>←</button>
    <h2>문의 관리</h2>

    <nav class="header-nav">
        <a class="logout-link chat-link" href="${pageContext.request.contextPath}/chats">💬 채팅<span class="chat-dot" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/profile">내 프로필</a>
        <a class="logout-link logout-action" href="#">로그아웃</a>
    </nav>

</header>

<div class="auth-container auth-container-admin">

    <h1>문의 관리</h1>

    <div id="supportResult" hidden></div>

    <!-- 상태 필터 (supportAdmin.js, 주소의 ?status=&page= 와 맞춘다) -->
    <div class="ticket-filter">
        <a href="#" data-status="">전체</a>
        <a href="#" data-status="PENDING">답변 대기</a>
        <a href="#" data-status="RESOLVED">답변 완료</a>
        <span class="ticket-count" id="ticketCount"></span>
    </div>

    <p id="ticketEmpty" class="auth-guide" hidden>문의가 없습니다.</p>

    <!-- GET /api/admin/support/tickets -->
    <div id="ticketList" class="ticket-list"></div>

    <!-- 페이지 이동 -->
    <div class="ticket-pages" id="ticketPages" hidden>
        <a href="#" id="prevPage">이전</a>
        <span id="currentPage"></span>
        <a href="#" id="nextPage">다음</a>
    </div>

    <div class="auth-links">
        <a href="${pageContext.request.contextPath}/admin">관리자 홈</a>
        <a href="${pageContext.request.contextPath}/admin/reports">신고 관리</a>
        <a href="${pageContext.request.contextPath}/admin/users">회원 관리</a>
    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/support/supportTicket.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/support/supportAdmin.js"></script>

</body>
</html>
