-- =====================================================================
-- 피드 작성자 / 숨김 회원 FK + 회원 기준 조회 인덱스
--
-- 1. mingle_feeds.user_id → mingle_users.id
--    회원 삭제(AdminUserService.deleteUser)는 피드를 먼저 지우므로 CASCADE 없이 둔다.
--    작성자가 이미 삭제된 예전 글이 남아 있어(2026-10-06 기준 107건) 기존 행은 검사하지 않고
--    (ENABLE NOVALIDATE) 새로 쓰거나 고치는 글부터 막는다.
-- 2. mingle_feed_hidden.user_id → mingle_users.id (회원이 지워지면 숨김 기록도 함께 지운다)
-- 3. 인덱스: 내 글 목록 / 회원 삭제 (feeds.user_id), 내 단체 채팅방 목록 (group_chat_members.user_id)
--
-- 공용 DB(192.168.0.181)에 한 번만 실행한다. 이미 실행했으면 ORA-02275 / ORA-00955가 난다.
-- =====================================================================

ALTER TABLE mingle_feeds
    ADD CONSTRAINT fk_feeds_user FOREIGN KEY (user_id) REFERENCES mingle_users (id)
    ENABLE NOVALIDATE;

ALTER TABLE mingle_feed_hidden
    ADD CONSTRAINT fk_feed_hidden_user FOREIGN KEY (user_id) REFERENCES mingle_users (id)
    ON DELETE CASCADE;

CREATE INDEX ix_feeds_user ON mingle_feeds (user_id, id);

CREATE INDEX ix_group_chat_members_user ON mingle_group_chat_members (user_id);
