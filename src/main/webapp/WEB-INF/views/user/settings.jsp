<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>환경설정</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/user/settings.css">
</head>

<body>

<header class="settings-header">
    <a href="${pageContext.request.contextPath}/users/list" class="back-btn">←</a>
    <h2>환경설정</h2>
</header>

<div class="settings-body">
    <div class="settings-icon">🛠️</div>
    <h1>준비 중이에요</h1>
    <p>비밀번호 변경, 탈퇴 같은 계정 설정을 곧 이곳에서 다룰 수 있게 됩니다.</p>
    <a class="settings-back-link" href="${pageContext.request.contextPath}/users/list">디스커버리로 돌아가기</a>
</div>

<script>
    const contextPath = '${pageContext.request.contextPath}';
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>

</body>
</html>
