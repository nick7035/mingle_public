-- =====================================================================
-- 로그인 전 고객센터 문의 (로그인 화면 → 고객센터)
--
-- 정지된 회원처럼 로그인할 수 없는 사람도 이메일을 남기고 문의할 수 있게 한다.
--   user_id       : 로그인 전 문의는 비어 있을 수 있다 (가입된 이메일이면 그 회원으로 연결)
--   contact_email : 로그인 전 문의에서 적은 연락용 이메일
--   category      : 계정 정지 문의(ACCOUNT_SUSPENDED) 추가
--
-- 반복 실행해도 된다. 반드시 F5(스크립트 실행)로 돌린다.
-- =====================================================================

DECLARE
    v_count NUMBER;
BEGIN
    SELECT COUNT(*)
      INTO v_count
      FROM user_tab_columns
     WHERE table_name = 'MINGLE_SUPPORT_TICKETS'
       AND column_name = 'USER_ID'
       AND nullable = 'N';

    IF v_count = 1 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE mingle_support_tickets MODIFY (user_id NULL)';
    END IF;

    SELECT COUNT(*)
      INTO v_count
      FROM user_tab_columns
     WHERE table_name = 'MINGLE_SUPPORT_TICKETS'
       AND column_name = 'CONTACT_EMAIL';

    IF v_count = 0 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE mingle_support_tickets ADD (contact_email VARCHAR2(100 CHAR))';
    END IF;

    SELECT COUNT(*)
      INTO v_count
      FROM user_constraints
     WHERE table_name = 'MINGLE_SUPPORT_TICKETS'
       AND constraint_name = 'CK_TICKETS_CATEGORY';

    IF v_count = 1 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE mingle_support_tickets DROP CONSTRAINT ck_tickets_category';
    END IF;

    EXECUTE IMMEDIATE 'ALTER TABLE mingle_support_tickets ADD CONSTRAINT ck_tickets_category '
        || 'CHECK (category IN (''ACCOUNT_SUSPENDED'', ''USAGE'', ''BUG'', ''PAYMENT'', ''ETC''))';
END;
/

COMMENT ON COLUMN mingle_support_tickets.contact_email IS
    '로그인 전 문의에서 적은 연락용 이메일 (회원 문의는 NULL)';
