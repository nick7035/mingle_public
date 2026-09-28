-- =====================================================================
-- 모임 단체 채팅방 안내 메시지 ("OO님이 나갔어요.")
--
-- mingle_group_chat_messages.message_type : TEXT (일반) / SYSTEM (안내, sender_id = 나간 사람)
-- 채팅방 폭파는 행을 지우기만 하므로 DB 변경이 없다 (멤버 / 메시지는 ON DELETE CASCADE)
--
-- 2026-09-28_group_chat_notify.sql 다음에, 공용 DB(192.168.0.181)에 한 번만 실행한다.
-- =====================================================================

ALTER TABLE mingle_group_chat_messages ADD (
    message_type VARCHAR2(10) DEFAULT 'TEXT' NOT NULL
);

ALTER TABLE mingle_group_chat_messages ADD CONSTRAINT ck_group_chat_messages_type
    CHECK (message_type IN ('TEXT', 'SYSTEM'));
