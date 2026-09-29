package com.mingle.dto;

import java.util.Date;

import lombok.Data;

/**
 * 데이터 정리 기록 한 줄 (GET /api/admin/cleanup/logs)
 */
@Data
public class CleanupLogResponse {

    private int id;
    private String taskName;
    private Integer days;          // 기준일이 없는 작업은 null
    private int deletedCount;
    private String adminEmail;     // 관리자 계정이 지워졌으면 null
    private Date createdAt;
}
