package com.mingle.mapper;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

import com.mingle.vo.FeedVO;

import lombok.extern.log4j.Log4j;

@Log4j
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration("file:src/main/webapp/WEB-INF/spring/test-context.xml")
public class MapperTests {
	@Autowired
	FeedMapper feedMapper;
	
	@Test
	public void InsertTest() {
		FeedVO vo = new FeedVO();
		vo.setTitle("테스트제목");
		vo.setCategory("NORMAL");
		vo.setUserId(1);
		vo.setContent("11");
		feedMapper.insertFeed(vo);
	}
	
}
