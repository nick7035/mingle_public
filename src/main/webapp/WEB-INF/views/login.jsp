<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<!DOCTYPE html>
<html lang="ko">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>MINGLE - 로그인</title>
    <script src="https://cdn.tailwindcss.com"></script>
    <script src="https://developers.kakao.com/sdk/js/kakao.js"></script>
    <style>
        @import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700&display=swap');
        body { font-family: 'Inter', sans-serif; background-color: #0b0b10; color: #f3f4f6; }
        .input-field { background-color: #0b0b10; border: 1px solid #262638; }
        .input-field:focus { outline: none; border-color: #d4af37; }
    </style>
</head>
<body class="h-screen w-screen flex items-center justify-center">

    <div class="w-full max-w-sm px-6">
        <div class="text-center mb-10">
            <span class="text-3xl font-serif font-bold text-[#d4af37] tracking-wider">MINGLE</span>
            <p class="text-xs text-gray-500 mt-2">당신의 특별한 인연을 찾아드립니다</p>
        </div>

        <!-- 로그인 처리는 Spring Security (security-context.xml의 form-login) -->
        <form action="${pageContext.request.contextPath}/login" method="post"
              class="bg-[#16161f] border border-[#262638] rounded-3xl p-8 shadow-2xl space-y-4">

            <div>
                <label class="block text-xs text-gray-400 mb-1 font-medium">이메일</label>
                <input type="email" name="email" required autofocus
                       class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white"
                       placeholder="you@example.com">
            </div>
            <div>
                <label class="block text-xs text-gray-400 mb-1 font-medium">비밀번호</label>
                <input type="password" name="password" required
                       class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white"
                       placeholder="비밀번호 입력">
            </div>

            <c:if test="${not empty error}">
                <p class="text-rose-400 text-xs">${error}</p>
            </c:if>
            <c:if test="${not empty message}">
                <p class="text-emerald-400 text-xs">${message}</p>
            </c:if>
            <p id="kakaoErrorMsg" class="text-rose-400 text-xs hidden"></p>

            <button type="submit"
                    class="w-full py-3 rounded-xl bg-[#d4af37] hover:bg-amber-400 text-black font-bold text-sm transition shadow-lg">
                로그인
            </button>

            <div class="flex items-center gap-3">
                <div class="flex-1 h-px bg-[#262638]"></div>
                <span class="text-[11px] text-gray-500">또는</span>
                <div class="flex-1 h-px bg-[#262638]"></div>
            </div>

            <button type="button" onclick="kakaoLogin()"
                    class="w-full py-3 rounded-xl bg-[#FEE500] hover:bg-[#f5dc00] text-[#3C1E1E] font-bold text-sm transition shadow-lg flex items-center justify-center gap-2">
                <span>💬</span>
                <span>카카오톡으로 로그인/회원가입</span>
            </button>

            <p class="text-center text-xs text-gray-500">
                <a href="${pageContext.request.contextPath}/password/find" class="text-gray-400 hover:text-[#d4af37] hover:underline">비밀번호를 잊으셨나요?</a>
            </p>

            <p class="text-center text-xs text-gray-500">
                계정이 없으신가요?
                <a href="${pageContext.request.contextPath}/signup" class="text-[#d4af37] hover:underline">회원가입</a>
            </p>
        </form>
    </div>

    <script>
        const contextPath = '${pageContext.request.contextPath}';

        // 카카오 디벨로퍼스 > 앱 키 > JavaScript 키
        Kakao.init('e07d3aac76c5ef95bfab74226f5982a7');

        function kakaoLogin() {
            const errorEl = document.getElementById('kakaoErrorMsg');
            errorEl.classList.add('hidden');

            Kakao.Auth.login({
                success: function (authObj) {
                    fetch(contextPath + '/api/auth/kakao/login', {
                        method: 'POST',
                        credentials: 'same-origin',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ accessToken: authObj.access_token })
                    })
                    .then(async function (res) {
                        const text = await res.text();
                        let data;
                        try { data = JSON.parse(text); } catch (err) { data = { message: text }; }
                        return { ok: res.ok, data: data };
                    })
                    .then(function (result) {
                        if (result.ok) {
                            window.location.href = contextPath + (result.data.isNewUser ? '/kakao/complete' : '/users/list');
                        } else {
                            errorEl.innerText = result.data.message || '카카오 로그인에 실패했습니다.';
                            errorEl.classList.remove('hidden');
                        }
                    })
                    .catch(function (error) {
                        errorEl.innerText = '서버에 연결할 수 없습니다: ' + error.message;
                        errorEl.classList.remove('hidden');
                    });
                },
                fail: function () {
                    errorEl.innerText = '카카오 로그인에 실패했습니다.';
                    errorEl.classList.remove('hidden');
                }
            });
        }
    </script>

</body>
</html>
