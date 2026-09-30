-- =====================================================================
-- 오늘의 추천 (Top Picks)
--
-- 회원마다 하루에 한 번(그날 처음 디스커버리를 열 때) 잘 맞는 회원 3명을 뽑아 둔다.
-- 등급만큼 보여 준다: 무료 1명(흐리게) / 골드 1명 / 플래티넘 3명 (rank_no 순)
-- 다음 날 새로 뽑을 때 그 회원의 지난 추천은 지운다.
--
-- reason : 카드 아래 추천 이유 ("공통 관심사 4개", "같은 지역 · 서울 마포구"), 없으면 NULL
--
-- 공용 DB(192.168.0.181)에 한 번만 실행한다. 실행 전에는 디스커버리의 오늘의 추천 조회가 실패한다.
-- =====================================================================

CREATE TABLE mingle_top_picks (
    user_id     NUMBER(19)    NOT NULL,
    pick_date   DATE          NOT NULL,
    rank_no     NUMBER(2)     NOT NULL,
    target_id   NUMBER(19)    NOT NULL,
    reason      VARCHAR2(100),
    created_at  DATE          DEFAULT SYSDATE NOT NULL,

    CONSTRAINT pk_top_picks PRIMARY KEY (user_id, pick_date, rank_no),
    CONSTRAINT fk_top_picks_user   FOREIGN KEY (user_id)   REFERENCES mingle_users (id) ON DELETE CASCADE,
    CONSTRAINT fk_top_picks_target FOREIGN KEY (target_id) REFERENCES mingle_users (id) ON DELETE CASCADE
);

CREATE INDEX idx_top_picks_target ON mingle_top_picks (target_id);
