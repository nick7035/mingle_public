package com.mingle.service;

import com.mingle.dto.UserResponse;
import com.mingle.mapper.UserMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

	@Autowired
    private UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getRecommendedUsers(int userId) {
        return userMapper.selectRecommendedUsers(userId);
    }

	@Override
	@Transactional(readOnly = true)
	public UserResponse getUser(int userId) {
		return userMapper.selectUser(userId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<UserResponse> getReceivedLikes(int userId) {
	    return userMapper.selectReceivedLikes(userId);
	}
}
