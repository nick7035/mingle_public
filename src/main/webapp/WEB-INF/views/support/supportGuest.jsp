<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>MINGLE - 고객센터</title>
    <style>
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700&family=Playfair+Display:wght@700&display=swap');
:root { --bg: #0b0b10; --surface: #16161f; --surface-alt: #1f1f2e; --border: #262638; --text: #f3f4f6; --text-muted: #9ca3af; --text-dim: #6b7280; --gold: #d4af37; --gold-hover: #f5dd90; --gold-soft: rgba(212, 175, 55, 0.12); --on-gold: #0b0b10; --danger: #fb7185; --online: #34d399; }
* { box-sizing: border-box; }
body { margin: 0; min-height: 100vh; display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 40px 16px; background: var(--bg); font-family: 'Inter', sans-serif; color: var(--text); }
.auth-brand { margin-bottom: 24px; text-align: center; }
.auth-brand-name { font-family: 'Playfair Display', serif; font-size: 30px; font-weight: 700; letter-spacing: 0.08em; color: var(--gold); }
.auth-brand-tagline { margin: 8px 0 0; font-size: 12px; color: var(--text-dim); }
.auth-container { width: 380px; max-width: 100%; margin: 0; padding: 32px; background: var(--surface); border: 1px solid var(--border); border-radius: 24px; box-shadow: 0 20px 60px rgba(0, 0, 0, 0.45); }
.auth-container h2 { margin: 0 0 14px; padding-bottom: 10px; border-bottom: 1px solid var(--border); font-size: 11px; font-weight: 700; letter-spacing: 0.08em; text-transform: uppercase; color: var(--gold); }
label { display: block; margin: 0 0 6px; font-size: 12px; font-weight: 500; color: var(--text-muted); }
input, select, textarea { width: 100%; padding: 11px 14px; margin-bottom: 14px; background: var(--bg); border: 1px solid var(--border); border-radius: 12px; font-family: inherit; font-size: 13px; color: var(--text); }
input::placeholder, textarea::placeholder { color: var(--text-dim); }
input:focus, select:focus, textarea:focus { outline: none; border-color: var(--gold); }
select option { background: var(--bg); color: var(--text); }
textarea { resize: vertical; min-height: 140px; line-height: 1.6; }
button { width: 100%; padding: 13px; margin-top: 4px; border: none; border-radius: 12px; background: var(--gold); color: var(--on-gold); font-size: 13px; font-weight: 700; cursor: pointer; transition: background 0.15s ease; }
button:hover { background: var(--gold-hover); }
button:disabled { opacity: 0.6; cursor: default; }
.auth-error { margin-bottom: 14px; padding: 10px 12px; border-radius: 12px; background: rgba(251, 113, 133, 0.1); color: var(--danger); font-size: 12px; text-align: center; line-height: 1.6; }
.auth-message { margin-bottom: 14px; padding: 10px 12px; border-radius: 12px; background: rgba(52, 211, 153, 0.1); color: var(--online); font-size: 12px; text-align: center; line-height: 1.6; }
.auth-guide { margin: -8px 0 14px; font-size: 11px; line-height: 1.6; color: var(--text-dim); }
.content-count { margin: -10px 0 14px; font-size: 11px; color: var(--text-dim); text-align: right; font-variant-numeric: tabular-nums; }
.auth-links { display: flex; justify-content: center; gap: 16px; margin-top: 20px; }
.auth-links a { color: var(--text-dim); font-size: 12px; text-decoration: none; }
.auth-links a:hover { color: var(--gold); }
    </style>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/theme.css">
    <script src="${pageContext.request.contextPath}/resources/js/theme.js"></script>
</head>

<body>

<div class="auth-brand">
    <div class="auth-brand-name">MINGLE</div>
    <p class="auth-brand-tagline">로그인이 안 되거나 계정에 문제가 있다면 알려 주세요</p>
</div>

<div class="auth-container">

    <!-- 입력 (supportGuest.js가 POST /api/support/guest/tickets) -->
    <div id="writeStep">

        <h2>고객센터 문의</h2>

        <form id="supportGuestForm">

            <label for="category">문의 분류</label>
            <select id="category" name="category" required>
                <c:forEach var="category" items="${categories}">
                    <option value="${category}">${category.displayName}</option>
                </c:forEach>
            </select>

            <label for="email">이메일</label>
            <input type="email"
                   id="email"
                   name="email"
                   maxlength="100"
                   placeholder="you@example.com"
                   required>
            <p class="auth-guide">가입한 이메일로 계정을 확인하고, 관리자가 확인한 뒤 이 이메일로 연락드려요.</p>

            <label for="content">내용</label>
            <textarea id="content"
                      name="content"
                      maxlength="1000"
                      placeholder="문의하실 내용을 적어 주세요."
                      required></textarea>
            <div class="content-count"><span id="contentCount">0</span> / 1000</div>

            <div id="supportGuestResult" hidden></div>

            <button type="submit" id="supportGuestBtn">문의 보내기</button>

        </form>

        <div class="auth-links">
            <a href="${pageContext.request.contextPath}/login">로그인으로 돌아가기</a>
        </div>

    </div>

    <!-- 접수 완료 -->
    <div id="doneStep" hidden>

        <div class="auth-message">
            문의가 접수되었습니다.<br>
            확인한 뒤 적어 주신 이메일로 연락드릴게요.
        </div>

        <div class="auth-links">
            <a href="${pageContext.request.contextPath}/login">로그인으로 돌아가기</a>
        </div>

    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';
</script>

<script src="${pageContext.request.contextPath}/resources/js/support/supportGuest.js"></script>

</body>
</html>
