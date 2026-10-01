package com.mingle.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 관리자 채팅 신고 기록 열람 (GET /api/admin/reports/{reportId}/messages?before=)
 * 오래된 순, hasMore면 맨 앞 메시지 id를 before로 넘겨 이전 메시지를 더 받는다
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReportChatResponse {

    private List<ChatMessageResponse> messages;
    private boolean hasMore;
}
