package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.AdminStatsResponse;
import com.mingle.service.AdminStatsService;

/**
 * 관리자 대시보드 통계 (/api/admin/** 는 security-context.xml에서 ROLE_ADMIN만)
 *
 * GET /api/admin/stats?days=14   숫자 카드 + 차트 (days: 7 / 14 / 30, 아니면 400 { message })
 */
@RestController
@RequestMapping("/api/admin/stats")
public class AdminStatsRestController {

    @Autowired
    private AdminStatsService statsService;


    @GetMapping
    public ResponseEntity<AdminStatsResponse> getStats(
            @RequestParam(defaultValue = "" + AdminStatsService.DEFAULT_DAYS) int days) {

        return ResponseEntity.ok(statsService.getStats(days));
    }
}
