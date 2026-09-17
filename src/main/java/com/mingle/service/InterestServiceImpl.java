package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.mapper.UserMapper;
import com.mingle.vo.InterestVO;

@Service
public class InterestServiceImpl implements InterestService {

    @Autowired
    private UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public List<InterestVO> getInterests() {
        return userMapper.selectInterests();
    }

    @Override
    @Transactional
    public int findOrCreateInterest(String name) {

        String trimmed = (name == null) ? "" : name.trim();

        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("관심사를 입력해 주세요.");
        }
        if (trimmed.length() > MAX_INTEREST_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "관심사는 " + MAX_INTEREST_NAME_LENGTH + "자까지 입력할 수 있습니다.");
        }

        Integer existingId = userMapper.selectInterestIdByName(trimmed);
        if (existingId != null) {
            return existingId;
        }

        InterestVO interest = new InterestVO();
        interest.setName(trimmed);

        try {
            userMapper.insertInterest(interest);
            return interest.getId();

        } catch (DataIntegrityViolationException e) {
            // 동시에 같은 이름으로 만들어진 경우 (uk_interests_name) - 방금 생긴 걸 다시 찾는다
            Integer id = userMapper.selectInterestIdByName(trimmed);
            if (id != null) {
                return id;
            }
            throw e;
        }
    }
}
