package com.mingle.mapper;

import java.util.Date;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.mingle.vo.SwipeVO;

@Mapper
public interface SwipeMapper {

    // 두 회원 사이의 스와이프를 한 번에 하나씩 처리하려고 회원 행을 잠근다 (트랜잭션이 끝나면 풀린다)
    Integer lockUser(@Param("userId") int userId);

    // 스와이프 저장 (슈퍼 좋아요면 매칭 전 메시지 포함)
    int insertSwipe(SwipeVO swipe);

    // swiperId가 targetId에게 좋아요(LIKE / SUPER_LIKE)를 보냈는지
    boolean existsLike(
            @Param("swiperId") int swiperId,
            @Param("targetId") int targetId);

    // swiperId가 targetId를 이미 스와이프했는지 (종류 무관)
    boolean existsSwipe(
            @Param("swiperId") int swiperId,
            @Param("targetId") int targetId);

    // 최근 minutes분 동안 보낸 action 수 (좋아요 12시간 / 슈퍼 좋아요 7일 제한 확인용)
    int countSwipesSince(
            @Param("swiperId") int swiperId,
            @Param("action") String action,
            @Param("minutes") int minutes);

    // 최근 minutes분 동안 보낸 action 중 가장 오래된 시각 (없으면 null, 충전 시각 계산용)
    Date selectOldestSwipeSince(
            @Param("swiperId") int swiperId,
            @Param("action") String action,
            @Param("minutes") int minutes);

    // 내가 가장 최근에 한 스와이프 (없으면 null, 되돌리기용)
    SwipeVO selectLatestSwipe(@Param("swiperId") int swiperId);

    // 스와이프 삭제 (되돌리기, 본인 것만)
    int deleteSwipe(
            @Param("id") int id,
            @Param("swiperId") int swiperId);
}
