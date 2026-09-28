-- =====================================================================
-- 모임 단체 채팅방 (모임글 정원이 다 차면 글쓴이가 연다)
--
-- mingle_group_chats          : 모임글 1개당 채팅방 1개 (feed_id UNIQUE)
--   글이 지워져도 채팅방은 남는다 (feed_id만 NULL, 방 이름은 만들 때 글 제목을 복사해 둔다)
-- mingle_group_chat_members   : 방 멤버 (만들 때 모임 참가자 전원, 나가면 행을 지운다)
-- mingle_group_chat_messages  : 메시지 (글자만)
--
-- 모임글 테이블(2026-09-28_feed_meetups.sql)을 먼저 실행한 뒤, 공용 DB(192.168.0.181)에 한 번만 실행한다.
-- =====================================================================

CREATE SEQUENCE seq_mingle_group_chats START WITH 1 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE seq_mingle_group_chat_messages START WITH 1 INCREMENT BY 1 NOCACHE;

CREATE TABLE mingle_group_chats (
    id          NUMBER(19)         NOT NULL,
    feed_id     NUMBER(19),
    title       VARCHAR2(100 CHAR) NOT NULL,
    created_by  NUMBER(19)         NOT NULL,
    created_at  DATE               DEFAULT SYSDATE NOT NULL,
    CONSTRAINT pk_group_chats PRIMARY KEY (id),
    CONSTRAINT uk_group_chats_feed UNIQUE (feed_id),
    CONSTRAINT fk_group_chats_feed FOREIGN KEY (feed_id) REFERENCES mingle_feeds (id) ON DELETE SET NULL,
    CONSTRAINT fk_group_chats_creator FOREIGN KEY (created_by) REFERENCES mingle_users (id) ON DELETE CASCADE
);

CREATE TABLE mingle_group_chat_members (
    room_id    NUMBER(19)  NOT NULL,
    user_id    NUMBER(19)  NOT NULL,
    joined_at  DATE        DEFAULT SYSDATE NOT NULL,
    CONSTRAINT pk_group_chat_members PRIMARY KEY (room_id, user_id),
    CONSTRAINT fk_group_chat_members_room FOREIGN KEY (room_id) REFERENCES mingle_group_chats (id) ON DELETE CASCADE,
    CONSTRAINT fk_group_chat_members_user FOREIGN KEY (user_id) REFERENCES mingle_users (id) ON DELETE CASCADE
);

CREATE TABLE mingle_group_chat_messages (
    id          NUMBER(19)          NOT NULL,
    room_id     NUMBER(19)          NOT NULL,
    sender_id   NUMBER(19)          NOT NULL,
    content     VARCHAR2(1000 CHAR) NOT NULL,
    created_at  DATE                DEFAULT SYSDATE NOT NULL,
    CONSTRAINT pk_group_chat_messages PRIMARY KEY (id),
    CONSTRAINT fk_group_chat_messages_room FOREIGN KEY (room_id) REFERENCES mingle_group_chats (id) ON DELETE CASCADE,
    CONSTRAINT fk_group_chat_messages_sender FOREIGN KEY (sender_id) REFERENCES mingle_users (id) ON DELETE CASCADE
);

CREATE INDEX ix_group_chat_messages_room ON mingle_group_chat_messages (room_id, id);
