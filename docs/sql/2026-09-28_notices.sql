-- =====================================================================
-- 공지사항 (관리자 공지 목록 / 제목·내용 구분 / 알림에서 팝업)
--
-- mingle_notices        : 관리자가 보낸 공지 (제목 50자, 내용 1000자)
-- mingle_notifications  : 공지 알림은 noti_type = 'NOTICE', target_id = 공지 id, content = 공지 제목
--
-- 공용 DB(192.168.0.181)에는 2026-09-28에 이미 반영했다. 새 DB에서만 실행한다.
-- =====================================================================

CREATE SEQUENCE seq_mingle_notices START WITH 1 INCREMENT BY 1 NOCACHE;

CREATE TABLE mingle_notices (
    id          NUMBER(19)          NOT NULL,
    admin_id    NUMBER(19)          NOT NULL,
    title       VARCHAR2(50 CHAR)   NOT NULL,
    content     VARCHAR2(1000 CHAR) NOT NULL,
    sent_count  NUMBER(10)          DEFAULT 0 NOT NULL,
    created_at  DATE                DEFAULT SYSDATE NOT NULL,
    CONSTRAINT pk_notices PRIMARY KEY (id),
    CONSTRAINT fk_notices_admin FOREIGN KEY (admin_id) REFERENCES mingle_users (id)
);

-- 알림 종류에 NOTICE 추가
ALTER TABLE mingle_notifications DROP CONSTRAINT ck_notifications_type;

ALTER TABLE mingle_notifications ADD CONSTRAINT ck_notifications_type
    CHECK (noti_type IN ('SYSTEM', 'LIKE', 'FEED', 'FEED_LIKE', 'MATCH', 'CHAT', 'NOTICE'));
