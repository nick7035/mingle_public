package com.mingle.dto;

import java.util.Date;

import com.mingle.type.SupportCategory;

import lombok.Data;

/**
 * 고객 문의 한 건 (내 문의 목록 / 관리자 목록)
 */
@Data
public class SupportTicketResponse {

    private int id;
    private int userId;
    private String nickname;    // 관리자 목록에서 누가 쓴 문의인지
    private String email;

    private String category;
    private String title;
    private String content;

    private String status;      // PENDING / RESOLVED
    private String answer;
    private Date answeredAt;
    private Date createdAt;

    /** 분류 이름 (화면 표시용) */
    public String getCategoryName() {

        SupportCategory category = SupportCategory.of(this.category);

        return (category == null) ? this.category : category.getDisplayName();
    }

    public boolean isResolved() {
        return "RESOLVED".equals(status);
    }
}
