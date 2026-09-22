<%@ page pageEncoding="UTF-8" %>
<%--
    공용 모달 (알림 및 공지사항 / 고객센터)
      <%@ include file="/WEB-INF/views/include/appModals.jsp" %>
    사이드바(include/sidebar.jsp)가 있는 화면 어디서든 이 include + 아래 두 스크립트만 있으면 된다.
      <script src="${pageContext.request.contextPath}/resources/js/support/supportTicket.js"></script>
      <script src="${pageContext.request.contextPath}/resources/js/user/discoverModals.js"></script>
    스타일은 resources/css/appModals.css, 동작은 discoverModals.js
--%>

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
