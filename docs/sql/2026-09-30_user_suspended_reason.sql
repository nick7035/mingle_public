-- =====================================================================
-- 정지 사유
--
-- 신고 처리로 정지할 때 신고 사유를 남겨 로그인 화면에서 함께 안내한다.
-- 반복 실행해도 된다. 기존 정지 계정은 사유 없이(NULL) 날짜만 안내된다.
-- =====================================================================

DECLARE
    v_column_count NUMBER;
BEGIN
    SELECT COUNT(*)
      INTO v_column_count
      FROM user_tab_columns
     WHERE table_name = 'MINGLE_USERS'
       AND column_name = 'SUSPENDED_REASON';

    IF v_column_count = 0 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE MINGLE_USERS ADD (SUSPENDED_REASON VARCHAR2(100 CHAR))';
    END IF;
END;
/

COMMENT ON COLUMN mingle_users.suspended_reason IS
    '정지 사유 (로그인 시 안내, 정지가 풀리면 지운다)';
