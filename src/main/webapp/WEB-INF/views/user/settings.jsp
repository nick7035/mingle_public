<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>환경설정</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/user/settings.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body class="settings-page">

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

<div class="settings-container">

    <header class="settings-title">
        <a class="back-btn" data-back href="${pageContext.request.contextPath}/users/list">←</a>
        <h2>환경설정</h2>
    </header>


    <!-- ================= 비밀번호 변경 ================= -->
    <section class="settings-card">

        <h3>비밀번호 변경</h3>

        <!-- 카카오로 가입한 계정은 비밀번호가 없다 (settings.js가 kakaoAccount로 고른다) -->
        <p id="kakaoPasswordGuide" class="settings-guide" hidden>카카오로 가입한 계정이라 비밀번호 없이 카카오로 로그인해요.</p>

        <div id="accountResult" hidden></div>

        <form id="passwordForm" hidden>
            <input type="password" name="currentPassword" placeholder="현재 비밀번호" required>
            <input type="password" name="newPassword" placeholder="새 비밀번호 (8자 이상)" minlength="8" required>
            <input type="password" name="newPasswordConfirm" placeholder="새 비밀번호 재입력" minlength="8" required>
            <button type="submit" class="secondary-btn">비밀번호 변경</button>
        </form>

    </section>


    <!-- ================= 접속 상태 숨기기 (골드 이상) ================= -->
    <section class="settings-card">

        <div class="settings-toggle-row">

            <div>
                <h3>접속 상태 숨기기</h3>
                <p class="settings-guide">켜면 다른 회원에게 "지금 접속 중"과 마지막 활동 시간이 보이지 않아요.</p>
            </div>

            <label class="settings-switch">
                <input type="checkbox" id="hideActivityToggle" disabled>
                <span class="settings-switch-slider"></span>
            </label>

        </div>

        <!-- 골드 이상이 아니면 settings.js가 보여 준다 -->
        <p id="hideActivityLocked" class="settings-guide settings-locked" hidden>
            골드 이상 구독 회원만 쓸 수 있어요. <a href="${pageContext.request.contextPath}/subscription">구독 보기</a>
        </p>

        <div id="hideActivityResult" hidden></div>

    </section>


    <!-- ================= 휴면 ================= -->
    <section class="settings-card">

        <h3>휴면으로 바꾸기</h3>

        <!-- 지금 상태에 따라 둘 중 하나만 보인다 (settings.js가 status로 고른다) -->
        <div id="pausedBox" hidden>
            <p class="settings-guide">지금 휴면 상태라 다른 회원의 추천에 보이지 않아요.</p>
            <button type="button" id="unpauseBtn" class="secondary-btn">휴면 해제</button>
        </div>

        <div id="activeBox" hidden>
            <p class="settings-guide">잠시 쉬고 싶다면 휴면으로 바꿔 추천에서 숨길 수 있어요. 다시 로그인하면 자동으로 해제돼요.</p>
            <button type="button" id="pauseBtn" class="secondary-btn">휴면으로 바꾸기</button>
        </div>

    </section>

    <!-- ================= 차단 유저 관리 ================= -->
    <section class="settings-card">

        <h3>차단 유저 관리</h3>

        <p class="settings-guide">채팅방에서 신고하면서 차단한 회원이에요. 차단을 해제하면 남아 있는 채팅방에서 다시 대화할 수 있어요.</p>

        <div id="blockResult" hidden></div>

        <ul id="blockedList" class="blocked-list"></ul>

        <p id="blockedEmpty" class="settings-guide" hidden>차단한 회원이 없어요.</p>

    </section>


    <!-- ================= 탈퇴 ================= -->
    <section class="settings-card">

        <h3>탈퇴하기</h3>

        <p class="settings-guide">탈퇴 후 7일 안에 다시 로그인하면 계정이 복구돼요. 7일이 지나면 로그인할 수 없어요.</p>

        <button type="button" id="withdrawBtn" class="danger-btn">탈퇴하기</button>

    </section>

</div>

<script>
    const contextPath = '${pageContext.request.contextPath}';
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/settings.js"></script>

</body>
</html>
