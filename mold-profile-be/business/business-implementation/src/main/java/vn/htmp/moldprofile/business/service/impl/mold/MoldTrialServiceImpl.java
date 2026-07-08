package vn.htmp.moldprofile.business.service.impl.mold;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.business.event.MoldActivityEvent;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.mold.MoldTrialService;
import vn.htmp.moldprofile.dto.mold.trial.dxo.RecordTrialDxo;
import vn.htmp.moldprofile.dto.mold.trial.dxo.ResolveConditionDxo;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse.ConditionData;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse.TrialData;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.entity.generator.MoldMilestone;
import vn.htmp.moldprofile.entity.generator.MoldTrial;
import vn.htmp.moldprofile.entity.generator.MoldTrialCondition;
import vn.htmp.moldprofile.entity.generator.MoldTrialConditionFile;
import vn.htmp.moldprofile.entity.generator.MoldTrialFile;
import vn.htmp.moldprofile.entity.projection.MoldTrialFileRow;
import vn.htmp.moldprofile.entity.projection.TrialConditionFileRow;
import vn.htmp.moldprofile.entity.projection.TrialConditionRow;
import vn.htmp.moldprofile.framework.constants.TrialFile;
import vn.htmp.moldprofile.framework.enums.EActivityAction;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EFileStatus;
import vn.htmp.moldprofile.framework.enums.EMoldTrialType;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.framework.storage.FileStorageService;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMoldTrialMapper;
import vn.htmp.moldprofile.persistence.dao.custom.CustomTrialConditionMapper;
import vn.htmp.moldprofile.persistence.dao.custom.CustomTrialFileMapper;
import vn.htmp.moldprofile.persistence.dao.generator.FileEntityMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMilestoneMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldTrialConditionFileMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldTrialConditionMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldTrialFileMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldTrialMapper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@AllArgsConstructor
public class MoldTrialServiceImpl extends AbstractBaseService implements MoldTrialService {

