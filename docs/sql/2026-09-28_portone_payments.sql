-- =====================================================================
-- 카카오페이 결제 (PortOne V2)
--
-- mingle_payments.portone_payment_id : 화면이 결제창에 넘긴 결제 번호 (mingle-{회원}-{상품}-{시각})
--   같은 결제로 구독을 두 번 만들지 않도록 UNIQUE (보상 지급 / 0원 결제는 NULL이라 여러 개 가능)
--
-- 공용 DB(192.168.0.181)에 한 번만 실행한다. 실행 전에는 결제 INSERT가 실패한다.
-- =====================================================================

ALTER TABLE mingle_payments ADD (
    portone_payment_id VARCHAR2(100)
);

CREATE UNIQUE INDEX uk_payments_portone_id
    ON mingle_payments (portone_payment_id);
