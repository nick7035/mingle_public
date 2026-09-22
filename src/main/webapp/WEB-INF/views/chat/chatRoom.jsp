<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>

<html>
<head>
    <meta charset="UTF-8">
    <title>채팅방</title>

<link rel="stylesheet"
      href="${pageContext.request.contextPath}/resources/css/chat/chatRoom.css">
  <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
</head>

<body class="chat-page">

<!-- 상단 메뉴 (채팅 빨간 점 / 알림 배지는 common.js가 채운다) -->
<header class="app-nav">

    <div class="app-nav-brand">
        <a class="app-logo" href="${pageContext.request.contextPath}/users/list">MINGLE</a>
    </div>

    <nav class="app-nav-tabs">
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/users/list">디스커버리</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/subscription">구독 관리</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/chats">메시지 · 좋아요</a>
    </nav>

    <div class="app-nav-right">
        <a class="app-icon-btn notification-link" href="${pageContext.request.contextPath}/notifications">
            🔔<span class="notification-badge" hidden></span>
        </a>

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

<div class="chat-room-container">

<!-- 채팅방 헤더 (닉네임/사진은 chatRoom.js가 GET /api/chats/{matchId}로 채운다) -->
<div class="chat-room-header">
    <a href="${pageContext.request.contextPath}/chats" class="back-btn" data-back>←</a>

    <div class="chat-room-avatar">
        <img id="chatPartnerPhoto" src="" alt="" hidden>
    </div>

    <div class="chat-room-title">
        <span id="chatPartnerName">채팅</span>
    </div>

    <!-- 매칭 나가기 (진행 중인 매칭 / 상대가 먼저 나간 매칭 모두) -->
    <button type="button"
            id="leaveMatchBtn"
            class="leave-match-btn"
            onclick="leaveMatch()"
            title="매칭 나가기">
        ✕
    </button>
</div>


<!-- 메시지 영역 (chatRoom.js가 /api/chats/{matchId}/messages로 채움) -->
<div id="chatMessages"
     class="chat-messages">
</div>


<!-- 상대가 매칭을 취소한 경우 (chatRoom.js의 switchToReadOnly) -->
<div id="readOnlyNotice" class="chat-input-area read-only-notice" hidden>
    상대방이 매칭을 취소했습니다. 대화 내용만 볼 수 있어요.
</div>

<div id="chatInputArea" class="chat-input-area">
    <button type="button" id="attachBtn" class="attach-btn">📎</button>
    <input type="file" id="fileInput" accept="image/*,video/*" hidden>
    <input type="text" id="messageInput" class="chat-input" placeholder="메시지를 입력하세요">
    <button type="button" id="sendBtn" class="send-btn">전송</button>
</div>


</div>

<script>

    // Context Path
    const contextPath =
        '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId =
        Number('${sessionScope.userId}') || null;

    // 현재 채팅방 (주소 /chats/{matchId}에서 읽는다)
    const matchId =
        Number((location.pathname.match(/\/chats\/(\d+)/) || [])[1]) || null;

</script>

<!-- 채팅 JS -->
<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/chat/chatRoom.js"></script>

</body>
</html>
