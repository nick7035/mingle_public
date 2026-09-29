package com.mingle.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.CleanupLogResponse;

/**
 * 관리자 데이터 정리 (service.AdminCleanupServiceImpl, type.CleanupTask)
 *
 * 작업마다 count(지울 행 수) / preview(앞 20행) / delete(삭제)가 같은 조건을 쓴다
 */
@Mapper
public interface AdminCleanupMapper {

	/* ================= 테이블 현황 ================= */

	// table은 서비스에 적어 둔 이름만 넘긴다 (${}로 들어가므로 화면 값을 넘기면 안 된다)
	int countRows(@Param("table") String table);


	/* ================= 읽은 알림 ================= */

	int countReadNotifications(@Param("days") int days);
	List<Map<String, Object>> previewReadNotifications(@Param("days") int days);
	int deleteReadNotifications(@Param("days") int days);


	/* ================= 끝난 매칭의 1:1 채팅 ================= */

	int countDestroyedChatMessages(@Param("days") int days);
	List<Map<String, Object>> previewDestroyedChatMessages(@Param("days") int days);
	List<String> selectDestroyedChatFileUrls(@Param("days") int days);
	int deleteDestroyedChatMessages(@Param("days") int days);


	/* ================= 빈 단체 채팅방 ================= */

	int countEmptyGroupChats();
	List<Map<String, Object>> previewEmptyGroupChats();
	int deleteEmptyGroupChatNotifications();
	int deleteEmptyGroupChats();


	/* ================= 대상이 사라진 알림 ================= */

	int countOrphanNotifications();
	List<Map<String, Object>> previewOrphanNotifications();
	int deleteOrphanNotifications();


	/* ================= 만료된 부스트 ================= */

	int countExpiredBoosts(@Param("days") int days);
	List<Map<String, Object>> previewExpiredBoosts(@Param("days") int days);
	int deleteExpiredBoosts(@Param("days") int days);


	/* ================= 처리 끝난 신고 ================= */

	int countProcessedReports(@Param("days") int days);
	List<Map<String, Object>> previewProcessedReports(@Param("days") int days);
	int deleteProcessedReports(@Param("days") int days);


	/* ================= 답변 끝난 문의 ================= */

	int countResolvedTickets(@Param("days") int days);
	List<Map<String, Object>> previewResolvedTickets(@Param("days") int days);
	int deleteResolvedTickets(@Param("days") int days);


	/* ================= 더미 회원 (삭제는 AdminUserService.deleteUser) ================= */

	int countDummyUsers();
	List<Map<String, Object>> previewDummyUsers();
	List<Integer> selectDummyUserIds();


	/* ================= 정리 기록 ================= */

	int insertLog(
			@Param("taskKey") String taskKey,
			@Param("taskName") String taskName,
			@Param("days") Integer days,
			@Param("deletedCount") int deletedCount,
			@Param("adminId") int adminId);

	List<CleanupLogResponse> selectRecentLogs(@Param("size") int size);
}
