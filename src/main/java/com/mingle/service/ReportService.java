package com.mingle.service;

import com.mingle.dto.PageResponse;
import com.mingle.dto.ReportProcessRequest;
import com.mingle.dto.ReportRequest;
import com.mingle.dto.ReportResponse;

/**
 * 회원 신고
 *
 * 회원 : 신고하기 (채팅 나가기 옆 / 스와이프 프로필 오른쪽 위)
 * 관리자 : 신고 목록 / 처리 (처리하면 신고한 회원에게 알림, 필요하면 신고당한 회원을 정지)
 */
public interface ReportService {

    /** 정지 기간 최대값 (일, 이보다 길게 막으려면 영구 정지) */
    int MAX_BAN_DAYS = 365;

    /** 잘못된 입력 / 자기 자신 / 이미 신고한 회원이면 IllegalArgumentException */
    void createReport(int reporterId, ReportRequest request);

    /**
     * 관리자 목록 (대기 중 먼저)
     * @param status PENDING / RESOLVED / REJECTED, null이면 전체
     */
    PageResponse<ReportResponse> getReports(String status, String severity, int page);

    /** 처리 (다시 처리하면 상태만 바뀐다), 없는 신고거나 상태가 잘못됐으면 IllegalArgumentException */
    void processReport(int reportId, ReportProcessRequest request);

    /** 정지 후 3개월간 추가 위반이 없는 회원의 누적 정지일을 초기화한다. */
    int resetExpiredModerationHistory();
}
