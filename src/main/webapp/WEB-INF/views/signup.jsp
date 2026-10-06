<%@ page contentType="text/html; charset=UTF-8" %>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>MINGLE - 회원가입</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/interest.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/photoUpload.css">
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
.auth-error { margin-bottom: 14px; padding: 10px 12px; border-radius: 12px; background: rgba(251, 113, 133, 0.1); color: var(--danger); font-size: 12px; text-align: center; }
.auth-message { margin-bottom: 14px; padding: 10px 12px; border-radius: 12px; background: rgba(52, 211, 153, 0.1); color: var(--online); font-size: 12px; text-align: center; line-height: 1.6; }
.auth-guide { margin: -4px 0 14px; font-size: 11px; line-height: 1.6; color: var(--text-dim); }
.verify-code-box { margin: 10px 0; padding: 14px; border: 1px dashed var(--gold); border-radius: 14px; background: var(--gold-soft); text-align: center; }
.verify-code-label { display: block; font-size: 11px; color: var(--text-muted); }
.verify-code { display: block; margin-top: 4px; font-family: Consolas, 'JetBrains Mono', monospace; font-size: 24px; font-weight: 800; letter-spacing: 3px; color: var(--gold); user-select: all; }
.verify-target { color: var(--text); font-size: 13px; font-weight: 700; }
.verify-timer { color: var(--gold); font-weight: 700; font-variant-numeric: tabular-nums; }
.temp-password { margin-bottom: 20px; padding: 16px; border: 1px dashed var(--gold); border-radius: 14px; color: var(--gold); font-size: 20px; font-weight: 700; letter-spacing: 2px; text-align: center; }
.auth-links { display: flex; justify-content: center; gap: 16px; margin-top: 20px; }
.auth-links a { color: var(--text-dim); font-size: 12px; text-decoration: none; }
.auth-links a:hover { color: var(--gold); }
.auth-divider { display: flex; align-items: center; gap: 10px; margin: 16px 0; color: var(--text-dim); font-size: 11px; }
.auth-divider::before, .auth-divider::after { content: ""; flex: 1; border-top: 1px solid var(--border); }
/* input에는 margin-bottom을 0으로 둬서 버튼과 높이를 맞추고, 대신 행 전체에 margin-bottom을 줘서
   바로 아래 오는 .field-result/.auth-guide의 음수 margin-top과 자연스럽게 겹치지 않게 한다 */
.inline-field { display: flex; gap: 8px; margin-bottom: 14px; }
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
    <p class="auth-brand-tagline">회원가입하고 특별한 인연을 만나보세요</p>
</div>

<div class="auth-container auth-container-wide">

    <!-- signup.js가 POST /api/auth/signup (JSON). 사진은 미리 temp에 올리고 임시 파일명만 보낸다 -->
    <form id="signupForm">

        <!-- ================= 필수 정보 ================= -->
        <h2>필수 정보</h2>

        <div class="field-grid">
            <div class="field-full">
                <label for="email">이메일 *</label>
                <input type="email"
                       id="email"
                       name="email"
                       placeholder="you@example.com"
                       required>
            </div>

            <div>
                <label for="password">비밀번호 *</label>
                <input type="password"
                       id="password"
                       name="password"
                       placeholder="비밀번호 (8자 이상)"
                       minlength="8"
                       required>
            </div>
            <div>
                <label for="passwordConfirm">비밀번호 확인 *</label>
                <input type="password"
                       id="passwordConfirm"
                       name="passwordConfirm"
                       placeholder="비밀번호 재입력"
                       minlength="8"
                       required>
            </div>

            <div>
                <label for="nickname">닉네임 *</label>
                <div class="inline-field">
                    <input type="text"
                           id="nickname"
                           name="nickname"
                           placeholder="닉네임 (20자까지)"
                           maxlength="20"
                           required>
                    <button type="button" id="nicknameCheckBtn" class="secondary-btn">중복확인</button>
                </div>
                <p id="nicknameCheckResult" class="field-result"></p>
            </div>
            <div>
                <label for="birthDate">생년월일 *</label>
                <input type="date"
                       id="birthDate"
                       name="birthDate"
                       required>
            </div>

            <div class="field-full">
                <label for="region">거주 지역 *</label>
                <input type="text"
                       id="region"
                       name="region"
                       placeholder="예: 서울 마포구"
                       required>
            </div>

            <%@ include file="/WEB-INF/views/include/identityVerification.jsp" %>
        </div>


        <!-- ================= 관심사 ================= -->
        <h2>관심사 (3개 이상 선택)</h2>

        <!-- GET /api/interests (profileForm.js의 renderInterests) -->
        <div class="interest-list" id="interestList"></div>

        <div class="interest-add">
            <input type="text" id="customInterestInput" placeholder="목록에 없다면 입력 후 추가해 주세요" maxlength="30">
            <button type="button" id="customInterestAddBtn" class="secondary-btn">추가</button>
        </div>
        <p id="interestCountHint" class="field-result"></p>


        <!-- ================= 프로필 사진 ================= -->
        <h2>프로필 사진 (3장까지)</h2>

        <p class="auth-guide">
            첫 번째 사진이 대표 사진이 됩니다. 가입을 마쳐야 저장되고, 나중에 바꿀 수 있어요.
        </p>

        <input type="file" id="photoInput" accept="image/*" multiple>

        <div id="tempPhotoList" class="temp-photo-list"></div>


        <!-- ================= 추가 정보 (선택) ================= -->
        <h2>추가 정보 (선택)</h2>

        <div class="field-grid">
            <%@ include file="/WEB-INF/views/include/profileOptionFields.jsp" %>
        </div>

        <div id="signupResult" hidden></div>

        <button type="submit" id="signupBtn">회원가입</button>

    </form>

    <div class="auth-divider">또는</div>

    <a class="kakao-btn" href="${pageContext.request.contextPath}/login/kakao">카카오톡으로 시작하기</a>

    <div class="auth-links">
        <a href="${pageContext.request.contextPath}/login">이미 계정이 있으신가요? 로그인</a>
    </div>

</div>


<script>
    const contextPath = '${pageContext.request.contextPath}';

    // 가입 시 올릴 수 있는 장수
    const photoLimit = 3;

    // 관심사 최소 선택 개수 (service.InterestService.MIN_INTERESTS와 같아야 함)
    const INTEREST_MIN_COUNT = 3;

    // 가입 API와 성공 후 이동할 곳 (signup.js)
    const signupApi = '/api/auth/signup';
    const signupDoneUrl = '/login?signup';
</script>

<script src="${pageContext.request.contextPath}/resources/js/photoUpload.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/nicknameCheck.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/profileForm.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/auth/identityVerify.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/auth/signup.js"></script>

</body>
</html>
