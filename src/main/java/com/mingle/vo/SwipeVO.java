package com.mingle.vo;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SwipeVO {

    private int id;
    private int swiperId;
    private int targetId;
    private String action;

    /** 매칭 전 메시지 (플래티넘의 슈퍼 좋아요에만, 없으면 null) */
    private String message;

    private Date createdAt;
}
