package com.mingle.vo;

import lombok.Data;

/**
 * 공지사항 저장용 (mingle_notices, id는 insertNotice의 selectKey가 채운다)
 */
@Data
public class NoticeVO {

    private int id;
    private int adminId;       // 작성한 관리자
    private String title;
    private String content;
}
