package com.mingle.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 피드 댓글 (mingle_feed_comments) 저장용
 * insertComment의 selectKey가 id를 채운다
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommentVO {

    private int id;
    private int feedId;
    private int userId;
    private String content;
}
