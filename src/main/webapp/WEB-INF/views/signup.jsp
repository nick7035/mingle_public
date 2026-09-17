<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>

<!DOCTYPE html>
<html lang="ko">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>MINGLE - 회원가입</title>
    <script src="https://cdn.tailwindcss.com"></script>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/resources/css/photoUpload.css">
    <style>
        @import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700&display=swap');
        body { font-family: 'Inter', sans-serif; background-color: #0b0b10; color: #f3f4f6; }
        .input-field { background-color: #0b0b10; border: 1px solid #262638; }
        .input-field:focus { outline: none; border-color: #d4af37; }
        select.input-field option { background-color: #0b0b10; }
        input[type="date"]::-webkit-calendar-picker-indicator { filter: invert(1); cursor: pointer; }
        .interest-item.checked { border-color: #d4af37; color: #d4af37; }
    </style>
</head>
<body class="min-h-screen w-screen flex items-center justify-center py-10">

    <div class="w-full max-w-xl px-6">
        <div class="text-center mb-8">
            <span class="text-3xl font-serif font-bold text-[#d4af37] tracking-wider">MINGLE</span>
            <p class="text-xs text-gray-500 mt-2">회원가입하고 특별한 인연을 만나보세요</p>
        </div>

        <!-- 사진은 미리 temp에 올라가 있고, 여기서는 임시 파일명만 함께 보낸다 -->
        <form action="${pageContext.request.contextPath}/signup" method="post"
              class="bg-[#16161f] border border-[#262638] rounded-3xl p-8 shadow-2xl space-y-6">

            <!-- ================= 계정 / 필수 프로필 ================= -->
            <div class="space-y-4">
                <h3 class="text-xs font-bold text-[#d4af37] uppercase tracking-wider border-b border-[#262638] pb-2">필수 정보</h3>

                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div class="sm:col-span-2">
                        <label class="block text-xs text-gray-400 mb-1 font-medium">이메일 *</label>
                        <input type="email" name="email" value="${signupRequest.email}" required
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="you@example.com">
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">비밀번호 *</label>
                        <input type="password" name="password" minlength="8" required
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="비밀번호 (8자 이상)">
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">비밀번호 확인 *</label>
                        <input type="password" name="passwordConfirm" minlength="8" required
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="비밀번호 재입력">
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">닉네임 *</label>
                        <input type="text" name="nickname" value="${signupRequest.nickname}" maxlength="20" required
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="닉네임 (20자까지)">
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">전화번호 *</label>
                        <input type="text" name="phone" value="${signupRequest.phone}" required
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="010-1234-5678">
                    </div>
                    <div>
                        <label for="birthDate" class="block text-xs text-gray-400 mb-1 font-medium">생년월일 *</label>
                        <input type="date" id="birthDate" name="birthDate" required
                               value="<fmt:formatDate value='${signupRequest.birthDate}' pattern='yyyy-MM-dd'/>"
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white">
                    </div>
                    <div>
                        <label for="gender" class="block text-xs text-gray-400 mb-1 font-medium">성별 *</label>
                        <select id="gender" name="gender" required class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white">
                            <option value="">선택해 주세요</option>
                            <option value="MALE"   ${signupRequest.gender == 'MALE'   ? 'selected' : ''}>남성</option>
                            <option value="FEMALE" ${signupRequest.gender == 'FEMALE' ? 'selected' : ''}>여성</option>
                        </select>
                    </div>
                </div>
            </div>

            <!-- ================= 관심사 ================= -->
            <div class="space-y-3">
                <h3 class="text-xs font-bold text-[#d4af37] uppercase tracking-wider border-b border-[#262638] pb-2">관심사 (3개 이상)</h3>

                <div id="interestCandidates" class="flex flex-wrap gap-2">
                    <c:forEach var="interest" items="${interests}">
                        <c:set var="isChecked" value="${not empty signupRequest.interestIds and signupRequest.interestIds.contains(interest.id)}" />
                        <label class="interest-item cursor-pointer select-none text-xs px-3 py-1.5 rounded-full border border-[#262638] text-gray-300 hover:border-[#d4af37]/60 transition ${isChecked ? 'checked' : ''}">
                            <input type="checkbox" name="interestIds" value="${interest.id}" class="hidden"
                                   ${isChecked ? 'checked' : ''}
                                   onchange="this.closest('label').classList.toggle('checked', this.checked)">
                            ${interest.name}
                        </label>
                    </c:forEach>
                </div>

                <!-- 후보에 없으면 직접 입력 (엔터 또는 추가 버튼으로 태그처럼 쌓인다) -->
                <div>
                    <label class="block text-xs text-gray-400 mb-1 font-medium">후보에 없나요? 직접 입력해주세요</label>
                    <div class="flex gap-2">
                        <input type="text" id="customInterestInput" maxlength="30"
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="예: 등산">
                        <button type="button" id="addCustomInterestBtn" class="shrink-0 px-4 rounded-xl bg-[#262638] hover:bg-[#31314a] text-xs font-bold text-gray-200 transition">추가</button>
                    </div>
                    <div id="customInterestList" class="flex flex-wrap gap-2 mt-2"></div>
                </div>
            </div>

            <!-- ================= 프로필 사진 ================= -->
            <div class="space-y-3">
                <h3 class="text-xs font-bold text-[#d4af37] uppercase tracking-wider border-b border-[#262638] pb-2">프로필 사진 (3장까지)</h3>
                <p class="text-xs text-gray-500">첫 번째 사진이 대표 사진이 됩니다. 가입을 마쳐야 저장되고, 나중에 바꿀 수 있어요.</p>

                <input type="file" id="photoInput" accept="image/*" multiple
                       class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white file:mr-3 file:py-1 file:px-3 file:rounded-lg file:border-0 file:bg-[#d4af37] file:text-black file:text-xs file:font-bold">
                <div id="tempPhotoList" class="temp-photo-list"></div>
            </div>

            <!-- ================= 선택 입력 ================= -->
            <div class="space-y-4">
                <h3 class="text-xs font-bold text-gray-400 uppercase tracking-wider border-b border-[#262638] pb-2">추가 정보 (선택)</h3>

                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">거주 지역</label>
                        <input type="text" name="region" value="${signupRequest.region}"
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="예: 서울 마포구">
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">직업</label>
                        <input type="text" name="job" value="${signupRequest.job}"
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="직업">
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">키 (cm)</label>
                        <input type="number" name="height" value="${signupRequest.height}" min="100" max="250"
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="예: 170">
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">학력 / 전공</label>
                        <input type="text" name="education" value="${signupRequest.education}"
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="학력 / 전공">
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">MBTI</label>
                        <input type="text" name="mbti" value="${signupRequest.mbti}" maxlength="4" style="text-transform:uppercase"
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="예: ENFP">
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">흡연 여부</label>
                        <select name="smokeStatus" class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white">
                            <option value="">선택 안 함</option>
                            <option value="NON_SMOKER" ${signupRequest.smokeStatus == 'NON_SMOKER' ? 'selected' : ''}>비흡연</option>
                            <option value="SOMETIMES"  ${signupRequest.smokeStatus == 'SOMETIMES'  ? 'selected' : ''}>가끔 흡연</option>
                            <option value="SMOKER"     ${signupRequest.smokeStatus == 'SMOKER'     ? 'selected' : ''}>흡연</option>
                        </select>
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">음주 빈도</label>
                        <select name="drinkStatus" class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white">
                            <option value="">선택 안 함</option>
                            <option value="NEVER"     ${signupRequest.drinkStatus == 'NEVER'     ? 'selected' : ''}>전혀 안 마심</option>
                            <option value="SOMETIMES" ${signupRequest.drinkStatus == 'SOMETIMES' ? 'selected' : ''}>가끔 마심</option>
                            <option value="OFTEN"     ${signupRequest.drinkStatus == 'OFTEN'     ? 'selected' : ''}>자주 마심</option>
                        </select>
                    </div>
                    <div>
                        <label class="block text-xs text-gray-400 mb-1 font-medium">종교</label>
                        <input type="text" name="religion" value="${signupRequest.religion}" maxlength="20"
                               class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white" placeholder="예: 무교">
                    </div>
                    <div class="sm:col-span-2">
                        <label class="block text-xs text-gray-400 mb-1 font-medium">자기소개 및 이상형</label>
                        <textarea name="idealType" rows="3" maxlength="255"
                                  class="input-field w-full rounded-xl px-4 py-2.5 text-sm text-white resize-none" placeholder="자기소개 및 이상형을 입력하세요">${signupRequest.idealType}</textarea>
                    </div>
                </div>
            </div>

            <c:if test="${not empty error}">
                <p class="text-rose-400 text-xs">${error}</p>
            </c:if>

            <button type="submit" class="w-full py-3 rounded-xl bg-[#d4af37] hover:bg-amber-400 text-black font-bold text-sm transition shadow-lg">
                가입하기
            </button>

            <p class="text-center text-xs text-gray-500">
                이미 계정이 있으신가요?
                <a href="${pageContext.request.contextPath}/login" class="text-[#d4af37] hover:underline">로그인</a>
            </p>
        </form>
    </div>

    <script>
        const contextPath = '${pageContext.request.contextPath}';

        // 가입 시 올릴 수 있는 장수
        const photoLimit = 3;

        // 관심사 직접입력 (candidateNames는 후보 목록과 이미 추가한 것 - 중복 방지용)
        const customInterestInput = document.getElementById('customInterestInput');
        const customInterestList = document.getElementById('customInterestList');
        const candidateNames = new Set(
            Array.prototype.map.call(
                document.querySelectorAll('#interestCandidates .interest-item'),
                el => el.textContent.trim()
            )
        );

        function addCustomInterest() {
            const name = customInterestInput.value.trim();
            if (!name) {
                return;
            }
            if (candidateNames.has(name)) {
                alert('이미 추가된 관심사예요.');
                return;
            }
            candidateNames.add(name);

            const chip = document.createElement('span');
            chip.className = 'interest-item checked inline-flex items-center gap-1.5 text-xs px-3 py-1.5 rounded-full border border-[#d4af37] text-[#d4af37]';
            chip.innerHTML = '<input type="hidden" name="customInterests" value="' +
                name.replace(/"/g, '&quot;') + '">' +
                '<span></span><button type="button" class="text-gray-400 hover:text-rose-400 leading-none">&times;</button>';
            chip.querySelector('span').textContent = name;
            chip.querySelector('button').addEventListener('click', function () {
                candidateNames.delete(name);
                chip.remove();
            });

            customInterestList.appendChild(chip);
            customInterestInput.value = '';
        }

        document.getElementById('addCustomInterestBtn').addEventListener('click', addCustomInterest);
        customInterestInput.addEventListener('keydown', function (e) {
            if (e.key === 'Enter') {
                e.preventDefault();
                addCustomInterest();
            }
        });
    </script>

    <script src="${pageContext.request.contextPath}/resources/js/photoUpload.js"></script>

</body>
</html>
