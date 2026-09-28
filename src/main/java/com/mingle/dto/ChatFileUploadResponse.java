package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 채팅 파일 업로드 응답
 *
 * temp 폴더에 올려 두고 미리보기만 보여 준다. 실제 전송은 tempFileName을
 * /app/chat/send로 보내야 하고, 그때 서버가 chat 폴더로 옮긴다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatFileUploadResponse {

    private String tempFileName; // /app/chat/send로 보낼 때 쓴다
    private String url;          // /uploads/temp/{파일명} (미리보기용)
    private String messageType;  // IMAGE / VIDEO
}
