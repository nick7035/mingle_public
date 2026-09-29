package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 댓글 작성 / 수정 요청
 * POST /api/feeds/{feedId}/comments, PUT /api/feeds/comments/{commentId}
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommentRequest {

    private String content;

    // 답글이면 답글을 다는 댓글 id (답글에 단 답글이어도 된다, 수정할 때는 쓰지 않는다)
    private Integer parentId;
}
