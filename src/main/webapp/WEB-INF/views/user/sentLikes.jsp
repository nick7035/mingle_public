<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>보낸 좋아요</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/user/sentLikes.css">
</head>

<body>

<div class="sent-likes-container">

    <header class="sent-likes-header">
        <button type="button" onclick="location.href='${pageContext.request.contextPath}/chat/list'">←</button>
        <h2>보낸 좋아요</h2>
    </header>

    <p class="sent-likes-guide">최근 7일 동안 좋아요를 보냈고 아직 매칭되지 않은 회원이에요.</p>


    <!-- 플래티넘이 아니면 서버가 403 → 구독 안내 (sentLikes.js) -->
    <section class="sent-likes-locked" id="sentLikesLocked" hidden>
        <div class="sent-likes-locked-icon">💎</div>
        <p id="sentLikesLockedMessage"></p>
        <a href="${pageContext.request.contextPath}/subscription">플래티넘 알아보기</a>
    </section>


    <!-- 목록 (sentLikes.js가 /api/users/likes/sent로 채움) -->
    <section class="sent-likes-grid" id="sentLikeList"></section>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/sentLikes.js"></script>

</body>
</html>
