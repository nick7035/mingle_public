package com.mingle.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BlockMapper {
    // 유저 차단 등록 (블록 내역 저장, created_at은 DB 현재 시각)
    @Insert("INSERT INTO mingle_blocks (blocker_id, blocked_id, created_at) " +
            "VALUES (#{userId}, #{blockedId}, SYSDATE)")
    int insertBlock(@Param("userId") int userId, @Param("blockedId") int blockedId);
}
