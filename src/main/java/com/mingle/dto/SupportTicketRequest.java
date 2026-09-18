package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 고객 문의 작성 (POST /api/support/tickets)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupportTicketRequest {

    private String category;   // type.SupportCategory
    private String title;
    private String content;
}
