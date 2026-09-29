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

    // 답글이면 답글을 다는 댓글 id (원 댓글만 된다, 답글에는 @닉네임으로 언급한다, 수정할 때는 쓰지 않는다)
    private Integer parentId;
}
