package com.mingle.restcontroller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.WeeklyFeedRewardResult;
import com.mingle.schedule.WeeklyFeedRewardTask;
import com.mingle.security.LoginUserId;
import com.mingle.service.FeedRewardService;

import lombok.extern.log4j.Log4j;

/**
 * 관리자 - 주간 피드 보상 수동 실행
 * /api/admin/** 는 security-context.xml에서 ROLE_ADMIN만 들어올 수 있다.
 *
 * 이미 받은 회원은 건너뛰므로 여러 번 눌러도 두 번 지급되지 않는다.
 */
@RestController
@RequestMapping("/api/admin/rewards")
@Log4j
public class AdminRewardRestController {

    @Autowired
    private WeeklyFeedRewardTask weeklyFeedRewardTask;

    @Autowired
    private FeedRewardService feedRewardService;


    // POST /api/admin/rewards/weekly-feed               → 지난주 1등 (월요일 스케줄과 같음)
    // POST /api/admin/rewards/weekly-feed?week=current  → 이번 주 지금까지의 1등 (테스트용)
    @PostMapping("/weekly-feed")
    public ResponseEntity<WeeklyFeedRewardResult> runWeeklyFeedReward(
            @RequestParam(defaultValue = "last") String week,
            @LoginUserId int adminId) {

        boolean current = "current".equalsIgnoreCase(week);

        log.info("주간 피드 보상 수동 실행 - adminId: " + adminId + ", week: " + (current ? "current" : "last"));

        return ResponseEntity.ok(weeklyFeedRewardTask.run(
                current ? feedRewardService.getThisWeekStart() : feedRewardService.getLastWeekStart()));
    }
}
