package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 피드 작성 요청 (POST /api/feeds)
 *
 * 사진은 먼저 /api/uploads/temp로 올려 두고 임시 파일명만 보낸다.
 * 작성이 끝나면 feed 폴더로 옮겨진다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FeedCreateRequest {

    private String title;
    private String category;      // NORMAL / PLACE / REVIEW / MEETUP
    private String content;
    private String tempFileName;  // 사진을 올리지 않았으면 null

    // 모임글(MEETUP)의 모집 인원 (글쓴이 포함, 다른 카테고리면 무시)
    private Integer maleCapacity;
    private Integer femaleCapacity;
}
