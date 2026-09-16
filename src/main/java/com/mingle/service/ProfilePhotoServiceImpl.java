package com.mingle.service;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.mingle.dto.TempUploadResponse;
import com.mingle.mapper.UserMapper;
import com.mingle.vo.UserPhotoVO;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class ProfilePhotoServiceImpl implements ProfilePhotoService {

    /** 저장 위치 (servlet-context.xml의 /uploads/** 매핑과 맞춰야 함) */
    private static final String TEMP_DIR = "C:/upload/temp/";
    private static final String TEMP_URL = "/uploads/temp/";

    private static final String PROFILE_DIR = "C:/upload/profile/";
    private static final String PROFILE_URL = "/uploads/profile/";

    // html, svg 등은 브라우저에서 스크립트가 실행될 수 있어 받지 않는다
    private static final List<String> IMAGE_EXTENSIONS = Arrays.asList("jpg", "jpeg", "png", "gif", "webp");

    /** saveTemp가 만드는 파일명 형식 (경로 조작을 막기 위해 되돌려받은 이름도 이 형식만 허용) */
    private static final Pattern TEMP_FILE_NAME = Pattern.compile("^[0-9a-f]{32}\\.[a-z0-9]{2,5}$");

    @Autowired
    private UserMapper userMapper;

    @Override
    public TempUploadResponse saveTemp(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("파일이 비어 있습니다.");
        }

        // 확장자와 Content-Type이 둘 다 맞아야 허용 (Content-Type은 클라이언트가 바꿀 수 있음)
        String ext = extractExtension(file.getOriginalFilename());
        String contentType = (file.getContentType() == null) ? "" : file.getContentType();

        if (!IMAGE_EXTENSIONS.contains(ext) || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("사진은 jpg, png, gif, webp만 올릴 수 있습니다.");
        }

        // 원본 파일명은 쓰지 않는다 (한글/공백, 경로 조작 문제)
        String tempFileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        File dir = createDir(TEMP_DIR);

        try {
            file.transferTo(new File(dir, tempFileName));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        return new TempUploadResponse(tempFileName, TEMP_URL + tempFileName);
    }

    @Override
    @Transactional
    public void addPhotos(int userId, List<String> tempFileNames) {

        if (tempFileNames == null || tempFileNames.isEmpty()) {
            return;
        }

        int count = userMapper.countPhotos(userId);
        int displayOrder = userMapper.selectMaxDisplayOrder(userId);

        for (String tempFileName : tempFileNames) {

            if (tempFileName == null || tempFileName.trim().isEmpty()) {
                continue;
            }

            // saveTemp가 만든 이름만 허용 (../ 같은 경로가 들어오는 것을 막는다)
            if (!TEMP_FILE_NAME.matcher(tempFileName).matches()) {
                throw new IllegalArgumentException("잘못된 사진입니다.");
            }

            if (count >= MAX_PHOTOS) {
                throw new IllegalArgumentException("사진은 " + MAX_PHOTOS + "장까지 등록할 수 있습니다.");
            }

            moveToProfile(tempFileName);

            count++;
            displayOrder++;

            // 사진이 하나도 없던 회원이면 첫 장이 대표 (uk_photos_primary는 회원당 한 장만 허용)
            int isPrimary = (count == 1) ? 1 : 0;

            userMapper.insertProfilePhoto(userId, PROFILE_URL + tempFileName, isPrimary, displayOrder);
        }

        log.info("프로필 사진 등록 - userId: " + userId + ", 총 " + count + "장");
    }

    @Override
    @Transactional
    public void deletePhoto(int userId, int photoId) {

        UserPhotoVO photo = userMapper.selectPhoto(photoId, userId);

        if (photo == null) {
            throw new IllegalArgumentException("삭제할 사진을 찾을 수 없습니다.");
        }

        userMapper.deletePhoto(photoId, userId);

        // 대표 사진을 지웠으면 남은 사진 중 첫 장을 대표로 (카드에 사진이 안 나오는 것을 막는다)
        if (photo.getIsPrimary() == 1) {

            List<UserPhotoVO> rest = userMapper.selectPhotos(userId);

            if (!rest.isEmpty()) {
                userMapper.updatePhotoPrimary(rest.get(0).getId(), userId);
            }
        }

        deleteFile(PROFILE_DIR + fileNameOf(photo.getPhotoUrl()));

        log.info("프로필 사진 삭제 - userId: " + userId + ", photoId: " + photoId);
    }

    @Override
    @Transactional
    public void setPrimaryPhoto(int userId, int photoId) {

        if (userMapper.selectPhoto(photoId, userId) == null) {
            throw new IllegalArgumentException("사진을 찾을 수 없습니다.");
        }

        // 기존 대표를 해제한 뒤 지정 (같은 트랜잭션이라 대표가 둘인 상태가 생기지 않는다)
        userMapper.clearPrimaryPhoto(userId);
        userMapper.updatePhotoPrimary(photoId, userId);
    }

    /** temp 폴더의 파일을 profile 폴더로 옮긴다 */
    private void moveToProfile(String tempFileName) {

        File source = new File(TEMP_DIR, tempFileName);

        if (!source.exists()) {
            throw new IllegalArgumentException("사진을 다시 올려 주세요. (임시 파일이 없습니다)");
        }

        File target = new File(createDir(PROFILE_DIR), tempFileName);

        try {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private File createDir(String path) {

        File dir = new File(path);

        if (!dir.exists() && !dir.mkdirs()) {
            throw new UncheckedIOException(new IOException("업로드 폴더를 만들 수 없습니다: " + path));
        }
        return dir;
    }

    /** 파일 삭제 실패는 화면 동작을 막지 않는다 (DB에서는 이미 지워졌음) */
    private void deleteFile(String path) {

        File file = new File(path);

        if (file.exists() && !file.delete()) {
            log.warn("프로필 사진 파일 삭제 실패: " + path);
        }
    }

    /** "/uploads/profile/abc.jpg" → "abc.jpg" */
    private String fileNameOf(String photoUrl) {

        if (photoUrl == null) {
            return "";
        }
        return photoUrl.substring(photoUrl.lastIndexOf('/') + 1);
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
