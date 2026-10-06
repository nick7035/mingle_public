package com.mingle.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.mingle.dto.ReportModerationHistory;
import com.mingle.dto.UserResponse;
import com.mingle.vo.InterestVO;
import com.mingle.vo.RecommendCandidateVO;
import com.mingle.vo.UserPhotoVO;
import com.mingle.vo.UserProfileVO;
import com.mingle.vo.UserVO;

public interface UserMapper {

	// 이메일로 회원 조회 (로그인, 없으면 null / 상태 확인은 security.CustomUserDetailService)
	UserVO selectUserByEmail(String email);

	// 카카오 회원 번호로 조회 (카카오 로그인, 없으면 null)
	UserVO selectUserByKakaoId(String kakaoId);

	// 회원 계정 조회 (프로필 수정 화면의 이메일 / 휴대폰)
	UserVO selectUserById(int userId);

	// 회원 권한 목록 (mingle_auth, 값은 USER / ADMIN)
	List<String> selectRoles(int userId);

	// 마지막 로그인 일시 갱신 (로그인 성공 시)
	int updateLastLoginAt(int userId);

	// 마지막 활동 일시 갱신 (WebSocket 연결 / 모든 연결이 끊김)
	int updateLastActiveAt(int userId);

	// 다른 회원에게 접속 상태를 숨기는지 (설정을 켰고 지금 골드 이상, 없는 회원이면 null)
	Boolean selectActivityHidden(int userId);

	// 접속 상태 숨기기 설정값 (구독과 상관없이 저장된 값)
	boolean selectHideActivity(int userId);

	int updateHideActivity(
			@Param("userId") int userId,
			@Param("hidden") boolean hidden);

	// 추천 후보 limit명 + 순위에 쓸 값 (순위는 service.RecommendScorer)
	List<RecommendCandidateVO> selectRecommendCandidates(
			@Param("userId") int userId,
			@Param("limit") int limit);

	// 회원 한 명 (ACTIVE 회원만, 없으면 null)
	UserResponse selectUser(int userId);

	// 받은 좋아요 목록 (슈퍼 좋아요 먼저, offset부터 size개)
	List<UserResponse> selectReceivedLikes(
			@Param("userId") int userId,
			@Param("offset") int offset,
			@Param("size") int size);

	// 받은 좋아요 수 (더 불러올 게 있는지 확인용)
	int countReceivedLikes(int userId);

	// 최근 7일 동안 보낸 좋아요 중 아직 매칭되지 않은 회원 (최신순, offset부터 size개)
	List<UserResponse> selectSentLikes(
			@Param("userId") int userId,
			@Param("offset") int offset,
			@Param("size") int size);

	// 보낸 좋아요 수
	int countSentLikes(int userId);


	/* ================= 회원가입 ================= */

	// 이메일 중복 확인
	int countByEmail(String email);

	// 닉네임 중복 확인 (가입)
	int countByNickname(String nickname);

	// 닉네임 중복 확인 (수정, 본인 것은 제외)
	int countByNicknameExcept(
			@Param("nickname") String nickname,
			@Param("userId") int userId);

	// 회원 INSERT (selectKey로 user.id가 채워짐)
	int insertUser(UserVO user);

	// 권한 INSERT (가입 시 USER)
	int insertAuth(@Param("userId") int userId, @Param("role") String role);

	// 프로필 INSERT (닉네임 / 생년월일 / 성별 / 지역은 필수, 나머지는 선택)
	int insertProfile(UserProfileVO profile);


	/* ================= 내 프로필 ================= */

	// 내 프로필 (없으면 null)
	UserProfileVO selectProfile(int userId);

	// 프로필 수정 (생년월일 / 성별은 바꾸지 않는다)
	int updateProfile(UserProfileVO profile);

	// 휴대폰 번호 수정 (비밀번호 찾기에 쓰이므로 계정 쪽에 있다)
	int updatePhone(@Param("userId") int userId, @Param("phone") String phone);


	/* ================= 관심사 ================= */

	// 관심사 선택지 (가입 / 수정 화면 체크박스)
	List<InterestVO> selectInterests();

	// 이름으로 관심사 찾기 (대소문자 구분 안 함, 직접 입력한 관심사가 이미 있는 이름인지 확인, 없으면 null)
	InterestVO selectInterestByName(String name);

	// 목록에 없는 관심사를 새로 등록 (selectKey로 interest.id가 채워짐)
	int insertInterest(InterestVO interest);

