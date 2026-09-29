package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 날짜(또는 달)별 결제 금액 / 건수 (관리자 결제 내역 차트, date = yyyy-MM-dd 또는 yyyy-MM) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DailyAmount {

    private String date;
    private long amount;
    private int count;
}
