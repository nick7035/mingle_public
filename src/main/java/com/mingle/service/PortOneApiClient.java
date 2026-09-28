package com.mingle.service;

import java.util.Collections;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import lombok.extern.log4j.Log4j;

/**
 * PortOne V2 결제 (카카오페이 간편결제)
 *
 * 결제창은 화면(subscription.js)이 PortOne 브라우저 SDK로 띄우고,
 * 서버는 결제가 끝난 뒤 PortOne에 결제 건을 직접 조회해서 정말 결제됐는지 확인한다.
 * 화면이 보낸 금액/상태는 믿지 않는다.
 *
 * 키는 resources/portone.properties (PortOne 관리자 콘솔 > 결제 연동)
 */
@Component
@Log4j
public class PortOneApiClient {

    private static final String API_URL = "https://api.portone.io";

    /** 상점 아이디 (화면의 결제창에도 넘긴다) */
    @Value("${portone.storeId:}")
    private String storeId;

    /** 카카오페이 채널 키 (화면의 결제창에 넘긴다) */
    @Value("${portone.channelKey:}")
    private String channelKey;

    /** V2 API Secret (서버에서만 쓴다, 화면에 절대 내보내지 않는다) */
    @Value("${portone.apiSecret:}")
    private String apiSecret;

    private final RestTemplate restTemplate = new RestTemplate();


    public String getStoreId() {
        return storeId;
    }

    public String getChannelKey() {
        return channelKey;
    }


    /**
     * 결제 완료(PAID)된 건인지 확인하고 실제 결제 금액을 돌려준다.
     * 없는 결제 / 다른 상점 결제 / 완료되지 않은 결제면 IllegalArgumentException
     */
    public int getPaidAmount(String paymentId) {

        Map<?, ?> payment = request(HttpMethod.GET, "/payments/" + paymentId, null);

        if (payment == null
                || !paymentId.equals(payment.get("id"))
                || !storeId.equals(payment.get("storeId"))
                || !"PAID".equals(payment.get("status"))) {
            throw new IllegalArgumentException("결제가 완료되지 않았습니다.");
        }

        Map<?, ?> amount = (Map<?, ?>) payment.get("amount");

        return ((Number) amount.get("total")).intValue();
    }


    /**
     * 결제 취소 (PortOne에서는 돈이 나갔는데 구독을 만들 수 없을 때)
     * 취소까지 실패하면 로그만 남긴다 (관리자가 PortOne 콘솔에서 직접 취소)
     */
    public void cancel(String paymentId, String reason) {

        try {
            request(HttpMethod.POST, "/payments/" + paymentId + "/cancel",
                    Collections.singletonMap("reason", reason));

            log.info("결제 취소 - paymentId: " + paymentId + ", 사유: " + reason);

        } catch (RuntimeException e) {
            log.error("결제 취소 실패 (PortOne 콘솔에서 직접 취소 필요) - paymentId: " + paymentId, e);
        }
    }


    private Map<?, ?> request(HttpMethod method, String path, Object body) {

        if (apiSecret.trim().isEmpty() || storeId.trim().isEmpty()) {
            throw new IllegalStateException("결제 설정이 없습니다. (portone.properties)");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "PortOne " + apiSecret.trim());
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            return restTemplate
                    .exchange(API_URL + path, method, new HttpEntity<>(body, headers), Map.class)
                    .getBody();

        } catch (HttpStatusCodeException e) {

            log.error("PortOne 응답 오류 - " + method + " " + path + " : "
                    + e.getStatusCode() + " " + e.getResponseBodyAsString());

            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                log.error("PortOne 인증 실패 - portone.apiSecret이 V2 API Secret인지 확인 (V1 REST API Key는 안 된다)");
            }
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new IllegalArgumentException("결제 내역을 찾을 수 없습니다.");
            }
            throw new IllegalStateException("결제 확인에 실패했습니다. 잠시 후 다시 시도해 주세요.");

        } catch (RestClientException e) {

            log.error("PortOne 통신 실패 - " + method + " " + path, e);
            throw new IllegalStateException("결제 확인에 실패했습니다. 잠시 후 다시 시도해 주세요.");
        }
    }
}
