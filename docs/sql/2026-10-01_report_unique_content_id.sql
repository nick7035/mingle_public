-- =====================================================================
-- 신고 중복 기준에 target_content_id 포함
--
-- 기존 UK_REPORTS (reporter_id, target_type, target_id) 때문에
-- 같은 회원의 다른 글 / 댓글을 신고하면 ORA-00001 → 500 이 났다.
-- ReportMapper.countDuplicate 와 같은 기준으로 맞춘다.
--
-- USER / MESSAGE 신고는 target_content_id가 NULL이고,
-- Oracle 복합 UNIQUE는 나머지 컬럼이 같으면 NULL끼리도 중복으로 보므로 회원당 한 번은 그대로 유지된다.
-- 공용 DB(192.168.0.181)에 한 번만 실행한다.
-- =====================================================================

ALTER TABLE mingle_reports DROP CONSTRAINT uk_reports DROP INDEX;

ALTER TABLE mingle_reports ADD CONSTRAINT uk_reports
    UNIQUE (reporter_id, target_type, target_id, target_content_id);
