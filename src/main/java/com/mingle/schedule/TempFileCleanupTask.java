package com.mingle.schedule;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Date;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.mingle.type.UploadDir;

import lombok.extern.log4j.Log4j;

/**
 * 임시 업로드 파일 정리
 *
 * 사진을 올려 두고 가입 / 수정을 끝내지 않으면 temp 폴더에 파일만 남는다.
 * 하루에 한 번 오래된 것을 지운다. (root-context.xml의 task:annotation-driven)
 */
@Component
@Log4j
public class TempFileCleanupTask {

    /** 임시 업로드 폴더 */
    private static final String TEMP_DIR = UploadDir.TEMP.getDir();

    /** 이 시간이 지난 임시 파일은 지운다 */
    private static final long KEEP_HOURS = 24;

    // 매일 새벽 3시
    @Scheduled(cron = "0 0 3 * * *")
    public void deleteOldTempFiles() {

        File tempDir = new File(TEMP_DIR);

        if (!tempDir.exists()) {
            return;
        }

        File[] files = tempDir.listFiles();

        if (files == null) {
            return;
        }

        long limit = new Date().getTime() - (KEEP_HOURS * 60 * 60 * 1000);
        int deleted = 0;

        for (File file : files) {
            try {
                BasicFileAttributes attributes =
                        Files.readAttributes(file.toPath(), BasicFileAttributes.class);

                if (attributes.creationTime().toMillis() < limit && file.delete()) {
                    deleted++;
                }

            } catch (Exception e) {
                // 한 파일이 실패해도 나머지는 계속 지운다
                log.warn("임시 파일 정리 실패: " + file.getName(), e);
            }
        }

        log.info("임시 파일 정리 - " + deleted + "개 삭제");
    }
}
