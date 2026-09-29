package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.AdminStatsResponse;
import com.mingle.dto.DailyCount;
import com.mingle.dto.TierCount;
import com.mingle.mapper.AdminStatsMapper;

@Service
public class AdminStatsServiceImpl implements AdminStatsService {

    @Autowired
    private AdminStatsMapper statsMapper;

    @Autowired
    private PresenceService presenceService;

    @Override
    @Transactional(readOnly = true)
    public AdminStatsResponse getStats(int days) {

        if (!DAY_OPTIONS.contains(days)) {
            throw new IllegalArgumentException("기간은 " + DAY_OPTIONS + "일 중에서 골라 주세요.");
        }

        AdminStatsResponse stats = new AdminStatsResponse();
        stats.setDays(days);

        // 오늘 / 어제는 차트의 마지막 두 날 (DAY_OPTIONS는 모두 2일 이상)
        List<DailyCount> signups = statsMapper.selectDailySignups(days);
        List<DailyCount> matches = statsMapper.selectDailyMatches(days);

        stats.setSignups(signups);
        stats.setMatches(matches);
        stats.setTodaySignups(fromEnd(signups, 0));
        stats.setYesterdaySignups(fromEnd(signups, 1));
        stats.setTodayMatches(fromEnd(matches, 0));
        stats.setYesterdayMatches(fromEnd(matches, 1));

        List<TierCount> tiers = statsMapper.selectTierCounts();
        stats.setTiers(tiers);
        stats.setActiveUserCount(tiers.stream().mapToInt(TierCount::getCount).sum());

        List<TierCount> payments = statsMapper.selectMonthPayments();
        stats.setMonthPayments(payments);
        stats.setMonthPaymentCount(payments.stream().mapToInt(TierCount::getCount).sum());
        stats.setMonthRevenue(payments.stream().mapToLong(TierCount::getAmount).sum());

        stats.setOnlineCount(presenceService.getOnlineCount());
        stats.setPendingReports(statsMapper.countPendingReports());
        stats.setPendingTickets(statsMapper.countPendingTickets());

        return stats;
    }

    /** 뒤에서 n번째 날의 건수 (0 = 오늘) */
    private int fromEnd(List<DailyCount> counts, int n) {

        int index = counts.size() - 1 - n;

        return (index < 0) ? 0 : counts.get(index).getCount();
    }
}
