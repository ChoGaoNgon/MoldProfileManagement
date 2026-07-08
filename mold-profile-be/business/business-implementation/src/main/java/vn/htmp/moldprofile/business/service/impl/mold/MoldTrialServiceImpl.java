package vn.htmp.moldprofile.business.service.impl.mold;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.htmp.moldprofile.business.event.MoldActivityEvent;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.mold.MoldTrialService;
import vn.htmp.moldprofile.dto.mold.trial.dxo.RecordTrialDxo;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse.TrialData;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.entity.generator.MoldMilestone;
import vn.htmp.moldprofile.entity.generator.MoldTrial;
import vn.htmp.moldprofile.entity.generator.MoldTrialFile;
import vn.htmp.moldprofile.entity.projection.MoldTrialFileRow;
import vn.htmp.moldprofile.framework.constants.TrialFile;
import vn.htmp.moldprofile.framework.enums.EActivityAction;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EFileStatus;
import vn.htmp.moldprofile.framework.enums.EMoldTrialType;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.framework.storage.FileStorageService;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMoldTrialMapper;
import vn.htmp.moldprofile.persistence.dao.custom.CustomTrialFileMapper;
import vn.htmp.moldprofile.persistence.dao.generator.FileEntityMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMilestoneMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldTrialFileMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldTrialMapper;

import java.util.ArrayList;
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
            for (org.springframework.web.multipart.MultipartFile file : dxo.getFiles()) {
                if (file == null || file.isEmpty()) continue;
                String original = org.apache.commons.lang3.StringUtils.defaultIfBlank(file.getOriginalFilename(), "unnamed");
                int dot = original.lastIndexOf('.');
                String ext = dot >= 0 && dot < original.length()-1 ? original.substring(dot+1).toLowerCase() : "";
                if (!TrialFile.ALLOWED_EXT.contains(ext))
                    throw new ServiceException(HttpStatus.BAD_REQUEST, "Định dạng file không hỗ trợ: ." + ext);
                if (file.getSize() > TrialFile.MAX_SIZE_BYTES)
                    throw new ServiceException(HttpStatus.PAYLOAD_TOO_LARGE, "File vượt 25MB: " + original);
                validated.add(new ValidatedTrialFile(file, original, ext));
            }
            // Pha 2: chỉ store khi TẤT CẢ file đã qua validate ở pha 1.
            for (ValidatedTrialFile vf : validated) {
                String rel = "mold_trial/" + moldId + "/" + java.util.UUID.randomUUID() + "." + vf.ext();
                long written;
                try (java.io.InputStream in = vf.file().getInputStream()) { written = storage.store(rel, in); }
                catch (java.io.IOException e) { throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR, "Lưu file thất bại"); }
                FileEntity f = new FileEntity();
                f.setOriginalName(vf.original()); f.setStoragePath(rel); f.setExt(vf.ext().toUpperCase());
                f.setContentType(vf.file().getContentType()); f.setSizeBytes(written);
                f.setStatus(EFileStatus.STORED.getCode()); f.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
                fileMapper.insertSelective(f);
                MoldTrialFile link = new MoldTrialFile();
                link.setTrialId(t.getId()); link.setFileId(f.getId()); link.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
                moldTrialFileMapper.insertSelective(link);
                fileData.add(new MoldTrialListResponse.TrialFileData(f.getId(), vf.original(), f.getContentType(), TrialFile.IMAGE_EXT.contains(vf.ext())));
            }
        }

        String summary = isTrial ? ("Thử khuôn lần T" + trialNo + " — " + dxo.getResult())
                : trialTypeLabel(dxo.getType());
        events.publishEvent(MoldActivityEvent.forTrial(EActivityAction.CREATE.getCode(), t.getId(), moldId, null, summary));
        log.info("MoldTrialRecorded moldId={} seq={} type={} trialNo={} files={}", moldId, seq, dxo.getType(), trialNo, fileData.size());
        return MoldTrialListResponse.TrialData.of(t, fileData);
    }

    @Override
    public MoldTrialListResponse list(Long moldId) {
        ensureMoldExists(moldId);
        List<MoldTrial> trials = customMoldTrialMapper.findByMold(moldId);
        List<Long> ids = trials.stream().map(MoldTrial::getId).collect(java.util.stream.Collectors.toList());
        Map<Long, List<MoldTrialListResponse.TrialFileData>> byTrial = new HashMap<>();
        if (!ids.isEmpty()) {
            for (MoldTrialFileRow r : customTrialFileMapper.findByTrialIds(ids)) {
                boolean img = r.getExt() != null && TrialFile.IMAGE_EXT.contains(r.getExt().toLowerCase());
                byTrial.computeIfAbsent(r.getTrialId(), k -> new ArrayList<>())
                       .add(new MoldTrialListResponse.TrialFileData(r.getFileId(), r.getOriginalName(), r.getContentType(), img));
            }
        }
        return MoldTrialListResponse.of(trials, byTrial);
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
    private record ValidatedTrialFile(org.springframework.web.multipart.MultipartFile file, String original, String ext) {}
}
