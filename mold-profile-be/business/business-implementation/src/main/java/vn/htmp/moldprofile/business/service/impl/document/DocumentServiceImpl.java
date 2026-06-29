package vn.htmp.moldprofile.business.service.impl.document;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.document.DocumentService;
import vn.htmp.moldprofile.business.service.impl.file.FileChecksumProcessor;
import vn.htmp.moldprofile.dto.document.dxo.AddVersionDxo;
import vn.htmp.moldprofile.dto.document.dxo.CreateDocumentDxo;
import vn.htmp.moldprofile.dto.document.dxo.UpdateDocumentDxo;
import vn.htmp.moldprofile.dto.document.response.DocumentDetailResponse;
import vn.htmp.moldprofile.dto.document.response.DocumentView;
import vn.htmp.moldprofile.dto.document.response.VersionView;
import vn.htmp.moldprofile.entity.generator.Document;
import vn.htmp.moldprofile.entity.generator.DocumentCriteria;
import vn.htmp.moldprofile.entity.generator.DocumentVersion;
import vn.htmp.moldprofile.entity.generator.DocumentVersionCriteria;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.generator.MasterData;
import vn.htmp.moldprofile.entity.generator.MasterDataCriteria;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.framework.constants.DocFile;
import vn.htmp.moldprofile.framework.constants.MasterDataCategory;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EFileStatus;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.entity.projection.DocumentListRow;
import vn.htmp.moldprofile.framework.storage.FileStorageService;
import vn.htmp.moldprofile.persistence.dao.custom.CustomDocumentMapper;
import vn.htmp.moldprofile.persistence.dao.generator.DocumentMapper;
import vn.htmp.moldprofile.persistence.dao.generator.DocumentVersionMapper;
import vn.htmp.moldprofile.persistence.dao.generator.FileEntityMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MasterDataMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Triển khai Thư viện tài liệu chung — upload 2 pha + versioning.
 * Pha 1 (@Transactional): validate + lưu file + tạo row files(STORED) + tạo document_versions.
 * Pha 2 (FileChecksumProcessor @Async, sau commit): PROCESSING → SHA-256 → READY | FAILED.
 */
@Slf4j
@Service
@AllArgsConstructor
public class DocumentServiceImpl extends AbstractBaseService implements DocumentService {

    private final DocumentMapper documentMapper;
    private final DocumentVersionMapper versionMapper;
    private final CustomDocumentMapper customDocumentMapper;
    private final FileEntityMapper fileMapper;
    private final FileStorageService storage;
    /**
     * Bean tách biệt để @Async qua AOP proxy có hiệu lực.
     * KHÔNG gọi this.process() — self-invocation bỏ qua proxy, phá 2-phase upload.
     */
    private final FileChecksumProcessor processor;
    /**
     * Dùng để kiểm tra khuôn tồn tại trong ensureMoldExists (giống CadFileServiceImpl).
     */
    private final MoldMapper moldMapper;
    /**
     * Lookup/validate category_id qua master_data:
     * - validate categoryId nhập vào (active, đúng documentCategory) khi tạo/sửa tài liệu;
     * - resolve category_id → label text khi trả DocumentDetailResponse (không qua service list).
     */
    private final MasterDataMapper masterDataMapper;

    @Override
    public List<DocumentView> list() {
        // versionCount đã gộp vào query — không cần gọi thêm per-item (bỏ N+1).
        return customDocumentMapper.findListWithCurrentVersion().stream()
                .map(r -> DocumentView.of(r, r.getVersionCount()))
                .collect(Collectors.toList());
    }

    @Override
    public DocumentDetailResponse get(Long id) {
        Document doc = findActiveOrThrow(id);
        String categoryValue = resolveCategoryValue(doc.getCategoryId());
        List<VersionView> versions = activeVersionsDesc(id).stream()
                .map(v -> VersionView.of(v, fileMapper.selectByPrimaryKey(v.getFileId())))
                .collect(Collectors.toList());
        return DocumentDetailResponse.of(doc, categoryValue, versions);
    }

