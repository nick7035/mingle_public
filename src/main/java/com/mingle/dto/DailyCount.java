package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 하루 건수 (관리자 대시보드 차트, date = yyyy-MM-dd) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DailyCount {

    private String date;
    private int count;
}
