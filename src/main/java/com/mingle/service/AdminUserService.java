package com.mingle.service;

import com.mingle.dto.AdminUserResponse;
import com.mingle.dto.PageResponse;

/**
 * 관리자 회원 관리 (PJ1의 개발자용 회원 삭제를 관리자 전용으로 옮김)
 *
 * 탈퇴(AccountService.withdraw)와 달리 완전 삭제는 되돌릴 수 없다.
 * 회원과 관련된 데이터(매칭 / 채팅 / 피드 / 결제 / 문의 ...)와 업로드 파일까지 모두 지운다.
 */
public interface AdminUserService {

    /** 회원 목록 (keyword: 이메일 / 닉네임 검색, 없으면 전체) */
    PageResponse<AdminUserResponse> getUsers(String keyword, int page);

    /**
     * 회원 완전 삭제
     * 자기 자신 / 다른 관리자 / 없는 회원이면 IllegalArgumentException
     *
     * @return 지운 회원 (화면 안내용)
     */
    AdminUserResponse deleteUser(int adminId, int userId);
}
