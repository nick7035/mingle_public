package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.BlockedUserResponse;
import com.mingle.mapper.BlockMapper;
import com.mingle.mapper.UserMapper;

@Service
public class BlockService {

    @Autowired
    private BlockMapper blockMapper;

    @Autowired
    private UserMapper userMapper;

    @Transactional
    public void blockUser(int userId, int blockedId) {

        if (userId == blockedId) {
            throw new IllegalArgumentException("자기 자신은 차단할 수 없습니다.");
        }
        // 없는 회원이면 FK 오류(500) 대신 안내 문구로
        if (userMapper.selectUserById(blockedId) == null) {
            throw new IllegalArgumentException("없는 회원입니다.");
        }

        // 이미 차단한 상대면 건너뜀 (중복 INSERT로 인한 예외 방지)
        if (blockMapper.existsBlock(userId, blockedId) == 0) {
            blockMapper.insertBlock(userId, blockedId);
        }
    }
    
    @Transactional(readOnly = true)
    public List<BlockedUserResponse> getBlockedUsers(int userId) {
        return blockMapper.selectBlockedUsers(userId);
    }

    @Transactional
    public void unblockUser(int userId, int blockedId) {
        blockMapper.deleteBlock(userId, blockedId);
    }
}
