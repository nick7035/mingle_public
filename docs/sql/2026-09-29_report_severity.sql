-- =====================================================================
-- 신고 심각도 사유 확장
--
-- 기존 mingle_reports.reason_type 체크 제약에 신규 신고 사유를 추가한다.
-- 기존 DB에 한 번 실행한다. 같은 스크립트를 다시 실행해도 안전하다.
-- =====================================================================

DECLARE
    PROCEDURE replace_column_check(
        p_column_name      IN VARCHAR2,
        p_constraint_name  IN VARCHAR2,
        p_check_expression IN VARCHAR2
    ) IS
        v_nullable user_tab_columns.nullable%TYPE;
    BEGIN
        SELECT nullable
          INTO v_nullable
          FROM user_tab_columns
         WHERE table_name = 'MINGLE_REPORTS'
           AND column_name = p_column_name;

        FOR constraint_row IN (
            SELECT c.constraint_name
            FROM user_constraints c
            JOIN user_cons_columns cc
              ON cc.constraint_name = c.constraint_name
             AND cc.table_name = c.table_name
            WHERE c.table_name = 'MINGLE_REPORTS'
              AND c.constraint_type = 'C'
              AND cc.column_name = p_column_name
              AND 1 = (
                  SELECT COUNT(*)
                  FROM user_cons_columns single_column
                  WHERE single_column.table_name = c.table_name
                    AND single_column.constraint_name = c.constraint_name
              )
        ) LOOP
            EXECUTE IMMEDIATE 'ALTER TABLE MINGLE_REPORTS DROP CONSTRAINT '
                || DBMS_ASSERT.SIMPLE_SQL_NAME(constraint_row.constraint_name);
        END LOOP;

        IF v_nullable = 'N' THEN
            EXECUTE IMMEDIATE 'ALTER TABLE MINGLE_REPORTS MODIFY ('
                || DBMS_ASSERT.SIMPLE_SQL_NAME(p_column_name) || ' NOT NULL)';
        END IF;

        EXECUTE IMMEDIATE 'ALTER TABLE MINGLE_REPORTS ADD CONSTRAINT '
            || DBMS_ASSERT.SIMPLE_SQL_NAME(p_constraint_name)
            || ' CHECK (' || p_check_expression || ')';
    END;
BEGIN
    replace_column_check(
        'REASON_TYPE',
        'CK_MINGLE_REPORTS_REASON',
        'REASON_TYPE IN ('
            || '''FAKE_PROFILE'', ''INAPPROPRIATE'', ''ABUSE'', ''SPAM'', ''UNDERAGE'', '
            || '''SEXUAL_CONTENT'', ''FRAUD'', ''DRUGS'', ''ETC'')'
    );

END;
/

COMMENT ON COLUMN mingle_reports.reason_type IS
    '신고 사유 코드 (FAKE_PROFILE, INAPPROPRIATE, ABUSE, SPAM, UNDERAGE, SEXUAL_CONTENT, FRAUD, DRUGS, ETC)';