package com.mingle.service;

import java.util.List;

import com.mingle.dto.CleanupLogResponse;
import com.mingle.dto.CleanupRequest;
import com.mingle.dto.CleanupTableResponse;
import com.mingle.dto.CleanupTaskResponse;

/**
 * 관리자 데이터 정리 (/admin/database)
 *
 * 오래됐거나 더 이상 쓰이지 않는 데이터를 작업(type.CleanupTask) 단위로 지운다.
 * 작업 하나는 트랜잭션 하나로 실행되고, 실행할 때마다 mingle_cleanup_logs에 기록을 남긴다.
 */
public interface AdminCleanupService {

    /** 주요 테이블의 행 수 */
    List<CleanupTableResponse> getTables();

    /** 모든 작업과 기본 기준일로 센 지울 행 수 */
    List<CleanupTaskResponse> getTasks();

    /** 작업 하나 미리보기 (지울 행 수 + 앞 20행), 없는 작업 / 고를 수 없는 기준일이면 IllegalArgumentException */
    CleanupTaskResponse preview(String key, Integer days);

    /**
     * 정리 실행
     * 확인 문구가 "삭제"가 아니면 IllegalArgumentException
     *
     * @return 지운 행 수 (더미 회원은 지운 회원 수)
     */
    int run(int adminId, String key, CleanupRequest request);

    /** 최근 정리 기록 */
    List<CleanupLogResponse> getLogs();
}
