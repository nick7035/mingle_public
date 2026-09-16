package com.mingle.service;

import java.util.List;

import com.mingle.dto.UserResponse;

/**
 * 회원 정보 조회
 * 로그인 / 회원가입 / 비밀번호 찾기는 AuthService와 Spring Security가 담당한다.
 */
public interface UserService {

	// 추천 회원 목록 (이성, 아직 스와이프하지 않은 회원, 나에게 슈퍼 좋아요 보낸 회원 먼저)
	List<UserResponse> getRecommendedUsers(int userId);

	// 회원 한 명 (없거나 ACTIVE가 아니면 null)
	UserResponse getUser(int userId);

	// 받은 좋아요 목록 (슈퍼 좋아요 먼저)
	List<UserResponse> getReceivedLikes(int userId);
}
