package com.mingle.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.mingle.dto.KakaoProfile;

import lombok.extern.log4j.Log4j;

/**
 * 카카오 로그인 (REST API, 인가 코드 방식)
 *
 * 1. authorizeUrl()로 카카오 로그인 화면에 보낸다
 * 2. 카카오가 redirectUri로 code를 붙여 돌려보낸다
 * 3. requestProfile(code)가 code → 액세스 토큰 → 사용자 정보 순서로 받아 온다
 *
 * 토큰을 서버가 카카오에서 직접 받으므로 화면이 보낸 토큰을 믿을 필요가 없다.
 * 키는 resources/kakao.properties (카카오 개발자 콘솔 > 내 애플리케이션 > 앱 키)
 */
@Component
@Log4j
public class KakaoApiClient {

    private static final String AUTHORIZE_URL = "https://kauth.kakao.com/oauth/authorize";
    private static final String TOKEN_URL = "https://kauth.kakao.com/oauth/token";
    private static final String USER_URL = "https://kapi.kakao.com/v2/user/me";

    @Value("${kakao.restApiKey}")
    private String restApiKey;

    /** 카카오 개발자 콘솔에서 Client Secret을 켰을 때만 (안 켰으면 비워 둔다) */
    @Value("${kakao.clientSecret:}")
    private String clientSecret;

    /**
     * 돌아올 주소를 고정하고 싶을 때만 적는다 (배포 서버 등).
     * 비워 두면 지금 접속한 주소 기준으로 KakaoLoginController가 만든다
     * (예: http://localhost:8082/controller/login/kakao/callback).
     * 어느 쪽이든 카카오 개발자 콘솔 > 카카오 로그인 > Redirect URI에 등록돼 있어야 한다.
     */
    @Value("${kakao.redirectUri:}")
    private String fixedRedirectUri;

    private final RestTemplate restTemplate = new RestTemplate();


    /** 설정에 고정 주소가 있으면 그것, 없으면 요청 기준으로 만든 주소 */
    public String resolveRedirectUri(String requestRedirectUri) {

        return fixedRedirectUri.trim().isEmpty() ? requestRedirectUri : fixedRedirectUri.trim();
    }


    /**
     * 카카오 로그인 화면 주소 (state는 돌아왔을 때 같은 요청인지 확인하는 값)
     * redirectUri는 토큰을 받을 때도 똑같이 보내야 한다 (requestProfile)
     */
    public String authorizeUrl(String state, String redirectUri) {

        return AUTHORIZE_URL
                + "?response_type=code"
                + "&client_id=" + encode(restApiKey)
                + "&redirect_uri=" + encode(redirectUri)
                + "&state=" + encode(state);
    }

    /**
     * 인가 코드로 카카오 사용자 정보 조회
     * 실패하면 IllegalStateException (화면에는 다시 시도하라고 안내)
     */
    @SuppressWarnings("unchecked")
    public KakaoProfile requestProfile(String code, String redirectUri) {

        try {
            String accessToken = requestAccessToken(code, redirectUri);

            HttpHeaders headers = new HttpHeaders();
            // Spring 5.0에는 setBearerAuth가 없어 직접 넣는다
            headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);

            Map<String, Object> user = restTemplate
                    .exchange(USER_URL, HttpMethod.GET, new HttpEntity<>(headers), Map.class)
                    .getBody();

            if (user == null || user.get("id") == null) {
                throw new IllegalStateException("카카오 사용자 정보를 받지 못했습니다.");
            }

            Map<String, Object> account = (Map<String, Object>) user.get("kakao_account");
            String email = (account == null) ? null : (String) account.get("email");

            return new KakaoProfile(String.valueOf(user.get("id")), email);

        } catch (HttpStatusCodeException e) {
            // 카카오가 보낸 본문에 원인 코드(KOE010 등)가 있어 함께 남긴다
            log.error("카카오 로그인 실패 - " + e.getStatusCode() + " " + e.getResponseBodyAsString());
            throw new IllegalStateException("카카오 로그인에 실패했습니다. 잠시 후 다시 시도해 주세요.");

        } catch (RestClientException e) {
            log.error("카카오 로그인 실패", e);
            throw new IllegalStateException("카카오 로그인에 실패했습니다. 잠시 후 다시 시도해 주세요.");
        }
    }

    @SuppressWarnings("unchecked")
    private String requestAccessToken(String code, String redirectUri) {

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", restApiKey);
        form.add("redirect_uri", redirectUri);
        form.add("code", code);

        if (!clientSecret.isEmpty()) {
            form.add("client_secret", clientSecret);
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        Map<String, Object> token = restTemplate.postForObject(TOKEN_URL, new HttpEntity<>(form, headers), Map.class);

        if (token == null || token.get("access_token") == null) {
            throw new IllegalStateException("카카오 액세스 토큰을 받지 못했습니다.");
        }

        return (String) token.get("access_token");
    }

    private String encode(String value) {

        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());

        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
