-- =========================================================
-- 테스트 회원 50명 (Oracle)
--
-- 로그인 : man11@mingle.test ~ man35@mingle.test
--          woman11@mingle.test ~ woman35@mingle.test
-- 비밀번호: test1234!   (아래 해시는 이 비밀번호의 BCrypt)
--
-- 사진 : C:\upload\프로필사진\남자11.jpg → C:\upload\profile\man11.jpg
--        C:\upload\프로필사진\여자11.jpg → C:\upload\profile\woman11.jpg  (35번까지 같은 규칙)
--        화면에서는 /uploads/profile/man11.jpg 로 보인다.
--
-- 이미 있는 이메일은 건너뛴다.
-- 관심사 id : 1 여행, 2 맛집, 3 카페, 4 영화, 5 음악, 6 독서, 7 운동, 8 등산, 9 캠핑, 10 게임,
--             11 코딩, 13 전시회, 14 맛집탐방, 15 러닝, 16 수영, 17 축구, 19 개발, 20 고양이, 21 드라이브, 33 풋살
-- =========================================================

DECLARE
    v_hash  VARCHAR2(100) := '$2a$10$DrfZraup3rxtH.8.6cC5iOtpvAIJSLowwUDMGjL1lyaoBXmd2C81.';

    PROCEDURE add_user(p_key VARCHAR2, p_no NUMBER, p_gender VARCHAR2, p_nick VARCHAR2, p_birth VARCHAR2,
                       p_region VARCHAR2, p_job VARCHAR2, p_height NUMBER, p_smoke VARCHAR2, p_drink VARCHAR2,
                       p_religion VARCHAR2, p_mbti VARCHAR2, p_edu VARCHAR2, p_ideal VARCHAR2, p_interests VARCHAR2) IS
        v_user_id NUMBER;
        v_cnt     NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM mingle_users WHERE email = p_key || p_no || '@mingle.test';
        IF v_cnt > 0 THEN
            RETURN;
        END IF;

        v_user_id := seq_mingle_users.NEXTVAL;

        INSERT INTO mingle_users (id, kakao_id, email, password_hash, phone, status)
        VALUES (v_user_id, NULL, p_key || p_no || '@mingle.test', v_hash,
                CASE p_gender WHEN 'MALE' THEN '010-7100-' ELSE '010-7200-' END || LPAD(p_no, 4, '0'), 'ACTIVE');

        INSERT INTO mingle_auth (user_id, role)
        VALUES (v_user_id, 'USER');

        INSERT INTO mingle_user_profiles (user_id, nickname, birth_date, gender, region,
                                          job, height, smoke_status, drink_status, religion, mbti, education, ideal_type)
        VALUES (v_user_id, p_nick, TO_DATE(p_birth, 'YYYY-MM-DD'), p_gender, p_region,
                p_job, p_height, p_smoke, p_drink, p_religion, p_mbti, p_edu, p_ideal);

        INSERT INTO mingle_profile_photos (id, user_id, photo_url, is_primary, display_order)
        VALUES (seq_mingle_profile_photos.NEXTVAL, v_user_id, '/uploads/profile/' || p_key || p_no || '.jpg', 1, 0);

        INSERT INTO mingle_user_interests (user_id, interest_id)
        SELECT v_user_id, TO_NUMBER(REGEXP_SUBSTR(p_interests, '[^,]+', 1, LEVEL))
        FROM dual
        CONNECT BY REGEXP_SUBSTR(p_interests, '[^,]+', 1, LEVEL) IS NOT NULL;
    END;

    PROCEDURE m(p_no NUMBER, p_nick VARCHAR2, p_birth VARCHAR2, p_region VARCHAR2, p_job VARCHAR2, p_height NUMBER,
                p_smoke VARCHAR2, p_drink VARCHAR2, p_religion VARCHAR2, p_mbti VARCHAR2, p_edu VARCHAR2,
                p_ideal VARCHAR2, p_interests VARCHAR2) IS
    BEGIN
        add_user('man', p_no, 'MALE', p_nick, p_birth, p_region, p_job, p_height, p_smoke, p_drink,
                 p_religion, p_mbti, p_edu, p_ideal, p_interests);
    END;

    PROCEDURE w(p_no NUMBER, p_nick VARCHAR2, p_birth VARCHAR2, p_region VARCHAR2, p_job VARCHAR2, p_height NUMBER,
                p_smoke VARCHAR2, p_drink VARCHAR2, p_religion VARCHAR2, p_mbti VARCHAR2, p_edu VARCHAR2,
                p_ideal VARCHAR2, p_interests VARCHAR2) IS
    BEGIN
        add_user('woman', p_no, 'FEMALE', p_nick, p_birth, p_region, p_job, p_height, p_smoke, p_drink,
                 p_religion, p_mbti, p_edu, p_ideal, p_interests);
    END;
