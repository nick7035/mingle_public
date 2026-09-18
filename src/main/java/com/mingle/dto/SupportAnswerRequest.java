package com.mingle.dto;

import lombok.Data;

/**
 * 고객 문의 답변 (PUT /api/admin/support/tickets/{ticketId}/answer)
 */
@Data
public class SupportAnswerRequest {

    private String answer;
}
