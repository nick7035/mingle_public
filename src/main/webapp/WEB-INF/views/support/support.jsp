<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>고객 문의</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/auth.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/support.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body class="has-header">

<!-- 상단 메뉴 (채팅 빨간 점 / 알림 배지는 common.js가 채운다) -->
<header class="page-header">

    <button type="button" class="back-btn" data-back>←</button>
    <h2>고객 문의</h2>

    <nav class="header-nav">
        <a class="logout-link chat-link" href="${pageContext.request.contextPath}/chats">💬 채팅<span class="chat-dot" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="logout-link notification-link" href="${pageContext.request.contextPath}/notifications">🔔 알림<span class="notification-badge" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/profile">내 프로필</a>
        <a class="logout-link logout-action" href="#">로그아웃</a>
    </nav>

</header>

<div class="auth-container auth-container-wide">

    <h1>고객 문의</h1>


    <!-- ================= 문의하기 (support.js → POST /api/support/tickets) ================= -->
    <h2>문의하기</h2>

    <form id="ticketForm">

        <label for="category">분류</label>
        <!-- GET /api/support/categories (support.js) -->
        <select id="category" name="category" required>
            <option value="">선택해 주세요</option>
        </select>

        <input type="text"
               name="title"
               placeholder="제목 (100자까지)"
               maxlength="100"
               required>

        <textarea name="content"
                  rows="6"
                  maxlength="1000"
                  placeholder="어떤 점이 궁금하거나 불편하셨나요? (1000자까지)"
                  required></textarea>

        <div id="ticketResult" hidden></div>

        <button type="submit" id="ticketSubmitBtn">문의 보내기</button>

    </form>


    <!-- ================= 내 문의 (support.js → GET /api/support/tickets) ================= -->
    <h2>내 문의</h2>

    <p id="ticketEmpty" class="auth-guide" hidden>아직 보낸 문의가 없습니다.</p>

    <div id="ticketList" class="ticket-list"></div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/support/supportTicket.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/support/support.js"></script>

</body>
</html>
