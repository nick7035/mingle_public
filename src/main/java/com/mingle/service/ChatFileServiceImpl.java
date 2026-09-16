package com.mingle.service;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.mingle.dto.ChatFileUploadResponse;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class ChatFileServiceImpl implements ChatFileService {

    /** 저장 위치 (servlet-context.xml의 /uploads/chat/** 매핑과 맞춰야 함) */
    private static final String UPLOAD_DIR = "C:/upload/chat/";
    private static final String UPLOAD_URL = "/uploads/chat/";

    // 확장자 화이트리스트: html, svg 등은 브라우저에서 스크립트가 실행될 수 있어 받지 않는다
    private static final List<String> IMAGE_EXTENSIONS = Arrays.asList("jpg", "jpeg", "png", "gif", "webp");
    private static final List<String> VIDEO_EXTENSIONS = Arrays.asList("mp4", "webm", "mov");

    @Autowired
    private MatchService matchService;

    @Override
    public ChatFileUploadResponse upload(int userId, int matchId, MultipartFile file) {

        // 참여 중인 ACTIVE 채팅방만 (아니면 404 / 409)
        matchService.checkActiveParticipant(matchId, userId);

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("파일이 비어 있습니다.");
        }

        // 확장자와 Content-Type이 둘 다 맞아야 허용 (Content-Type은 클라이언트가 바꿀 수 있음)
        String ext = extractExtension(file.getOriginalFilename());
        String contentType = (file.getContentType() == null) ? "" : file.getContentType();

        String messageType;
        if (IMAGE_EXTENSIONS.contains(ext) && contentType.startsWith("image/")) {
            messageType = "IMAGE";
        } else if (VIDEO_EXTENSIONS.contains(ext) && contentType.startsWith("video/")) {
            messageType = "VIDEO";
        } else {
            throw new IllegalArgumentException("사진(jpg, png, gif, webp) 또는 동영상(mp4, webm, mov)만 보낼 수 있습니다.");
        }

        File dir = new File(UPLOAD_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new UncheckedIOException(new IOException("업로드 폴더를 만들 수 없습니다: " + UPLOAD_DIR));
        }

        // 원본 파일명은 쓰지 않는다 (한글/공백, 경로 조작 문제)
        String savedName = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        try {
            file.transferTo(new File(dir, savedName));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        log.info("채팅 파일 업로드 - matchId: " + matchId + ", userId: " + userId + ", file: " + savedName);

        return new ChatFileUploadResponse(UPLOAD_URL + savedName, messageType);
    }

    /** 소문자 확장자, 없으면 빈 문자열 */
    private String extractExtension(String originalFilename) {

        if (originalFilename == null) {
            return "";
        }

        int dot = originalFilename.lastIndexOf('.');
        return (dot == -1) ? "" : originalFilename.substring(dot + 1).toLowerCase();
    }
}
