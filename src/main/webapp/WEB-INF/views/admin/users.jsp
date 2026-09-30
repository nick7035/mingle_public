<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>회원 관리</title>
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
    <h2>회원 관리</h2>

    <nav class="header-nav">
        <a class="logout-link chat-link" href="${pageContext.request.contextPath}/chats">💬 채팅<span class="chat-dot" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/profile">내 프로필</a>
        <a class="logout-link logout-action" href="#">로그아웃</a>
    </nav>

</header>

<div class="auth-container auth-container-admin">

    <h1>회원 관리</h1>

    <div id="userResult" hidden></div>

    <p class="auth-guide">
        완전 삭제는 탈퇴와 달리 되돌릴 수 없습니다. 매칭, 채팅, 피드, 결제, 문의 기록과 올린 사진까지 모두 지워집니다.
    </p>

    <!-- 테스트 계정 전체 스와이프 초기화 (users.js, 누르면 건수를 보여 주고 한 번 더 확인) -->
    <section class="admin-swipe-bulk">
        <div class="admin-swipe-bulk-text">
            <b>테스트 계정 전체 스와이프 초기화</b>
            <p class="admin-sub">이메일이 <code>@mingle.test</code>인 회원이 보내고 받은 스와이프를 모두 지웁니다. 매칭된 상대와의 스와이프는 남깁니다.</p>
        </div>
        <button type="button" id="testSwipeResetBtn" class="admin-swipe-btn primary">전체 초기화</button>
    </section>

    <div class="admin-swipe-confirm" id="testSwipeConfirm" hidden>
        <span id="testSwipeConfirmText"></span>
        <div class="admin-swipe-actions">
            <button type="button" id="testSwipeCancelBtn" class="admin-swipe-btn">취소</button>
            <button type="button" id="testSwipeConfirmBtn" class="admin-swipe-btn primary">초기화</button>
        </div>
    </div>

    <!-- 검색 (users.js, 주소의 ?keyword=&page= 와 맞춘다) -->
    <form id="userSearchForm" class="admin-search">
        <input type="text" name="keyword" placeholder="이메일 또는 닉네임">
        <button type="submit">검색</button>
    </form>

    <div class="ticket-filter">
        <span class="ticket-count" id="userCount"></span>
    </div>

    <table class="admin-table">
        <thead>
            <tr>
                <th>ID</th>
                <th>이메일 / 닉네임</th>
                <th>상태</th>
                <th>가입 / 마지막 접속</th>
                <th></th>
            </tr>
        </thead>
        <!-- GET /api/admin/users -->
        <tbody id="userTableBody"></tbody>
    </table>

    <p id="userEmpty" class="auth-guide" hidden>회원이 없습니다.</p>

    <!-- 페이지 이동 -->
    <div class="ticket-pages" id="userPages" hidden>
        <a href="#" id="prevPage">이전</a>
        <span id="currentPage"></span>
        <a href="#" id="nextPage">다음</a>
    </div>

    <div class="auth-links">
        <a href="${pageContext.request.contextPath}/admin">관리자 홈</a>
        <a href="${pageContext.request.contextPath}/admin/reports">신고 관리</a>
        <a href="${pageContext.request.contextPath}/admin/support">문의 관리</a>
    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/admin/users.js"></script>

</body>
</html>