    @Override
    @Transactional
    public DocumentView create(CreateDocumentDxo dxo) {
        Document doc = new Document();
        doc.setName(dxo.getName());
        // Danh mục chỉ-chọn: categoryId phải là master_data active 'documentCategory' (hoặc null).
        validateCategoryId(dxo.getCategoryId());
        doc.setCategoryId(dxo.getCategoryId());
        // Tài liệu thư viện chung (global): mold_id = null, không gắn theo khuôn nào.
        // Tường minh để tách biệt khỏi tài liệu khuôn (mold_id != null).
        doc.setMoldId(null);
        doc.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        documentMapper.insertSelective(doc);

        Long fileId = storeFile(doc.getId(), dxo.getFile());
        createVersion(doc.getId(), fileId, 1, null);

        log.info("DocumentCreated id={} name={}", doc.getId(), doc.getName());
        // Pha 2 kích hoạt sau khi pha 1 commit để thread async đọc được row đã persist.
        triggerProcessingAfterCommit(fileId);

        // Truy xuất view đơn lẻ — tránh chạy lại toàn bộ list() rồi filter.
        DocumentListRow row = customDocumentMapper.findOneWithCurrentVersion(doc.getId());
        if (row == null) {
            throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Tạo tài liệu thành công nhưng không truy xuất được view: id=" + doc.getId());
        }
        return DocumentView.of(row, row.getVersionCount());
    }

    @Override
    @Transactional
    public VersionView addVersion(AddVersionDxo dxo) {
        findActiveOrThrow(dxo.getDocumentId());
        int next = nextVersionNo(dxo.getDocumentId());
        Long fileId = storeFile(dxo.getDocumentId(), dxo.getFile());
        DocumentVersion v;
        try {
            v = createVersion(dxo.getDocumentId(), fileId, next, dxo.getNote());
        } catch (DuplicateKeyException e) {
            // Hai request đồng thời cùng tính được nextVersionNo → unique index ngăn trùng.
            throw new ServiceException(HttpStatus.CONFLICT,
                    "Phiên bản đang được tạo đồng thời, vui lòng thử lại", "ECONFLICT");
        }

        log.info("DocumentVersionAdded docId={} versionNo={}", dxo.getDocumentId(), next);
        triggerProcessingAfterCommit(fileId);

        return VersionView.of(v, fileMapper.selectByPrimaryKey(fileId));
    }

    @Override
    @Transactional
    public void updateMeta(UpdateDocumentDxo dxo) {
        findActiveOrThrow(dxo.getDocumentId());
        Document patch = new Document();
        patch.setId(dxo.getDocumentId());
        patch.setName(dxo.getName());
        // categoryId != null → validate + set; null giữ nguyên category hiện tại
        // (updateByPrimaryKeySelective bỏ qua null; không force-clear qua selective update).
        if (dxo.getCategoryId() != null) {
            validateCategoryId(dxo.getCategoryId());
            patch.setCategoryId(dxo.getCategoryId());
        }
        documentMapper.updateByPrimaryKeySelective(patch);
        log.info("DocumentUpdated id={}", dxo.getDocumentId());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        findActiveOrThrow(id);

        // Soft-delete tài liệu.
        Document dp = new Document();
        dp.setId(id);
        dp.setDelFlag(EDeleteFlag.DELETED.getCode());
        documentMapper.updateByPrimaryKeySelective(dp);

        // Soft-delete toàn bộ version active của tài liệu cùng lúc.
        DocumentVersionCriteria vc = new DocumentVersionCriteria();
        vc.createCriteria()
                .andDocumentIdEqualTo(id)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        DocumentVersion vPatch = new DocumentVersion();
        vPatch.setDelFlag(EDeleteFlag.DELETED.getCode());
        versionMapper.updateByExampleSelective(vPatch, vc);

        log.info("DocumentDeleted id={}", id);
    }

