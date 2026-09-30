<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>보낸 좋아요</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/user/sentLikes.css">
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
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/subscription">구독 관리</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="app-nav-tab active" href="${pageContext.request.contextPath}/chats">메시지 · 좋아요</a>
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

<div class="sent-likes-container">

    <header class="sent-likes-title">
        <a class="back-btn" data-back href="${pageContext.request.contextPath}/users/list">←</a>
        <h2>보낸 좋아요</h2>
    </header>

    <p class="sent-likes-guide">최근 7일 동안 좋아요를 보냈고 아직 매칭되지 않은 회원이에요.</p>


    <!-- 플래티넘이 아니면 서버가 403 → 구독 안내 (sentLikes.js) -->
    <section class="sent-likes-locked" id="sentLikesLocked" hidden>
        <div class="sent-likes-locked-icon">💎</div>
        <p id="sentLikesLockedMessage"></p>
        <a href="${pageContext.request.contextPath}/subscription">플래티넘 알아보기</a>
    </section>


    <!-- 목록 (sentLikes.js가 /api/users/likes/sent로 채움) -->
    <section class="sent-likes-grid" id="sentLikeList"></section>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/sentLikes.js"></script>

</body>
</html>
