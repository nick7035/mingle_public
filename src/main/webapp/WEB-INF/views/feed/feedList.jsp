<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>피드</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/sidebar.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/feed.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/photoUpload.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/appModals.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/report.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body>

<header class="app-nav">

    <div class="app-nav-brand">
        <a class="app-logo" href="${pageContext.request.contextPath}/users/list">MINGLE</a>
        <a class="app-admin-btn admin-only" href="${pageContext.request.contextPath}/admin" hidden>관리자 페이지</a>
    </div>

    <nav class="app-nav-tabs">
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/users/list">디스커버리</a>
        <a class="app-nav-tab" href="${pageContext.request.contextPath}/subscription">구독 관리</a>
        <a class="app-nav-tab active" href="${pageContext.request.contextPath}/feeds">피드</a>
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

<div class="discover-layout">

    <%@ include file="/WEB-INF/views/include/sidebar.jsp" %>

    <main class="page-main">

        <div class="feed-container">

            <div class="feed-title-row">
                <h1>피드</h1>
                <button type="button" class="feed-write-btn" id="feedWriteBtn">✏️ 글쓰기</button>
            </div>

            <!-- 탭 (feed.js가 GET /api/feeds?category=&mine=로 필터링한다) -->
            <div class="feed-tabs" id="feedTabs">
                <button type="button" class="feed-tab active" data-category="" data-mine="false">전체 피드</button>
                <button type="button" class="feed-tab" data-category="" data-mine="true">내가 쓴 글</button>
                <button type="button" class="feed-tab" data-category="NORMAL" data-mine="false">일상</button>
                <button type="button" class="feed-tab" data-category="PLACE" data-mine="false">데이트 장소</button>
                <button type="button" class="feed-tab" data-category="REVIEW" data-mine="false">만남 후기</button>
                <button type="button" class="feed-tab" data-category="MEETUP" data-mine="false">모임</button>
            </div>


            <!-- ================= 관리자: 주간 인기 보상 수동 실행 (GET /api/auth/me의 admin이면 보인다) ================= -->
            <section class="admin-reward-bar admin-only" hidden>
                <span>주간 인기 보상</span>
                <button type="button" class="admin-reward-btn" data-week="last">지난주 지급</button>
                <button type="button" class="admin-reward-btn" data-week="current">이번 주(테스트) 지급</button>
            </section>


            <!-- ================= 목록 (feed.js가 /api/feeds로 채움) ================= -->
            <section class="feed-list" id="feedList"></section>

            <!-- 다음 10개 (feed.js, 더 받을 글이 있을 때만 보인다) -->
            <button type="button" class="feed-more-btn" id="feedMoreBtn" hidden>더 보기</button>

        </div>

    </main>

</div>


<!-- ================= 글쓰기 / 수정 모달 ================= -->
<div class="app-modal" id="feedWriteModal">

    <div class="app-modal-content">

        <div class="app-modal-header">
            <h3 id="feedModalTitle">🔥 피드 작성</h3>
            <button type="button" class="app-modal-close" id="feedWriteCloseBtn">×</button>
        </div>

        <div class="app-modal-body">

            <section class="feed-form">

                <input type="text"
                       id="feedTitle"
                       placeholder="제목"
                       maxlength="100">

                <select id="feedCategory">
                    <option value="NORMAL">일상</option>
                    <option value="PLACE">장소</option>
                    <option value="REVIEW">후기</option>
                    <option value="MEETUP">모임</option>
                </select>

                <!-- 모임을 고르면 보인다 (새 글일 때만, 모집 인원은 나중에 고칠 수 없다) -->
                <div class="meetup-capacity" id="meetupCapacity" hidden>
                    <div class="meetup-capacity-title">모집 인원</div>

                    <div class="meetup-stepper" data-gender="MALE">
                        <span class="meetup-gender male">남</span>
                        <button type="button" class="meetup-step" data-step="-1" aria-label="남 인원 줄이기">−</button>
                        <span class="meetup-step-value" id="meetupMaleCapacity">2</span>
                        <button type="button" class="meetup-step" data-step="1" aria-label="남 인원 늘리기">+</button>
                    </div>

                    <div class="meetup-stepper" data-gender="FEMALE">
                        <span class="meetup-gender female">여</span>
                        <button type="button" class="meetup-step" data-step="-1" aria-label="여 인원 줄이기">−</button>
                        <span class="meetup-step-value" id="meetupFemaleCapacity">2</span>
                        <button type="button" class="meetup-step" data-step="1" aria-label="여 인원 늘리기">+</button>
                    </div>

                    <div class="meetup-capacity-hint">글쓴이도 자기 성별 자리 1개에 포함돼요. (예: 남 2 = 나 + 남 1명)</div>
                </div>

                <textarea id="feedContent"
                          rows="4"
                          placeholder="어떤 이야기를 나누고 싶으신가요?"
                          maxlength="1000"></textarea>

                <!-- photoUpload.js가 temp에 올리고 미리보기를 붙인다 (사진 1장) -->
                <input type="file" id="photoInput" accept="image/*">

                <div id="tempPhotoList" class="temp-photo-list"></div>

                <!-- 수정할 때만 보인다 (새 사진을 올리면 교체, 이걸 켜면 사진을 뗀다) -->
                <label id="removeImageRow" class="remove-image-row" hidden=true>
                    <input type="checkbox" id="removeImage"> 지금 사진 빼기
                </label>

                <div class="feed-form-buttons">
                    <button type="button" id="feedCancelBtn">취소</button>
                    <button type="button" id="feedSubmitBtn">게시하기</button>
                </div>

            </section>

        </div>

    </div>

</div>


<%@ include file="/WEB-INF/views/include/appModals.jsp" %>
<%@ include file="/WEB-INF/views/include/reportModal.jsp" %>

<div class="app-modal" id="feedBanModal">
    <div class="app-modal-content">
        <div class="app-modal-header">
            <h3 id="feedBanTitle">회원 정지</h3>
            <button type="button" class="app-modal-close" id="feedBanCloseBtn" aria-label="닫기">×</button>
        </div>
        <form class="feed-ban-form" id="feedBanForm">
            <p id="feedBanTarget"></p>
            <input type="hidden" id="feedBanUserId">

            <label for="feedBanReason">정지 사유</label>
            <select id="feedBanReason" required>
                <option value="" disabled selected>사유를 선택해 주세요</option>
            </select>

            <label for="feedBanDuration">정지 기간</label>
            <select id="feedBanDuration" required>
                <option value="1">1일</option>
                <option value="7">7일</option>
                <option value="30">30일</option>
                <option value="PERMANENT">영구 정지</option>
            </select>

            <div class="feed-ban-actions">
                <button type="button" id="feedBanCancelBtn">취소</button>
                <button type="submit" id="feedBanSubmitBtn">정지 적용</button>
            </div>
        </form>
    </div>
</div>

<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;

    // 피드는 사진 1장만
    const photoLimit = 1;

    // 관리자면 남의 글·댓글에도 삭제 버튼을 보여 준다 (feed.js가 GET /api/auth/me로 채운다, 실제 권한 확인은 서버가 한다)
    let isAdmin = false;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/sidebar.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/photoUpload.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/support/supportTicket.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/report.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/user/discoverModals.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/feed/feed.js"></script>

</body>
</html>
