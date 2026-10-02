package com.mingle.service;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.mingle.dto.ChatFileUploadResponse;
import com.mingle.type.UploadFileType;
import com.mingle.util.StoredFile;
import com.mingle.mapper.BlockMapper;
import com.mingle.mapper.MatchMapper;
import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class ChatFileServiceImpl implements ChatFileService {

    @Autowired
    private MatchService matchService;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private MatchMapper matchMapper;

    @Autowired
    private BlockMapper blockMapper;

    @Autowired
    private UserService userService;

    @Override
    public ChatFileUploadResponse upload(int userId, int matchId, MultipartFile file) {

        // 참여 중인 ACTIVE 채팅방만 (아니면 404 / 409)
        matchService.checkActiveParticipant(matchId, userId);

        int partnerId = matchMapper.selectPartnerId(matchId, userId);

        // 정지된 상대에게는 업로드 불가
        if (userService.isSuspended(partnerId)) {
            throw new IllegalArgumentException("정지된 유저입니다.");
        }

        // 상대가 나를 차단했으면 업로드 불가

        if (blockMapper.existsBlock(partnerId, userId) > 0) {
            throw new IllegalArgumentException("상대방의 설정에 의해 메시지를 보낼 수 없습니다.");
        }

        // 내가 차단한 상대에게도 업로드 불가
        if (blockMapper.existsBlock(userId, partnerId) > 0) {
            throw new IllegalArgumentException("차단한 계정이기에 메시지를 보낼 수 없습니다.");
        }

        // 전송 버튼을 눌러야 실제로 보내지므로 temp에 두고, 보낼 때 chat 폴더로 옮긴다
        StoredFile stored = fileStorageService.saveTemp(
                file,
                Arrays.asList(UploadFileType.IMAGE, UploadFileType.VIDEO));

        log.info("채팅 파일 임시 업로드 - matchId: " + matchId
                + ", userId: " + userId
                + ", file: " + stored.getFileName());

        // 메시지 종류는 파일 종류를 그대로 쓴다 (IMAGE / VIDEO)
        return new ChatFileUploadResponse(stored.getFileName(), stored.getUrl(), stored.getType().name());
    }
}
