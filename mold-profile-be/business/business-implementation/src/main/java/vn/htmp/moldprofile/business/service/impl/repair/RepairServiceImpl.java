package vn.htmp.moldprofile.business.service.impl.repair;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.business.event.MoldActivityEvent;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.repair.RepairService;
import vn.htmp.moldprofile.business.util.JsonUtil;
import vn.htmp.moldprofile.dto.repair.dxo.CompleteRepairDxo;
import vn.htmp.moldprofile.dto.repair.dxo.CreateRepairDxo;
import vn.htmp.moldprofile.dto.repair.dxo.RepairListDxo;
import vn.htmp.moldprofile.dto.repair.dxo.StartRepairDxo;
import vn.htmp.moldprofile.dto.repair.dxo.UpdateRepairDxo;
import vn.htmp.moldprofile.dto.repair.response.DefectTypeResponse;
import vn.htmp.moldprofile.dto.repair.response.NgKpiResponse;
import vn.htmp.moldprofile.dto.repair.response.RepairDetailResponse;
import vn.htmp.moldprofile.dto.repair.response.RepairDetailResponse.RepairFileData;
import vn.htmp.moldprofile.dto.repair.response.RepairMutationResponse;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.generator.MasterData;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.entity.generator.Repair;
import vn.htmp.moldprofile.entity.generator.RepairFile;
import vn.htmp.moldprofile.entity.projection.DefectTypeRow;
import vn.htmp.moldprofile.entity.projection.MoldCountByKey;
import vn.htmp.moldprofile.entity.projection.NgDefectRow;
import vn.htmp.moldprofile.entity.projection.NgMoldRow;
import vn.htmp.moldprofile.entity.projection.RepairCanRunCount;
import vn.htmp.moldprofile.entity.projection.RepairFileRow;
import vn.htmp.moldprofile.entity.projection.RepairRow;
import vn.htmp.moldprofile.framework.constants.TrialFile;
import vn.htmp.moldprofile.framework.enums.EActivityAction;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EFileStatus;
import vn.htmp.moldprofile.framework.enums.EMoldStage;
import vn.htmp.moldprofile.framework.enums.EMoldStatus;
import vn.htmp.moldprofile.framework.enums.ERepairStatus;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.framework.storage.FileStorageService;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMoldMapper;
import vn.htmp.moldprofile.persistence.dao.custom.CustomRepairMapper;
import vn.htmp.moldprofile.persistence.dao.generator.FileEntityMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MasterDataMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;
import vn.htmp.moldprofile.persistence.dao.generator.RepairFileMapper;
import vn.htmp.moldprofile.persistence.dao.generator.RepairMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Sửa chữa khuôn (#58, Task 2) — tạo phiếu sửa chữa + danh mục lỗi. */
@Slf4j
@Service
@AllArgsConstructor
public class RepairServiceImpl extends AbstractBaseService implements RepairService {

    private final MoldMapper moldMapper;
    private final RepairMapper repairMapper;
    private final RepairFileMapper repairFileMapper;
    private final CustomRepairMapper customRepairMapper;
    private final CustomMoldMapper customMoldMapper;
    private final MasterDataMapper masterDataMapper;
    private final FileEntityMapper fileMapper;
    private final FileStorageService storage;
    private final ApplicationEventPublisher events;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public RepairMutationResponse create(CreateRepairDxo dxo) {
        Long moldId = dxo.getMoldId();
        ensureMoldExists(moldId);
        Mold mold = moldMapper.selectByPrimaryKey(moldId);
        if (!EMoldStage.PRODUCTION.getCode().equals(mold.getStage())) {
            throw new ServiceException(HttpStatus.CONFLICT, "Chỉ khuôn đang sản xuất mới ghi nhận sửa chữa");
        }
        if (customRepairMapper.countOpenByMold(moldId) > 0) {
            throw new ServiceException(HttpStatus.CONFLICT, "Khuôn đang có phiếu sửa chữa chưa hoàn thành");
        }
        if (customRepairMapper.countDefectType(dxo.getDefectCategoryId()) == 0) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Danh mục lỗi không hợp lệ");
        }

        // Pha 1: validate ext + size TOÀN BỘ file trước khi store bất kỳ file nào — tránh mồ côi
        // file trên đĩa nếu 1 file lỗi giữa chừng rồi transaction rollback (cùng lý do 2-pha ở
        // MoldHandoverServiceImpl.handover).
        List<ValidatedFile> validated = new ArrayList<>();
        if (dxo.getFiles() != null) {
            for (MultipartFile file : dxo.getFiles()) {
                if (file == null || file.isEmpty()) continue;
                validated.add(validateFile(file));
            }
        }

        Repair r = new Repair();
        r.setMoldId(moldId);
        r.setDefectCategoryId(dxo.getDefectCategoryId());
        r.setIssue(dxo.getIssue());
        r.setCause(dxo.getCause());
        r.setSolution(dxo.getSolution());
        r.setPlan(dxo.getPlan());
        r.setStatus(ERepairStatus.OPEN.getCode());
        r.setCanRun(Boolean.TRUE.equals(dxo.getCanRun()) ? (short) 1 : (short) 0);
        r.setReportedDate(dxo.getReportedDate() != null ? dxo.getReportedDate() : new Date());
        r.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        repairMapper.insertSelective(r);

        // Pha 2: store từng file đã validate + link vào phiếu sửa chữa vừa tạo.
        int fileCount = 0;
        for (ValidatedFile vf : validated) {
            FileEntity f = storeFile(vf, "repair/" + moldId + "/");
            RepairFile link = new RepairFile();
            link.setRepairId(r.getId());
            link.setFileId(f.getId());
            link.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
            repairFileMapper.insertSelective(link);
            fileCount++;
        }

        // Khuôn có lỗi đang sửa → chuyển status sang repair (rule nghiệp vụ, khác stage sản xuất).
        Mold patch = new Mold();
        patch.setMoldId(moldId);
        patch.setStatus(EMoldStatus.REPAIR.getCode());
        moldMapper.updateByPrimaryKeySelective(patch);

        MasterData defectType = masterDataMapper.selectByPrimaryKey(dxo.getDefectCategoryId());
        String defectLabel = defectType != null ? defectType.getLabel() : null;
        events.publishEvent(MoldActivityEvent.forRepair(EActivityAction.CREATE.getCode(), r.getId(), moldId, mold.getCode(),
                "Ghi nhận lỗi khuôn " + mold.getCode() + ": " + defectLabel,
                JsonUtil.toJsonOrNull(objectMapper, Map.of("defectType", String.valueOf(defectLabel),
                        "canRun", dxo.getCanRun(), "fileCount", fileCount))));

        log.info("RepairCreated moldId={} repairId={} defectCategoryId={} fileCount={}",
                moldId, r.getId(), dxo.getDefectCategoryId(), fileCount);

        return RepairMutationResponse.of(r.getId(), moldId, r.getStatus(), EMoldStatus.REPAIR.getCode());
    }

    @Override
    public List<DefectTypeResponse.Item> listDefectTypes() {
        List<DefectTypeRow> rows = customRepairMapper.findDefectTypes();
        return rows.stream().map(row -> {
            DefectTypeResponse.Item item = new DefectTypeResponse.Item();
            item.setId(row.getId());
            item.setLabel(row.getLabel());
            return item;
        }).collect(Collectors.toList());
    }

    @Override
    public Page<RepairRow> list(RepairListDxo dxo) {
        return PageHelper.startPage(dxo.getPageNum(), dxo.getPageSize())
                .doSelectPage(() -> customRepairMapper.findList(dxo.getStatus(), dxo.getKeyword()));
    }

    @Override
    public RepairDetailResponse detail(Long repairId) {
        RepairRow row = customRepairMapper.findDetail(repairId);
        if (row == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Không tìm thấy phiếu sửa chữa");
        }
        List<RepairFileData> files = customRepairMapper.findFilesByRepairId(repairId).stream()
                .map(this::toFileData).collect(Collectors.toList());
        return RepairDetailResponse.of(row, files);
    }

    @Override
    public FileEntity repairFile(Long repairId, Long fileId) {
        FileEntity f = customRepairMapper.findRepairFile(repairId, fileId);
        if (f == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Không tìm thấy file đính kèm");
        }
        return f;
    }

    @Override
    public Resource download(Long repairId, Long fileId) {
        return new PathResource(storage.resolve(repairFile(repairId, fileId).getStoragePath()));
    }

    /**
     * Cập nhật nội dung phiếu (không đụng file đính kèm).
     *
     * <p>Dùng {@code updateByPrimaryKeySelective} nên field null bị BỎ QUA: client muốn xoá
     * {@code cause}/{@code solution}/{@code plan} phải gửi chuỗi rỗng, gửi null sẽ giữ giá trị cũ.
     */
    @Override
    @Transactional
    public RepairMutationResponse update(UpdateRepairDxo dxo) {
        Repair r = loadRepairOrThrow(dxo.getRepairId());
        if (ERepairStatus.DONE.getCode().equals(r.getStatus())) {
            throw new ServiceException(HttpStatus.CONFLICT, "Phiếu đã hoàn thành, không sửa được");
        }
        if (customRepairMapper.countDefectType(dxo.getDefectCategoryId()) == 0) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Danh mục lỗi không hợp lệ");
        }
        Mold mold = moldMapper.selectByPrimaryKey(r.getMoldId());

        Repair patch = new Repair();
        patch.setId(r.getId());
        patch.setDefectCategoryId(dxo.getDefectCategoryId());
        patch.setIssue(dxo.getIssue());
        patch.setCause(dxo.getCause());
        patch.setSolution(dxo.getSolution());
        patch.setPlan(dxo.getPlan());
        patch.setCanRun(Boolean.TRUE.equals(dxo.getCanRun()) ? (short) 1 : (short) 0);
        repairMapper.updateByPrimaryKeySelective(patch);

        events.publishEvent(MoldActivityEvent.forRepair(EActivityAction.UPDATE.getCode(), r.getId(), r.getMoldId(),
                mold.getCode(), "Cập nhật phiếu sửa chữa khuôn " + mold.getCode(), null));

        log.info("RepairUpdated repairId={} moldId={}", r.getId(), r.getMoldId());
        return RepairMutationResponse.of(r.getId(), r.getMoldId(), r.getStatus(), mold.getStatus());
    }

    @Override
    @Transactional
    public RepairMutationResponse start(StartRepairDxo dxo) {
        Repair r = loadRepairOrThrow(dxo.getRepairId());
        if (!ERepairStatus.OPEN.getCode().equals(r.getStatus())) {
            throw new ServiceException(HttpStatus.CONFLICT, "Phiếu không ở trạng thái Mở");
        }
        Mold mold = moldMapper.selectByPrimaryKey(r.getMoldId());

        Repair patch = new Repair();
        patch.setId(r.getId());
        patch.setStatus(ERepairStatus.IN_PROGRESS.getCode());
        patch.setStartDate(dxo.getStartDate() != null ? dxo.getStartDate() : new Date());
        repairMapper.updateByPrimaryKeySelective(patch);

        events.publishEvent(MoldActivityEvent.forRepair(EActivityAction.UPDATE.getCode(), r.getId(), r.getMoldId(),
                mold.getCode(), "Bắt đầu sửa chữa khuôn " + mold.getCode(), null));

        log.info("RepairStarted repairId={} moldId={}", r.getId(), r.getMoldId());
        return RepairMutationResponse.of(r.getId(), r.getMoldId(), ERepairStatus.IN_PROGRESS.getCode(), mold.getStatus());
    }

    @Override
    @Transactional
    public RepairMutationResponse complete(CompleteRepairDxo dxo) {
        Repair r = loadRepairOrThrow(dxo.getRepairId());
        if (ERepairStatus.DONE.getCode().equals(r.getStatus())) {
            throw new ServiceException(HttpStatus.CONFLICT, "Phiếu đã hoàn thành");
        }
        Mold mold = moldMapper.selectByPrimaryKey(r.getMoldId());

        Date endDate = dxo.getEndDate() != null ? dxo.getEndDate() : new Date();
        Repair patch = new Repair();
        patch.setId(r.getId());
        patch.setStatus(ERepairStatus.DONE.getCode());
        patch.setEndDate(endDate);
        patch.setTrialResult(dxo.getTrialResult());
        repairMapper.updateByPrimaryKeySelective(patch);

        // Sửa xong → khuôn hết lỗi, quay về vận hành bình thường (rule nghiệp vụ, xem RepairServiceImpl#create).
        Mold moldPatch = new Mold();
        moldPatch.setMoldId(mold.getMoldId());
        moldPatch.setStatus(EMoldStatus.ACTIVE.getCode());
        moldMapper.updateByPrimaryKeySelective(moldPatch);

        events.publishEvent(MoldActivityEvent.forRepair(EActivityAction.UPDATE.getCode(), r.getId(), r.getMoldId(),
                mold.getCode(), "Hoàn tất sửa chữa khuôn " + mold.getCode(),
                JsonUtil.toJsonOrNull(objectMapper, Map.of("endDate", endDate, "trialResult", dxo.getTrialResult()))));

        log.info("RepairCompleted repairId={} moldId={}", r.getId(), r.getMoldId());
        return RepairMutationResponse.of(r.getId(), r.getMoldId(), ERepairStatus.DONE.getCode(), EMoldStatus.ACTIVE.getCode());
    }

    @Override
    public NgKpiResponse getNgKpi() {
        // Tái dùng query đếm theo stage đã có (CustomMoldMapper.countByStage) thay vì viết query đếm
        // riêng — tổng khuôn MP = nhóm stage='production'.
        long total = 0L;
        for (MoldCountByKey row : customMoldMapper.countByStage()) {
            if (EMoldStage.PRODUCTION.getCode().equals(row.getKey())) {
                total = row.getCount() != null ? row.getCount() : 0L;
            }
        }

        long canRun = 0L;
        long cannotRun = 0L;
        for (RepairCanRunCount row : customRepairMapper.countNgByCanRun()) {
            if (row.getCanRun() == null || row.getCount() == null) continue;
            if (row.getCanRun() == 1) {
                canRun = row.getCount();
            } else {
                cannotRun = row.getCount();
            }
        }
        // 1 khuôn chỉ có tối đa 1 phiếu chưa done tại 1 thời điểm (chặn ở create/countOpenByMold).
        long ngMolds = canRun + cannotRun;
        // ngRate tính ở Java (KHÔNG chia trong SQL) — tránh lệch integer division giữa H2 và Postgres.
        double ngRate = total == 0 ? 0.0 : Math.round(ngMolds * 1000.0 / total) / 10.0;

        List<NgDefectRow> topDefects = customRepairMapper.topDefects();
        List<NgMoldRow> topMolds = customRepairMapper.topMolds();

        log.info("NgKpi total={} ngMolds={} ngRate={} canRun={} cannotRun={}",
                total, ngMolds, ngRate, canRun, cannotRun);
        return NgKpiResponse.of(total, ngMolds, ngRate, canRun, cannotRun, topDefects, topMolds);
    }

    /** Phiếu sửa chữa active theo id; 404 nếu không tồn tại / đã xóa mềm. */
    private Repair loadRepairOrThrow(Long repairId) {
        Repair r = repairMapper.selectByPrimaryKey(repairId);
        if (r == null || r.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Không tìm thấy phiếu sửa chữa");
        }
        return r;
    }

    /** ext lưu UPPERCASE khi store (xem {@link #storeFile}) — hạ về lowercase để so khớp {@link TrialFile#IMAGE_EXT}. */
    private RepairFileData toFileData(RepairFileRow row) {
        boolean isImage = row.getExt() != null && TrialFile.IMAGE_EXT.contains(row.getExt().toLowerCase());
        return new RepairFileData(row.getFileId(), row.getOriginalName(), row.getContentType(), isImage);
    }

    /** Validate ext (whitelist {@link TrialFile#ALLOWED_EXT}) + size (≤ {@link TrialFile#MAX_SIZE_BYTES}), KHÔNG store. */
    private ValidatedFile validateFile(MultipartFile file) {
        String original = StringUtils.defaultIfBlank(file.getOriginalFilename(), "unnamed");
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 && dot < original.length() - 1 ? original.substring(dot + 1).toLowerCase() : "";
        if (!TrialFile.ALLOWED_EXT.contains(ext))
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Định dạng file không hỗ trợ: ." + ext);
        if (file.getSize() > TrialFile.MAX_SIZE_BYTES)
            throw new ServiceException(HttpStatus.PAYLOAD_TOO_LARGE, "File vượt 25MB: " + original);
        return new ValidatedFile(file, original, ext);
    }

    /** Store 1 file đã validate lên {@code storage} dưới {@code pathPrefix{uuid}.ext} + insert row {@code files}(STORED). */
    private FileEntity storeFile(ValidatedFile vf, String pathPrefix) {
        String rel = pathPrefix + UUID.randomUUID() + "." + vf.ext();
        long written;
        try (InputStream in = vf.file().getInputStream()) { written = storage.store(rel, in); }
        catch (IOException e) { throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR, "Lưu file thất bại"); }
        FileEntity f = new FileEntity();
        f.setOriginalName(vf.original()); f.setStoragePath(rel); f.setExt(vf.ext().toUpperCase());
        f.setContentType(vf.file().getContentType()); f.setSizeBytes(written);
        f.setStatus(EFileStatus.STORED.getCode()); f.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        fileMapper.insertSelective(f);
        return f;
    }

    /** Khuôn active theo id; 404 nếu không tồn tại / đã xóa mềm. */
    private void ensureMoldExists(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (moldMapper.countByExample(c) == 0) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Không tìm thấy khuôn");
        }
    }

    /** File đính kèm phiếu sửa chữa đã qua validate ext + size ở pha 1, chờ store ở pha 2 (xem {@link #create}). */
    private record ValidatedFile(MultipartFile file, String original, String ext) {}
}
