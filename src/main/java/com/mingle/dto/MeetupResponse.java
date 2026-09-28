package com.mingle.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 모임글의 모집 현황 (FeedResponse.meetup, 모임글이 아니면 null)
 *
 * 글쓴이도 자기 성별 자리 1개에 들어 있다.
 * members / joined는 FeedServiceImpl이 참가자 목록을 붙이면서 채운다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetupResponse {

    private int feedId;
    private int maleCapacity;
    private int femaleCapacity;
    private List<MeetupMemberResponse> members = new ArrayList<>();
    private boolean joined;          // 조회한 회원이 참가했는지
    private Integer chatRoomId;      // 글쓴이가 연 단체 채팅방 (열기 전이면 null, 연 뒤에는 참가 / 취소 불가)

    public int getMaleCount() {
        return countOf("MALE");
    }

    public int getFemaleCount() {
        return countOf("FEMALE");
    }

    /** 남 / 여 자리가 모두 찼는지 (단체 채팅방은 이때만 열 수 있다) */
    public boolean isFull() {
        return getMaleCount() >= maleCapacity && getFemaleCount() >= femaleCapacity;
    }

    private int countOf(String gender) {
        return (int) members.stream().filter(member -> gender.equals(member.getGender())).count();
    }
}
