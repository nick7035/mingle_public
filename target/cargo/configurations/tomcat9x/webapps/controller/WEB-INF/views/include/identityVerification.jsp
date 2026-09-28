<%@ page pageEncoding="UTF-8" %>
<%--
    휴대폰 본인인증 (회원가입 / 카카오 가입 공통)
      <%@ include file="/WEB-INF/views/include/identityVerification.jsp" %>
    JS는 resources/js/auth/identityVerify.js (전화번호 input 바깥에서 같이 불러야 함)

    API: POST /api/auth/phone/start   { phone } → { code, targetNumber, expiresInSeconds }
         POST /api/auth/phone/confirm { phone } → 204 (restcontroller.AuthRestController)
--%>

<div class="field-full">
    <label for="phone">휴대폰 본인인증 *</label>
    <div class="inline-field">
        <input type="text"
               id="phone"
               name="phone"
               placeholder="01012345678 (- 없이)"
               required>
        <button type="button" id="phoneStartBtn" class="secondary-btn">인증 시작</button>
    </div>

    <div id="phoneVerifyBox" class="auth-guide" hidden>
        아래 인증문구를 <strong id="phoneTargetNumber"></strong> 번호로 문자로 그대로 보내 주세요.<br>
        인증문구: <strong id="phoneVerifyCode"></strong>
        (남은 시간 <span id="phoneVerifyTimer"></span>)
        <div style="margin-top: 8px;">
            <button type="button" id="phoneConfirmBtn" class="secondary-btn">문자 보냈어요, 확인하기</button>
        </div>
    </div>

    <p id="phoneVerifyResult" class="field-result"></p>
</div>

<div>
    <label for="gender">성별 *</label>
    <select id="gender" name="gender" required>
        <option value="">선택해 주세요</option>
        <option value="MALE">남자</option>
        <option value="FEMALE">여자</option>
    </select>
</div>
