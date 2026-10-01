package com.mingle.dto;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 피드 댓글 (GET /api/feeds/{feedId}/comments)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommentResponse {

    private int id;
    private int feedId;
    private Integer parentId;  // 답글이면 원 댓글(최상위) id, 일반 댓글이면 null
    private int userId;        // 작성자 (화면에서 내 댓글인지 판단)
    private String nickname;
    private String content;    // 삭제된 댓글이면 null
    private boolean deleted;   // 답글이 남아 있어 "삭제된 댓글입니다."로 보여 주는 댓글
    private boolean adminDeleted;
    private Date createdAt;
}
