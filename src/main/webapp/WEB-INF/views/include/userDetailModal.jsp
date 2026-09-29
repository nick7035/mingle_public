<%@ page pageEncoding="UTF-8" %>
<%--
    회원 상세 모달 (스와이프 카드 / 채팅 상대 사진 공용)
      <%@ include file="/WEB-INF/views/include/userDetailModal.jsp" %>
    스타일은 resources/css/userDetail.css, 동작은 resources/js/userDetail.js (openUserDetail(userId))
--%>

<div id="userDetailModal" class="user-detail-modal">

    <div class="user-detail-content">

        <!-- 닫기 버튼 -->
        <button type="button"
                id="userDetailCloseBtn"
                class="user-detail-close-btn">
            ×
        </button>

        <!-- 사진 갤러리 (1~3장, userDetail.js의 renderUserDetailPhotos가 대표 사진을 가장 크게 채운다) -->
        <div id="userDetailPhotos" class="user-detail-photos count-1"></div>

        <!-- 유저 정보 -->
        <div class="user-detail-info">

            <h2 id="userDetailNickname"></h2>
            <div id="userDetailJobRegion" class="user-detail-subtext"></div>

            <!-- 연 곳에서 넘겨준 표시 (예: 오늘의 추천 → "✦ 오늘의 추천", 추천 이유) -->
            <div id="userDetailBadges" class="user-detail-badges" hidden></div>

            <!-- 학력 / 신장 / 흡연 / 음주 / 종교 / MBTI (값이 있는 항목만 보인다) -->
            <div id="userDetailInfoGrid" class="user-detail-info-grid"></div>

            <div id="userDetailInterestsSection" class="user-detail-interests-section">
                <div class="user-detail-section-label">관심사 태그</div>
                <div id="userDetailInterests" class="user-detail-interests"></div>
            </div>

            <div id="userDetailIntroBox" class="user-detail-intro-box">
                <div class="user-detail-section-label gold">자기소개 및 이상형</div>
                <p id="userDetailIntroduction"></p>
            </div>

        </div>
    </div>
</div>
