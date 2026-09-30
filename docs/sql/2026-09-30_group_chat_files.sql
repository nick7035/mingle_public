-- =====================================================================
-- 모임 단체 채팅방 사진 / 동영상 첨부
--
-- mingle_group_chat_messages.file_url     : IMAGE / VIDEO 메시지의 파일 (/uploads/chat/...)
-- mingle_group_chat_messages.message_type : TEXT / SYSTEM에 IMAGE / VIDEO 추가
-- 파일 메시지의 content에는 "사진" / "동영상"을 넣는다 (채팅 목록의 마지막 메시지 미리보기)
--
-- 2026-09-28_group_chat_system_message.sql 다음에, 공용 DB(192.168.0.181)에 한 번만 실행한다.
-- =====================================================================

ALTER TABLE mingle_group_chat_messages ADD (
    file_url VARCHAR2(500)
);

ALTER TABLE mingle_group_chat_messages DROP CONSTRAINT ck_group_chat_messages_type;

ALTER TABLE mingle_group_chat_messages ADD CONSTRAINT ck_group_chat_messages_type
    CHECK (message_type IN ('TEXT', 'SYSTEM', 'IMAGE', 'VIDEO'));
