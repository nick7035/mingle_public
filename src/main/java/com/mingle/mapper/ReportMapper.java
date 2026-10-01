package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.ReportResponse;

/**
 * 신고 (mingle_reports)
 * USER / MESSAGE / FEED / COMMENT 신고를 관리한다.
 */
@Mapper
public interface ReportMapper {

	// target_type은 접수 경로, target_id는 신고당한 회원 ID, contentId는 신고한 글 / 댓글 id 또는 채팅방(매칭) id (회원 신고는 null)
	int insertReport(
			@Param("reporterId") int reporterId,
			@Param("targetUserId") int targetUserId,
			@Param("type") String type,
			@Param("contentId") Integer contentId,
			@Param("reason") String reason,
			@Param("detail") String detail,
			@Param("snapshot") String snapshot);

	// 이미 같은 대상을 신고했는지 (처리 상태와 무관하게 한 번만)
	// 회원은 회원당 한 번, 채팅은 채팅방마다, 피드 글 / 댓글은 글 / 댓글마다 한 번
	int countDuplicate(
			@Param("reporterId") int reporterId,
			@Param("targetUserId") int targetUserId,
			@Param("type") String type,
			@Param("contentId") Integer contentId);

	// 관리자 목록 (status가 null이면 전체, 대기 중이 먼저, offset부터 size개)
	List<ReportResponse> selectReports(
			@Param("status") String status,
			@Param("severity") String severity,
			@Param("offset") int offset,
			@Param("size") int size);

	// 관리자 목록 전체 수
	 int countReports(@Param("status") String status, @Param("severity") String severity);

	// 신고 한 건 (없으면 null)
	ReportResponse selectReport(@Param("reportId") int reportId);

	// 처리 상태 저장
	int updateReportStatus(
			@Param("reportId") int reportId,
			@Param("status") String status);
	
	// 피드 글 신고 (target_id는 글 번호, 신고 시점의 제목·내용을 함께 남긴다)
	int insertFeedReport(
			@Param("reporterId") int reporterId,
			@Param("targetUserId") int targetUserId,
			@Param("reason") String reason,
			@Param("detail") String detail,
			@Param("title") String title,
			@Param("content") String content);

	// 이미 신고한 글인지
	int countFeedReport(
			@Param("reporterId") int reporterId,
			@Param("feedId") int feedId);

	// 같은 피드 글 / 댓글(type은 FEED / COMMENT)에 들어온 대기 중 신고를 한 회원들
	List<Integer> selectPendingReporterIdsByContent(
			@Param("type") String type,
			@Param("contentId") int contentId);

	// 같은 피드 글 / 댓글에 들어온 대기 중 신고를 모두 해결 처리
	int resolvePendingReportsByContent(
			@Param("type") String type,
			@Param("contentId") int contentId);
}
