<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>Mingle</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/resources/css/user/userList.css">
</head>

<body class="discover-page">

<header class="app-nav">

    <div class="app-nav-brand">
        <span class="app-logo">MINGLE</span>
    </div>

    <nav class="app-nav-tabs">
        <a class="app-nav-tab active" href="${pageContext.request.contextPath}/users/list">디스커버리</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/subscription">구독 관리</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/users/likes/sent">좋아요 내역</a>
    </nav>

    <div class="app-nav-right">

        <!-- swipe/limits 조회 완료 후 userList.js가 채워 준다 -->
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

    <aside class="discover-sidebar" id="discoverSidebar">

        <!-- 좁은 화면에서만 보이는 사이드바 여닫기 버튼 -->
        <button type="button" class="sidebar-toggle" id="sidebarToggle" aria-label="메뉴 열기">☰</button>

        <div class="sidebar-body">

            <div class="sidebar-section">

                <div class="sidebar-section-header">
                    <span>최근 채팅 및 매칭내역</span>
                    <span class="sidebar-count" id="recentChatCount" hidden>0</span>
                </div>

                <!-- userList.js가 GET /api/chats?section=MESSAGES 로 채운다 -->
                <div class="sidebar-chat-list" id="recentChatList">
                    <p class="sidebar-empty" id="recentChatEmpty" hidden>아직 대화가 없어요.</p>
                </div>

                <button type="button" class="sidebar-all-messages-btn" id="openAllMessagesBtn">전체 메시지 보기 →</button>

            </div>

            <div class="sidebar-bottom-links">

                <a class="sidebar-bottom-link" href="${pageContext.request.contextPath}/support" id="openSupportModalBtn">
                    <span class="sidebar-bottom-icon">🎧</span>
                    고객센터
                </a>

                <a class="sidebar-bottom-link" href="${pageContext.request.contextPath}/notifications" id="openNotificationModalBtn">
                    <span class="sidebar-bottom-icon">
                        🔔
                        <span class="notification-badge" hidden></span>
                    </span>
                    알림 및 공지사항
                </a>

            </div>

        </div>

    </aside>

    <!-- 사이드바에서 대화를 클릭하면 discoverChat.js가 여기를 채워서 연다 (/chats/{matchId}로 이동하지 않는다) -->
    <section class="discover-chat-panel" id="discoverChatPanel" hidden>

        <div class="chat-room-header">

            <div class="chat-room-avatar">
                <img id="discoverChatPhoto" src="" alt="">
            </div>

            <div class="chat-room-title">
                <span id="discoverChatName">채팅</span>
            </div>

            <button type="button" id="discoverLeaveBtn" class="leave-match-btn" title="매칭 나가기">🚪</button>
            <button type="button" id="discoverCloseChatBtn" class="close-chat-btn" title="닫기">✕</button>

        </div>

        <div id="discoverChatMessages" class="chat-messages"></div>

        <!-- 상대가 매칭을 취소한 경우 -->
        <div id="discoverReadOnlyNotice" class="chat-input-area read-only-notice" hidden>
            상대방이 매칭을 취소했습니다. 대화 내용만 볼 수 있어요.
        </div>

        <div id="discoverChatInputArea" class="chat-input-area">
            <button type="button" id="discoverAttachBtn" class="attach-btn">📎</button>
            <input type="file" id="discoverFileInput" accept="image/*,video/*" hidden>
            <input type="text" id="discoverMessageInput" class="chat-input" placeholder="메시지를 입력하세요...">
            <button type="button" id="discoverSendBtn" class="send-btn">전송</button>
        </div>

    </section>

    <main class="discover-main">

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


