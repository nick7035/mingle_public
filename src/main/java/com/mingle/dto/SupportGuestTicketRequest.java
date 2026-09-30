package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 로그인 전 고객 문의 작성 (POST /api/support/guest/tickets)
 * 제목은 받지 않고 분류로 만든다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupportGuestTicketRequest {

    private String category;   // type.SupportCategory
    private String email;      // 연락받을 이메일 (가입한 이메일이면 그 회원으로 연결)
    private String content;
}
