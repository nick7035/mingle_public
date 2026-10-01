package com.mingle.service;

import com.mingle.dto.AdminUserResponse;
import com.mingle.dto.PageResponse;
import com.mingle.dto.SwipeResetResponse;
import com.mingle.dto.TestSwipeResetResponse;

/**
 * 관리자 회원 관리 (PJ1의 개발자용 회원 삭제를 관리자 전용으로 옮김)
 *
 * 탈퇴(AccountService.withdraw)와 달리 완전 삭제는 되돌릴 수 없다.
 * 회원과 관련된 데이터(매칭 / 채팅 / 피드 / 결제 / 문의 ...)와 업로드 파일까지 모두 지운다.
 */
public interface AdminUserService {

    /** 회원 목록 (keyword: 이메일 / 닉네임 검색, 없으면 전체) */
    PageResponse<AdminUserResponse> getUsers(String keyword, int page);

    /** 계정 상태 변경 (ACTIVE / BANNED / WITHDRAWN만 가능) */
    AdminUserResponse updateUserStatus(int adminId, int userId, String status);

    /** 피드에서 관리자 직접 정지 (기간이 null이면 영구 정지) */
        AdminUserResponse banUser(int adminId, int userId, String reason, Integer days,
            Integer feedId, Integer commentId);

    /**
     * 회원 완전 삭제
     * 자기 자신 / 다른 관리자 / 없는 회원이면 IllegalArgumentException
     *
     * @return 지운 회원 (화면 안내용)
     */
    AdminUserResponse deleteUser(int adminId, int userId);


    /* ================= 스와이프 초기화 (테스트용) =================
       매칭된 두 사람의 스와이프는 세지도 지우지도 않는다. 매칭 / 채팅은 건드리지 않는다. */

    /** 회원 한 명의 보낸 / 받은 스와이프 수 (없는 회원이면 IllegalArgumentException) */
    SwipeResetResponse getSwipeCounts(int userId);

    /**
     * 회원 한 명의 스와이프 지우기 (보낸 것을 지우면 오늘의 추천도 다시 뽑는다)
     * 둘 다 고르지 않았으면 IllegalArgumentException
     *
     * @return 지운 수
     */
    SwipeResetResponse resetSwipes(int userId, boolean sent, boolean received);

    /** 테스트 계정(@mingle.test) 수와 그 계정들이 보내거나 받은 스와이프 수 */
    TestSwipeResetResponse getTestSwipeCounts();

    /**
     * 테스트 계정이 보내거나 받은 스와이프를 모두 지우고 오늘의 추천도 다시 뽑는다
     *
     * @return 테스트 계정 수 / 지운 스와이프 수
     */
    TestSwipeResetResponse resetTestSwipes();
}
