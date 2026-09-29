-- =====================================================================
-- 피드 댓글 답글
--
-- parent_id : 답글이면 원 댓글 id, 일반 댓글이면 NULL
--   답글은 한 단계만 (답글의 답글도 원 댓글 아래에 붙인다 → parent_id는 항상 최상위 댓글)
--   원 댓글이 실제로 지워지면 답글도 함께 지워진다 (ON DELETE CASCADE)
-- deleted   : 답글이 달린 댓글을 지우면 1로 두고 "삭제된 댓글입니다."로 보여 준다
--   답글이 모두 없어지면 그때 실제로 지운다
--
-- 공용 DB(192.168.0.181)에 한 번만 실행한다. 실행 전에는 댓글 조회 / 작성이 실패한다.
-- =====================================================================

ALTER TABLE mingle_feed_comments ADD (
    parent_id  NUMBER(19),
    deleted    NUMBER(1) DEFAULT 0 NOT NULL
);

ALTER TABLE mingle_feed_comments ADD CONSTRAINT fk_feed_comments_parent
    FOREIGN KEY (parent_id) REFERENCES mingle_feed_comments (id) ON DELETE CASCADE;

CREATE INDEX idx_feed_comments_parent ON mingle_feed_comments (parent_id);