BEGIN
    -- ---------------- 남자 ----------------
    m(11, '태윤', '1994-03-12', '서울 강남구', '브랜드 디렉터', 182, 'NON_SMOKER', 'SOMETIMES', '무교', 'ENTJ', '대학교 졸업',
      '일할 땐 진지하지만 쉬는 날엔 드라이브하면서 음악 크게 트는 걸 좋아해요. 서로 일을 존중해 주는 분이면 좋겠어요.', '1,3,13,21');
    m(12, '승현', '1996-08-21', '서울 용산구', '뮤지컬 배우', 180, 'NON_SMOKER', 'SOMETIMES', '무교', 'ENFP', '대학교 졸업',
      '무대 위에선 다른 사람이지만 평소엔 장난 많은 편이에요. 공연 같이 보러 다닐 분이면 좋겠어요.', '4,5,13');
    m(13, '강현', '1988-01-30', '서울 성북구', '건축가', 183, 'NON_SMOKER', 'OFTEN', '무교', 'INTJ', '대학원 졸업',
      '오래된 동네 골목 걷는 걸 좋아해요. 말수는 적지만 듣는 건 잘해요. 차분하게 대화 나눌 수 있는 분이면 좋겠어요.', '1,6,8,13');
    m(14, '우진', '1997-11-03', '경기 고양시', '공무원', 176, 'NON_SMOKER', 'SOMETIMES', '기독교', 'ISFJ', '대학교 졸업',
      '칼퇴하고 동네 맛집 찾아다니는 게 낙이에요. 소소한 일상을 같이 즐길 수 있는 분이면 좋겠어요.', '2,4,15');
    m(15, '선우', '2000-05-17', '서울 동작구', '대학생', 178, 'NON_SMOKER', 'NEVER', '무교', 'INFP', '대학교 재학',
      '도서관이랑 카페를 오가는 평범한 대학생이에요. 책이나 노래 추천해 주는 분이면 좋겠어요.', '5,6,10');
    m(16, '재현', '1993-09-09', '대구 수성구', '영업 관리자', 181, 'SMOKER', 'OFTEN', '무교', 'ESTP', '대학교 졸업',
      '주말엔 풋살 한 판 하고 시원하게 한잔하는 게 행복이에요. 털털하고 잘 웃는 분이면 좋겠어요.', '2,17,21,33');
    m(17, '이안', '1999-02-14', '서울 마포구', '일러스트레이터', 177, 'NON_SMOKER', 'SOMETIMES', '무교', 'INFJ', '대학교 졸업',
      '고양이랑 같이 작업실에서 그림 그려요. 전시회 같이 다니면서 이야기 나눌 분이면 좋겠어요.', '3,6,13,20');
    m(18, '은호', '1995-06-25', '서울 서초구', '증권사 애널리스트', 179, 'NON_SMOKER', 'SOMETIMES', '천주교', 'ISTJ', '대학원 졸업',
      '평일엔 숫자랑 씨름하고 주말엔 영화 보면서 쉬어요. 약속 잘 지키고 솔직한 분이면 좋겠어요.', '4,6,15');
    m(19, '하준', '1998-12-01', '서울 성동구', '패션 모델', 185, 'SOMETIMES', 'OFTEN', '무교', 'ESFP', '고등학교 졸업',
      '촬영 없는 날엔 운동하거나 성수 카페 투어 다녀요. 같이 사진 찍으러 다닐 분이면 좋겠어요.', '3,5,7,21');
    m(20, '라이언', '1990-04-08', '서울 용산구', 'AI 연구원', 178, 'NON_SMOKER', 'SOMETIMES', '무교', 'INTP', '대학원 졸업',
      '한국 생활 5년 차예요. 한국어 공부 중이고 새로운 맛집 찾는 걸 좋아해요. 대화가 즐거운 분이면 좋겠어요.', '1,2,11,19');
    m(21, '유찬', '2001-07-19', '서울 광진구', '대학생', 175, 'NON_SMOKER', 'SOMETIMES', '무교', 'ENFP', '대학교 재학',
      '친구들이랑 게임하고 영화 보는 걸 좋아해요. 같이 맛있는 거 먹으러 다닐 분이면 좋겠어요.', '2,4,10');
    m(22, '서진', '1996-12-30', '서울 강남구', '사진작가', 179, 'NON_SMOKER', 'SOMETIMES', '무교', 'INFP', '대학교 졸업',
      '빛 좋은 날엔 카메라 들고 어디든 가요. 여행지에서 같이 사진 남길 분이면 좋겠어요.', '1,3,5,13');
    m(23, '로운', '1997-03-04', '서울 마포구', '밴드 보컬', 178, 'SOMETIMES', 'OFTEN', '무교', 'ENFJ', '전문대 졸업',
      '홍대에서 공연하고 있어요. 음악 얘기 하다 보면 밤새는 줄 몰라요. 공연 보러 와 줄 분이면 좋겠어요.', '4,5,10');
    m(24, '윤재', '1993-12-04', '경기 과천시', '요리 연구가', 179, 'NON_SMOKER', 'SOMETIMES', '무교', 'ESFJ', '대학교 졸업',
      '새로운 레시피 만드는 게 일이자 취미예요. 맛있게 먹어 주는 분이면 누구든 좋아요.', '1,2,10,14');
    m(25, '건우', '1998-10-10', '경기 성남시', '게임 기획자', 180, 'NON_SMOKER', 'SOMETIMES', '무교', 'ISTP', '대학교 졸업',
      '판교에서 게임 만들고 있어요. 집돌이지만 같이 나가자고 하면 잘 따라나가요.', '4,10,11');
    m(26, '지후', '2002-04-22', '서울 노원구', '대학생', 176, 'NON_SMOKER', 'NEVER', '무교', 'ISFP', '대학교 재학',
      '고양이 좋아하고 조용한 카페 찾아다니는 거 좋아해요. 다정한 분이면 좋겠어요.', '3,4,20');
    m(27, '연우', '1999-08-08', '서울 종로구', '바리스타', 177, 'NON_SMOKER', 'SOMETIMES', '무교', 'INFJ', '전문대 졸업',
      '익선동 카페에서 커피 내리고 있어요. 좋아하는 책이랑 음악 공유하는 걸 좋아해요.', '3,5,6');
    m(28, '은우', '2000-01-15', '서울 서초구', '로스쿨생', 181, 'NON_SMOKER', 'NEVER', '천주교', 'ISTJ', '대학원 재학',
      '공부하느라 바쁘지만 저녁엔 꼭 한강 러닝해요. 서로 응원해 줄 수 있는 분이면 좋겠어요.', '4,6,15');
    m(29, '태오', '1996-07-07', '부산 수영구', '서핑 강사', 183, 'NON_SMOKER', 'OFTEN', '무교', 'ESTP', '대학교 졸업',
      '여름엔 바다, 겨울엔 캠핑이에요. 밖에서 노는 거 좋아하는 활발한 분이면 좋겠어요.', '1,7,9,16');
    m(30, '동하', '1997-05-29', '대전 유성구', '소방관', 177, 'NON_SMOKER', 'SOMETIMES', '기독교', 'ESFJ', '대학교 졸업',
      '비번 날엔 등산이나 축구 해요. 건강하고 밝은 에너지 가진 분이면 좋겠어요.', '7,8,15,17');
    m(31, '민혁', '1995-11-11', '서울 강서구', '헤어 디자이너', 176, 'SOMETIMES', 'OFTEN', '무교', 'ENFP', '전문대 졸업',
      '말하는 거 좋아해서 손님들이랑 수다 떨다 보면 하루가 가요. 같이 드라이브 다닐 분이면 좋겠어요.', '2,5,21');
    m(32, '정우', '1994-02-18', '서울 성동구', '카페 사장', 182, 'NON_SMOKER', 'SOMETIMES', '불교', 'ISFP', '대학교 졸업',
      '작은 카페를 운영하고 있어요. 쉬는 날엔 다른 카페 구경하러 다녀요. 소소한 행복을 아는 분이면 좋겠어요.', '1,3,14');
    m(33, '도윤', '1998-09-26', '인천 연수구', 'PT 트레이너', 179, 'NON_SMOKER', 'SOMETIMES', '무교', 'ESTJ', '대학교 졸업',
      '운동이 생활이에요. 같이 러닝하고 건강한 음식 먹으러 다닐 분이면 좋겠어요.', '2,7,15,33');
    m(34, '해솔', '2000-03-30', '제주 제주시', '작곡가', 178, 'NON_SMOKER', 'SOMETIMES', '무교', 'INFP', '대학교 졸업',
      '제주에서 곡 쓰면서 지내요. 바다 보면서 캠핑하는 걸 좋아해요. 감성이 통하는 분이면 좋겠어요.', '5,6,9');
    m(35, '지환', '1999-06-12', '경기 용인시', '반도체 엔지니어', 180, 'NON_SMOKER', 'SOMETIMES', '무교', 'ISTJ', '대학교 졸업',
      '평일엔 회사, 주말엔 영화랑 운동이에요. 편하게 대화할 수 있는 분이면 좋겠어요.', '4,7,11,19');

    -- ---------------- 여자 ----------------
    w(11, '소연', '1995-04-14', '서울 강남구', '아나운서', 166, 'NON_SMOKER', 'SOMETIMES', '무교', 'ENFJ', '대학교 졸업',
      '말하는 직업이라 쉬는 날엔 조용히 책 읽어요. 이야기 잘 들어주는 분이면 좋겠어요.', '1,6,13');
    w(12, '다인', '1997-09-02', '서울 강남구', '뷰티 크리에이터', 167, 'NON_SMOKER', 'SOMETIMES', '무교', 'ESFP', '대학교 졸업',
      '예쁜 카페랑 맛집 찾아다니는 게 취미예요. 같이 콘텐츠 찍어 줄 분이면 더 좋아요.', '2,3,5');
    w(13, '유나', '1994-01-20', '서울 성동구', '패션 MD', 168, 'NON_SMOKER', 'OFTEN', '무교', 'ENTJ', '대학교 졸업',
      '일 욕심 많지만 여행은 꼭 챙겨요. 자기 일에 자신 있는 분이면 좋겠어요.', '1,13,14');
    w(14, '하은', '1998-06-11', '서울 마포구', '현대무용가', 165, 'NON_SMOKER', 'NEVER', '기독교', 'ISFP', '대학교 졸업',
      '몸으로 표현하는 걸 좋아해요. 영화 보고 산책하면서 이야기 나누는 분이면 좋겠어요.', '4,5,7');
    w(15, '나연', '1996-10-05', '서울 용산구', '스타일리스트', 163, 'NON_SMOKER', 'OFTEN', '무교', 'ESTP', '전문대 졸업',
      '바쁘게 사는 게 체질이에요. 퇴근 후 드라이브랑 맛집이면 행복해요. 유쾌한 분이면 좋겠어요.', '2,3,21');
    w(16, '엘라', '1995-12-24', '서울 용산구', '영어 강사', 170, 'NON_SMOKER', 'SOMETIMES', '천주교', 'ENFP', '대학교 졸업',
      '여행 다니면서 여러 나라 친구를 사귀었어요. 새로운 거 같이 도전해 볼 분이면 좋겠어요.', '1,4,5,15');
    w(17, '루아', '2001-03-17', '경기 부천시', '대학생', 160, 'NON_SMOKER', 'NEVER', '무교', 'INFP', '대학교 재학',
      '고양이랑 게임 좋아하는 집순이에요. 같이 애니 보면서 수다 떨 분이면 좋겠어요.', '4,5,10,20');
    w(18, '서현', '1996-02-28', '서울 서초구', '피아니스트', 164, 'NON_SMOKER', 'NEVER', '기독교', 'INFJ', '대학원 졸업',
      '클래식 공연 다니는 걸 좋아해요. 조용하고 따뜻한 분이면 좋겠어요.', '5,6,13');
    w(19, '가은', '1999-07-23', '서울 송파구', '승무원', 168, 'NON_SMOKER', 'SOMETIMES', '무교', 'ISFJ', '대학교 졸업',
      '비행 없는 날엔 동네 카페에서 쉬어요. 배려심 있고 다정한 분이면 좋겠어요.', '1,2,3');
    w(20, '지민', '1997-05-08', '경기 성남시', 'HR 매니저', 165, 'NON_SMOKER', 'SOMETIMES', '무교', 'ESFJ', '대학교 졸업',
      '사람 만나는 걸 좋아해요. 주말엔 등산하고 맛있는 거 먹어요. 성실한 분이면 좋겠어요.', '4,6,8');
    w(21, '다은', '2001-11-30', '서울 동대문구', '대학생', 161, 'NON_SMOKER', 'SOMETIMES', '무교', 'ISFP', '대학교 재학',
      '카페에서 과제하고 음악 듣는 게 일상이에요. 편하게 연락하는 사이부터 시작하고 싶어요.', '3,4,5');
    w(22, '시은', '1998-03-03', '서울 관악구', '프론트엔드 개발자', 162, 'NON_SMOKER', 'SOMETIMES', '무교', 'INTP', '대학교 졸업',
      '퇴근 후엔 고양이랑 게임해요. 개발 얘기도 재밌게 들어주는 분이면 좋겠어요.', '5,10,11,20');
    w(23, '윤서', '1996-08-16', '경기 고양시', '초등학교 교사', 163, 'NON_SMOKER', 'SOMETIMES', '기독교', 'ENFJ', '대학교 졸업',
      '아이들이랑 지내서 그런지 잘 웃어요. 방학엔 꼭 여행 가요. 밝은 분이면 좋겠어요.', '1,6,15');
    w(24, '아린', '2002-02-12', '서울 마포구', '메이크업 아티스트', 158, 'NON_SMOKER', 'SOMETIMES', '무교', 'ENFP', '고등학교 졸업',
      '꾸미는 거 좋아하고 노래방 가는 거 좋아해요. 같이 신나게 놀 분이면 좋겠어요.', '3,5,10');
    w(25, '세아', '2000-09-19', '부산 부산진구', '쇼핑몰 운영', 166, 'NON_SMOKER', 'OFTEN', '무교', 'ESTP', '대학교 졸업',
      '옷 고르는 게 일이자 취미예요. 바다 드라이브 같이 갈 분이면 좋겠어요.', '1,2,21');
    w(26, '도희', '1995-07-01', '서울 강남구', '병원 코디네이터', 167, 'SOMETIMES', 'OFTEN', '무교', 'ESTJ', '대학교 졸업',
      '맛집이랑 와인 좋아해요. 솔직하고 시원시원한 분이면 좋겠어요.', '1,2,14');
    w(27, '은채', '1999-10-27', '대전 서구', '회계 담당자', 162, 'NON_SMOKER', 'SOMETIMES', '무교', 'ISTJ', '대학교 졸업',
      '계획적인 편이지만 즉흥 데이트도 좋아해요. 영화 취향 맞는 분이면 좋겠어요.', '3,4,6');
    w(28, '채아', '1998-04-04', '서울 성동구', '영상 편집자', 164, 'NON_SMOKER', 'SOMETIMES', '무교', 'INTJ', '대학교 졸업',
      '영화 한 편 보면 몇 번씩 돌려 봐요. 전시회 같이 다닐 분이면 좋겠어요.', '4,5,13');
    w(29, '소율', '2000-12-13', '인천 부평구', '대학원생', 163, 'NON_SMOKER', 'SOMETIMES', '천주교', 'ENTP', '대학원 재학',
      '연구실 생활 중이지만 게임이랑 맛집 탐방으로 버텨요. 장난 잘 받아주는 분이면 좋겠어요.', '2,4,10');
    w(30, '혜린', '1997-01-09', '경기 수원시', '물리치료사', 165, 'NON_SMOKER', 'SOMETIMES', '무교', 'ESFJ', '대학교 졸업',
      '수영이랑 러닝 꾸준히 하고 있어요. 같이 운동할 수 있는 분이면 좋겠어요.', '7,15,16');
    w(31, '봄이', '1999-04-01', '제주 서귀포시', '그림 작가', 161, 'NON_SMOKER', 'NEVER', '무교', 'INFP', '대학교 졸업',
      '제주에서 그림 그리며 지내요. 꽃 피는 계절에 같이 걸을 분이면 좋겠어요.', '1,8,13');
    w(32, '리아', '1998-08-30', '서울 마포구', '포토그래퍼', 160, 'NON_SMOKER', 'OFTEN', '무교', 'ISTP', '대학교 졸업',
      '필름 카메라로 일상을 찍어요. 같이 골목 산책하면서 사진 찍을 분이면 좋겠어요.', '1,3,13');
    w(33, '하윤', '1996-11-19', '서울 영등포구', '은행원', 164, 'NON_SMOKER', 'SOMETIMES', '기독교', 'ISFJ', '대학교 졸업',
      '퇴근 후 한강 러닝하고 주말엔 영화 봐요. 성실하고 다정한 분이면 좋겠어요.', '2,4,15');
    w(34, '수빈', '2001-06-06', '경기 안양시', '대학생', 159, 'NON_SMOKER', 'SOMETIMES', '무교', 'ENFP', '대학교 재학',
      '카페 알바하면서 학교 다녀요. 고양이 좋아하는 분이면 바로 친해질 수 있어요.', '3,5,20');
    w(35, '예나', '2000-02-02', '경기 화성시', '게임 스트리머', 162, 'NON_SMOKER', 'NEVER', '무교', 'INTP', '고등학교 졸업',
      '밤에 방송하고 낮에 자요. 게임 같이 할 수 있는 분이면 최고예요.', '4,10,20');

    COMMIT;
END;
/


-- =========================================================
-- 확인
-- =========================================================
SELECT u.id, u.email, p.nickname, p.gender, ph.photo_url
FROM mingle_users u
JOIN mingle_user_profiles p  ON p.user_id = u.id
JOIN mingle_profile_photos ph ON ph.user_id = u.id
WHERE REGEXP_LIKE(u.email, '^(wo)?man(1[1-9]|2[0-9]|3[0-5])@mingle\.test$')
ORDER BY u.id;
