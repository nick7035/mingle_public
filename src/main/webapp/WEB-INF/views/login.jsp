<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>MINGLE - 로그인</title>
    <style>
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700&family=Playfair+Display:wght@700&display=swap');
:root { --bg: #0b0b10; --surface: #16161f; --surface-alt: #1f1f2e; --border: #262638; --text: #f3f4f6; --text-muted: #9ca3af; --text-dim: #6b7280; --gold: #d4af37; --gold-hover: #f5dd90; --gold-soft: rgba(212, 175, 55, 0.12); --on-gold: #0b0b10; --danger: #fb7185; --online: #34d399; }
* { box-sizing: border-box; }
body { margin: 0; min-height: 100vh; display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 40px 16px; background: var(--bg); font-family: 'Inter', sans-serif; color: var(--text); }
.auth-brand { margin-bottom: 24px; text-align: center; }
.auth-brand-name { font-family: 'Playfair Display', serif; font-size: 30px; font-weight: 700; letter-spacing: 0.08em; color: var(--gold); }
.auth-brand-tagline { margin: 8px 0 0; font-size: 12px; color: var(--text-dim); }
.auth-container { width: 380px; max-width: 100%; margin: 0; padding: 32px; background: var(--surface); border: 1px solid var(--border); border-radius: 24px; box-shadow: 0 20px 60px rgba(0, 0, 0, 0.45); }
.auth-container-wide { width: 640px; }
.auth-container h1 { display: none; }
.auth-container h2 { margin: 0 0 14px; padding-bottom: 10px; border-bottom: 1px solid var(--border); font-size: 11px; font-weight: 700; letter-spacing: 0.08em; text-transform: uppercase; color: var(--gold); }
.auth-container h2 + h2 { margin-top: 26px; }
label { display: block; margin: 0 0 6px; font-size: 12px; font-weight: 500; color: var(--text-muted); }
input, select, textarea { width: 100%; padding: 11px 14px; margin-bottom: 14px; background: var(--bg); border: 1px solid var(--border); border-radius: 12px; font-family: inherit; font-size: 13px; color: var(--text); }
input::placeholder, textarea::placeholder { color: var(--text-dim); }
input:focus, select:focus, textarea:focus { outline: none; border-color: var(--gold); }
select option { background: var(--bg); color: var(--text); }
input[type="date"]::-webkit-calendar-picker-indicator { filter: invert(1); cursor: pointer; }
textarea { resize: vertical; }
.field-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 14px; }
.field-grid > .field-full { grid-column: 1 / -1; }
@media (max-width: 520px) { .auth-container-wide { width: 100%; } .field-grid { grid-template-columns: 1fr; } }
button { width: 100%; padding: 13px; margin-top: 4px; border: none; border-radius: 12px; background: var(--gold); color: var(--on-gold); font-size: 13px; font-weight: 700; cursor: pointer; transition: background 0.15s ease; }
button:hover { background: var(--gold-hover); }
button:disabled { opacity: 0.6; cursor: default; }
.secondary-btn { width: auto; height: 44px; background: var(--surface-alt); color: var(--text); border: 1px solid var(--border); white-space: nowrap; }
.secondary-btn:hover { background: var(--border); }
.danger-btn { background: transparent; color: var(--danger); border: 1px solid rgba(251, 113, 133, 0.4); }
.danger-btn:hover { background: rgba(251, 113, 133, 0.1); }
.kakao-btn { display: flex; align-items: center; justify-content: center; gap: 8px; padding: 13px; border-radius: 12px; background: #FEE500; color: #3C1E1E; font-size: 13px; font-weight: 700; text-align: center; text-decoration: none; }
.kakao-btn:hover { background: #f5dc00; }
.kakao-btn::before { content: "💬"; }
.auth-error { margin-bottom: 14px; padding: 10px 12px; border-radius: 12px; background: rgba(251, 113, 133, 0.1); color: var(--danger); font-size: 12px; text-align: center; line-height: 1.6; white-space: pre-line; }
.auth-message { margin-bottom: 14px; padding: 10px 12px; border-radius: 12px; background: rgba(52, 211, 153, 0.1); color: var(--online); font-size: 12px; text-align: center; line-height: 1.6; }
.auth-guide { margin: -4px 0 14px; font-size: 11px; line-height: 1.6; color: var(--text-dim); }
.temp-password { margin-bottom: 20px; padding: 16px; border: 1px dashed var(--gold); border-radius: 14px; color: var(--gold); font-size: 20px; font-weight: 700; letter-spacing: 2px; text-align: center; }
.auth-links { display: flex; justify-content: center; gap: 16px; margin-top: 20px; }
.auth-links a { color: var(--text-dim); font-size: 12px; text-decoration: none; }
.auth-links a:hover { color: var(--gold); }
.auth-links-sub { margin-top: 10px; }
.auth-links-sub a { color: var(--gold); }
.auth-divider { display: flex; align-items: center; gap: 10px; margin: 16px 0; color: var(--text-dim); font-size: 11px; }
.auth-divider::before, .auth-divider::after { content: ""; flex: 1; border-top: 1px solid var(--border); }
.inline-field { display: flex; gap: 8px; }
.inline-field input { flex: 1; margin-bottom: 0; }
.field-result { margin: -10px 0 14px; font-size: 11px; color: var(--text-dim); }
.field-result.ok { color: var(--online); }
.field-result.fail { color: var(--danger); }
.auth-container .interest-list { margin-bottom: 10px; }
.interest-add { display: flex; gap: 8px; margin-bottom: 6px; }
.interest-add input { flex: 1; margin-bottom: 0; }
.interest-add button { width: auto; margin-top: 0; padding: 0 16px; }
    </style>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body>

<div class="auth-brand">
    <div class="auth-brand-name">MINGLE</div>
    <p class="auth-brand-tagline">당신의 특별한 인연을 찾아드립니다</p>
</div>

<div class="auth-container">

    <c:if test="${not empty error}">
        <div class="auth-error">${error}</div>
    </c:if>

    <c:if test="${not empty message}">
        <div class="auth-message">${message}</div>
    </c:if>

    <!-- login.js가 POST /api/auth/login (JSON) -->
    <form id="loginForm">

        <label for="email">이메일</label>
        <input type="email"
               id="email"
               name="email"
               placeholder="you@example.com"
               required
               autofocus>

        <label for="password">비밀번호</label>
        <input type="password"
               id="password"
               name="password"
               placeholder="비밀번호 입력"
               required>

        <div id="loginResult" hidden></div>

        <button type="submit" id="loginBtn">로그인</button>

    </form>

    <div class="auth-divider">또는</div>

    <!-- 카카오 로그인 화면으로 갔다가 /login/kakao/callback 으로 돌아온다 -->
    <a class="kakao-btn" href="${pageContext.request.contextPath}/login/kakao">카카오톡으로 로그인/회원가입</a>

    <div class="auth-links">
        <a href="${pageContext.request.contextPath}/password/find">비밀번호 찾기</a>
        <a href="${pageContext.request.contextPath}/signup">회원가입</a>
    </div>

    <!-- 로그인 전 고객센터 (정지된 계정 문의 등) -->
    <div class="auth-links auth-links-sub">
        <a href="${pageContext.request.contextPath}/support/guest">고객센터</a>
    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';
</script>

<script src="${pageContext.request.contextPath}/resources/js/auth/login.js"></script>

</body>
</html>
