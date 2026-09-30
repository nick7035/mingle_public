<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>Mingle</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/sidebar.css">
    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/resources/css/user/userList.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/appModals.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/report.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/userDetail.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body class="discover-page">

<header class="app-nav">

    <div class="app-nav-brand">
        <a class="app-logo" href="${pageContext.request.contextPath}/users/list">MINGLE</a>
        <a class="app-admin-btn admin-only" href="${pageContext.request.contextPath}/admin" hidden>관리자 페이지</a>
    </div>

    <nav class="app-nav-tabs">
        <a class="app-nav-tab active" href="${pageContext.request.contextPath}/users/list">디스커버리</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/subscription">구독 관리</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/chats">메시지 · 좋아요</a>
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

<div class="discover-layout" id="discoverLayout">

    <%@ include file="/WEB-INF/views/include/sidebar.jsp" %>

    <!-- 사이드바에서 대화를 클릭하면 discoverChat.js가 여기를 채워서 연다 (/chats/{matchId}로 이동하지 않는다) -->
    <section class="discover-chat-panel" id="discoverChatPanel" hidden>

        <div class="chat-room-header">

            <!-- 누르면 상대 상세 프로필 (userDetail.js) -->
            <div class="chat-room-avatar user-detail-trigger" id="discoverChatAvatar" title="프로필 보기">
                <img id="discoverChatPhoto" src="" alt="">
            </div>

            <div class="chat-room-title">
                <span id="discoverChatName">채팅</span>
                <!-- "지금 접속 중" / "3시간 전 활동" (common.js bindPresenceText) -->
                <span id="discoverChatStatus" class="chat-room-status" hidden></span>
            </div>
            <button type="button" id="discoverReportBtn" class="report-trigger-btn" title="신고하기">🚩</button>
            <button type="button" id="discoverLeaveBtn" class="leave-match-btn" title="매칭 나가기">🚪</button>
            <button type="button" id="discoverCloseChatBtn" class="close-chat-btn" title="닫기">✕</button>

        </div>

        <div id="discoverChatMessages" class="chat-messages"></div>

        <!-- 상대가 매칭을 취소한 경우 -->
        <div id="discoverReadOnlyNotice" class="chat-input-area read-only-notice" hidden>
            상대방의 설정에 의해 메시지를 보낼 수 없습니다.
        </div>

        <!-- 사진/동영상을 고르면 여기에 미리보기가 뜨고, 전송을 눌러야 실제로 보낸다 (discoverChat.js) -->
        <div id="discoverPendingFilePreview" class="pending-file-preview" hidden></div>

        <div id="discoverChatInputArea" class="chat-input-area">
            <button type="button" id="discoverAttachBtn" class="attach-btn">📎</button>
            <input type="file" id="discoverFileInput" accept="image/*,video/*" hidden>
            <input type="text" id="discoverMessageInput" class="chat-input" placeholder="메시지를 입력하세요...">
            <button type="button" id="discoverSendBtn" class="send-btn">전송</button>
        </div>

    </section>

    <main class="discover-main">

        <!-- 오늘의 추천 (topPicks.js가 /api/users/top-picks로 채움, 무료 1명 흐림 / 골드 1명 / 플래티넘 3명) -->
        <section class="top-picks" id="topPicks" hidden>

            <div class="top-picks-head">
                <button type="button" class="top-picks-title" id="topPicksToggle" aria-expanded="true">
                    <span class="top-picks-spark">✦</span>오늘의 추천
                    <small>나와 잘 맞는 회원</small>
                    <span class="top-picks-caret" aria-hidden="true">▾</span>
                </button>
                <div class="top-picks-refill">새 추천까지 <b id="topPicksCountdown">--:--:--</b></div>
            </div>

            <div class="top-picks-body" id="topPicksBody">

                <div class="top-picks-row" id="topPicksRow"></div>

                <!-- 무료 회원 -->
                <div class="top-picks-unlock" id="topPicksUnlock" hidden>
                    <p>오늘 회원님과 잘 맞는 회원이 도착했어요.<br><span>골드는 흐림 없이 보고 바로 좋아요를 보낼 수 있어요.</span></p>
                    <a class="top-picks-upgrade" href="${pageContext.request.contextPath}/subscription">골드로 보기</a>
                </div>

            </div>

        </section>

        <!-- 부스트 (골드 이상, userList.js가 /api/boosts로 처리) -->
        <div class="boost-bar">
            <button type="button" id="boostBtn" class="boost-btn">⚡ 부스트</button>
            <span id="boostStatus" class="boost-status"></span>
        </div>

        <!-- 추천 카드 (userList.js가 /api/users로 채움) -->
        <div class="swipe-stage">
            <div class="user-card-list" id="userCardList">

                <div class="user-card-empty">

                    <h2>오늘의 추천을 모두 확인했어요!</h2>

                    <p>
                        새로운 인연을 기다려보세요.
                    </p>

                </div>

            </div>
        </div>

    </main>

</div>


<%@ include file="/WEB-INF/views/include/userDetailModal.jsp" %>

<%@ include file="/WEB-INF/views/include/appModals.jsp" %>
<%@ include file="/WEB-INF/views/include/reportModal.jsp" %>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/sidebar.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/report.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/userDetail.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/swipe/swipe.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/discoverChat.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/support/supportTicket.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/discoverModals.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/userList.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/topPicks.js"></script>

</body>
</html>
