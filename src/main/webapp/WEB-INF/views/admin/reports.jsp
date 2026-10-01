<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>신고 관리</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/auth.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/support.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/admin.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/common.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body class="has-header">

<!-- 상단 메뉴 (채팅 빨간 점 / 알림 배지는 common.js가 채운다) -->
<header class="page-header">

    <button type="button" class="back-btn" data-back>←</button>
    <h2>신고 관리</h2>

    <nav class="header-nav">
        <a class="logout-link chat-link" href="${pageContext.request.contextPath}/chats">💬 채팅<span class="chat-dot" hidden></span></a>
        <a class="logout-link" href="${pageContext.request.contextPath}/feeds">피드</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/subscription">구독</a>
        <a class="logout-link" href="${pageContext.request.contextPath}/profile">내 프로필</a>
        <a class="logout-link logout-action" href="#">로그아웃</a>
    </nav>

</header>

<div class="auth-container auth-container-admin admin-reports">

    <h1>신고 관리</h1>

    <div id="reportResult" hidden></div>

    <section class="report-severity-grid" aria-label="신고 심각도 분류">
        <button type="button" class="report-severity-card" data-severity="LEVEL_1">
            <span class="report-severity-code level-1">LEVEL 1</span>
            <strong>경미한 위반</strong>
            <span>욕설·비방·스팸 · 반복 여부에 따라 단계적 정지</span>
        </button>
        <button type="button" class="report-severity-card" data-severity="LEVEL_2">
            <span class="report-severity-code level-2">LEVEL 2</span>
            <strong>중대 위반</strong>
            <span>도용·부적절 콘텐츠·미성년 의심 · 증빙 검토 후 정지 검토</span>
        </button>
        <button type="button" class="report-severity-card" data-severity="LEVEL_3">
            <span class="report-severity-code level-3">LEVEL 3</span>
            <strong>원 스트라이크</strong>
            <span>음란물·사기·약물 · 즉시 차단 검토</span>
        </button>
        <button type="button" class="report-severity-card" data-severity="MANUAL">
            <span class="report-severity-code manual">OVERRIDE</span>
            <strong>운영자 수동 재량</strong>
            <span>기타 사유 · 증빙 검토 후 운영자 판단</span>
        </button>
    </section>

    <!-- 상태 필터와 레벨 필터를 함께 적용한다 -->
    <div class="ticket-filter report-status-filter">
        <a href="#" data-status="">전체</a>
        <a href="#" data-status="PENDING">대기</a>
        <a href="#" data-status="RESOLVED">처리 완료</a>
        <a href="#" data-status="REJECTED">반려</a>
        <span class="ticket-count" id="reportCount"></span>
    </div>

    <p id="reportEmpty" class="auth-guide" hidden>신고가 없습니다.</p>

    <!-- GET /api/admin/reports -->
    <div id="reportList" class="ticket-list"></div>

    <!-- 페이지 이동 -->
    <div class="ticket-pages" id="reportPages" hidden>
        <a href="#" id="prevPage">이전</a>
        <span id="currentPage"></span>
        <a href="#" id="nextPage">다음</a>
    </div>

    <div class="auth-links">
        <a href="${pageContext.request.contextPath}/admin">관리자 홈</a>
    </div>

</div>


<!-- 채팅 신고의 대화 기록 (읽기 전용, GET /api/admin/reports/{id}/messages) -->
<div class="report-chat-modal" id="reportChatModal" hidden>
    <div class="report-chat-dialog" role="dialog" aria-modal="true" aria-labelledby="reportChatTitle">
        <div class="report-chat-head">
            <div>
                <h3 id="reportChatTitle"></h3>
                <small id="reportChatSub"></small>
            </div>
            <button type="button" class="report-chat-close" id="reportChatClose" aria-label="닫기">×</button>
        </div>
        <div class="report-chat-legend">
            <span class="legend-target" id="reportChatTargetName"></span>
            <span class="legend-reporter" id="reportChatReporterName"></span>
        </div>
        <div class="report-chat-log" id="reportChatLog"></div>
        <div class="report-chat-foot">관리자 열람 기록이 남습니다 · 메시지는 수정 / 삭제할 수 없습니다</div>
    </div>
</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 로그인 회원 (세션의 userId, 없으면 null → common.js가 로그인 화면으로 보냄)
    const userId = Number('${sessionScope.userId}') || null;
</script>

<script src="${pageContext.request.contextPath}/resources/js/common.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/support/supportTicket.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/admin/reports.js"></script>

</body>
</html>
