<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>

<html>
<head>
    <meta charset="UTF-8">
    <title>단체 채팅방</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/chat/chatRoom.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/chat/groupChatRoom.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body class="chat-page">

<!-- 상단 메뉴 (채팅 빨간 점 / 알림 배지는 common.js가 채운다) -->
<header class="app-nav">

    <div class="app-nav-brand">
        <a class="app-logo" href="${pageContext.request.contextPath}/users/list">MINGLE</a>
        <a class="app-admin-btn admin-only" href="${pageContext.request.contextPath}/admin" hidden>관리자 페이지</a>
    </div>

    <nav class="app-nav-tabs">
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/users/list">디스커버리</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/subscription">구독 관리</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/chats">메시지 · 좋아요</a>
    </nav>

    <div class="app-nav-right">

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

<div class="chat-room-container">

    <!-- 방 이름 / 멤버 (groupChatRoom.js가 GET /api/group-chats/{roomId}로 채운다) -->
    <div class="chat-room-header">
        <a href="${pageContext.request.contextPath}/chats" class="back-btn" data-back>←</a>

        <div class="chat-room-title group-chat-title">
            <span id="groupChatTitle">단체 채팅</span>
            <span class="group-chat-member-names" id="groupChatMembers"></span>
        </div>

        <!-- 방장은 폭파, 나머지는 나가기 (groupChatRoom.js가 방을 불러온 뒤 하나만 보여 준다) -->
        <button type="button" id="destroyGroupChatBtn" class="leave-match-btn" title="채팅방 폭파" hidden>💣</button>
        <button type="button" id="leaveGroupChatBtn" class="leave-match-btn" title="채팅방 나가기" hidden>🚪</button>
    </div>

    <!-- 메시지 (GET /api/group-chats/{roomId}/messages + 실시간 /user/queue/group-chat) -->
    <div id="chatMessages" class="chat-messages"></div>

    <!-- 사진/동영상을 고르면 여기에 미리보기가 뜨고, 전송을 눌러야 실제로 보낸다 (groupChatRoom.js) -->
    <div id="pendingFilePreview" class="pending-file-preview" hidden></div>

    <div id="chatInputArea" class="chat-input-area">
        <button type="button" id="attachBtn" class="attach-btn" title="사진 / 동영상 첨부">📎</button>
        <input type="file" id="fileInput" accept="image/*,video/*" hidden>
        <input type="text" id="messageInput" class="chat-input" placeholder="메시지를 입력하세요" maxlength="1000">
        <button type="button" id="sendBtn" class="send-btn">전송</button>
    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;

    // 현재 단체 채팅방 (주소 /group-chats/{roomId}에서 읽는다)
    const groupRoomId = Number((location.pathname.match(/\/group-chats\/(\d+)/) || [])[1]) || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/chat/groupChatRoom.js"></script>

</body>
</html>