    private final MoldTrialMapper moldTrialMapper;
    private final CustomMoldTrialMapper customMoldTrialMapper;
    private final MoldMapper moldMapper;
    private final ApplicationEventPublisher events;
    private final FileEntityMapper fileMapper;
    private final MoldTrialFileMapper moldTrialFileMapper;
    private final CustomTrialFileMapper customTrialFileMapper;
    private final FileStorageService storage;
    private final MoldMilestoneMapper moldMilestoneMapper;
    private final MoldTrialConditionMapper moldTrialConditionMapper;
    private final MoldTrialConditionFileMapper moldTrialConditionFileMapper;
    private final CustomTrialConditionMapper customTrialConditionMapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public TrialData record(RecordTrialDxo dxo) {
        Long moldId = dxo.getMoldId();
        ensureMoldExists(moldId);
        if (!EMoldTrialType.isValid(dxo.getType())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Loại bước thử khuôn không hợp lệ: " + dxo.getType());
        }
        boolean isTrial = EMoldTrialType.TRIAL.getCode().equals(dxo.getType());
        if (isTrial && (dxo.getResult() == null || dxo.getResult().isBlank())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Kết quả (OK/NG) bắt buộc khi ghi nhận thử khuôn");
        }

        List<MoldTrial> existing = customMoldTrialMapper.findByMold(moldId);
        int seq = existing.stream().mapToInt(MoldTrial::getSeq).max().orElse(0) + 1;
        Integer trialNo = isTrial
                ? (int) existing.stream().filter(t -> EMoldTrialType.TRIAL.getCode().equals(t.getType())).count() + 1
                : null;

        MoldTrial t = new MoldTrial();
        t.setMoldId(moldId);
        t.setSeq(seq);
        t.setType(dxo.getType());
        t.setResult(isTrial ? dxo.getResult() : null);
        t.setTrialNo(trialNo);
        t.setDefects(dxo.getDefects());
        t.setPlace(dxo.getPlace());
        t.setNote(dxo.getNote());
        t.setEventDate(dxo.getEventDate() != null ? dxo.getEventDate() : new Date());
        t.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        moldTrialMapper.insertSelective(t);

        if (dxo.getMilestoneId() != null) {
            MoldMilestone ms = moldMilestoneMapper.selectByPrimaryKey(dxo.getMilestoneId());
            if (ms == null || !moldId.equals(ms.getMoldId())
                    || ms.getDelFlag() == null || !ms.getDelFlag().equals(EDeleteFlag.NOT_DELETED.getCode())) {
                throw new ServiceException(HttpStatus.BAD_REQUEST, "Mốc không hợp lệ cho khuôn này: " + dxo.getMilestoneId());
            }
            MoldTrial linkPatch = new MoldTrial();
            linkPatch.setId(t.getId());
            linkPatch.setMilestoneId(dxo.getMilestoneId());
            moldTrialMapper.updateByPrimaryKeySelective(linkPatch);
            t.setMilestoneId(dxo.getMilestoneId()); // để TrialData.of trả đúng
            MoldMilestone msPatch = new MoldMilestone();
            msPatch.setId(dxo.getMilestoneId());
            msPatch.setActualDate(t.getEventDate());
            msPatch.setTrialId(t.getId());
            moldMilestoneMapper.updateByPrimaryKeySelective(msPatch);
        }

        List<MoldTrialListResponse.TrialFileData> fileData = new ArrayList<>();
        if (dxo.getFiles() != null) {
            // Pha 1: validate TOÀN BỘ file (ext + size) trước khi store bất kỳ file nào lên đĩa.
            // Storage KHÔNG tham gia @Transactional — nếu store rồi mới phát hiện file khác lỗi,
            // DB rollback nhưng file vật lý đã ghi thành mồ côi trên đĩa (rò file).
            List<ValidatedTrialFile> validated = new ArrayList<>();
            for (MultipartFile file : dxo.getFiles()) {
                if (file == null || file.isEmpty()) continue;
                validated.add(validateTrialFile(file));
            }
            // Pha 2: chỉ store khi TẤT CẢ file đã qua validate ở pha 1.
            for (ValidatedTrialFile vf : validated) {
                FileEntity f = storeTrialFile(vf, "mold_trial/" + moldId + "/");
                MoldTrialFile link = new MoldTrialFile();
                link.setTrialId(t.getId()); link.setFileId(f.getId()); link.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
                moldTrialFileMapper.insertSelective(link);
                fileData.add(new MoldTrialListResponse.TrialFileData(f.getId(), vf.original(), f.getContentType(), TrialFile.IMAGE_EXT.contains(vf.ext())));
            }
        }

        List<ConditionData> conditionData = recordConditions(t, moldId, dxo);

        String summary = isTrial ? ("Thử khuôn lần T" + trialNo + " — " + dxo.getResult())
                : trialTypeLabel(dxo.getType());
        events.publishEvent(MoldActivityEvent.forTrial(EActivityAction.CREATE.getCode(), t.getId(), moldId, null, summary));
        log.info("MoldTrialRecorded moldId={} seq={} type={} trialNo={} files={} conditions={}",
                moldId, seq, dxo.getType(), trialNo, fileData.size(), conditionData.size());
        return MoldTrialListResponse.TrialData.of(t, fileData, conditionData);
    }

