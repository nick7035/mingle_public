<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<!DOCTYPE html>
<html lang="ko">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>MINGLE - 비밀번호 찾기</title>
    <script src="https://cdn.tailwindcss.com"></script>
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
            <p class="text-xs text-gray-500 mt-2">가입하신 이메일과 닉네임으로 비밀번호를 확인하세요</p>
        </div>

        <c:choose>

            <%-- 본인 확인에 성공하면 임시 비밀번호를 한 번만 보여 준다 --%>
            <c:when test="${not empty tempPassword}">
                <div class="bg-[#16161f] border border-[#262638] rounded-3xl p-8 shadow-2xl space-y-4 text-center">
                    <p class="text-emerald-400 text-xs leading-relaxed">
                        임시 비밀번호가 발급되었습니다.<br>
                        이 비밀번호로 로그인한 뒤 바꿔 주세요.
                    </p>

                    <p class="text-lg font-bold tracking-wider text-[#d4af37] bg-[#0b0b10] border border-[#262638] rounded-xl py-3">
                        ${tempPassword}
                    </p>

                    <a href="${pageContext.request.contextPath}/login"
                       class="block w-full py-3 rounded-xl bg-[#d4af37] hover:bg-amber-400 text-black font-bold text-sm transition shadow-lg">
                        로그인하러 가기
                    </a>
                </div>
            </c:when>

            <c:otherwise>
                <form action="${pageContext.request.contextPath}/password/find" method="post"
                      class="bg-[#16161f] border border-[#262638] rounded-3xl p-8 shadow-2xl space-y-4">

                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">이메일</label>
                        <input type="email" name="email" value="${passwordFindRequest.email}" required autofocus
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white"
                               placeholder="you@example.com">
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">닉네임</label>
                        <input type="text" name="nickname" value="${passwordFindRequest.nickname}" required
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white"
                               placeholder="가입 시 등록한 닉네임">
                    </div>

                    <c:if test="${not empty error}">
                        <p class="text-rose-400 text-xs">${error}</p>
                    </c:if>

                    <button type="submit"
                            class="w-full py-3 rounded-xl bg-[#d4af37] hover:bg-amber-400 text-black font-bold text-sm transition shadow-lg">
                        임시 비밀번호 발급
                    </button>

                    <p class="text-center text-xs text-gray-500">
                        <a href="${pageContext.request.contextPath}/login" class="text-[#d4af37] hover:underline">로그인으로 돌아가기</a>
                        &middot;
                        <a href="${pageContext.request.contextPath}/signup" class="text-[#d4af37] hover:underline">회원가입</a>
                    </p>
                </form>
            </c:otherwise>

        </c:choose>
    </div>

</body>
</html>
