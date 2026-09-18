<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>MINGLE - 비밀번호 찾기</title>
    <style>
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700&family=Playfair+Display:wght@700&display=swap');
* { box-sizing: border-box; }
body { margin: 0; min-height: 100vh; display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 40px 16px; background: #0b0b10; font-family: 'Inter', sans-serif; color: #f3f4f6; }
.auth-brand { margin-bottom: 24px; text-align: center; }
.auth-brand-name { font-family: 'Playfair Display', serif; font-size: 30px; font-weight: 700; letter-spacing: 0.08em; color: #d4af37; }
.auth-brand-tagline { margin: 8px 0 0; font-size: 12px; color: #6b7280; }
.auth-container { width: 380px; max-width: 100%; margin: 0; padding: 32px; background: #16161f; border: 1px solid #262638; border-radius: 24px; box-shadow: 0 20px 60px rgba(0, 0, 0, 0.45); }
.auth-container-wide { width: 640px; }
.auth-container h1 { display: none; }
.auth-container h2 { margin: 0 0 14px; padding-bottom: 10px; border-bottom: 1px solid #262638; font-size: 11px; font-weight: 700; letter-spacing: 0.08em; text-transform: uppercase; color: #d4af37; }
.auth-container h2 + h2 { margin-top: 26px; }
label { display: block; margin: 0 0 6px; font-size: 12px; font-weight: 500; color: #9ca3af; }
input, select, textarea { width: 100%; padding: 11px 14px; margin-bottom: 14px; background: #0b0b10; border: 1px solid #262638; border-radius: 12px; font-family: inherit; font-size: 13px; color: #f3f4f6; }
input::placeholder, textarea::placeholder { color: #565669; }
input:focus, select:focus, textarea:focus { outline: none; border-color: #d4af37; }
select option { background: #0b0b10; color: #f3f4f6; }
input[type="file"] { padding: 9px 10px; font-size: 12px; color: #9ca3af; }
input[type="date"]::-webkit-calendar-picker-indicator { filter: invert(1); cursor: pointer; }
textarea { resize: vertical; }
.field-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 14px; }
.field-grid > .field-full { grid-column: 1 / -1; }
@media (max-width: 520px) { .auth-container-wide { width: 100%; } .field-grid { grid-template-columns: 1fr; } }
button { width: 100%; padding: 13px; margin-top: 4px; border: none; border-radius: 12px; background: #d4af37; color: #0b0b10; font-size: 13px; font-weight: 700; cursor: pointer; transition: background 0.15s ease; }
button:hover { background: #f5dd90; }
button:disabled { opacity: 0.6; cursor: default; }
.secondary-btn { width: auto; height: 44px; background: #1f1f2e; color: #e5e7eb; border: 1px solid #262638; white-space: nowrap; }
.secondary-btn:hover { background: #262638; }
.danger-btn { background: transparent; color: #fb7185; border: 1px solid rgba(251, 113, 133, 0.4); }
.danger-btn:hover { background: rgba(251, 113, 133, 0.1); }
.kakao-btn { display: flex; align-items: center; justify-content: center; gap: 8px; padding: 13px; border-radius: 12px; background: #FEE500; color: #3C1E1E; font-size: 13px; font-weight: 700; text-align: center; text-decoration: none; }
.kakao-btn:hover { background: #f5dc00; }
.kakao-btn::before { content: "💬"; }
.auth-error { margin-bottom: 14px; padding: 10px 12px; border-radius: 12px; background: rgba(251, 113, 133, 0.1); color: #fb7185; font-size: 12px; text-align: center; }
.auth-message { margin-bottom: 14px; padding: 10px 12px; border-radius: 12px; background: rgba(52, 211, 153, 0.1); color: #34d399; font-size: 12px; text-align: center; line-height: 1.6; }
.auth-guide { margin: -4px 0 14px; font-size: 11px; line-height: 1.6; color: #6b7280; }
.temp-password { margin-bottom: 20px; padding: 16px; border: 1px dashed #d4af37; border-radius: 14px; color: #d4af37; font-size: 20px; font-weight: 700; letter-spacing: 2px; text-align: center; }
.auth-links { display: flex; justify-content: center; gap: 16px; margin-top: 20px; }
.auth-links a { color: #6b7280; font-size: 12px; text-decoration: none; }
.auth-links a:hover { color: #d4af37; }
.auth-divider { display: flex; align-items: center; gap: 10px; margin: 16px 0; color: #4b5563; font-size: 11px; }
.auth-divider::before, .auth-divider::after { content: ""; flex: 1; border-top: 1px solid #262638; }
.inline-field { display: flex; gap: 8px; }
.inline-field input { flex: 1; margin-bottom: 0; }
.field-result { margin: -10px 0 14px; font-size: 11px; color: #6b7280; }
.field-result.ok { color: #34d399; }
.field-result.fail { color: #fb7185; }
.auth-container .interest-list { margin-bottom: 10px; }
.auth-container .interest-item { background: #0b0b10; border: 1px solid #262638; color: #9ca3af; font-size: 12px; transition: border-color 0.15s ease, color 0.15s ease, background 0.15s ease; }
.auth-container .interest-item:has(input:checked) { background: rgba(212, 175, 55, 0.12); border-color: #d4af37; color: #d4af37; }
.auth-container .interest-item.interest-item-custom { border-style: dashed; }
.interest-add { display: flex; gap: 8px; margin-bottom: 6px; }
.interest-add input { flex: 1; margin-bottom: 0; }
.interest-add button { width: auto; margin-top: 0; padding: 0 16px; }
.auth-container .temp-photo img { border-color: #d4af37; }
.auth-container .temp-photo-remove { background: rgba(0, 0, 0, 0.75); }
    </style>
</head>

<body>

<div class="auth-brand">
    <div class="auth-brand-name">MINGLE</div>
    <p class="auth-brand-tagline">가입하신 이메일과 닉네임으로 비밀번호를 확인하세요</p>
</div>

<div class="auth-container">

    <!-- 입력 (passwordFind.js가 POST /api/auth/password/temp) -->
    <div id="findStep">

        <form id="passwordFindForm">

            <label for="email">이메일</label>
            <input type="email"
                   id="email"
                   name="email"
                   placeholder="you@example.com"
                   required
                   autofocus>

            <label for="nickname">닉네임</label>
            <input type="text"
                   id="nickname"
                   name="nickname"
                   placeholder="가입 시 등록한 닉네임"
                   required>

            <div id="passwordFindResult" hidden></div>

            <button type="submit" id="passwordFindBtn">비밀번호 확인</button>

        </form>

        <div class="auth-links">
            <a href="${pageContext.request.contextPath}/login">로그인으로 돌아가기</a>
            <a href="${pageContext.request.contextPath}/signup">회원가입</a>
        </div>

    </div>

    <!-- 발급 결과 (본인 확인에 성공하면 임시 비밀번호를 한 번만 보여 준다) -->
    <div id="doneStep" hidden>

        <div class="auth-message">
            임시 비밀번호가 발급되었습니다.<br>
            이 비밀번호로 로그인한 뒤 바꿔 주세요.
        </div>

        <div class="temp-password" id="tempPassword"></div>

        <div class="auth-links">
            <a href="${pageContext.request.contextPath}/login">로그인하러 가기</a>
        </div>

    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';
</script>

<script src="${pageContext.request.contextPath}/resources/js/auth/passwordFind.js"></script>

</body>
</html>
