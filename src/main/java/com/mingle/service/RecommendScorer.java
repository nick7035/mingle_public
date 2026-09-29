package com.mingle.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.mingle.dto.UserResponse;
import com.mingle.vo.RecommendCandidateVO;

import lombok.extern.log4j.Log4j;

/**
 * 추천 순위 매기기 (DB가 뽑은 후보 → 정렬 → 상위 몇 명)
 *
 * 순서 : 1. 나에게 슈퍼 좋아요를 보낸 회원
 *        2. 부스트 중인 회원
 *        3. 플래티넘 회원
 *        4. 나머지는 점수 순 (높을수록 앞, 같으면 회원 id 순)
 *
 * 점수 : 최근 접속     1일 이내 40 / 7일 이내 25 / 30일 이내 10
 *        신규 가입     7일 이내 20
 *        대표 사진     있으면 15
 *        겹치는 관심사  1개당 5 (최대 15)
 *        랜덤          0 ~ 30 (보는 사람 + 상대 + 오늘 날짜로 정해서 하루 동안은 같다)
 *
 * 가중치를 바꿀 때는 아래 상수만 고치면 된다.
 * 점수 내역은 DEBUG 로그로 찍힌다 (log4j.xml의 com.mingle.service.RecommendScorer).
 */
@Component
@Log4j
public class RecommendScorer {

    private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;

    /* ---------------- 최근 접속 ---------------- */
    private static final int ACTIVE_1_DAY = 40;
    private static final int ACTIVE_7_DAYS = 25;
    private static final int ACTIVE_30_DAYS = 10;

    /* ---------------- 신규 가입 ---------------- */
    private static final int NEWCOMER_DAYS = 7;
    private static final int NEWCOMER = 20;

    /* ---------------- 대표 사진 ---------------- */
    private static final int HAS_PHOTO = 15;

    /* ---------------- 겹치는 관심사 ---------------- */
    private static final int PER_COMMON_INTEREST = 5;
    private static final int MAX_COMMON_INTEREST = 15;

    /* ---------------- 랜덤 ---------------- */
    private static final int MAX_RANDOM = 30;


    /**
     * 우선순위 → 점수 → 회원 id 순서
     * (boolean은 false < true 라서 reversed()로 true가 앞에 오게 한다)
     */
    private static final Comparator<Scored> ORDER = Comparator
            .comparing((Scored s) -> s.candidate.getCard().isSuperLike()).reversed()
            .thenComparing(Comparator.comparing((Scored s) -> s.candidate.isBoosted()).reversed())
            .thenComparing(Comparator.comparing((Scored s) -> s.candidate.isPlatinum()).reversed())
            .thenComparing(Comparator.comparingInt((Scored s) -> s.total()).reversed())
            .thenComparingInt(s -> s.candidate.getCard().getUserId());


    /** 후보를 순위대로 정렬해 앞에서 size명의 카드만 돌려준다 */
    public List<UserResponse> rank(int viewerId, List<RecommendCandidateVO> candidates, int size) {

        long now = System.currentTimeMillis();
        long today = LocalDate.now().toEpochDay();

        List<Scored> ranked = candidates.stream()
                .map(candidate -> score(viewerId, candidate, now, today))
                .sorted(ORDER)
                .limit(size)
                .collect(Collectors.toList());

        logRanking(viewerId, candidates.size(), ranked);

        return ranked.stream()
                .map(scored -> scored.candidate.getCard())
                .collect(Collectors.toList());
    }


    /**
     * 오늘의 추천: 우선순위(슈퍼 좋아요 / 부스트 / 플래티넘) 없이 점수만으로 상위 size명
     * 추천 이유를 만들 수 있도록 후보(겹치는 관심사 수 등)를 그대로 돌려준다
     */
    public List<RecommendCandidateVO> pickBest(int viewerId, List<RecommendCandidateVO> candidates, int size) {

        long now = System.currentTimeMillis();
        long today = LocalDate.now().toEpochDay();

        return candidates.stream()
                .map(candidate -> score(viewerId, candidate, now, today))
                .sorted(Comparator.comparingInt((Scored s) -> s.total()).reversed()
                        .thenComparingInt(s -> s.candidate.getCard().getUserId()))
                .limit(size)
                .map(scored -> scored.candidate)
                .collect(Collectors.toList());
    }


    /* ================================================================
       점수 항목
       ================================================================ */

