<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>내 프로필</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/interest.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/photoUpload.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/profile.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body class="profile-page">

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

<div class="profile-container">

    <header class="profile-title">
        <a class="back-btn" data-back href="${pageContext.request.contextPath}/users/list">←</a>
        <h2>내 프로필 수정</h2>
    </header>

    <!-- 플래시 속성 (로그인하며 휴면·탈퇴에서 복구되었을 때) -->
    <c:if test="${restored}">
        <div class="profile-message">다시 오신 것을 환영해요! 휴면 / 탈퇴가 해제되어 계정이 다시 활성화되었습니다.</div>
    </c:if>


    <!-- ================= 등록된 사진 ================= -->
    <section class="profile-card">

        <h3>등록된 사진</h3>

        <!-- GET /api/profile의 photos (profile.js) -->
        <p id="photoEmpty" class="profile-guide" hidden>아직 등록한 사진이 없습니다. 아래에서 추가해 주세요.</p>

        <div id="photoList" class="photo-list"></div>

    </section>


    <!-- 값은 profile.js가 GET /api/profile로 채우고, 저장은 PUT /api/profile (JSON) -->
    <form id="profileForm">

        <!-- ================= 사진 추가 ================= -->
        <section class="profile-card">

            <h3>사진 추가</h3>

            <p class="profile-guide">
                사진을 고르면 먼저 임시 저장되고, 아래 저장 버튼을 눌러야 등록됩니다.
            </p>

            <input type="file" id="photoInput" accept="image/*" multiple>

            <div id="tempPhotoList" class="temp-photo-list"></div>

        </section>


        <!-- ================= 계정 ================= -->
        <section class="profile-card">

            <h3>계정</h3>

            <div class="profile-grid-2">
                <div>
                    <label>이메일</label>
                    <input type="email" id="email" disabled>
                </div>
                <div>
                    <label for="phone">휴대폰 번호 (바꿀 수 없음)</label>
                    <input type="text"
                           id="phone"
                           name="phone"
                           disabled>
                </div>
            </div>

        </section>


        <!-- ================= 프로필 ================= -->
        <section class="profile-card">

            <h3>프로필</h3>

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

            <div class="profile-grid-2">
                <div>
                    <label>생년월일 / 성별 (바꿀 수 없음)</label>
                    <input type="text" id="birthGender" disabled>
                </div>
                <div>
                    <label for="region">거주 지역</label>
                    <input type="text"
                           id="region"
                           name="region"
                           required>
                </div>
            </div>

            <div class="profile-grid-3">
                <%@ include file="/WEB-INF/views/include/profileOptionFields.jsp" %>
            </div>

        </section>


        <!-- ================= 관심사 ================= -->
        <section class="profile-card">

            <h3>관심사 (3개 이상)</h3>

            <!-- GET /api/interests (profileForm.js의 renderInterests) -->
            <div class="interest-list" id="interestList"></div>

            <div class="interest-add">
                <input type="text" id="customInterestInput" placeholder="목록에 없다면 입력 후 추가해 주세요" maxlength="30">
                <button type="button" id="customInterestAddBtn" class="secondary-btn">추가</button>
            </div>
            <p id="interestCountHint" class="field-result"></p>

        </section>

        <div id="profileResult" hidden></div>

        <div class="profile-save-row">
            <button type="submit" id="profileSaveBtn" class="profile-save-btn">저장</button>
        </div>

    </form>


    <!-- 관리자에게만 보인다 (common.js가 GET /api/auth/me로 확인) -->
    <div class="profile-links">
        <a class="admin-only" href="${pageContext.request.contextPath}/admin/support" hidden>문의 관리</a>
        <a class="admin-only" href="${pageContext.request.contextPath}/admin/users" hidden>회원 관리</a>
    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;

    // 더 올릴 수 있는 장수 (profile.js가 등록된 사진 수를 보고 바꾼다, photoUpload.js가 읽음)
    let photoLimit = 3;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/photoUpload.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/profileForm.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/profile/profile.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/nicknameCheck.js"></script>

</body>
</html>