    /**
     * Ghi "hiện trạng" (bảng động STT/Hạng mục/Mô tả/ảnh/Mã lỗi/Nguyên nhân) đính kèm 1 lần ghi
     * nhận thử khuôn. {@code dxo.getConditions()} là JSON {@code [{category,description,errorCode,
     * cause,fileCount}]}; {@code dxo.getConditionFiles()} là mảng file PHẲNG chia tuần tự theo
     * {@code fileCount} từng dòng — tổng {@code fileCount} phải khớp số file thực nhận (lệch → 400).
     *
     * <p>Validate ext/size TOÀN BỘ {@code conditionFiles} trước khi store bất kỳ file nào (cùng lý do
     * 2-pha ở khối {@code dxo.getFiles()} phía trên: tránh file mồ côi trên đĩa nếu 1 file lỗi giữa
     * chừng rồi transaction rollback).</p>
     */
    private List<ConditionData> recordConditions(MoldTrial t, Long moldId, RecordTrialDxo dxo) {
        if (dxo.getConditions() == null || dxo.getConditions().isBlank()) {
            return List.of();
        }
        List<ConditionInput> inputs;
        try {
            inputs = objectMapper.readValue(dxo.getConditions(), new TypeReference<List<ConditionInput>>() {});
        } catch (JsonProcessingException e) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Dữ liệu hiện trạng (conditions) không hợp lệ");
        }
        int declaredFileCount = inputs.stream().mapToInt(i -> i.fileCount() != null ? i.fileCount() : 0).sum();
        int suppliedFileCount = dxo.getConditionFiles() != null ? dxo.getConditionFiles().length : 0;
        if (declaredFileCount != suppliedFileCount) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Số ảnh hiện trạng không khớp: khai báo "
                    + declaredFileCount + ", nhận " + suppliedFileCount);
        }

        // Pha 1: validate ext + size TOÀN BỘ conditionFiles (giữ nguyên thứ tự mảng — thứ tự này
        // dùng để chia lại theo fileCount ở pha 2) trước khi store file đầu tiên.
        List<ValidatedTrialFile> validatedFiles = new ArrayList<>();
        if (dxo.getConditionFiles() != null) {
            for (MultipartFile file : dxo.getConditionFiles()) {
                validatedFiles.add(validateTrialFile(file));
            }
        }

        // Pha 2: insert từng condition + store đúng fileCount file kế tiếp (con trỏ chạy trên validatedFiles).
        List<ConditionData> result = new ArrayList<>();
        int filePtr = 0;
        int seq = 1;
        for (ConditionInput input : inputs) {
            MoldTrialCondition cond = new MoldTrialCondition();
            cond.setTrialId(t.getId());
            cond.setSeq(seq++);
            cond.setCategory(input.category());
            cond.setDescription(input.description());
            cond.setErrorCode(input.errorCode());
            cond.setCause(input.cause());
            cond.setResolved((short) 0); // Chưa giải quyết mặc định — toggle resolve là slice 2.
            cond.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
            moldTrialConditionMapper.insertSelective(cond);

            int fc = input.fileCount() != null ? input.fileCount() : 0;
            List<MoldTrialListResponse.TrialFileData> condFileData = new ArrayList<>();
            for (int i = 0; i < fc; i++) {
                ValidatedTrialFile vf = validatedFiles.get(filePtr++);
                FileEntity f = storeTrialFile(vf, "mold_trial_cond/" + moldId + "/");
                MoldTrialConditionFile link = new MoldTrialConditionFile();
                link.setConditionId(cond.getId());
                link.setFileId(f.getId());
                link.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
                moldTrialConditionFileMapper.insertSelective(link);
                condFileData.add(new MoldTrialListResponse.TrialFileData(f.getId(), vf.original(), f.getContentType(), TrialFile.IMAGE_EXT.contains(vf.ext())));
            }
            result.add(new ConditionData(cond.getId(), cond.getSeq(), cond.getCategory(), cond.getDescription(),
                    cond.getErrorCode(), cond.getCause(), false, null, condFileData));
        }
        return result;
    }

    /** Validate ext (whitelist {@link TrialFile#ALLOWED_EXT}) + size (≤ {@link TrialFile#MAX_SIZE_BYTES}), KHÔNG store. */
    private ValidatedTrialFile validateTrialFile(MultipartFile file) {
        String original = org.apache.commons.lang3.StringUtils.defaultIfBlank(file.getOriginalFilename(), "unnamed");
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 && dot < original.length() - 1 ? original.substring(dot + 1).toLowerCase() : "";
        if (!TrialFile.ALLOWED_EXT.contains(ext))
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Định dạng file không hỗ trợ: ." + ext);
        if (file.getSize() > TrialFile.MAX_SIZE_BYTES)
            throw new ServiceException(HttpStatus.PAYLOAD_TOO_LARGE, "File vượt 25MB: " + original);
        return new ValidatedTrialFile(file, original, ext);
    }

    /** Store 1 file đã validate lên {@code storage} dưới {@code pathPrefix{uuid}.ext} + insert row {@code files}(STORED). */
    private FileEntity storeTrialFile(ValidatedTrialFile vf, String pathPrefix) {
        String rel = pathPrefix + java.util.UUID.randomUUID() + "." + vf.ext();
        long written;
        try (java.io.InputStream in = vf.file().getInputStream()) { written = storage.store(rel, in); }
        catch (java.io.IOException e) { throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR, "Lưu file thất bại"); }
        FileEntity f = new FileEntity();
        f.setOriginalName(vf.original()); f.setStoragePath(rel); f.setExt(vf.ext().toUpperCase());
        f.setContentType(vf.file().getContentType()); f.setSizeBytes(written);
        f.setStatus(EFileStatus.STORED.getCode()); f.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        fileMapper.insertSelective(f);
        return f;
    }

    @Override
    public MoldTrialListResponse list(Long moldId) {
        ensureMoldExists(moldId);
        List<MoldTrial> trials = customMoldTrialMapper.findByMold(moldId);
        List<Long> ids = trials.stream().map(MoldTrial::getId).collect(java.util.stream.Collectors.toList());
        Map<Long, List<MoldTrialListResponse.TrialFileData>> byTrial = new HashMap<>();
        Map<Long, List<ConditionData>> conditionsByTrial = new HashMap<>();
        if (!ids.isEmpty()) {
            for (MoldTrialFileRow r : customTrialFileMapper.findByTrialIds(ids)) {
                boolean img = r.getExt() != null && TrialFile.IMAGE_EXT.contains(r.getExt().toLowerCase());
                byTrial.computeIfAbsent(r.getTrialId(), k -> new ArrayList<>())
                       .add(new MoldTrialListResponse.TrialFileData(r.getFileId(), r.getOriginalName(), r.getContentType(), img));
            }
            conditionsByTrial = findConditionsByTrialIds(ids);
        }
        return MoldTrialListResponse.of(trials, byTrial, conditionsByTrial);
    }

    /** Batch lấy "hiện trạng" + files đính kèm theo tập trialId — 2 query tổng (KHÔNG N+1 theo số trial/condition). */
    private Map<Long, List<ConditionData>> findConditionsByTrialIds(Collection<Long> trialIds) {
        List<TrialConditionRow> rows = customTrialConditionMapper.findByTrialIds(trialIds);
        Map<Long, List<ConditionData>> byTrial = new HashMap<>();
        if (rows.isEmpty()) return byTrial;

        List<Long> conditionIds = rows.stream().map(TrialConditionRow::getId).collect(java.util.stream.Collectors.toList());
        Map<Long, List<MoldTrialListResponse.TrialFileData>> filesByCondition = filesByConditionIds(conditionIds);
        for (TrialConditionRow r : rows) {
            boolean resolved = r.getResolved() != null && r.getResolved() != 0;
            byTrial.computeIfAbsent(r.getTrialId(), k -> new ArrayList<>())
                    .add(new ConditionData(r.getId(), r.getSeq(), r.getCategory(), r.getDescription(), r.getErrorCode(),
                            r.getCause(), resolved, r.getResolvedAt(), filesByCondition.getOrDefault(r.getId(), List.of())));
        }
        return byTrial;
    }

    /** Batch lấy files đính kèm theo tập conditionId — dùng chung bởi {@link #findConditionsByTrialIds} và {@link #resolveCondition}. */
    private Map<Long, List<MoldTrialListResponse.TrialFileData>> filesByConditionIds(Collection<Long> conditionIds) {
        Map<Long, List<MoldTrialListResponse.TrialFileData>> filesByCondition = new HashMap<>();
        for (TrialConditionFileRow fr : customTrialConditionMapper.findFilesByConditionIds(conditionIds)) {
            boolean img = fr.getExt() != null && TrialFile.IMAGE_EXT.contains(fr.getExt().toLowerCase());
            filesByCondition.computeIfAbsent(fr.getConditionId(), k -> new ArrayList<>())
                    .add(new MoldTrialListResponse.TrialFileData(fr.getFileId(), fr.getOriginalName(), fr.getContentType(), img));
        }
        return filesByCondition;
    }

    @Override
    public FileEntity trialFile(Long fileId) {
        FileEntity f = customTrialFileMapper.findTrialFile(fileId);
        if (f == null) throw new ServiceException(HttpStatus.NOT_FOUND, "Trial file not found: " + fileId);
        return f;
    }

    @Override
    public org.springframework.core.io.Resource download(Long fileId) {
        return new org.springframework.core.io.PathResource(storage.resolve(trialFile(fileId).getStoragePath()));
    }

    @Override
    public FileEntity conditionFile(Long fileId) {
        FileEntity f = customTrialConditionMapper.findCondFile(fileId);
        if (f == null) throw new ServiceException(HttpStatus.NOT_FOUND, "Trial condition file not found: " + fileId);
        return f;
    }

    @Override
    public org.springframework.core.io.Resource downloadCondition(Long fileId) {
        return new org.springframework.core.io.PathResource(storage.resolve(conditionFile(fileId).getStoragePath()));
    }

    @Override
    @Transactional
    public ConditionData resolveCondition(ResolveConditionDxo dxo) {
        MoldTrialCondition c = moldTrialConditionMapper.selectByPrimaryKey(dxo.getConditionId());
        if (c == null || c.getDelFlag() == null || !c.getDelFlag().equals(EDeleteFlag.NOT_DELETED.getCode())) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Không tìm thấy hiện trạng: " + dxo.getConditionId());
        }
        boolean resolved = Boolean.TRUE.equals(dxo.getResolved());
        c.setResolved(resolved ? (short) 1 : (short) 0);
        // Bỏ tick → xóa hẳn ngày giải quyết (NULL). updateByPrimaryKeySelective (generated) BỎ QUA
        // field null nên không set được resolved_at=NULL — dùng updateByPrimaryKey (FULL update trên
        // entity đã selectByPrimaryKey ở trên, giữ nguyên các cột khác) để set null được.
        c.setResolvedAt(resolved ? (dxo.getResolvedAt() != null ? dxo.getResolvedAt() : new Date()) : null);
        moldTrialConditionMapper.updateByPrimaryKey(c);
        log.info("ResolveCondition conditionId={} resolved={} resolvedAt={}", c.getId(), resolved, c.getResolvedAt());
        List<MoldTrialListResponse.TrialFileData> files =
                filesByConditionIds(List.of(c.getId())).getOrDefault(c.getId(), List.of());
        return new ConditionData(c.getId(), c.getSeq(), c.getCategory(),
                c.getDescription(), c.getErrorCode(), c.getCause(), resolved, c.getResolvedAt(), files);
    }

    private void ensureMoldExists(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (moldMapper.countByExample(c) == 0) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
        }
    }

    private static String trialTypeLabel(String type) {
        return switch (type) {
            case "receive" -> "Nhận bàn giao từ nhà máy";
            case "send" -> "Gửi nhà máy sửa";
            case "fixed" -> "Nhà máy sửa xong";
            default -> type;
        };
    }

    /** File thử khuôn đã qua validate ext + size ở pha 1, chờ store ở pha 2 (xem {@link #record}). */
    private record ValidatedTrialFile(MultipartFile file, String original, String ext) {}

    /** 1 dòng "hiện trạng" trong JSON {@code conditions} FE gửi kèm request ghi nhận thử khuôn. */
    private record ConditionInput(String category, String description, String errorCode, String cause, Integer fileCount) {}
}
