package com.mingle.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service("badWordFilterService")
public class BadWordFilterServiceImpl implements BadWordFilterService, InitializingBean {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 비속어 패턴들을 상시 보관할 인메모리 캐시
    private final List<Pattern> compiledPatterns = new ArrayList<>();

    // 1. 스프링 컨테이너가 켜지고 의존성 주입이 완료된 직후 실행되는 메서드
    @Override
    public void afterPropertiesSet() throws Exception {
        // [자동화 1단계] DB가 비어있는 상태라면 JSON 파일을 읽어 DB에 데이터를 집어넣습니다.
        checkAndMigrateJsonData();

        // [자동화 2단계] 채워진 DB로부터 데이터를 긁어와 서버 메모리에 올립니다.
        loadBadWordsFromDb();
    }

    /**
     * 실무형 데이터 자동 이관(Migration) 로직
     */
    private void checkAndMigrateJsonData() {
        try {
            // 현재 테이블에 등록된 비속어 개수를 셉니다.
            Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM bad_words", Integer.class);

            // 데이터가 아예 없을 때만 최초 1회 JSON 파일 불러오기를 수행합니다.
            if (count != null && count == 0) {
                System.out.println("[Migration] DB 비속어 테이블이 비어있습니다. 자동 마이그레이션을 시작합니다...");

                // src/main/resources/badwords.json 파일을 읽어옵니다.
                ClassPathResource resource = new ClassPathResource("badwords.json");

                try (InputStream is = resource.getInputStream()) {
                    ObjectMapper objectMapper = new ObjectMapper();

                    // JSON 데이터 분석 구조 구축
                    JsonNode rootNode = objectMapper.readTree(is);
                    JsonNode badwordsArray = rootNode.get("badwords");

                    if (badwordsArray != null && badwordsArray.isArray()) {
                        String insertSql = "INSERT INTO bad_words (word) VALUES (?)";
                        int insertedCount = 0;

                        // JSON 배열 안의 600여 개 단어를 순회하며 DB에 주입합니다.
                        for (JsonNode node : badwordsArray) {
                            String word = node.asText().trim();
                            if (!word.isEmpty()) {
                                try {
                                    jdbcTemplate.update(insertSql, word);
                                    insertedCount++;
                                } catch (Exception e) {
                                    // 오라클 DB의 UNIQUE 제약조건 등으로 중복 에러가 발생해도 중단 없이 다음 단어로 진행합니다.
                                }
                            }
                        }
                        System.out.println("[Migration] 자동 데이터 이관 성공! 총 " + insertedCount + "개 단어가 오라클 DB에 저장되었습니다.");
                    }
                }
            } else {
                System.out.println("[Migration] 이미 DB에 " + count + "개의 비속어 데이터가 존재하므로 JSON 이관을 건너뜁니다.");
            }
        } catch (Exception e) {
            System.err.println("[Migration ERROR] 비속어 마이그레이션 실패: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * DB의 비속어를 읽어와 정규식 패턴으로 인메모리 캐싱하는 로직
     */
    private void loadBadWordsFromDb() {
        String sql = "SELECT word FROM bad_words";
        List<String> badWords = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("word"));

        compiledPatterns.clear();
        for (String word : badWords) {
            StringBuilder patternBuilder = new StringBuilder();
            char[] chars = word.toCharArray();

            for (int i = 0; i < chars.length; i++) {
                patternBuilder.append(Pattern.quote(String.valueOf(chars[i])));
                if (i < chars.length - 1) {
                    // 글자 사이에 들어오는 변칙 공백/특수문자 잡기 정규식 패턴 구축
                    patternBuilder.append("([\\s_\\.\\-\\*]*)");
                }
            }
            compiledPatterns.add(Pattern.compile(patternBuilder.toString(), Pattern.CASE_INSENSITIVE));
        }
        System.out.println("====== [필터 시스템] 오라클 DB 기반 비속어 캐싱 완료! 총 개수: " + compiledPatterns.size() + " ======");
    }

    /**
     * 본문 텍스트를 마스킹하는 비즈니스 메서드
     */
    @Override
    public String filterText(String inputText) {
        if (inputText == null || inputText.isEmpty()) {
            return inputText;
        }

        String resultText = inputText;
        for (Pattern pattern : compiledPatterns) {
            Matcher matcher = pattern.matcher(resultText);

            StringBuilder sb = new StringBuilder();
            while (matcher.find()) {
                String matchedStr = matcher.group();
                String mask = "*".repeat(matchedStr.length());
                matcher.appendReplacement(sb, Matcher.quoteReplacement(mask));
            }
            matcher.appendTail(sb);
            resultText = sb.toString();
        }
        return resultText;
    }

    @Override
    public void reloadFilter() {
        loadBadWordsFromDb();
    }

    @Override
    public boolean hasBadWord(String inputText) {
        if (inputText == null || inputText.isEmpty()) {
            return false;
        }
        for (Pattern pattern : compiledPatterns) {
            Matcher matcher = pattern.matcher(inputText);
            if (matcher.find()) {
                return true; // 변칙 공백이나 욕설이 단 하나라도 포착되면 즉시 차단 신호(true) 반납
            }
        }
        return false;
    }
}
