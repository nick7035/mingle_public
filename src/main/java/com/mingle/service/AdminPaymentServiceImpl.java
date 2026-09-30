package com.mingle.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.AdminPaymentsResponse;
import com.mingle.dto.DailyAmount;
import com.mingle.dto.PageResponse;
import com.mingle.mapper.AdminPaymentMapper;

@Service
public class AdminPaymentServiceImpl implements AdminPaymentService {

    @Autowired
    private AdminPaymentMapper paymentMapper;

    @Override
    @Transactional(readOnly = true)
    public AdminPaymentsResponse getPayments(String period, String keyword, int page) {

        String validPeriod = (period == null || period.isEmpty()) ? THIS_MONTH : period;

        if (!PERIODS.contains(validPeriod)) {
            throw new IllegalArgumentException("기간을 다시 골라 주세요.");
        }

        String search = (keyword == null || keyword.trim().isEmpty()) ? null : keyword.trim();

        LocalDate today = LocalDate.now();
        LocalDate from;
        LocalDate to;

        switch (validPeriod) {
        case LAST_MONTH:
            from = today.withDayOfMonth(1).minusMonths(1);
            to = today.withDayOfMonth(1);
            break;
        case LAST_30_DAYS:
            from = today.minusDays(29);
            to = today.plusDays(1);
            break;
        case ALL:
            from = null;
            to = today.plusDays(1);
            break;
        default:
            from = today.withDayOfMonth(1);
            to = today.plusDays(1);
        }

        Date fromDate = toDate(from);
        Date toDate = toDate(to);
        boolean monthly = from == null;

        AdminPaymentsResponse response = new AdminPaymentsResponse();
        response.setPeriod(validPeriod);
        response.setFrom(fromDate);
        response.setTo(toDate);

        Map<String, Object> summary = paymentMapper.selectSummary(fromDate, toDate, search);

        response.setRevenue(number(summary, "revenue"));
        response.setPaymentCount((int) number(summary, "payment_count"));
        response.setRewardCount((int) number(summary, "reward_count"));
        response.setPayerCount((int) number(summary, "payer_count"));
        response.setRepeatPayerCount(paymentMapper.countRepeatPayers(fromDate, toDate, search));
        response.setAverageAmount(response.getPaymentCount() == 0 ? 0
                : Math.round((double) response.getRevenue() / response.getPaymentCount()));

        // 바로 앞 같은 기간 (이번 달 → 지난달, 지난달 → 전전달, 최근 30일 → 그 앞 30일)
        if (from != null) {
            LocalDate previousFrom = LAST_30_DAYS.equals(validPeriod) ? from.minusDays(30) : from.minusMonths(1);
            LocalDate previousTo = THIS_MONTH.equals(validPeriod)
                    ? previousFrom.plusDays(today.getDayOfMonth())   // 지난달 같은 날까지 (공정하게 비교)
                    : from;

            Map<String, Object> previous = paymentMapper.selectSummary(toDate(previousFrom), toDate(previousTo), search);
            response.setPreviousRevenue(number(previous, "revenue"));
        }

        response.setMonthly(monthly);
        response.setChart(fillChart(paymentMapper.selectChart(fromDate, toDate, search, monthly), from, to, monthly));
        response.setTiers(paymentMapper.selectTiers(fromDate, toDate, search));

        int offset = PageResponse.toOffset(page, PAGE_SIZE);

        response.setPayments(PageResponse.of(
                paymentMapper.selectPayments(fromDate, toDate, search, offset, PAGE_SIZE),
                Math.max(page, 1),
                PAGE_SIZE,
                paymentMapper.countPayments(fromDate, toDate, search)));

        return response;
    }

    /** 결제가 없던 날(달)도 0으로 채운다 (전체 기간이면 첫 결제 달부터) */
    private List<DailyAmount> fillChart(List<DailyAmount> rows, LocalDate from, LocalDate to, boolean monthly) {

        Map<String, DailyAmount> byDate = rows.stream()
                .collect(Collectors.toMap(DailyAmount::getDate, Function.identity()));

        List<DailyAmount> filled = new ArrayList<>();

        if (monthly) {

            if (rows.isEmpty()) {
                return filled;
            }

            YearMonth month = YearMonth.parse(rows.get(0).getDate());
            YearMonth last = YearMonth.from(to.minusDays(1));

            for (; !month.isAfter(last); month = month.plusMonths(1)) {
                filled.add(byDate.getOrDefault(month.toString(), new DailyAmount(month.toString(), 0, 0)));
            }
            return filled;
        }

        for (LocalDate day = from; day.isBefore(to); day = day.plusDays(1)) {
            filled.add(byDate.getOrDefault(day.toString(), new DailyAmount(day.toString(), 0, 0)));
        }
        return filled;
    }

    /** 오라클이 돌려준 map은 키가 대문자, 값은 BigDecimal */
    private long number(Map<String, Object> row, String key) {

        if (row == null) {
            return 0;
        }

        Object value = row.containsKey(key.toUpperCase()) ? row.get(key.toUpperCase()) : row.get(key);

        return (value instanceof Number) ? ((Number) value).longValue() : 0;
    }

    private Date toDate(LocalDate day) {
        return (day == null) ? null : Date.from(day.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
