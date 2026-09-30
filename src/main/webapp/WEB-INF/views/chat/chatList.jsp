<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>메시지 · 좋아요</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/sidebar.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/chat/chatList.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/appModals.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/userDetail.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body class="chat-list-page">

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

<div class="discover-layout">

    <%@ include file="/WEB-INF/views/include/sidebar.jsp" %>

    <main class="page-main">

        <div class="chat-list-container">

            <header class="chat-list-header">
                <a class="back-btn" data-back href="${pageContext.request.contextPath}/users/list">←</a>
                <h2>메시지 · 좋아요</h2>
            </header>


            <!-- =========================
                 받은 좋아요 (chatList.js가 /api/users/likes로 채움)
                 Tinder처럼 개수를 보여 주고, 이 화면을 열면 새 좋아요 표시가 사라진다
                 ========================= -->

            <section class="like-section">

                <div class="section-header">
                    <h3>받은 좋아요 <span class="section-count" id="likeCount"></span></h3>

                    <!-- 플래티넘 전용 (아니면 그 화면에서 구독 안내) -->
                    <a class="section-link" href="${pageContext.request.contextPath}/users/likes/sent">보낸 좋아요 ›</a>
                </div>

                <div class="like-list" id="likeList"></div>

            </section>


            <!-- =========================
                 메시지 (chatList.js가 /api/chats?section=MESSAGES + section=NEW로 채움)
                 새로운 매칭(메시지가 아직 없는 매칭)은 "새 매칭" 표시를 달고 같은 목록에 섞여 나온다.
                 안 읽은 대화는 빨간 점 + 굵은 글씨
                 ========================= -->

            <!-- =========================
                 모임 단체 채팅 (chatList.js가 /api/group-chats로 채움, 방이 없으면 숨김)
                 ========================= -->

            <section class="chat-section" id="groupChatSection" hidden>

                <div class="section-header">
                    <h3>모임 채팅</h3>
                </div>

                <div class="chat-list" id="groupChatList"></div>

            </section>


            <section class="chat-section">

                <div class="section-header">
                    <h3>메시지</h3>
                </div>

                <div class="chat-list" id="chatList"></div>

            </section>

        </div>

    </main>

</div>


<%@ include file="/WEB-INF/views/include/appModals.jsp" %>
<%@ include file="/WEB-INF/views/include/userDetailModal.jsp" %>


<script>
    const contextPath =
        '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId =
        Number('${sessionScope.userId}') || null;
</script>
<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/sidebar.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/userDetail.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/support/supportTicket.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/discoverModals.js"></script>

<script src="${pageContext.request.contextPath}/resources/js/chat/chatList.js"></script>

</body>
</html>
