package com.mingle.restcontroller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.service.InterestService;
import com.mingle.vo.InterestVO;

/**
 * 관심사 선택지 [{ id, name }]
 * 가입 화면(로그인 전)에서도 쓰므로 security-context.xml에서 열어 둔다.
 */
@RestController
public class InterestRestController {

    @Autowired
    private InterestService interestService;

    @GetMapping("/api/interests")
    public ResponseEntity<List<InterestVO>> getInterests() {

        return ResponseEntity.ok(interestService.getInterests());
    }
}
