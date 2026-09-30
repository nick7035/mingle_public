-- =====================================================================
-- 피드 관리자 제재 표시
-- 관리자 정지 처리 시 선택된 게시물/댓글 하나만 표시 상태로 보존한다.
-- 댓글의 답글과 피드에 연결된 데이터는 삭제하지 않는다.
-- =====================================================================

ALTER TABLE mingle_feeds ADD (
    admin_deleted NUMBER(1) DEFAULT 0 NOT NULL
);

ALTER TABLE mingle_feed_comments ADD (
    admin_deleted NUMBER(1) DEFAULT 0 NOT NULL
);

ALTER TABLE mingle_feeds ADD CONSTRAINT ck_feeds_admin_deleted
    CHECK (admin_deleted IN (0, 1));

ALTER TABLE mingle_feed_comments ADD CONSTRAINT ck_comments_admin_deleted
    CHECK (admin_deleted IN (0, 1));