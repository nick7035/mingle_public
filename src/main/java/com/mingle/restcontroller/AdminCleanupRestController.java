package com.mingle.restcontroller;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.CleanupLogResponse;
import com.mingle.dto.CleanupRequest;
import com.mingle.dto.CleanupTableResponse;
import com.mingle.dto.CleanupTaskResponse;
import com.mingle.security.LoginUserId;
import com.mingle.service.AdminCleanupService;

/**
 * 관리자 데이터 정리 (/api/admin/** 는 security-context.xml에서 ROLE_ADMIN만)
 *
 * GET  /api/admin/cleanup/tables              주요 테이블 행 수
 * GET  /api/admin/cleanup/tasks               정리 작업 목록 (기본 기준일의 지울 행 수)
 * GET  /api/admin/cleanup/tasks/{key}?days=   미리보기 (지울 행 수 + 앞 20행)
 * POST /api/admin/cleanup/tasks/{key}         { days, confirm: "삭제" } → { deleted }
 * GET  /api/admin/cleanup/logs                최근 정리 기록
 *
 * 없는 작업 / 고를 수 없는 기준일 / 확인 문구 틀림 → 400 { message }
 */
@RestController
@RequestMapping("/api/admin/cleanup")
public class AdminCleanupRestController {

    @Autowired
    private AdminCleanupService cleanupService;


    @GetMapping("/tables")
    public ResponseEntity<List<CleanupTableResponse>> getTables() {

        return ResponseEntity.ok(cleanupService.getTables());
    }

    @GetMapping("/tasks")
    public ResponseEntity<List<CleanupTaskResponse>> getTasks() {

        return ResponseEntity.ok(cleanupService.getTasks());
    }

    @GetMapping("/tasks/{key}")
    public ResponseEntity<CleanupTaskResponse> preview(
            @PathVariable String key,
            @RequestParam(required = false) Integer days) {

        return ResponseEntity.ok(cleanupService.preview(key, days));
    }

    @PostMapping("/tasks/{key}")
    public ResponseEntity<Map<String, Integer>> run(
            @PathVariable String key,
            @RequestBody CleanupRequest request,
            @LoginUserId int adminId) {

        int deleted = cleanupService.run(adminId, key, request);

        return ResponseEntity.ok(Collections.singletonMap("deleted", deleted));
    }

    @GetMapping("/logs")
    public ResponseEntity<List<CleanupLogResponse>> getLogs() {

        return ResponseEntity.ok(cleanupService.getLogs());
    }
}
