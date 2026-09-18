package com.mingle.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * JWT 발급 / 검증 (HS256, security-context.xml에 빈 등록)
 *
 * 토큰 = Base64Url(헤더) . Base64Url(내용) . Base64Url(HMAC-SHA256 서명)
 * 내용 : sub(회원 ID), iat(발급 시각), exp(만료 시각) — 초 단위
 *
 * 라이브러리(jjwt) 대신 JDK의 HMAC으로 만든다 (프로젝트의 Jackson 2.9와 버전 충돌을 피하려고).
 * 키는 resources/jwt.properties
 */
public class JwtProvider implements InitializingBean {

    private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final String ALGORITHM = "HmacSHA256";
    private static final int MIN_SECRET_BYTES = 32;

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expirationMinutes}")
    private long expirationMinutes;

    private byte[] secretKey;

    /** 키 확인 (Java 11에는 javax.annotation.PostConstruct가 없어 InitializingBean을 쓴다) */
    @Override
    public void afterPropertiesSet() {

        secretKey = Base64.getDecoder().decode(secret);

        if (secretKey.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("jwt.secret은 " + MIN_SECRET_BYTES + "바이트 이상이어야 합니다.");
        }
    }


    /** 토큰 유효 시간 (초, 응답에 알려 준다) */
    public long getExpiresInSeconds() {
        return expirationMinutes * 60;
    }

    /** 회원 ID로 토큰 발급 */
    public String createToken(int userId) {

        long now = System.currentTimeMillis() / 1000;

        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", String.valueOf(userId));
        claims.put("iat", now);
        claims.put("exp", now + getExpiresInSeconds());

        try {
            String content = encode(HEADER.getBytes(StandardCharsets.UTF_8))
                    + "." + encode(objectMapper.writeValueAsBytes(claims));

            return content + "." + encode(sign(content));

        } catch (Exception e) {
            throw new IllegalStateException("토큰을 만들지 못했습니다.", e);
        }
    }

    /**
     * 토큰이 유효하면 회원 ID, 아니면 null
     * (형식이 틀림 / 서명이 다름 / 만료됨 / 알고리즘이 HS256이 아님)
     */
    public Integer getUserId(String token) {

        if (token == null) {
            return null;
        }

        String[] parts = token.split("\\.");

        if (parts.length != 3) {
            return null;
        }

        try {
            // 헤더를 바꿔 다른 알고리즘(none 등)으로 속이지 못하게 우리가 만든 헤더와 같은지 확인한다
            if (!HEADER.equals(new String(DECODER.decode(parts[0]), StandardCharsets.UTF_8))) {
                return null;
            }

            byte[] expected = sign(parts[0] + "." + parts[1]);

            // 시간 차이로 서명을 추측하지 못하게 한 번에 비교한다
            if (!MessageDigest.isEqual(expected, DECODER.decode(parts[2]))) {
                return null;
            }

            Map<?, ?> claims = objectMapper.readValue(DECODER.decode(parts[1]), Map.class);

            long exp = ((Number) claims.get("exp")).longValue();

            if (exp < System.currentTimeMillis() / 1000) {
                return null;
            }

            return Integer.valueOf((String) claims.get("sub"));

        } catch (Exception e) {
            return null;
        }
    }


    private byte[] sign(String content) throws GeneralSecurityException {

        Mac mac = Mac.getInstance(ALGORITHM);
        mac.init(new SecretKeySpec(secretKey, ALGORITHM));

        return mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
    }

    private String encode(byte[] bytes) {
        return ENCODER.encodeToString(bytes);
    }
}
