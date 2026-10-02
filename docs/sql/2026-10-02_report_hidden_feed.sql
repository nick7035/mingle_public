-- =====================================================================
-- 신고 처리로 숨긴 피드 구분
-- report_hidden=1이면 커뮤니티 운영 기준 위반 신고 조치로 숨긴 피드다.
-- =====================================================================

ALTER TABLE mingle_feeds ADD (
    report_hidden NUMBER(1) DEFAULT 0 NOT NULL
);

ALTER TABLE mingle_feeds ADD CONSTRAINT ck_feeds_report_hidden
    CHECK (report_hidden IN (0, 1));