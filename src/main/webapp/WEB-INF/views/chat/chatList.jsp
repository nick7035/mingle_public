<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>메시지</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/resources/css/chat/chatList.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
</head>

<body>

<div class="chat-list-container">

    <!-- =========================
         헤더
         ========================= -->

    <header class="chat-list-header">
        <button type="button" onclick="goUserList()">←</button>
        <h2>메시지</h2>

        <!-- 상단 메뉴 (알림 배지는 common.js가 채운다) -->
        <nav class="header-nav">
            <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
            <a class="logout-link notification-link" href="${pageContext.request.contextPath}/notifications">🔔 알림<span class="notification-badge" hidden></span></a>
            <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
            <a class="logout-link" href="${pageContext.request.contextPath}/profile">내 프로필</a>
            <a class="logout-link logout-action" href="#">로그아웃</a>
        </nav>
    </header>


    <!-- =========================
         받은 좋아요 (chatList.js가 /api/users/likes로 채움)
         Tinder처럼 개수를 보여 주고, 이 화면을 열면 새 좋아요 표시가 사라진다
         ========================= -->

    <section class="like-section">

        <div class="section-header">
            <h3>좋아요 <span class="section-count" id="likeCount"></span></h3>

            <!-- 플래티넘 전용 (아니면 그 화면에서 구독 안내) -->
            <a class="section-link" href="${pageContext.request.contextPath}/users/likes/sent">보낸 좋아요 ›</a>
        </div>

        <div class="like-list" id="likeList"></div>

    </section>


    <!-- =========================
         새로운 매칭 (chatList.js가 /api/chats?section=NEW로 채움)
         메시지가 없는 매칭, 채팅방을 열기 전까지 빨간 점
         첫 메시지가 오가면 아래 메시지 목록으로 옮겨 간다
         ========================= -->

    <section class="new-match-section">

        <div class="section-header">
            <h3>새로운 매칭</h3>
        </div>

        <div class="new-match-list" id="newMatchList"></div>

    </section>


    <!-- =========================
         메시지 (chatList.js가 /api/chats?section=MESSAGES로 채움)
         안 읽은 대화는 빨간 점 + 굵은 글씨
         ========================= -->

    <section class="chat-section">

        <div class="section-header">
            <h3>메시지</h3>
        </div>

        <div class="chat-list" id="chatList"></div>

    </section>

</div>


<script>
    const contextPath =
        '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId =
        Number('${sessionScope.userId}') || null;
</script>
<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>

<script src="${pageContext.request.contextPath}/resources/js/chat/chatList.js"></script>

</body>
</html>
