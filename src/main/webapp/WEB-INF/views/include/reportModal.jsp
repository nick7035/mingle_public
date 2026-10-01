<%@ page pageEncoding="UTF-8" %>
<%--
    신고하기 모달 (공용)
      <%@ include file="/WEB-INF/views/include/reportModal.jsp" %>
    채팅 나가기 옆 / 스와이프 카드 / 피드 글 / 댓글 오른쪽 클릭 메뉴에서
    openReportModal(신고 주소, 채팅이면 matchId)로 연다. (resources/js/report.js)
    스타일은 resources/css/report.css
--%>

<div id="reportModal" class="report-modal">

    <div class="report-modal-content">

        <div class="report-modal-header">
            <h3>신고하기</h3>
            <button type="button" class="report-modal-close" id="reportModalCloseBtn">×</button>
        </div>

        <form id="reportForm" class="report-form">

            <label for="reportReason">신고 사유</label>
            <!-- report.js가 GET /api/reports/reasons로 채운다 -->
            <select id="reportReason" name="reason" required>
                <option value="" disabled selected>선택해 주세요</option>
            </select>

            <label for="reportDetail">자세한 내용 (선택)</label>
            <textarea id="reportDetail"
                      name="detail"
                      maxlength="500"
                      rows="4"
                      placeholder="상황을 알려주시면 처리에 도움이 돼요."></textarea>

            <div id="reportResult" class="report-result" hidden></div>

            <button type="submit" id="reportSubmitBtn">신고 접수</button>

        </form>

    </div>

</div>
