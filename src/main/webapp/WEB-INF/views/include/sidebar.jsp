<%@ page pageEncoding="UTF-8" %>
<%--
    왼쪽 사이드바 (디스커버리 / 구독 관리 / 피드 / 메시지·좋아요 화면 공용)
      <%@ include file="/WEB-INF/views/include/sidebar.jsp" %>
    최근 채팅 목록은 sidebar.js가 GET /api/chats?section=MESSAGES로 채운다.
    스타일은 resources/css/sidebar.css, 동작은 resources/js/sidebar.js
--%>

<aside class="discover-sidebar" id="discoverSidebar">

    <!-- 좁은 화면에서만 보이는 사이드바 여닫기 버튼 -->
    <button type="button" class="sidebar-toggle" id="sidebarToggle" aria-label="메뉴 열기">☰</button>

    <div class="sidebar-body">

        <div class="sidebar-section">

            <div class="sidebar-section-header">
                <span>최근 채팅 및 매칭내역</span>
                <span class="sidebar-count" id="recentChatCount" hidden>0</span>
            </div>

            <!--
                모임 단체 채팅방 (sidebar.js가 GET /api/group-chats로 채운다, 안 연 방은 하이라이트)
                모임 채팅이 있을 때만 "모임 채팅 / 1:1 채팅" 소제목을 보여 준다
            -->
            <div class="sidebar-subheader" id="groupChatSubheader" hidden>모임 채팅</div>
            <div class="sidebar-chat-list" id="recentGroupChatList"></div>

            <div class="sidebar-subheader" id="directChatSubheader" hidden>1:1 채팅</div>

            <!-- sidebar.js가 GET /api/chats?section=MESSAGES 로 채운다 -->
            <div class="sidebar-chat-list" id="recentChatList">
                <p class="sidebar-empty" id="recentChatEmpty" hidden>아직 대화가 없어요.</p>
            </div>

            <a class="sidebar-all-messages-btn" href="${pageContext.request.contextPath}/chats">전체 메시지 보기 →</a>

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
