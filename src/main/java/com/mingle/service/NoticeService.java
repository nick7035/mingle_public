package com.mingle.service;

import com.mingle.dto.NoticeRequest;
import com.mingle.dto.NoticeResponse;
import com.mingle.dto.PageResponse;

/**
 * 관리자 공지사항 (mingle_notices)
 *
 * 작성하면 모든 활성 회원의 알림함에 NOTICE 알림(문구 = 제목)이 들어가고,
 * 회원이 알림을 누르면 화면이 getNotice로 제목 / 내용을 팝업한다.
 */
public interface NoticeService {

    int MAX_TITLE_LENGTH = 50;
    int MAX_CONTENT_LENGTH = 1000;

    /** 관리자 목록 한 페이지 개수 */
    int ADMIN_PAGE_SIZE = 10;

    /** 저장 + 전체 발송 (sentCount가 채워진 공지를 돌려준다), 제목 / 내용이 비었거나 길면 IllegalArgumentException */
    NoticeResponse createNotice(int adminId, NoticeRequest request);

    /** 관리자 목록 (최신순) */
    PageResponse<NoticeResponse> getNotices(int page);

    /** 한 건, 없으면 IllegalArgumentException (지워진 공지) */
    NoticeResponse getNotice(int noticeId);

    /** 삭제 (회원 알림함의 그 공지 알림도 함께), 없으면 IllegalArgumentException */
    void deleteNotice(int noticeId);
}
