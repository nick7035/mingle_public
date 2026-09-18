package com.mingle.service;

import java.io.Serializable;
import java.security.SecureRandom;

import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.log4j.Log4j;

/**
 * 휴대폰 본인인증 (회원가입 / 카카오 가입 공통, service.OctomoApiClient 사용)
 *
 * 1. start()   : 인증문구를 만들어 세션에 담아 두고, 화면에는 문구 + 보낼 번호를 돌려준다
 * 2. (사용자가 자기 휴대폰으로 그 문자를 옥토모 대표번호로 직접 보낸다)
 * 3. confirm() : 옥토모 API로 수신 여부를 조회해서 맞으면 세션에 "이 번호는 인증됨"을 남긴다
 * 4. requireVerified() : 가입 직전에 컨트롤러가 불러서 확인 (restcontroller.AuthRestController)
 */
@Service
@Log4j
public class PhoneVerificationService {

    private static final String SESSION_PENDING = "phoneVerifyPending";
    private static final String SESSION_VERIFIED_PHONE = "phoneVerifiedNumber";

    /** 인증문구가 유효한 시간 (옥토모 message/exists의 withinMinutes와 같은 창을 쓴다) */
    private static final int EXPIRES_MINUTES = 5;
    private static final int EXPIRES_SECONDS = EXPIRES_MINUTES * 60;

    @Autowired
    private OctomoApiClient octomoApiClient;

    private final SecureRandom random = new SecureRandom();


    /** 인증 시작 (기존에 대기 중이던 인증문구가 있으면 새로 만든 것으로 덮어쓴다) */
    public PendingVerification start(String phone, HttpSession session) {

        String normalized = normalize(phone);
        String code = "MINGLE" + String.format("%06d", random.nextInt(1_000_000));

        session.setAttribute(SESSION_PENDING, new Pending(normalized, code, System.currentTimeMillis() + EXPIRES_SECONDS * 1000L));
        session.removeAttribute(SESSION_VERIFIED_PHONE);

        log.info("휴대폰 인증 시작 - phone: " + mask(normalized));

        return new PendingVerification(code, OctomoApiClient.RECEIVE_NUMBER, EXPIRES_SECONDS);
    }

    /** 인증 확인 (옥토모에 실제 수신 여부를 물어본다) */
    public void confirm(String phone, HttpSession session) {

        String normalized = normalize(phone);
        Object attribute = session.getAttribute(SESSION_PENDING);

        if (!(attribute instanceof Pending)) {
            throw new IllegalArgumentException("휴대폰 인증을 먼저 시작해 주세요.");
        }

        Pending pending = (Pending) attribute;

        if (!pending.getPhone().equals(normalized)) {
            throw new IllegalArgumentException("인증을 시작한 번호와 다릅니다.");
        }
        if (System.currentTimeMillis() > pending.getExpiresAt()) {
            session.removeAttribute(SESSION_PENDING);
            throw new IllegalArgumentException("인증 시간이 지났습니다. 다시 시작해 주세요.");
        }
        if (!octomoApiClient.hasReceived(normalized, pending.getCode(), EXPIRES_MINUTES)) {
            throw new IllegalArgumentException("아직 문자를 받지 못했습니다. 문자를 보낸 뒤 다시 확인해 주세요.");
        }

        session.setAttribute(SESSION_VERIFIED_PHONE, normalized);
        session.removeAttribute(SESSION_PENDING);

        log.info("휴대폰 인증 완료 - phone: " + mask(normalized));
    }

    /**
     * 가입 직전 확인 (restcontroller.AuthRestController가 authService.signup 전에 부른다)
     * 세션에서 지우지는 않는다 — 비밀번호 불일치 등 다른 이유로 가입이 실패하면
     * 인증은 그대로 유지되어야 다시 인증하지 않아도 된다 (consumeVerified가 실제로 지운다)
     */
    public void requireVerified(String phone, HttpSession session) {

        Object verified = session.getAttribute(SESSION_VERIFIED_PHONE);

        if (verified == null || !verified.equals(normalize(phone))) {
            throw new IllegalArgumentException("휴대폰 본인인증을 완료해 주세요.");
        }
    }

    /**
     * 가입이 실제로 끝난 뒤에만 부른다 (같은 인증으로 여러 번 가입하지 못하게)
     */
    public void consumeVerified(HttpSession session) {

        session.removeAttribute(SESSION_VERIFIED_PHONE);
    }


    private String normalize(String phone) {

        String value = (phone == null) ? "" : phone.replaceAll("[^0-9]", "");

        if (value.isEmpty()) {
            throw new IllegalArgumentException("휴대폰 번호를 입력해 주세요.");
        }
        return value;
    }

    /** 로그에 번호 전체를 남기지 않는다 */
    private String mask(String phone) {
        return (phone.length() <= 4) ? phone : phone.substring(0, phone.length() - 4) + "****";
    }


    @Getter
    @AllArgsConstructor
    public static class PendingVerification {
        private String code;
        private String targetNumber;
        private int expiresInSeconds;
    }

    @Getter
    @AllArgsConstructor
    private static class Pending implements Serializable {
        private String phone;
        private String code;
        private long expiresAt;
    }
}
