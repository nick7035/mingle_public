package com.mingle.service;

import org.springframework.web.multipart.MultipartFile;

import com.mingle.dto.ChatFileUploadResponse;

public interface ChatFileService {

    /**
     * 채팅 사진 / 동영상 임시 저장 (참여 중인 ACTIVE 매칭만)
     * 실제 전송(메시지 저장)은 ChatMessageService가 tempFileName을 chat 폴더로 옮기면서 확정한다
     */
    ChatFileUploadResponse upload(int userId, int matchId, MultipartFile file);
}
