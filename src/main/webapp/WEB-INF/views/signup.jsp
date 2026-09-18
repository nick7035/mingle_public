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
                <label for="phone">전화번호 *</label>
                <input type="text"
                       id="phone"
                       name="phone"
                       placeholder="010-1234-5678"
                       required>
            </div>

            <div>
                <label for="birthDate">생년월일 *</label>
                <input type="date"
                       id="birthDate"
                       name="birthDate"
                       required>
            </div>
            <div>
                <label for="gender">성별 *</label>
                <select id="gender" name="gender" required>
                    <option value="">선택해 주세요</option>
                    <option value="MALE">남자</option>
                    <option value="FEMALE">여자</option>
                </select>
            </div>

            <div class="field-full">
                <label for="region">거주 지역 *</label>
                <input type="text"
                       id="region"
                       name="region"
                       placeholder="예: 서울 마포구"
                       required>
            </div>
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
        <h2>프로필 사진 (5장까지)</h2>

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
    const photoLimit = 5;

    // 관심사 최소 선택 개수 (service.InterestService.MIN_INTERESTS와 같아야 함)
    const INTEREST_MIN_COUNT = 3;

    // 가입 API와 성공 후 이동할 곳 (signup.js)
    const signupApi = '/api/auth/signup';
    const signupDoneUrl = '/login?signup';
</script>

<script src="${pageContext.request.contextPath}/resources/js/photoUpload.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/nicknameCheck.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/profileForm.js"></script>
<script src="${pageContext.request.contextPath}/resources/js/auth/signup.js"></script>

</body>
</html>