    @Override
    public Resource download(Long documentId, Long versionId) {
        // Chặn tài liệu khuôn lọt qua route global (mold_id IS NULL gate).
        findActiveOrThrow(documentId);
        DocumentVersion v = findVersionOrThrow(documentId, versionId);
        FileEntity f = fileMapper.selectByPrimaryKey(v.getFileId());
        if (f == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND,
                    "File của version không tồn tại: versionId=" + versionId);
        }
        return new PathResource(storage.resolve(f.getStoragePath()));
    }

    @Override
    public String downloadName(Long documentId, Long versionId) {
        // Chặn tài liệu khuôn lọt qua route global (mold_id IS NULL gate).
        // Trả originalName để Content-Disposition đúng (không phải tên UUID trên đĩa).
        findActiveOrThrow(documentId);
        DocumentVersion v = findVersionOrThrow(documentId, versionId);
        FileEntity f = fileMapper.selectByPrimaryKey(v.getFileId());
        if (f == null || f.getOriginalName() == null) {
            return "document";
        }
        return f.getOriginalName();
    }

    @Override
    public void reprocess(Long documentId, Long versionId) {
        // Chặn tài liệu khuôn lọt qua route global (mold_id IS NULL gate).
        findActiveOrThrow(documentId);
        DocumentVersion v = findVersionOrThrow(documentId, versionId);
        log.info("DocumentReprocess docId={} versionId={}", documentId, versionId);
        // Không trong transaction → gọi trực tiếp (không cần afterCommit).
        processor.process(v.getFileId());
    }

    @Override
    @Transactional
    public void deleteVersion(Long documentId, Long versionId) {
        // Chặn tài liệu khuôn lọt qua route global (mold_id IS NULL gate).
        findActiveOrThrow(documentId);
        DocumentVersion v = findVersionOrThrow(documentId, versionId);
        DocumentVersion vPatch = new DocumentVersion();
        vPatch.setId(v.getId());
        vPatch.setDelFlag(EDeleteFlag.DELETED.getCode());
        versionMapper.updateByPrimaryKeySelective(vPatch);
        log.info("DocumentVersionDeleted docId={} versionId={}", documentId, versionId);
    }

    // ---- Mold-scoped operations ----

    @Override
    public List<DocumentView> listByMold(Long moldId) {
        ensureMoldExists(moldId);
        return customDocumentMapper.findListWithCurrentVersionByMold(moldId).stream()
                .map(r -> DocumentView.of(r, r.getVersionCount()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DocumentView createForMold(Long moldId, CreateDocumentDxo dxo) {
        ensureMoldExists(moldId);
        Document doc = new Document();
        doc.setName(dxo.getName());
        // Danh mục chỉ-chọn: categoryId phải là master_data active 'documentCategory' (hoặc null).
        validateCategoryId(dxo.getCategoryId());
        doc.setCategoryId(dxo.getCategoryId());
        // Gắn tài liệu vào khuôn — khác global library (mold_id IS NULL).
        doc.setMoldId(moldId);
        doc.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        documentMapper.insertSelective(doc);

        Long fileId = storeFile(doc.getId(), dxo.getFile());
        createVersion(doc.getId(), fileId, 1, null);

        log.info("MoldDocumentCreated moldId={} docId={} name={}", moldId, doc.getId(), doc.getName());
        triggerProcessingAfterCommit(fileId);

        DocumentListRow row = customDocumentMapper.findOneWithCurrentVersion(doc.getId());
        if (row == null) {
            throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Tạo tài liệu khuôn thành công nhưng không truy xuất được view: id=" + doc.getId());
        }
        return DocumentView.of(row, row.getVersionCount());
    }

    @Override
    public DocumentDetailResponse getScoped(Long moldId, Long docId) {
        Document doc = findActiveOrThrowScoped(moldId, docId);
        String categoryValue = resolveCategoryValue(doc.getCategoryId());
        List<VersionView> versions = activeVersionsDesc(docId).stream()
                .map(v -> VersionView.of(v, fileMapper.selectByPrimaryKey(v.getFileId())))
                .collect(Collectors.toList());
        return DocumentDetailResponse.of(doc, categoryValue, versions);
    }

    @Override
    @Transactional
    public void updateMetaScoped(Long moldId, UpdateDocumentDxo dxo) {
        findActiveOrThrowScoped(moldId, dxo.getDocumentId());
        Document patch = new Document();
        patch.setId(dxo.getDocumentId());
        patch.setName(dxo.getName());
        // categoryId != null → validate + set; null giữ nguyên category hiện tại.
        if (dxo.getCategoryId() != null) {
            validateCategoryId(dxo.getCategoryId());
            patch.setCategoryId(dxo.getCategoryId());
        }
        documentMapper.updateByPrimaryKeySelective(patch);
        log.info("MoldDocumentUpdated moldId={} docId={}", moldId, dxo.getDocumentId());
    }

    @Override
    @Transactional
    public void deleteScoped(Long moldId, Long docId) {
        findActiveOrThrowScoped(moldId, docId);

        Document dp = new Document();
        dp.setId(docId);
        dp.setDelFlag(EDeleteFlag.DELETED.getCode());
        documentMapper.updateByPrimaryKeySelective(dp);

        // Soft-delete toàn bộ version active của tài liệu khuôn cùng lúc.
        DocumentVersionCriteria vc = new DocumentVersionCriteria();
        vc.createCriteria()
                .andDocumentIdEqualTo(docId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        DocumentVersion vPatch = new DocumentVersion();
        vPatch.setDelFlag(EDeleteFlag.DELETED.getCode());
        versionMapper.updateByExampleSelective(vPatch, vc);

        log.info("MoldDocumentDeleted moldId={} docId={}", moldId, docId);
    }

    @Override
    @Transactional
    public VersionView addVersionScoped(Long moldId, AddVersionDxo dxo) {
        findActiveOrThrowScoped(moldId, dxo.getDocumentId());
        int next = nextVersionNo(dxo.getDocumentId());
        Long fileId = storeFile(dxo.getDocumentId(), dxo.getFile());
        DocumentVersion v;
        try {
            v = createVersion(dxo.getDocumentId(), fileId, next, dxo.getNote());
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // Hai request đồng thời cùng tính được nextVersionNo → unique index ngăn trùng.
            throw new ServiceException(HttpStatus.CONFLICT,
                    "Phiên bản đang được tạo đồng thời, vui lòng thử lại", "ECONFLICT");
        }

        log.info("MoldDocumentVersionAdded moldId={} docId={} versionNo={}", moldId, dxo.getDocumentId(), next);
        triggerProcessingAfterCommit(fileId);

        return VersionView.of(v, fileMapper.selectByPrimaryKey(fileId));
    }

    @Override
    public Resource downloadScoped(Long moldId, Long docId, Long versionId) {
        findActiveOrThrowScoped(moldId, docId);
        DocumentVersion v = findVersionOrThrow(docId, versionId);
        FileEntity f = fileMapper.selectByPrimaryKey(v.getFileId());
        if (f == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND,
                    "File của version không tồn tại: versionId=" + versionId);
        }
        return new PathResource(storage.resolve(f.getStoragePath()));
    }

    @Override
    public String downloadNameScoped(Long moldId, Long docId, Long versionId) {
        // Scope verify trước; trả originalName cho Content-Disposition đúng (không phải tên UUID trên đĩa).
        findActiveOrThrowScoped(moldId, docId);
        DocumentVersion v = findVersionOrThrow(docId, versionId);
        FileEntity f = fileMapper.selectByPrimaryKey(v.getFileId());
        if (f == null || f.getOriginalName() == null) {
            return "document";
        }
        return f.getOriginalName();
    }

    @Override
    public void reprocessScoped(Long moldId, Long docId, Long versionId) {
        findActiveOrThrowScoped(moldId, docId);
        DocumentVersion v = findVersionOrThrow(docId, versionId);
        log.info("MoldDocumentReprocess moldId={} docId={} versionId={}", moldId, docId, versionId);
        // Không trong transaction → gọi trực tiếp (không cần afterCommit).
        processor.process(v.getFileId());
    }

    @Override
    @Transactional
    public void deleteVersionScoped(Long moldId, Long docId, Long versionId) {
        findActiveOrThrowScoped(moldId, docId);
        DocumentVersion v = findVersionOrThrow(docId, versionId);
        DocumentVersion vPatch = new DocumentVersion();
        vPatch.setId(v.getId());
        vPatch.setDelFlag(EDeleteFlag.DELETED.getCode());
        versionMapper.updateByPrimaryKeySelective(vPatch);
        log.info("MoldDocumentVersionDeleted moldId={} docId={} versionId={}", moldId, docId, versionId);
    }

    // ---- helpers ----

    /**
     * Pha 1: validate ext/size → lưu file streaming → tạo row files(STORED).
     * Đường dẫn lưu trữ: documents/{docId}/{uuid}.ext
     *
     * @return fileId của row files vừa tạo
     */
    private Long storeFile(Long docId, org.springframework.web.multipart.MultipartFile file) {
        String original = StringUtils.defaultIfBlank(file.getOriginalFilename(), "unnamed");
        int dot = original.lastIndexOf('.');
        String extLower = (dot >= 0 && dot < original.length() - 1)
                ? original.substring(dot + 1).toLowerCase()
                : "";

        if (!DocFile.ALLOWED_EXT.contains(extLower)) {
            throw new ServiceException(HttpStatus.BAD_REQUEST,
                    "Định dạng tài liệu không hỗ trợ: ." + extLower
                    + ". Cho phép: " + DocFile.ALLOWED_EXT);
        }
        if (file.getSize() > DocFile.MAX_SIZE_BYTES) {
            throw new ServiceException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "File vượt giới hạn 200MB (size=" + file.getSize() + ")");
        }

        String relativePath = "documents/" + docId + "/" + UUID.randomUUID() + "." + extLower;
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
        // ext lưu HOA theo spec — renderer key ở FE bám vào giá trị HOA.
        f.setExt(extLower.toUpperCase());
        f.setContentType(file.getContentType());
        f.setSizeBytes(written);
        f.setStatus(EFileStatus.STORED.getCode());
        f.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        fileMapper.insertSelective(f);

        return f.getId();
    }

    /** Tạo row document_versions. */
    private DocumentVersion createVersion(Long docId, Long fileId, int versionNo, String note) {
        DocumentVersion v = new DocumentVersion();
        v.setDocumentId(docId);
        v.setFileId(fileId);
        v.setVersionNo(versionNo);
        v.setNote(note);
        v.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        versionMapper.insertSelective(v);
        return v;
    }

    /** version_no tiếp theo = max version_no active + 1; mặc định 1 nếu chưa có version. */
    private int nextVersionNo(Long docId) {
        return activeVersionsDesc(docId).stream()
                .findFirst()
                .map(v -> v.getVersionNo() + 1)
                .orElse(1);
    }

    /** Danh sách version active của tài liệu, sắp xếp version_no DESC. */
    private List<DocumentVersion> activeVersionsDesc(Long docId) {
        DocumentVersionCriteria c = new DocumentVersionCriteria();
        c.createCriteria()
                .andDocumentIdEqualTo(docId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        c.setOrderByClause(DocumentVersion.Column.versionNo.desc());
        return versionMapper.selectByExample(c);
    }

    /**
     * Tìm tài liệu active và là tài liệu chung (global library, mold_id IS NULL).
     * 404 nếu không tồn tại, đã xóa mềm, hoặc là tài liệu khuôn (mold_id != null).
     * Dùng làm scope-gate đầu mọi thao tác global để ngăn truy cập tài liệu khuôn qua route chung.
     */
    private Document findActiveOrThrow(Long id) {
        DocumentCriteria c = new DocumentCriteria();
        c.createCriteria()
                .andIdEqualTo(id)
                .andMoldIdIsNull()
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Document d = documentMapper.selectOneByExample(c);
        if (d == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Document not found: " + id);
        }
        return d;
    }

    /** Tìm version active thuộc tài liệu; 404 nếu không tồn tại hoặc đã xóa mềm. */
    private DocumentVersion findVersionOrThrow(Long docId, Long versionId) {
        DocumentVersionCriteria c = new DocumentVersionCriteria();
        c.createCriteria()
                .andIdEqualTo(versionId)
                .andDocumentIdEqualTo(docId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        DocumentVersion v = versionMapper.selectOneByExample(c);
        if (v == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND,
                    "Version not found: versionId=" + versionId + " docId=" + docId);
        }
        return v;
    }

    /**
     * Tìm tài liệu active thuộc đúng khuôn; 404 nếu không tồn tại, đã xóa mềm, hoặc không thuộc khuôn.
     * Dùng làm scope-gate đầu mọi thao tác *Scoped để ngăn truy cập chéo khuôn.
     */
    private Document findActiveOrThrowScoped(Long moldId, Long docId) {
        DocumentCriteria c = new DocumentCriteria();
        c.createCriteria()
                .andIdEqualTo(docId)
                .andMoldIdEqualTo(moldId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Document d = documentMapper.selectOneByExample(c);
        if (d == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND,
                    "Document not found in mold: docId=" + docId + " moldId=" + moldId);
        }
        return d;
    }

    /** Kiểm tra khuôn tồn tại và active; 404 nếu không có (giống CadFileServiceImpl). */
    private void ensureMoldExists(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria()
                .andMoldIdEqualTo(moldId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (moldMapper.countByExample(c) == 0) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
        }
    }

    /**
     * Lookup category_id → label text từ master_data, chỉ lấy entry chưa xóa mềm (del_flag=0).
     * Dùng cho DocumentDetailResponse khi entity chỉ có FK (category_id), không có text.
     * Trả null nếu categoryId là null hoặc entry đã del_flag=1 — khớp hành vi list (join mc.del_flag=0).
     * active=0 nhưng del_flag=0 vẫn trả label (cho phép category bị tắt nhưng chưa xóa).
     */
    private String resolveCategoryValue(Long categoryId) {
        if (categoryId == null) return null;
        MasterDataCriteria c = new MasterDataCriteria();
        c.createCriteria()
                .andIdEqualTo(categoryId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        MasterData md = masterDataMapper.selectOneByExample(c);
        return md != null ? md.getLabel() : null;
    }

    /**
     * Validate categoryId nhập từ client (danh mục chỉ-chọn, không tạo-mới tại chỗ).
     * null → OK (tài liệu không gắn danh mục). Khác null → phải là master_data active,
     * đúng category_code='documentCategory', chưa xóa mềm; nếu không → 400 (chặn FK rác).
     */
    private void validateCategoryId(Long categoryId) {
        if (categoryId == null) return;
        MasterDataCriteria c = new MasterDataCriteria();
        c.createCriteria()
                .andIdEqualTo(categoryId)
                .andCategoryCodeEqualTo(MasterDataCategory.DOCUMENT_CATEGORY)
                .andActiveEqualTo((short) 1)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (masterDataMapper.countByExample(c) == 0) {
            throw new ServiceException(HttpStatus.BAD_REQUEST,
                    "Danh mục tài liệu không hợp lệ: categoryId=" + categoryId);
        }
    }

    /**
     * Kích hoạt pha 2 SAU KHI transaction pha 1 commit.
     * Ngoài transaction (vd reprocess) thì gọi trực tiếp.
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
}