    private Scored score(int viewerId, RecommendCandidateVO candidate, long now, long today) {

        Scored scored = new Scored(candidate);

        scored.activity = activityScore(candidate.getLastLoginAt(), now);
        scored.newcomer = newcomerScore(candidate.getCreatedAt(), now);
        scored.photo = photoScore(candidate.getCard());
        scored.interest = commonInterestScore(candidate.getCommonInterests());
        scored.random = dailyRandom(viewerId, candidate.getCard().getUserId(), today);

        return scored;
    }

    private int activityScore(Date lastLoginAt, long now) {

        if (lastLoginAt == null) {
            return 0;
        }

        long days = (now - lastLoginAt.getTime()) / DAY_MILLIS;

        if (days < 1) {
            return ACTIVE_1_DAY;
        }
        if (days < 7) {
            return ACTIVE_7_DAYS;
        }
        if (days < 30) {
            return ACTIVE_30_DAYS;
        }
        return 0;
    }

    private int newcomerScore(Date createdAt, long now) {

        boolean newcomer = createdAt != null
                && now - createdAt.getTime() < NEWCOMER_DAYS * DAY_MILLIS;

        return newcomer ? NEWCOMER : 0;
    }

    private int photoScore(UserResponse card) {
        return (card.getPhotoUrl() != null) ? HAS_PHOTO : 0;
    }

    private int commonInterestScore(int commonInterests) {
        return Math.min(commonInterests * PER_COMMON_INTEREST, MAX_COMMON_INTEREST);
    }

    /**
     * 0 ~ MAX_RANDOM (보는 사람, 상대, 날짜가 같으면 항상 같은 값)
     * 새로고침해도 순서가 흔들리지 않고, 날이 바뀌거나 보는 사람이 다르면 달라진다.
     */
    private int dailyRandom(int viewerId, int userId, long today) {

        long h = viewerId * 1_000_003L + userId;
        h = h * 1_000_003L + today;

        // 비슷한 입력이 비슷한 값이 되지 않도록 비트를 섞는다 (MurmurHash3 마무리 단계)
        h ^= (h >>> 33);
        h *= 0xff51afd7ed558ccdL;
        h ^= (h >>> 33);
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= (h >>> 33);

        return (int) Math.floorMod(h, (long) (MAX_RANDOM + 1));
    }


    /* ================================================================
       로그 (DEBUG)
       ================================================================ */

    /*
       추천 순위 - viewerId: 10, 후보 7명 중 5명
         1. userId=4    [슈퍼좋아요]  점수  12 = 접속  0 + 신규  0 + 사진  0 + 관심사  0 + 랜덤 12
         2. userId=6    [일반]       점수  71 = 접속 25 + 신규 20 + 사진 15 + 관심사  0 + 랜덤 11
    */
    private void logRanking(int viewerId, int candidateCount, List<Scored> ranked) {

        if (!log.isDebugEnabled()) {
            return;
        }

        StringBuilder sb = new StringBuilder();

        sb.append("추천 순위 - viewerId: ").append(viewerId)
          .append(", 후보 ").append(candidateCount).append("명 중 ").append(ranked.size()).append("명");

        for (int i = 0; i < ranked.size(); i++) {

            Scored s = ranked.get(i);

            sb.append(String.format("%n  %2d. userId=%-5d %-8s 점수 %3d = 접속 %2d + 신규 %2d + 사진 %2d + 관심사 %2d + 랜덤 %2d",
                    i + 1,
                    s.candidate.getCard().getUserId(),
                    s.group(),
                    s.total(),
                    s.activity, s.newcomer, s.photo, s.interest, s.random));
        }

        log.debug(sb);
    }


    /** 후보 + 항목별 점수 */
    private static class Scored {

        private final RecommendCandidateVO candidate;

        private int activity;
        private int newcomer;
        private int photo;
        private int interest;
        private int random;

        Scored(RecommendCandidateVO candidate) {
            this.candidate = candidate;
        }

        int total() {
            return activity + newcomer + photo + interest + random;
        }

        /** 로그에 보여 줄 우선순위 묶음 */
        String group() {

            if (candidate.getCard().isSuperLike()) {
                return "[슈퍼좋아요]";
            }
            if (candidate.isBoosted()) {
                return "[부스트]";
            }
            if (candidate.isPlatinum()) {
                return "[플래티넘]";
            }
            return "[일반]";
        }
    }
}
