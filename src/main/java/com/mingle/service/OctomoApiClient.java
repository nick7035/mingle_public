package com.mingle.service;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import lombok.extern.log4j.Log4j;

/**
 * 옥토모(OCTOMO, https://octomo.octoverse.kr) 문자 수신 조회 API — 휴대폰 본인 소유 확인용
 *
 * 옥토모는 우리가 문자를 "보내는" 서비스가 아니라, 사용자가 자기 휴대폰으로 옥토모 대표번호
 * ({@link #RECEIVE_NUMBER})에 인증문구를 직접 보내면 그 수신 내역을 API로 "조회"하는 서비스다
 * (MO, Mobile Originated 방식). 그래서 발송 비용 / 발신 전용 회선 없이도 번호 소유 확인이 된다.
 * "법적 본인확인 용도 불가" (실명 대조가 필요한 용도로는 못 쓴다) 고 안내되어 있다.
 *
 * API 스펙: https://github.com/Octoverse-corp-official/octomo-sample-code
 *   POST https://api.octoverse.kr/octomo/v1/public/message/exists
 *   Header  Authorization: Octomo {apiKey}
 *   Body    { mobileNum, text, withinMinutes }
 *   응답    { exists: boolean }
 */
@Component
@Log4j
public class OctomoApiClient {

    /** 사용자가 인증문구를 그대로 보내야 하는 옥토모 대표번호 (화면 안내용) */
    public static final String RECEIVE_NUMBER = "1666-3538";

    private static final String EXISTS_URL = "https://api.octoverse.kr/octomo/v1/public/message/exists";

    @Value("${octomo.apiKey}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * mobileNum에서 최근 withinMinutes분 이내에 text와 정확히 일치하는 문자가 왔는지 조회
     *
     * @return 수신이 확인되면 true
     */
    public boolean hasReceived(String mobileNum, String text, int withinMinutes) {

        try {
            Map<String, Object> body = new HashMap<>();
            body.put("mobileNum", mobileNum);
            body.put("text", text);
            body.put("withinMinutes", withinMinutes);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set(HttpHeaders.AUTHORIZATION, "Octomo " + apiKey);

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate
                    .postForObject(EXISTS_URL, new HttpEntity<>(body, headers), Map.class);

            return response != null && Boolean.TRUE.equals(response.get("exists"));

        } catch (RestClientException e) {
            log.error("옥토모 문자 수신 조회 실패", e);
            throw new IllegalStateException("문자 수신 확인에 실패했습니다. 잠시 후 다시 시도해 주세요.");
        }
    }
}
