package com.mingle.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.mingle.mapper.BlockMapper;

@Service
public class BlockService {

    @Autowired
    private BlockMapper blockMapper;

    @Transactional
    public void blockUser(int userId, int blockedId) {
        // 일단 요구사항대로 mingle_blocks 테이블에 넣는 로직만 정직하게 수행합니다.
        blockMapper.insertBlock(userId, blockedId);
    }
}
