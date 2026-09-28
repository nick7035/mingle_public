<%@ page pageEncoding="UTF-8" %>
<%--
    프로필 선택 항목 (회원가입 / 카카오 가입 / 프로필 수정 공통)
    값은 화면 JS가 name으로 채우고 읽는다. (profileForm.js)
      <%@ include file="/WEB-INF/views/include/profileOptionFields.jsp" %>
    검사 규칙은 service.ProfileValidator
--%>

<div>
    <label for="job">직업</label>
    <input type="text"
           id="job"
           name="job"
           placeholder="직업"
           maxlength="50">
</div>

<div>
    <label for="height">키 (cm)</label>
    <input type="number"
           id="height"
           name="height"
           placeholder="키 (cm)"
           min="100"
           max="250">
</div>

<div>
    <label for="smokeStatus">흡연 여부</label>
    <select id="smokeStatus" name="smokeStatus">
        <option value="">선택 안 함</option>
        <option value="NON_SMOKER">비흡연</option>
        <option value="SOMETIMES">가끔</option>
        <option value="SMOKER">흡연</option>
    </select>
</div>

<div>
    <label for="drinkStatus">음주 빈도</label>
    <select id="drinkStatus" name="drinkStatus">
        <option value="">선택 안 함</option>
        <option value="NEVER">마시지 않아요</option>
        <option value="SOMETIMES">가끔</option>
        <option value="OFTEN">자주</option>
    </select>
</div>

<div>
    <label for="religion">종교</label>
    <input type="text"
           id="religion"
           name="religion"
           placeholder="예: 무교, 기독교"
           maxlength="20">
</div>

<div>
    <label for="mbti">MBTI</label>
    <input type="text"
           id="mbti"
           name="mbti"
           placeholder="예: ENFP"
           maxlength="4">
</div>

<div class="field-full">
    <label for="education">학력</label>
    <input type="text"
           id="education"
           name="education"
           placeholder="예: 대학교 졸업"
           maxlength="30">
</div>

<div class="field-full">
    <label for="idealType">한 줄 소개 / 이상형</label>
    <textarea id="idealType"
              name="idealType"
              rows="3"
              maxlength="255"
              placeholder="추천 카드에 보이는 소개글이에요."></textarea>
</div>
