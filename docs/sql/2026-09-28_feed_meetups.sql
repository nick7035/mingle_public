-- =====================================================================
-- 피드 모임글 (카테고리 MEETUP)
--
-- mingle_feed_meetups        : 모임글 1개당 남 / 여 모집 인원 (글이 지워지면 함께 지워진다)
-- mingle_feed_meetup_members : 참가자 (글쓴이도 글을 쓸 때 자기 성별 자리 1개로 들어간다)
--   gender는 참가 당시 성별 (정원 계산에 쓴다)
--
-- 공용 DB(192.168.0.181)에 한 번만 실행한다.
-- =====================================================================

-- 1. 피드 카테고리에 MEETUP 추가
--    기존 카테고리 CHECK 제약을 이름과 상관없이 찾아 지운 뒤 다시 만든다
DECLARE
    v_condition VARCHAR2(4000);
BEGIN
    FOR c IN (
        SELECT uc.constraint_name, uc.search_condition
        FROM user_constraints uc
        JOIN user_cons_columns ucc
          ON ucc.constraint_name = uc.constraint_name
        WHERE uc.table_name      = 'MINGLE_FEEDS'
          AND uc.constraint_type = 'C'
          AND ucc.column_name    = 'CATEGORY'
    ) LOOP
        v_condition := c.search_condition;

        -- NOT NULL 제약은 남기고 IN (...) 목록 제약만 지운다
        IF UPPER(v_condition) LIKE '%IN%(%' THEN
            EXECUTE IMMEDIATE 'ALTER TABLE mingle_feeds DROP CONSTRAINT ' || c.constraint_name;
        END IF;
    END LOOP;
END;
/

ALTER TABLE mingle_feeds ADD CONSTRAINT ck_feeds_category
    CHECK (category IN ('NORMAL', 'PLACE', 'REVIEW', 'MEETUP'));


-- 2. 모집 인원
CREATE TABLE mingle_feed_meetups (
    feed_id          NUMBER(19)  NOT NULL,
    male_capacity    NUMBER(2)   DEFAULT 0 NOT NULL,
    female_capacity  NUMBER(2)   DEFAULT 0 NOT NULL,
    CONSTRAINT pk_feed_meetups PRIMARY KEY (feed_id),
    CONSTRAINT fk_feed_meetups_feed FOREIGN KEY (feed_id) REFERENCES mingle_feeds (id) ON DELETE CASCADE,
    CONSTRAINT ck_feed_meetups_capacity CHECK (
        male_capacity BETWEEN 0 AND 5
        AND female_capacity BETWEEN 0 AND 5
        AND male_capacity + female_capacity >= 2
    )
);


-- 3. 참가자
CREATE TABLE mingle_feed_meetup_members (
    feed_id    NUMBER(19)    NOT NULL,
    user_id    NUMBER(19)    NOT NULL,
    gender     VARCHAR2(10)  NOT NULL,
    joined_at  DATE          DEFAULT SYSDATE NOT NULL,
    CONSTRAINT pk_feed_meetup_members PRIMARY KEY (feed_id, user_id),
    CONSTRAINT fk_meetup_members_meetup FOREIGN KEY (feed_id) REFERENCES mingle_feed_meetups (feed_id) ON DELETE CASCADE,
    CONSTRAINT fk_meetup_members_user FOREIGN KEY (user_id) REFERENCES mingle_users (id) ON DELETE CASCADE,
    CONSTRAINT ck_meetup_members_gender CHECK (gender IN ('MALE', 'FEMALE'))
);
