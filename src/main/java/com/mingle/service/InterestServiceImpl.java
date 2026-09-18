package com.mingle.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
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
    public List<Integer> resolveCustomInterestIds(List<String> names) {

        if (names == null || names.isEmpty()) {
            return new ArrayList<>();
        }

        // 같은 이름을 두 번 입력했으면 한 번만 처리 (대소문자·앞뒤 공백은 같은 이름으로 본다)
        Set<String> distinctNames = new LinkedHashSet<>();

        for (String name : names) {

            String trimmed = (name == null) ? "" : name.trim();

            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.length() > MAX_CUSTOM_NAME_LENGTH) {
                throw new IllegalArgumentException("관심사는 " + MAX_CUSTOM_NAME_LENGTH + "자까지 입력할 수 있습니다.");
            }
            distinctNames.add(trimmed);
        }

        List<Integer> ids = new ArrayList<>();

        for (String name : distinctNames) {
            ids.add(findOrCreate(name));
        }

        return ids;
    }

    /** 이미 있는 이름이면 그 ID를, 없으면 새로 등록하고 그 ID를 돌려준다 */
    private int findOrCreate(String name) {

        InterestVO existing = userMapper.selectInterestByName(name);

        if (existing != null) {
            return existing.getId();
        }

        InterestVO interest = new InterestVO();
        interest.setName(name);

        userMapper.insertInterest(interest);   // selectKey로 interest.id가 채워짐

        return interest.getId();
    }
}
