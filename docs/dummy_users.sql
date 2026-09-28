-- =========================================================
-- 테스트용 더미 회원 20명 (Oracle)
--
-- 로그인 : dummy1@mingle.test ~ dummy20@mingle.test
-- 비밀번호: test1234!   (아래 해시는 이 비밀번호의 BCrypt)
-- 닉네임 : 더미유저1 ~ 더미유저20
--
-- 사진 : DB에는 주소만 저장한다. 아무 jpg 3장을 아래 이름으로 복사해 두면 된다.
--        C:\upload\profile\dummy1.jpg, dummy2.jpg, dummy3.jpg
--        (화면에서는 /uploads/profile/dummy1.jpg 로 보인다)
--
-- 개수를 바꾸려면 FOR i IN 1..20 의 20을 고치면 된다.
-- =========================================================

DECLARE
    v_user_id  NUMBER;
    v_hash     VARCHAR2(100) := '$2a$10$DrfZraup3rxtH.8.6cC5iOtpvAIJSLowwUDMGjL1lyaoBXmd2C81.';
    TYPE t_regions IS VARRAY(5) OF VARCHAR2(30);
    v_regions  t_regions := t_regions('서울 강남구', '서울 마포구', '경기 수원시', '부산 해운대구', '인천 연수구');
BEGIN
    FOR i IN 1..20 LOOP

        v_user_id := seq_mingle_users.NEXTVAL;

        INSERT INTO mingle_users (id, kakao_id, email, password_hash, phone, status)
        VALUES (v_user_id, NULL, 'dummy' || i || '@mingle.test', v_hash,
                '010-9000-' || LPAD(i, 4, '0'), 'ACTIVE');

        INSERT INTO mingle_auth (user_id, role)
        VALUES (v_user_id, 'USER');

        INSERT INTO mingle_user_profiles (user_id, nickname, birth_date, gender, region)
        VALUES (v_user_id,
                '더미유저' || i,
                TO_DATE('1995-01-01', 'YYYY-MM-DD') + (i * 97),
                CASE WHEN MOD(i, 2) = 0 THEN 'FEMALE' ELSE 'MALE' END,
                v_regions(MOD(i, 5) + 1));

        INSERT INTO mingle_profile_photos (id, user_id, photo_url, is_primary, display_order)
        VALUES (seq_mingle_profile_photos.NEXTVAL, v_user_id,
                '/uploads/profile/dummy' || (MOD(i, 3) + 1) || '.jpg', 1, 0);

    END LOOP;

    COMMIT;
END;
/


-- =========================================================
-- 확인
-- =========================================================
SELECT u.id, u.email, p.nickname, p.gender, ph.photo_url
FROM mingle_users u
JOIN mingle_user_profiles p  ON p.user_id = u.id
JOIN mingle_profile_photos ph ON ph.user_id = u.id
WHERE u.email LIKE 'dummy%@mingle.test'
ORDER BY u.id;


-- =========================================================
-- 지우기 (더미 회원만. 자식 테이블부터)
-- 스와이프/매칭/채팅 등을 이미 만들었다면 그쪽 행이 먼저 지워져야 할 수 있다.
-- =========================================================
-- DELETE FROM mingle_profile_photos WHERE user_id IN (SELECT id FROM mingle_users WHERE email LIKE 'dummy%@mingle.test');
-- DELETE FROM mingle_user_profiles  WHERE user_id IN (SELECT id FROM mingle_users WHERE email LIKE 'dummy%@mingle.test');
-- DELETE FROM mingle_auth           WHERE user_id IN (SELECT id FROM mingle_users WHERE email LIKE 'dummy%@mingle.test');
-- DELETE FROM mingle_users          WHERE email LIKE 'dummy%@mingle.test';
-- COMMIT;
