package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.ReportResponse;

/**
 * 신고 (mingle_reports)
 * target_type은 USER로 고정 (회원 신고만 지원, 나중에 FEED / COMMENT / MESSAGE로 넓힐 수 있게 남겨둔 컬럼)
 */
@Mapper
public interface ReportMapper {

	// 신고 저장 (target_type = 'USER' 고정)
	int insertReport(
			@Param("reporterId") int reporterId,
			@Param("targetUserId") int targetUserId,
			@Param("type") String type,
			@Param("reason") String reason,
			@Param("detail") String detail);

	// 이미 신고한 회원인지 (처리 상태와 무관하게 한 번만 신고할 수 있다)
	int countByReporterAndTarget(
			@Param("reporterId") int reporterId,
			@Param("targetUserId") int targetUserId);

	// 관리자 목록 (status가 null이면 전체, 대기 중이 먼저, offset부터 size개)
	List<ReportResponse> selectReports(
			@Param("status") String status,
			@Param("offset") int offset,
			@Param("size") int size);

	// 관리자 목록 전체 수
	int countReports(@Param("status") String status);

	// 신고 한 건 (없으면 null)
	ReportResponse selectReport(@Param("reportId") int reportId);

	// 처리 상태 저장
	int updateReportStatus(
			@Param("reportId") int reportId,
			@Param("status") String status);
}
