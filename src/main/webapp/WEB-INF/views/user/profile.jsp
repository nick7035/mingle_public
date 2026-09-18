<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>내 프로필</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/auth.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/profile.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/interest.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/photoUpload.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
</head>

<body class="has-header">

<!-- 상단 메뉴 (채팅 빨간 점 / 알림 배지는 common.js가 채운다) -->
<header class="page-header">

    <button type="button" class="back-btn" onclick="goUserList()">←</button>
    <h2>내 프로필</h2>

    <nav class="header-nav">
        <a class="logout-link" href="${pageContext.request.contextPath}/users/list">추천</a>
        <a class="logout-link chat-link" href="${pageContext.request.contextPath}/chats">💬 채팅<span class="chat-dot" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="logout-link notification-link" href="${pageContext.request.contextPath}/notifications">🔔 알림<span class="notification-badge" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
        <a class="logout-link logout-action" href="#">로그아웃</a>
    </nav>

</header>

<div class="auth-container auth-container-wide">

    <h1>내 프로필</h1>

    <!-- 플래시 속성 (로그인하며 휴면·탈퇴에서 복구되었을 때) -->
    <c:if test="${restored}">
        <div class="auth-message">다시 오신 것을 환영해요! 휴면 / 탈퇴가 해제되어 계정이 다시 활성화되었습니다.</div>
    </c:if>


    <!-- ================= 등록된 사진 ================= -->
    <h2>등록된 사진</h2>

    <!-- GET /api/profile의 photos (profile.js) -->
    <p id="photoEmpty" class="auth-guide" hidden>아직 등록한 사진이 없습니다. 아래에서 추가해 주세요.</p>

    <div id="photoList" class="photo-list"></div>


    <!-- 값은 profile.js가 GET /api/profile로 채우고, 저장은 PUT /api/profile (JSON) -->
    <form id="profileForm">

        <!-- ================= 사진 추가 ================= -->
        <h2>사진 추가</h2>

        <p class="auth-guide">
            사진을 고르면 먼저 임시 저장되고, 아래 저장 버튼을 눌러야 등록됩니다.
        </p>

        <input type="file" id="photoInput" accept="image/*" multiple>

        <div id="tempPhotoList" class="temp-photo-list"></div>


        <!-- ================= 계정 ================= -->
        <h2>계정</h2>

        <label>이메일</label>
        <input type="email" id="email" disabled>

        <label for="phone">휴대폰 번호</label>
        <input type="text"
               id="phone"
               name="phone"
               required>


        <!-- ================= 프로필 ================= -->
        <h2>프로필</h2>

        <label for="nickname">닉네임</label>
        <div class="inline-field">
            <input type="text"
                   id="nickname"
                   name="nickname"
                   maxlength="20"
                   required>
            <button type="button" id="nicknameCheckBtn" class="secondary-btn">중복 확인</button>
        </div>
        <p id="nicknameCheckResult" class="field-result"></p>

        <label>생년월일 / 성별 (바꿀 수 없음)</label>
        <input type="text" id="birthGender" disabled>

        <label for="region">거주 지역</label>
        <input type="text"
               id="region"
               name="region"
               required>

        <%@ include file="/WEB-INF/views/include/profileOptionFields.jsp" %>


        <!-- ================= 관심사 ================= -->
        <h2>관심사 (3개 이상)</h2>

        <!-- GET /api/interests (profileForm.js의 renderInterests) -->
        <div class="interest-list" id="interestList"></div>

        <div id="profileResult" hidden></div>

        <button type="submit" id="profileSaveBtn">저장</button>

    </form>


    <!-- ================= 계정 관리 (profile.js → /api/account) ================= -->
    <section class="account-section">

        <h2>계정 관리</h2>

        <div id="accountResult" hidden></div>


        <!-- 비밀번호 변경 -->
        <h3>비밀번호 변경</h3>

        <!-- 카카오로 가입한 계정은 비밀번호가 없다 (profile.js가 kakaoAccount로 고른다) -->
        <p id="kakaoPasswordGuide" class="auth-guide" hidden>카카오로 가입한 계정이라 비밀번호 없이 카카오로 로그인해요.</p>

        <form id="passwordForm" hidden>
            <input type="password" name="currentPassword" placeholder="현재 비밀번호" required>
            <input type="password" name="newPassword" placeholder="새 비밀번호 (8자 이상)" minlength="8" required>
            <input type="password" name="newPasswordConfirm" placeholder="새 비밀번호 재입력" minlength="8" required>
            <button type="submit" class="secondary-btn">비밀번호 변경</button>
        </form>


        <!-- 휴면 (추천에 보이지 않게) -->
        <h3>휴면</h3>

        <!-- 지금 상태에 따라 둘 중 하나만 보인다 (profile.js가 status로 고른다) -->
        <div id="pausedBox" hidden>
            <p class="auth-guide">지금 휴면 상태라 다른 회원의 추천에 보이지 않아요.</p>
            <button type="button" id="unpauseBtn" class="secondary-btn">휴면 해제</button>
        </div>

        <div id="activeBox" hidden>
            <p class="auth-guide">잠시 쉬고 싶다면 휴면으로 바꿔 추천에서 숨길 수 있어요. 다시 로그인하면 자동으로 해제돼요.</p>
            <button type="button" id="pauseBtn" class="secondary-btn">휴면으로 바꾸기</button>
        </div>


        <!-- 탈퇴 (7일 안에 다시 로그인하면 복구) -->
        <h3>회원 탈퇴</h3>

        <p class="auth-guide">탈퇴 후 7일 안에 다시 로그인하면 계정이 복구돼요. 7일이 지나면 로그인할 수 없어요.</p>

        <button type="button" id="withdrawBtn" class="danger-btn">탈퇴하기</button>

    </section>

    <!-- 상단 메뉴에 없는 페이지 -->
    <div class="auth-links">
        <a href="${pageContext.request.contextPath}/users/likes/sent">보낸 좋아요</a>
        <a href="${pageContext.request.contextPath}/support">고객 문의</a>
        <!-- 관리자에게만 보인다 (common.js가 GET /api/auth/me로 확인) -->
        <a class="admin-only" href="${pageContext.request.contextPath}/admin/support" hidden>문의 관리</a>
        <a class="admin-only" href="${pageContext.request.contextPath}/admin/users" hidden>회원 관리</a>
    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;

    // 더 올릴 수 있는 장수 (profile.js가 등록된 사진 수를 보고 바꾼다, photoUpload.js가 읽음)
    let photoLimit = 5;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/photoUpload.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/profileForm.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/profile/profile.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/nicknameCheck.js"></script>

</body>
</html>
