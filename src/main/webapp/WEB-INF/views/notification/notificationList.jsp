<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>알림</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/notification.css">
</head>

<body>

<div class="notification-container">

    <header class="notification-header">
        <button type="button" onclick="goUserList()">←</button>
        <h2>알림</h2>

        <!-- 상단 메뉴 (채팅 빨간 점은 common.js가 채운다) -->
        <nav class="header-nav">
            <a class="logout-link chat-link" href="${pageContext.request.contextPath}/chats">💬 채팅<span class="chat-dot" hidden></span></a>
            <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
            <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
            <a class="logout-link" href="${pageContext.request.contextPath}/profile">내 프로필</a>
            <a class="logout-link logout-action" href="#">로그아웃</a>
        </nav>
    </header>


    <!-- ================= 목록 (notificationList.js가 /api/notifications로 채움) ================= -->
    <section class="notification-list" id="notificationList"></section>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/notification/notificationList.js"></script>

</body>
</html>
