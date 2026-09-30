<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>공지사항 관리</title>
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
    <h2>공지사항 관리</h2>

    <nav class="header-nav">
        <a class="logout-link chat-link" href="${pageContext.request.contextPath}/chats">💬 채팅<span class="chat-dot" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/profile">내 프로필</a>
        <a class="logout-link logout-action" href="#">로그아웃</a>
    </nav>

</header>

<div class="auth-container auth-container-admin">

    <h1>공지사항 관리</h1>

    <!-- ================= 새 공지 작성 (POST /api/admin/notices) ================= -->
    <h3 class="admin-section-title">새 공지 작성</h3>

    <p class="auth-guide">발송하면 모든 회원의 알림함에 제목이 들어가고, 누르면 내용이 팝업으로 보입니다.</p>

    <div id="noticeResult" hidden></div>

    <form id="noticeForm" class="admin-notice-form">

        <label class="admin-notice-field">
            <span class="admin-notice-label">제목 <span class="admin-notice-counter" id="noticeTitleCount">0 / 50</span></span>
            <input type="text" name="title" id="noticeTitle" maxlength="50" placeholder="공지 제목" required>
        </label>

        <label class="admin-notice-field">
            <span class="admin-notice-label">내용 <span class="admin-notice-counter" id="noticeContentCount">0 / 1000</span></span>
            <textarea name="content" id="noticeContent" rows="6" maxlength="1000" placeholder="공지 내용" required></textarea>
        </label>

        <button type="submit">전체 발송</button>

    </form>


    <!-- ================= 보낸 공지 (GET /api/admin/notices) ================= -->
    <div class="ticket-filter admin-notice-list-head">
        <h3 class="admin-section-title">보낸 공지</h3>
        <span class="ticket-count" id="noticeCount"></span>
    </div>

    <p id="noticeEmpty" class="auth-guide" hidden>아직 보낸 공지가 없습니다.</p>

    <div id="noticeList" class="ticket-list"></div>

    <!-- 페이지 이동 -->
    <div class="ticket-pages" id="noticePages" hidden>
        <a href="#" id="prevPage">이전</a>
        <span id="currentPage"></span>
        <a href="#" id="nextPage">다음</a>
    </div>

    <div class="auth-links">
        <a href="${pageContext.request.contextPath}/admin">관리자 홈</a>
    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/support/supportTicket.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/admin/notices.js"></script>

</body>
</html>
