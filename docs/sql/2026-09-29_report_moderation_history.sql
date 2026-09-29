-- =====================================================================
-- 신고 제재 이력 누적
--
-- 기존 처리 완료 신고 수를 경고 횟수로 초기화한다.
-- 실제 정지 일수는 과거 DB에 기록되지 않아 이 스크립트 적용 후부터 누적한다.
-- 반복 실행해도 기존 누적값은 덮어쓰지 않는다.
-- =====================================================================

DECLARE
    v_column_count NUMBER;
BEGIN
    SELECT COUNT(*)
      INTO v_column_count
      FROM user_tab_columns
     WHERE table_name = 'MINGLE_USERS'
       AND column_name = 'REPORT_WARNING_COUNT';

    IF v_column_count = 0 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE MINGLE_USERS ADD '
            || '(REPORT_WARNING_COUNT NUMBER(10) DEFAULT 0 NOT NULL)';
    END IF;

    SELECT COUNT(*)
      INTO v_column_count
      FROM user_tab_columns
     WHERE table_name = 'MINGLE_USERS'
       AND column_name = 'REPORT_SUSPENSION_DAYS';

    IF v_column_count = 0 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE MINGLE_USERS ADD '
            || '(REPORT_SUSPENSION_DAYS NUMBER(10) DEFAULT 0 NOT NULL)';
    END IF;

        SELECT COUNT(*)
            INTO v_column_count
            FROM user_tab_columns
         WHERE table_name = 'MINGLE_USERS'
             AND column_name = 'LAST_REPORT_SUSPENSION_AT';

        IF v_column_count = 0 THEN
                EXECUTE IMMEDIATE 'ALTER TABLE MINGLE_USERS ADD (LAST_REPORT_SUSPENSION_AT DATE)';
        END IF;
END;
/

UPDATE mingle_users
SET last_report_suspension_at = SYSDATE
WHERE report_suspension_days > 0
    AND last_report_suspension_at IS NULL;

UPDATE mingle_users u
SET report_warning_count = (
    SELECT COUNT(*)
    FROM mingle_reports r
    WHERE r.target_id = u.id
      AND r.status = 'RESOLVED'
)
WHERE report_warning_count = 0;

COMMENT ON COLUMN mingle_users.report_warning_count IS
    '신고 처리로 누적된 경고 횟수';

COMMENT ON COLUMN mingle_users.report_suspension_days IS
    '신고 처리로 누적 부과된 정지 일수 (50일 이상이면 영구 정지)';
