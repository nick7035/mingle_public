<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>관리자</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/auth.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/support.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/admin.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
</head>

<body class="has-header">

<!-- 상단 메뉴 (채팅 빨간 점 / 알림 배지는 common.js가 채운다) -->
<header class="page-header">

    <button type="button" class="back-btn" data-back>←</button>
    <h2>관리자</h2>

    <nav class="header-nav">
        <a class="logout-link chat-link" href="${pageContext.request.contextPath}/chats">💬 채팅<span class="chat-dot" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="logout-link notification-link" href="${pageContext.request.contextPath}/notifications">🔔 알림<span class="notification-badge" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/profile">내 프로필</a>
        <a class="logout-link logout-action" href="#">로그아웃</a>
    </nav>

</header>

<div class="auth-container auth-container-admin">

    <h1>관리자 페이지</h1>

    <div class="admin-dashboard-links">

        <a class="admin-dashboard-card" href="${pageContext.request.contextPath}/admin/reports">
            <span class="admin-dashboard-icon">🚩</span>
            <span>신고 관리</span>
        </a>

        <a class="admin-dashboard-card" href="${pageContext.request.contextPath}/admin/support">
            <span class="admin-dashboard-icon">🎧</span>
            <span>문의 관리</span>
        </a>

        <a class="admin-dashboard-card" href="${pageContext.request.contextPath}/admin/users">
            <span class="admin-dashboard-icon">👤</span>
            <span>회원 관리</span>
        </a>

    </div>


    <h3 class="admin-section-title">공지사항 작성</h3>

    <p class="auth-guide">보내면 모든 회원의 알림함에 바로 들어갑니다.</p>

    <div id="noticeResult" hidden></div>

    <!-- POST /api/admin/notifications/broadcast { content } -->
    <form id="noticeForm" class="admin-notice-form">
        <textarea name="content" rows="3" maxlength="200" placeholder="공지 내용 (200자까지)" required></textarea>
        <button type="submit">전체 발송</button>
    </form>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/admin/dashboard.js"></script>

</body>
</html>
