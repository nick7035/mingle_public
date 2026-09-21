package com.mingle.service;

public interface BadWordFilterService {
    // 텍스트를 필터링하는 메서드 정의
    String filterText(String inputText);

    // 캐시를 새로고침하는 메서드 정의
    void reloadFilter();

    // 문장 속에 비속어가 단 1개라도 숨어있으면 true를 뱉는 탐지 센서
    boolean hasBadWord(String inputText);
}
