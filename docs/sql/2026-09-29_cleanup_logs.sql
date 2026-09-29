-- =====================================================================
-- 관리자 데이터 정리 기록 (/admin/database)
--
-- mingle_cleanup_logs : 정리 작업을 한 번 실행할 때마다 한 줄 (누가 / 언제 / 무엇을 / 몇 행)
--   관리자 계정이 지워져도 기록은 남는다 (admin_id만 NULL)
--
-- 공용 DB(192.168.0.181)에 한 번만 실행한다. 실행 전에는 정리 실행과 기록 조회가 실패한다.
-- =====================================================================

CREATE SEQUENCE seq_mingle_cleanup_logs START WITH 1 INCREMENT BY 1 NOCACHE;

CREATE TABLE mingle_cleanup_logs (
    id             NUMBER(19)         NOT NULL,
    task_key       VARCHAR2(40)       NOT NULL,
    task_name      VARCHAR2(100 CHAR) NOT NULL,
    days           NUMBER(4),
    deleted_count  NUMBER(10)         NOT NULL,
    admin_id       NUMBER(19),
    created_at     DATE               DEFAULT SYSDATE NOT NULL,
    CONSTRAINT pk_cleanup_logs PRIMARY KEY (id),
    CONSTRAINT fk_cleanup_logs_admin FOREIGN KEY (admin_id) REFERENCES mingle_users (id) ON DELETE SET NULL
);
