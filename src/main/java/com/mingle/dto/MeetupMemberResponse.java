package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 모임 참가자 한 명 (MeetupResponse.members, 참가한 순서)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetupMemberResponse {

    private int feedId;
    private int userId;
    private String nickname;
    private String gender;     // MALE / FEMALE (참가 당시)
    private String photoUrl;   // 대표 사진 (없으면 null)
}
