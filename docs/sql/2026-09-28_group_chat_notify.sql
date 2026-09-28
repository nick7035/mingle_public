-- =====================================================================
-- 모임 단체 채팅방 개설 알림 + 사이드바 "새 채팅방" 표시
--
-- mingle_notifications       : noti_type에 GROUP_CHAT 추가 (target_id = 채팅방 id, content = 방 이름)
-- mingle_group_chat_members  : opened (0 = 아직 한 번도 안 연 방 → 사이드바에서 하이라이트, 열면 1)
--
-- 2026-09-28_group_chats.sql 다음에, 공용 DB(192.168.0.181)에 한 번만 실행한다.
-- =====================================================================

-- 1. 알림 종류에 GROUP_CHAT 추가
ALTER TABLE mingle_notifications DROP CONSTRAINT ck_notifications_type;

ALTER TABLE mingle_notifications ADD CONSTRAINT ck_notifications_type
    CHECK (noti_type IN ('SYSTEM', 'LIKE', 'FEED', 'FEED_LIKE', 'MATCH', 'CHAT', 'NOTICE', 'GROUP_CHAT'));


-- 2. 방을 열었는지 (이미 만들어진 방은 연 것으로 친다)
ALTER TABLE mingle_group_chat_members ADD (
    opened NUMBER(1) DEFAULT 0 NOT NULL
);

UPDATE mingle_group_chat_members SET opened = 1;

COMMIT;
