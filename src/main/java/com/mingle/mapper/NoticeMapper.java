package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.dto.NoticeResponse;
import com.mingle.vo.NoticeVO;

/**
 * 공지사항 (mingle_notices)
 * 회원 알림함에는 noti_type = 'NOTICE', target_id = 공지 id로 따로 들어간다 (NotificationMapper)
 */
@Mapper
public interface NoticeMapper {

	// 저장 (notice.id를 채운다)
	int insertNotice(NoticeVO notice);

	// 발송한 회원 수 기록
	int updateSentCount(
			@Param("noticeId") int noticeId,
			@Param("sentCount") int sentCount);

	// 관리자 목록 (최신순, offset부터 size개)
	List<NoticeResponse> selectNotices(
			@Param("offset") int offset,
			@Param("size") int size);

	int countNotices();

	// 한 건 (없으면 null)
	NoticeResponse selectNotice(@Param("noticeId") int noticeId);

	int deleteNotice(@Param("noticeId") int noticeId);
}
