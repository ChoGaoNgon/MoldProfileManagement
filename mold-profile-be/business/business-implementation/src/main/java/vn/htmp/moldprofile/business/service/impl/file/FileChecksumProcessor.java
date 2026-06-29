package vn.htmp.moldprofile.business.service.impl.file;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.generator.FileEntityCriteria;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EFileStatus;
import vn.htmp.moldprofile.framework.storage.FileStorageService;
import vn.htmp.moldprofile.persistence.dao.generator.FileEntityMapper;

import java.io.InputStream;
import java.nio.file.Files;
import java.security.MessageDigest;

/**
 * Pha 2 (bất đồng bộ) của upload file 2 pha dùng chung cho CAD + Documents:
 * PROCESSING → checksum SHA-256 → READY | FAILED.
 *
 * <p>Bean TÁCH BIỆT khỏi service caller để @Async qua AOP proxy có hiệu lực.
 * Nếu để process() trong service caller và gọi this.process() thì Spring KHÔNG bọc proxy
 * → @Async bị bỏ qua, checksum chạy trên thread gọi (vi phạm 2-phase upload).</p>
 *
 * <p>Hiện tính checksum SHA-256. Thumbnail / 3D-metadata cắm vào đây ở slice 3D (P6).</p>
 */
@Slf4j
@Component
@AllArgsConstructor
public class FileChecksumProcessor {

    private final FileEntityMapper fileMapper;
    private final FileStorageService storage;

    /**
     * Xử lý hậu-upload: cập nhật status PROCESSING → tính checksum → READY hoặc FAILED.
     * Gọi qua proxy nên @Async hoạt động đúng — KHÔNG gọi nội bộ (this.process()).
     *
     * @param fileId ID của row files cần xử lý (đã tồn tại trong DB sau pha 1)
     */
    @Async("fileUploadExecutor")
    public void process(Long fileId) {
        FileEntityCriteria c = new FileEntityCriteria();
        c.createCriteria()
                .andIdEqualTo(fileId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        FileEntity f = fileMapper.selectOneByExample(c);
        if (f == null) {
            log.warn("FileProcessSkipped fileId={} reason=not-found-or-deleted", fileId);
            return;
        }

        setStatus(fileId, EFileStatus.PROCESSING, null, null);

        try {
            String checksum = sha256Hex(f.getStoragePath());
            setStatus(fileId, EFileStatus.READY, checksum, null);
            log.info("FileProcessReady fileId={} size={}", fileId, f.getSizeBytes());
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            setStatus(fileId, EFileStatus.FAILED, null, msg);
            log.error("FileProcessFailed fileId={} error={}", fileId, msg);
        }
    }

    /** Tính SHA-256 hex của file tại relativePath, đọc streaming để không giữ toàn bộ nội dung trong RAM. */
    private String sha256Hex(String relativePath) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = Files.newInputStream(storage.resolve(relativePath))) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
        }
        StringBuilder sb = new StringBuilder(64);
        for (byte b : md.digest()) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /** Patch trạng thái row files; checksum/error null không ghi đè field. */
    private void setStatus(Long fileId, EFileStatus status, String checksum, String error) {
        FileEntity patch = new FileEntity();
        patch.setId(fileId);
        patch.setStatus(status.getCode());
        if (checksum != null) {
            patch.setChecksum(checksum);
        }
        if (error != null) {
            // Giới hạn 1000 ký tự theo định nghĩa cột error_message TEXT — cắt để tránh log dài.
            patch.setErrorMessage(error.length() > 1000 ? error.substring(0, 1000) : error);
        }
        fileMapper.updateByPrimaryKeySelective(patch);
    }
}
