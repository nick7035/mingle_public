package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 로그인 결과 { userId, restored }
 * restored가 true면 휴면 / 탈퇴에서 복구된 것이라 화면은 프로필로 보내 안내한다.
 */
@Data
@AllArgsConstructor
public class LoginResponse {

    private int userId;
    private boolean restored;
}
