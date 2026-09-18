package com.mingle.util;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 사용자에게 보여 줄 날짜 문구 (예외 메시지 / 알림 문구)
 * SimpleDateFormat은 스레드에 안전하지 않아서 부를 때마다 새로 만든다.
 */
public final class DateTexts {

    private DateTexts() {
    }

    /** 14:30 */
    public static String time(Date date) {
        return new SimpleDateFormat("HH:mm").format(date);
    }

    /** 5월 3일 14:30 */
    public static String dateTime(Date date) {
        return new SimpleDateFormat("M월 d일 HH:mm").format(date);
    }
}
