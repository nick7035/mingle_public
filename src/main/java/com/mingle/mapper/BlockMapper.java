package com.mingle.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import com.mingle.dto.BlockedUserResponse;

@Mapper
public interface BlockMapper {
    // 유저 차단 등록 (블록 내역 저장, created_at은 DB 현재 시각)
    @Insert("INSERT INTO mingle_blocks (blocker_id, blocked_id, created_at) " +
            "VALUES (#{userId}, #{blockedId}, SYSDATE)")
    int insertBlock(@Param("userId") int userId, @Param("blockedId") int blockedId);
    
    // 이미 차단했는지 확인 (중복 차단 방지)
    @Select("SELECT COUNT(*) FROM mingle_blocks WHERE blocker_id = #{userId} AND blocked_id = #{blockedId}")
    int existsBlock(@Param("userId") int userId, @Param("blockedId") int blockedId);

    // 내가 차단한 회원 목록 (최근에 차단한 순)
    @Select("SELECT b.blocked_id AS userId, p.nickname AS nickname, " +
            "       photo.photo_url AS photoUrl, b.created_at AS blockedAt " +
            "FROM mingle_blocks b " +
            "LEFT JOIN mingle_user_profiles p ON p.user_id = b.blocked_id " +
            "LEFT JOIN mingle_profile_photos photo ON photo.user_id = b.blocked_id AND photo.is_primary = 1 " +
            "WHERE b.blocker_id = #{userId} " +
            "ORDER BY b.created_at DESC")
    List<BlockedUserResponse> selectBlockedUsers(@Param("userId") int userId);

    // 차단 해제 (본인이 건 차단만)
    @Delete("DELETE FROM mingle_blocks WHERE blocker_id = #{userId} AND blocked_id = #{blockedId}")
    int deleteBlock(@Param("userId") int userId, @Param("blockedId") int blockedId);
}
