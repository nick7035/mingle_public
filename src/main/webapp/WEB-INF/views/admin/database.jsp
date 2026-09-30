<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>데이터 정리</title>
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
    <h2>데이터 정리</h2>

    <nav class="header-nav">
        <a class="logout-link chat-link" href="${pageContext.request.contextPath}/chats">💬 채팅<span class="chat-dot" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/profile">내 프로필</a>
        <a class="logout-link logout-action" href="#">로그아웃</a>
    </nav>

</header>

<div class="auth-container auth-container-admin admin-database">

    <h1>데이터 정리</h1>

    <p class="auth-guide">
        오래됐거나 더 이상 쓰이지 않는 데이터를 골라 지웁니다. 지운 데이터는 되돌릴 수 없으니
        미리보기로 어떤 행이 지워지는지 먼저 확인하세요. "삭제"를 입력해야 실행됩니다.
    </p>

    <div id="cleanupResult" hidden></div>


    <!-- ================= 테이블 현황 (GET /api/admin/cleanup/tables) ================= -->
    <div class="ticket-filter admin-db-head">
        <h3 class="admin-section-title">테이블 현황</h3>
        <span class="admin-sub" id="tableCheckedAt"></span>
        <button type="button" class="admin-db-btn" id="tableRefresh">새로고침</button>
    </div>

    <div class="admin-db-groups" id="tableGroups"></div>


    <!-- ================= 정리 작업 (GET /api/admin/cleanup/tasks) ================= -->
    <div class="ticket-filter admin-db-head">
        <h3 class="admin-section-title">정리 작업</h3>
        <span class="admin-sub">작업 하나는 한 번에 실행되고, 도중에 실패하면 모두 되돌립니다</span>
    </div>

    <div class="admin-db-tasks" id="taskList"></div>


    <!-- ================= 정리 기록 (GET /api/admin/cleanup/logs) ================= -->
    <div class="ticket-filter admin-db-head">
        <h3 class="admin-section-title">정리 기록</h3>
        <span class="admin-sub">최근 20건</span>
    </div>

    <p id="logEmpty" class="auth-guide" hidden>아직 정리한 기록이 없습니다.</p>

    <ul class="admin-db-log" id="logList"></ul>


    <div class="auth-links">
        <a href="${pageContext.request.contextPath}/admin">관리자 홈</a>
        <a href="${pageContext.request.contextPath}/admin/users">회원 관리</a>
    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/admin/database.js"></script>

</body>
</html>
