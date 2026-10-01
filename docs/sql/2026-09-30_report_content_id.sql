-- =====================================================================
-- 신고한 글 / 댓글 번호 (같은 회원의 댓글·글을 하나씩 따로 신고할 수 있게)
--
-- mingle_reports.target_content_id
--   target_type = FEED    → mingle_feeds.id
--   target_type = COMMENT → 댓글 id
--   USER / MESSAGE        → NULL
--
-- 중복 신고 기준 (ReportMapper.countDuplicate)
--   신고한 사람 + 신고당한 회원 + target_type + target_content_id
--
-- 글 / 댓글이 지워져도 신고 기록은 남아야 하므로 FK는 걸지 않는다.
-- 공용 DB(192.168.0.181)에 한 번만 실행한다.
-- =====================================================================

ALTER TABLE mingle_reports ADD (
    target_content_id NUMBER(19)
);