	// 내가 고른 관심사 ID
	List<Integer> selectUserInterestIds(int userId);

	// 내가 고른 관심사 중 직접 입력해서 만든 것의 이름 (목록에 없어 체크박스로 안 그려지는 것)
	List<String> selectUserCustomInterestNames(int userId);

	// 회원이 고른 관심사 INSERT (여러 건)
	int insertUserInterests(
			@Param("userId") int userId,
			@Param("interestIds") List<Integer> interestIds);

	// 관심사 전체 삭제 (수정 시 지우고 다시 넣는다)
	int deleteUserInterests(int userId);


	/* ================= 프로필 사진 ================= */

	// 사진 목록 (대표 사진이 먼저, 그다음 등록 순서)
	List<UserPhotoVO> selectPhotos(int userId);

	// 사진 한 장 (본인 것만, 없으면 null)
	UserPhotoVO selectPhoto(@Param("photoId") int photoId, @Param("userId") int userId);

	// 사진 개수 (등록 제한 확인)
	int countPhotos(int userId);

	// 마지막 노출 순서 (사진을 뒤에 붙일 때, 없으면 0)
	int selectMaxDisplayOrder(int userId);

	// 사진 INSERT (첫 장이 대표 사진)
	int insertProfilePhoto(
			@Param("userId") int userId,
			@Param("photoUrl") String photoUrl,
			@Param("isPrimary") int isPrimary,
			@Param("displayOrder") int displayOrder);

	// 사진 삭제 (본인 것만)
	int deletePhoto(@Param("photoId") int photoId, @Param("userId") int userId);

	// 대표 사진 해제 (새 대표를 지정하기 전에 호출)
	int clearPrimaryPhoto(int userId);

	// 대표 사진 지정 (본인 것만)
	int updatePhotoPrimary(@Param("photoId") int photoId, @Param("userId") int userId);


	/* ================= 비밀번호 찾기 ================= */

	// 본인 확인 (이메일 + 인증한 휴대폰 번호(숫자만), 없으면 null)
	Integer selectUserIdByEmailAndPhone(
			@Param("email") String email,
			@Param("phone") String phone);

	// 비밀번호 변경 (임시 비밀번호 발급 / 내 계정에서 변경)
	int updatePassword(
			@Param("userId") int userId,
			@Param("passwordHash") String passwordHash);


	/* ================= 계정 상태 ================= */

	// 상태 변경 (WITHDRAWN이면 탈퇴 시각을 기록하고, 그 밖의 상태면 지운다)
	int updateAccountStatus(
			@Param("userId") int userId,
			@Param("status") String status);

	// 정지 (days일 뒤에 풀린다, null이면 영구 정지 / reason은 로그인 시 안내할 사유)
	int banUser(
			@Param("userId") int userId,
			@Param("days") Integer days,
			@Param("reason") String reason);

	// 신고 대상 회원의 누적 제재 기록 (동시 신고 처리를 막기 위해 행 잠금)
	ReportModerationHistory selectReportModerationHistoryForUpdate(@Param("userId") int userId);

	// 최초 신고 처리 시 경고 횟수와 실제 부과한 정지 일수를 누적
	int incrementReportModerationHistory(
			@Param("userId") int userId,
			@Param("suspensionDays") int suspensionDays,
			@Param("suspensionApplied") int suspensionApplied);

	// 3개월 무사고 회원의 누적 정지일을 초기화하고 기간 정지 상태를 복구
	int resetExpiredReportModerationHistory();

	// days일 넘게 접속하지 않은 ACTIVE 회원을 휴면으로 (바뀐 수)
	int updateDormantAccounts(@Param("days") int days);

	// 탈퇴 후 days일이 지났는데 아직 이메일을 가리지 않은 회원 ID
	List<Integer> selectExpiredWithdrawnUserIds(@Param("days") int days);

	// 활성 회원 ID 전체 (관리자 공지사항 전체 발송용)
	List<Integer> selectActiveUserIds();

	// 탈퇴 계정의 이메일 / 카카오 ID / 휴대폰을 가린다 (같은 이메일 / 카카오 계정으로 재가입 가능)
	int updateMaskedAccount(@Param("userId") int userId);

	// 탈퇴 계정의 닉네임을 "탈퇴회원{ID}"로 바꾼다 (닉네임 재사용 가능, 채팅 목록 등에는 이 이름으로 보인다)
	int updateMaskedNickname(@Param("userId") int userId);
}