<!-- ========================= -->
<!-- 유저 상세 모달 -->
<!-- ========================= -->
<div id="userDetailModal" class="user-detail-modal">

    <div class="user-detail-content">

        <!-- 닫기 버튼 -->
        <button type="button"
                id="userDetailCloseBtn"
                class="user-detail-close-btn">
            ×
        </button>

        <!-- 프로필 이미지 -->
        <div class="user-detail-image">
            <img id="userDetailPhoto"
                 src=""
                 alt="프로필 사진">
        </div>

        <!-- 유저 정보 -->
        <div class="user-detail-info">
            <h2 id="userDetailNickname"></h2>
            <div id="userDetailBasicInfo"></div>
            <div id="userDetailJob"></div>
            <div id="userDetailRegion"></div>
            <p id="userDetailIntroduction"></p>
            <div id="userDetailInterests"></div>
        </div>
    </div>
</div>


<!-- ========================= -->
<!-- 알림 및 공지사항 모달 -->
<!-- ========================= -->
<div id="notificationModal" class="app-modal">

    <div class="app-modal-content">

        <div class="app-modal-header">
            <h3>알림 및 공지사항</h3>
            <button type="button" class="app-modal-close" data-close-modal="notificationModal">×</button>
        </div>

        <!-- discoverModals.js가 GET /api/notifications로 채운다 -->
        <div class="app-modal-body" id="modalNotificationBody">
            <div id="modalNotificationList" class="modal-notification-list"></div>
        </div>

    </div>

</div>


<!-- ========================= -->
<!-- 고객센터 모달 -->
<!-- ========================= -->
<div id="supportModal" class="app-modal">

    <div class="app-modal-content app-modal-content-wide">

        <div class="app-modal-header">
            <h3>고객센터</h3>
            <button type="button" class="app-modal-close" data-close-modal="supportModal">×</button>
        </div>

        <div class="app-modal-body">

            <!-- 문의 작성 (discoverModals.js가 GET /api/support/categories로 분류를 채운다) -->
            <form id="modalTicketForm" class="modal-ticket-form">

                <label for="modalCategory">분류</label>
                <select id="modalCategory" name="category" required>
                    <option value="" disabled selected>선택해 주세요</option>
                </select>

                <label for="modalTitle">제목</label>
                <input type="text" id="modalTitle" name="title" maxlength="100" placeholder="제목을 입력해 주세요" required>

                <label for="modalContent">내용</label>
                <textarea id="modalContent" name="content" maxlength="1000" rows="4" placeholder="문의하실 내용을 입력해 주세요" required></textarea>

                <div id="modalTicketResult" class="modal-ticket-result" hidden></div>

                <button type="submit" id="modalTicketSubmitBtn">문의 등록</button>
            </form>

            <div class="modal-ticket-divider">내 문의</div>

            <!-- discoverModals.js가 GET /api/support/tickets로 채운다 -->
            <div id="modalTicketList" class="modal-ticket-list">
                <p id="modalTicketEmpty" class="modal-ticket-empty" hidden>아직 등록한 문의가 없어요.</p>
            </div>

        </div>

    </div>

</div>


<!-- ========================= -->
<!-- 전체 메시지 보기 모달 -->
<!-- ========================= -->
<div id="allMessagesModal" class="app-modal">

    <div class="app-modal-content app-modal-content-wide">

        <div class="app-modal-header">
            <h3>전체 메시지</h3>
            <button type="button" class="app-modal-close" data-close-modal="allMessagesModal">×</button>
        </div>

        <div class="app-modal-body">

            <input type="text"
                   id="allMessagesSearch"
                   class="all-messages-search"
                   placeholder="🔍 이름으로 검색">

            <!-- discoverModals.js가 GET /api/chats?section=MESSAGES로 채운다 -->
            <div id="allMessagesList" class="all-messages-list">
                <p id="allMessagesEmpty" class="all-messages-empty" hidden>아직 대화가 없어요.</p>
            </div>

            <div class="all-messages-divider" id="newMatchesDivider" hidden>새로운 매칭</div>

            <!-- discoverModals.js가 GET /api/chats?section=NEW로 채운다 -->
            <div id="newMatchesList" class="new-matches-list"></div>

        </div>

    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/swipe/swipe.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/discoverChat.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/support/supportTicket.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/discoverModals.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/userList.js"></script>

</body>
</html>
