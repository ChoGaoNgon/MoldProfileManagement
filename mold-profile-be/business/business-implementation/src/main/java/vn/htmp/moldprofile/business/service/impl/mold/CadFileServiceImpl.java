package vn.htmp.moldprofile.business.service.impl.mold;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.impl.file.FileChecksumProcessor;
import vn.htmp.moldprofile.business.service.mold.CadFileService;
import vn.htmp.moldprofile.dto.mold.cad.response.CadFileView;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.generator.FileEntityCriteria;
import vn.htmp.moldprofile.entity.generator.MoldCadFile;
import vn.htmp.moldprofile.entity.generator.MoldCadFileCriteria;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.framework.constants.CadFile;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EFileStatus;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.framework.storage.FileStorageService;
import vn.htmp.moldprofile.persistence.dao.custom.CustomCadFileMapper;
import vn.htmp.moldprofile.persistence.dao.generator.FileEntityMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldCadFileMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Triển khai upload CAD 2 pha:
 * - Pha 1 (@Transactional): validate → lưu file → tạo row files(STORED) → link mold_cad_files.
 * - Pha 2 (FileChecksumProcessor @Async): PROCESSING → SHA-256 checksum → READY | FAILED.
 */
@Slf4j
@Service
@AllArgsConstructor
public class CadFileServiceImpl extends AbstractBaseService implements CadFileService {

    private final FileEntityMapper fileMapper;
    private final MoldCadFileMapper moldCadFileMapper;
    private final CustomCadFileMapper customCadFileMapper;
    private final MoldMapper moldMapper;
    private final FileStorageService storage;
    /**
     * Bean tách biệt để @Async qua AOP proxy có hiệu lực.
     * KHÔNG gọi this.process() — self-invocation bỏ qua proxy, phá 2-phase.
     */
    private final FileChecksumProcessor processor;

    @Override
    @Transactional
    public CadFileView upload(Long moldId, MultipartFile file) {
        ensureMoldExists(moldId);

        // Lấy tên gốc an toàn; tách phần mở rộng thủ công để không phụ thuộc commons-io runtime.
        String original = StringUtils.defaultIfBlank(file.getOriginalFilename(), "unnamed");
        int dotIdx = original.lastIndexOf('.');
        String extLower = (dotIdx >= 0 && dotIdx < original.length() - 1)
                ? original.substring(dotIdx + 1).toLowerCase()
                : "";

        if (!CadFile.ALLOWED_EXT.contains(extLower)) {
            throw new ServiceException(HttpStatus.BAD_REQUEST,
                    "Định dạng CAD không hỗ trợ: ." + extLower
                    + ". Cho phép: " + CadFile.ALLOWED_EXT);
        }
        if (file.getSize() > CadFile.MAX_SIZE_BYTES) {
            throw new ServiceException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "File vượt giới hạn 200MB (size=" + file.getSize() + ")");
        }

        String uuid = UUID.randomUUID().toString();
        String relativePath = "mold_cad/" + moldId + "/" + uuid + "." + extLower;

        long written;
        try (InputStream in = file.getInputStream()) {
            written = storage.store(relativePath, in);
        } catch (IOException e) {
            throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Lưu file thất bại: " + e.getMessage());
        }

        FileEntity f = new FileEntity();
        f.setOriginalName(original);
        f.setStoragePath(relativePath);
        // ext lưu HOA theo spec §4.3 — renderer key ở FE bám vào giá trị HOA.
        f.setExt(extLower.toUpperCase());
        f.setContentType(file.getContentType());
        f.setSizeBytes(written);
        f.setStatus(EFileStatus.STORED.getCode());
        f.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        fileMapper.insertSelective(f);

        MoldCadFile link = new MoldCadFile();
        link.setMoldId(moldId);
        link.setFileId(f.getId());
        link.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        moldCadFileMapper.insertSelective(link);

        log.info("CadUploaded moldId={} fileId={} ext={} size={}", moldId, f.getId(), extLower, written);

        // Kích hoạt pha 2 SAU KHI transaction pha 1 commit. Nếu gọi ngay trong transaction,
        // thread @Async (transaction khác) đọc row chưa commit → null → file kẹt STORED.
        triggerProcessingAfterCommit(f.getId());

        return CadFileView.of(f);
    }

    /**
     * Gọi processor pha 2 sau khi transaction hiện tại commit (đảm bảo row files đã hiện hữu cho
     * thread async). Ngoài transaction (vd reprocess) thì gọi trực tiếp.
     */
    private void triggerProcessingAfterCommit(Long fileId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    processor.process(fileId);
                }
            });
        } else {
            processor.process(fileId);
        }
    }

    @Override
    public List<CadFileView> list(Long moldId) {
        ensureMoldExists(moldId);
        return customCadFileMapper.findByMold(moldId).stream()
                .map(CadFileView::of)
                .collect(Collectors.toList());
    }

    @Override
    public CadFileView status(Long fileId) {
        return CadFileView.of(findActiveFileOrThrow(fileId));
    }

    @Override
    public Resource download(Long fileId) {
        FileEntity f = findActiveFileOrThrow(fileId);
        return new PathResource(storage.resolve(f.getStoragePath()));
    }

    @Override
    public void reprocess(Long fileId) {
        // Kiểm tra tồn tại trước; không re-upload — chỉ kích hoạt lại pha 2 trên file đã lưu.
        findActiveFileOrThrow(fileId);
        log.info("CadReprocess fileId={}", fileId);
        processor.process(fileId);
    }

    @Override
    @Transactional
    public void delete(Long fileId) {
        findActiveFileOrThrow(fileId);

        // Soft-delete bản ghi file. File vật lý dọn bằng job P6 (open-item #3).
        FileEntity fp = new FileEntity();
        fp.setId(fileId);
        fp.setDelFlag(EDeleteFlag.DELETED.getCode());
        fileMapper.updateByPrimaryKeySelective(fp);

        // Soft-delete link mold_cad_files tương ứng.
        MoldCadFileCriteria linkCriteria = new MoldCadFileCriteria();
        linkCriteria.createCriteria()
                .andFileIdEqualTo(fileId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        MoldCadFile linkPatch = new MoldCadFile();
        linkPatch.setDelFlag(EDeleteFlag.DELETED.getCode());
        moldCadFileMapper.updateByExampleSelective(linkPatch, linkCriteria);

        log.info("CadDeleted fileId={}", fileId);
    }

    /** Kiểm tra khuôn tồn tại và active; 404 nếu không có. */
    private void ensureMoldExists(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria()
                .andMoldIdEqualTo(moldId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (moldMapper.countByExample(c) == 0) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
        }
    }

    /** Tìm file active; 404 nếu không tồn tại hoặc đã xóa mềm. */
    private FileEntity findActiveFileOrThrow(Long fileId) {
        FileEntityCriteria c = new FileEntityCriteria();
        c.createCriteria()
                .andIdEqualTo(fileId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        FileEntity f = fileMapper.selectOneByExample(c);
        if (f == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "File not found: " + fileId);
        }
        return f;
    }
}
