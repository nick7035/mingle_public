package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.BlockedUserResponse;
import com.mingle.mapper.BlockMapper;

@Service
public class BlockService {

    @Autowired
    private BlockMapper blockMapper;

    @Transactional
    public void blockUser(int userId, int blockedId) {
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
