-- =====================================================================
-- 피드 관심없음 (내 피드에서 숨기기)
--
-- PUT /api/feeds/{feedId}/hidden 으로 숨기고, 피드 글을 신고해도 신고한 사람의 피드에서 숨긴다.
-- 피드 목록 / 개수(FeedMapper.feedFilterWhere)가 이 테이블에 있는 글을 뺀다.
--
-- 이미 만들어 둔 DB라면 실행하지 않아도 된다 (ORA-00955).
-- 공용 DB(192.168.0.181)에 한 번만 실행한다.
-- =====================================================================

CREATE TABLE mingle_feed_hidden (
    user_id    NUMBER(19) NOT NULL,
    feed_id    NUMBER(19) NOT NULL,
    created_at DATE       DEFAULT SYSDATE NOT NULL,
    CONSTRAINT pk_mingle_feed_hidden PRIMARY KEY (user_id, feed_id)
);
